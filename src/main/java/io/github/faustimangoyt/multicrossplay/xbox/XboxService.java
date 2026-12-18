/*
 * MultiCrossPlay++ - Java <-> Bedrock crossplay for Minecraft.
 * Copyright (C) 2026 faustimangoYT
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, version 3.
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details: <https://www.gnu.org/licenses/>.
 */
package io.github.faustimangoyt.multicrossplay.xbox;

import com.rtm516.mcxboxbroadcast.core.AuthManager;
import com.rtm516.mcxboxbroadcast.core.MinimalMode;
import com.rtm516.mcxboxbroadcast.core.SessionInfo;
import com.rtm516.mcxboxbroadcast.core.SessionManager;
import com.rtm516.mcxboxbroadcast.core.configs.CoreConfig;
import com.rtm516.mcxboxbroadcast.core.notifications.NotificationManager;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.IntSupplier;

/**
 * Xbox Live side of MultiCrossPlay++: the one-time sign-in and the "joinable game" shown in Bedrock's Friends tab.
 * <p>
 * Built on MCXboxBroadcast in {@link MinimalMode}: it signs in, publishes one session, keeps presence alive and relays
 * joins. It never reads or changes the friend list, never sends invites or friend requests and never uses extra accounts.
 * The session only exists while a world is open to LAN (or while the player is on a compatible server) and is closed
 * right away afterwards. Failed calls back off exponentially instead of retrying quickly.
 * <p>
 * All Xbox work happens on one background thread; public methods only queue work and never block the game.
 */
public final class XboxService {
    public enum State { SIGNED_OUT, SIGNING_IN, SIGNED_IN, ERROR }

    public enum ErrorKind { NONE, CODE_EXPIRED, AGE_VERIFICATION, NETWORK, LINK_EXPIRED, UNKNOWN }

    public record DeviceCode(String verificationUri, String userCode) {
    }

    /**
     * What to show in the Friends tab and where joins are relayed to.
     *
     * @param address  the Bedrock (Geyser) address joins are relayed to
     * @param port     its NetherNet signaling port
     * @param worldName shown as the world name in the Friends tab
     * @param maxPlayers shown as the player limit
     * @param gameMode shown under the world name
     * @param players  current player count, read on every refresh
     */
    public record Target(String address, int port, String worldName, int maxPlayers,
                         CoreConfig.SessionConfig.SessionInfo.GameMode gameMode, IntSupplier players) {
        public Target {
            Objects.requireNonNull(address);
            Objects.requireNonNull(worldName);
            Objects.requireNonNull(gameMode);
            Objects.requireNonNull(players);
        }
    }

    private static final long[] BACKOFF_SECONDS = {30, 60, 120, 300, 600};
    /** Consecutive failed refreshes after which the session is rebuilt from scratch. */
    private static final int MAX_REFRESH_FAILURES = 3;

    static {
        MinimalMode.enabled(true);
    }

    private final org.slf4j.Logger logger;
    private final TokenVault vault;
    private final XboxStorage storage;
    private final XboxLog log;
    private final Path gamertagFile;
    private final ScheduledExecutorService executor;
    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private final NotificationManager notifications = new NotificationManager() {
        @Override
        public void sendSessionExpiredNotification(String verificationUri, String userCode) {
            deviceCode = new DeviceCode(verificationUri, userCode);
            state = State.SIGNING_IN;
            fireChanged();
        }

        @Override
        public void sendFriendRestrictionNotification(String username, String xuid) {
            // Friend management is never used
        }
    };
    /**
     * Used while publishing a session. If the saved sign-in turns out to be invalid there (revoked, password changed,
     * copied from another PC), MCXboxBroadcast would start a new device-code sign-in inside the session and wait for
     * minutes for a code nobody sees. Instead the session start is aborted and the player is asked to link again.
     */
    private final NotificationManager sessionNotifications = new NotificationManager() {
        @Override
        public void sendSessionExpiredNotification(String verificationUri, String userCode) {
            throw new MinimalMode.SignInAborted("The saved Xbox sign-in is no longer valid");
        }

        @Override
        public void sendFriendRestrictionNotification(String username, String xuid) {
            // Friend management is never used
        }
    };

    private volatile State state;
    private volatile ErrorKind errorKind = ErrorKind.NONE;
    private volatile @Nullable DeviceCode deviceCode;
    private volatile @Nullable String gamertag;
    private volatile @Nullable Target target;
    private volatile boolean broadcasting;

    // Only touched on the executor thread
    private @Nullable Future<?> signInTask;
    private @Nullable SessionManager session;
    private @Nullable SessionInfo sessionInfo;
    private @Nullable ScheduledFuture<?> refreshTask;
    private @Nullable ScheduledFuture<?> retryTask;
    private int failures;
    private int refreshFailures;

    public XboxService(org.slf4j.Logger logger, Path dataDirectory) {
        this.logger = logger;
        this.vault = new TokenVault(dataDirectory);
        this.storage = new XboxStorage(vault);
        this.log = new XboxLog(logger);
        this.gamertagFile = dataDirectory.resolve("xbox-account.name");
        this.executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "MultiCrossPlay Xbox");
            thread.setDaemon(true);
            return thread;
        });
        // Decided by what can really be read back, not by whether a file exists (a corrupt or foreign file is dropped)
        this.state = hasUsableSignIn() ? State.SIGNED_IN : State.SIGNED_OUT;
        this.gamertag = state == State.SIGNED_IN ? readGamertag() : null;
    }

    private String readVaultQuietly() {
        try {
            return vault.read();
        } catch (IOException | RuntimeException e) {
            return "";
        }
    }

    private boolean hasUsableSignIn() {
        try {
            String saved = vault.read();
            return !saved.isBlank() && com.google.gson.JsonParser.parseString(saved).isJsonObject();
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    // ---------------------------------------------------------------- state

    public State state() {
        return state;
    }

    public boolean isSignedIn() {
        return state == State.SIGNED_IN;
    }

    public ErrorKind errorKind() {
        return errorKind;
    }

    public @Nullable DeviceCode deviceCode() {
        return deviceCode;
    }

    public @Nullable String gamertag() {
        return gamertag;
    }

    public boolean isBroadcasting() {
        return broadcasting;
    }

    public @Nullable Target target() {
        return target;
    }

    /** Called (on the Xbox thread) whenever the sign-in or broadcast state changes. */
    public void addListener(Runnable listener) {
        listeners.add(listener);
    }

    private void fireChanged() {
        for (Runnable listener : listeners) {
            try {
                listener.run();
            } catch (Throwable t) {
                logger.debug("[MultiCrossPlay++] Xbox listener failed", t);
            }
        }
    }

    // ---------------------------------------------------------------- sign-in

    /**
     * Starts the Microsoft device-code sign-in. The code is published through {@link #deviceCode()} and the listeners.
     */
    public void signIn() {
        executor.execute(() -> {
            if (signInTask != null && !signInTask.isDone()) {
                return;
            }
            errorKind = ErrorKind.NONE;
            deviceCode = null;
            state = State.SIGNING_IN;
            fireChanged();
            FutureTask<Void> task = new FutureTask<>(this::runSignIn, null);
            Thread.ofVirtual().name("MultiCrossPlay Xbox sign-in").start(task);
            signInTask = task;
        });
    }

    private void runSignIn() {
        try {
            AuthManager auth = new AuthManager(notifications, storage, log);
            auth.getManager(); // Blocks until the user finishes on microsoft.com/link (or the code expires)
            String tag = auth.getGamertag();
            gamertag = tag;
            writeGamertag(tag);
            deviceCode = null;
            state = hasUsableSignIn() ? State.SIGNED_IN : State.ERROR;
            if (state == State.ERROR) {
                errorKind = ErrorKind.CODE_EXPIRED;
            }
        } catch (Throwable t) {
            deviceCode = null;
            if (Thread.currentThread().isInterrupted() || t instanceof InterruptedException) {
                state = hasUsableSignIn() ? State.SIGNED_IN : State.SIGNED_OUT;
            } else {
                state = State.ERROR;
                errorKind = classify(t);
                log.error("Sign-in failed", t);
                if (errorKind == ErrorKind.UNKNOWN && !internetReachable()) {
                    errorKind = ErrorKind.NETWORK;
                }
            }
        }
        fireChanged();
        // A world may already be waiting for the sign-in
        Target waiting = target;
        if (state == State.SIGNED_IN && waiting != null && !broadcasting) {
            executor.execute(() -> startSession(waiting));
        }
    }

    public void cancelSignIn() {
        executor.execute(() -> {
            if (signInTask != null) {
                signInTask.cancel(true);
            }
            deviceCode = null;
            state = hasUsableSignIn() ? State.SIGNED_IN : State.SIGNED_OUT;
            fireChanged();
        });
    }

    /** Stops broadcasting and permanently forgets the Xbox sign-in on this computer. */
    public void signOut() {
        executor.execute(() -> {
            stopSession();
            if (signInTask != null) {
                signInTask.cancel(true);
            }
            try {
                vault.delete();
                Files.deleteIfExists(gamertagFile);
            } catch (IOException e) {
                logger.warn("[MultiCrossPlay++] Could not delete the saved Xbox sign-in: {}", e.getMessage());
            }
            gamertag = null;
            deviceCode = null;
            errorKind = ErrorKind.NONE;
            state = State.SIGNED_OUT;
            fireChanged();
        });
    }

    private static ErrorKind classify(Throwable t) {
        for (Throwable cause = t; cause != null; cause = cause.getCause()) {
            String name = cause.getClass().getSimpleName();
            String message = String.valueOf(cause.getMessage()).toLowerCase(java.util.Locale.ROOT);
            if (name.contains("AgeVerification") || message.contains("agecheck")) {
                return ErrorKind.AGE_VERIFICATION;
            }
            if (message.contains("expired") || message.contains("timed out") || message.contains("timeout")) {
                return ErrorKind.CODE_EXPIRED;
            }
            if (cause instanceof java.net.UnknownHostException || cause instanceof java.net.ConnectException
                || cause instanceof java.net.http.HttpTimeoutException || cause instanceof java.net.SocketException) {
                return ErrorKind.NETWORK;
            }
        }
        return ErrorKind.UNKNOWN;
    }

    /** MinecraftAuth sometimes hides network errors behind other exceptions: ask the network directly. */
    private static boolean internetReachable() {
        try (java.net.Socket socket = new java.net.Socket()) {
            socket.connect(new java.net.InetSocketAddress("login.live.com", 443), 3000);
            return true;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    // ---------------------------------------------------------------- broadcast

    /**
     * Shows a joinable game in the Friends tab until {@link #stopBroadcast()}. Does nothing (but remembers the target)
     * when not signed in, so it starts automatically right after the user signs in.
     */
    public void startBroadcast(Target newTarget) {
        Objects.requireNonNull(newTarget);
        executor.execute(() -> {
            target = newTarget;
            failures = 0;
            cancelRetry();
            stopSession();
            if (state == State.SIGNED_IN) {
                startSession(newTarget);
            }
        });
    }

    public void stopBroadcast() {
        executor.execute(() -> {
            target = null;
            cancelRetry();
            stopSession();
        });
    }

    private void startSession(Target wanted) {
        if (target != wanted || session != null) {
            return;
        }
        SessionManager manager = null;
        String tokenAtStart = readVaultQuietly();
        try {
            manager = new SessionManager(storage, sessionNotifications, log);
            manager.setSessionConfig(MinimalCoreConfig.session(wanted.address(), wanted.port()));
            SessionInfo info = new SessionInfo("", wanted.worldName(), safePlayers(wanted), wanted.maxPlayers(), wanted.address(), wanted.port());
            info.setGameMode(wanted.gameMode());
            manager.restartCallback(() -> executor.execute(this::restartSession));
            boolean initialized = manager.init(info, MinimalCoreConfig.friendSync());
            if (!initialized) {
                manager.shutdown();
                scheduleRetry(wanted);
                return;
            }
            String tag = manager.getGamertag();
            if (tag != null && !tag.equals(gamertag)) {
                gamertag = tag;
                writeGamertag(tag);
            }
            session = manager;
            sessionInfo = info;
            failures = 0;
            refreshFailures = 0;
            broadcasting = true;
            refreshTask = executor.scheduleWithFixedDelay(this::refresh, MinimalCoreConfig.SESSION_UPDATE_SECONDS,
                MinimalCoreConfig.SESSION_UPDATE_SECONDS, TimeUnit.SECONDS);
            logger.info("[MultiCrossPlay++] Your world is now visible to your Xbox friends");
            fireChanged();
        } catch (Throwable t) {
            if (manager != null) {
                try {
                    manager.shutdown(); // never leave its threads, sockets or presence behind
                } catch (Throwable closeError) {
                    log.error("Error while closing a failed Xbox session", closeError);
                }
            }
            if (!tokenAtStart.equals(readVaultQuietly())) {
                // Another Minecraft instance on this computer refreshed the shared sign-in meanwhile: just try again
                scheduleRetry(wanted);
                return;
            }
            if (causedBy(t, MinimalMode.SignInAborted.class) || !hasUsableSignIn()) {
                // The saved sign-in was revoked or expired for good: ask the player to link again. The target is kept,
                // so the world is published as soon as they do.
                logger.warn("[MultiCrossPlay++] The saved Xbox sign-in is no longer valid; link the account again to show your world on Xbox");
                try {
                    vault.delete();
                } catch (IOException ignored) {
                    // Overwritten by the next sign-in anyway
                }
                state = State.SIGNED_OUT;
                errorKind = ErrorKind.LINK_EXPIRED;
                gamertag = null;
                fireChanged();
                return;
            }
            log.error("Could not publish the Xbox session", t);
            scheduleRetry(wanted);
        }
    }

    private static boolean causedBy(Throwable t, Class<? extends Throwable> type) {
        for (Throwable cause = t; cause != null; cause = cause.getCause()) {
            if (type.isInstance(cause)) {
                return true;
            }
        }
        return false;
    }

    private void refresh() {
        SessionManager manager = session;
        SessionInfo info = sessionInfo;
        Target current = target;
        if (manager == null || info == null || current == null) {
            return;
        }
        try {
            info.setPlayers(safePlayers(current));
            manager.updateSession(info);
            refreshFailures = 0;
        } catch (Throwable t) {
            log.error("Could not refresh the Xbox session", t);
            if (++refreshFailures >= MAX_REFRESH_FAILURES) {
                refreshFailures = 0;
                restartSession(); // rebuilt with exponential backoff
            }
        }
    }

    private void restartSession() {
        Target current = target;
        stopSession();
        if (current != null) {
            scheduleRetry(current);
        }
    }

    private void scheduleRetry(Target wanted) {
        cancelRetry();
        long delay = BACKOFF_SECONDS[Math.min(failures, BACKOFF_SECONDS.length - 1)];
        failures++;
        logger.info("[MultiCrossPlay++] Xbox session will be retried in {} s", delay);
        retryTask = executor.schedule(() -> startSession(wanted), delay, TimeUnit.SECONDS);
        fireChanged();
    }

    private void cancelRetry() {
        if (retryTask != null) {
            retryTask.cancel(false);
            retryTask = null;
        }
    }

    private void stopSession() {
        if (refreshTask != null) {
            refreshTask.cancel(false);
            refreshTask = null;
        }
        SessionManager manager = session;
        session = null;
        sessionInfo = null;
        boolean wasBroadcasting = broadcasting;
        broadcasting = false;
        if (manager != null) {
            try {
                manager.shutdown();
            } catch (Throwable t) {
                log.error("Error while closing the Xbox session", t);
            }
        }
        if (wasBroadcasting) {
            logger.info("[MultiCrossPlay++] Your world is no longer visible on Xbox");
            fireChanged();
        }
    }

    private static int safePlayers(Target target) {
        try {
            return Math.max(0, target.players().getAsInt());
        } catch (Throwable t) {
            return 1;
        }
    }

    /**
     * Closes the session (so it disappears from friends' lists) and stops the thread. Waits briefly so a normal game
     * exit still closes the session cleanly.
     */
    public void shutdown() {
        try {
            executor.submit(() -> {
                target = null;
                cancelRetry();
                stopSession();
                if (signInTask != null) {
                    signInTask.cancel(true);
                }
            }).get(2, TimeUnit.SECONDS);
        } catch (Exception ignored) {
            // Exiting anyway
        }
        executor.shutdownNow();
    }

    // ---------------------------------------------------------------- gamertag cache

    private @Nullable String readGamertag() {
        try {
            if (Files.isRegularFile(gamertagFile)) {
                String tag = Files.readString(gamertagFile, StandardCharsets.UTF_8).strip();
                return tag.isEmpty() || tag.length() > 32 ? null : tag;
            }
        } catch (IOException ignored) {
            // Shown as "signed in" without a name
        }
        return null;
    }

    private void writeGamertag(@Nullable String tag) {
        if (tag == null || tag.isBlank() || tag.length() > 32) {
            return;
        }
        try {
            Files.createDirectories(gamertagFile.getParent());
            Files.writeString(gamertagFile, tag, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // Cosmetic only
        }
    }
}
