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

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

/**
 * Stores the Xbox sign-in (MinecraftAuth's refreshable token cache) encrypted at rest, once per OS user, so every
 * Minecraft instance and launcher profile on the computer shares one sign-in.
 * <ul>
 *     <li>Windows: DPAPI ({@code CryptProtectData}, current-user scope) with app-specific entropy. The file is useless on
 *     another PC or for another Windows user.</li>
 *     <li>macOS / Linux: AES-256-GCM with a random key kept in a separate owner-only ({@code 0600}) file.</li>
 * </ul>
 * File format: {@code "MCPV"} magic, 1 byte scheme, then the protected payload. Writes are atomic, and every access
 * holds an OS file lock so several Minecraft instances never race each other (for example both creating a key).
 */
public final class TokenVault {
    private static final byte[] MAGIC = {'M', 'C', 'P', 'V'};
    private static final byte SCHEME_DPAPI = 1;
    private static final byte SCHEME_AES_GCM = 2;
    private static final byte[] DPAPI_ENTROPY = "MultiCrossPlay++/xbox-token/v1".getBytes(StandardCharsets.UTF_8);
    private static final int GCM_IV_BYTES = 12;
    private static final int GCM_TAG_BITS = 128;
    private static final SecureRandom RANDOM = new SecureRandom();
    /** OS file locks are held per process, so threads of this process queue on these first. */
    private static final java.util.concurrent.ConcurrentHashMap<Path, java.util.concurrent.locks.ReentrantLock> PROCESS_LOCKS =
        new java.util.concurrent.ConcurrentHashMap<>();

    private final Path file;
    private final Path keyFile;
    private final Path lockFile;
    private final boolean windows;

    public TokenVault(Path directory) {
        this.file = directory.resolve("xbox-account.bin");
        this.keyFile = directory.resolve("xbox-account.key");
        this.lockFile = directory.resolve("xbox-account.lock");
        this.windows = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    /**
     * @return the per-user data directory shared by every Minecraft instance of this OS user
     */
    public static Path defaultDirectory() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String home = System.getProperty("user.home");
        if (os.contains("win")) {
            String appData = System.getenv("APPDATA");
            return Path.of(appData != null && !appData.isBlank() ? appData : home, "MultiCrossPlay");
        }
        if (os.contains("mac")) {
            return Path.of(home, "Library", "Application Support", "MultiCrossPlay");
        }
        String xdg = System.getenv("XDG_DATA_HOME");
        return Path.of(xdg != null && !xdg.isBlank() ? xdg : home + "/.local/share", "multicrossplay");
    }

    public Path file() {
        return file;
    }

    public synchronized boolean exists() {
        return Files.isRegularFile(file);
    }

    /**
     * @return the stored text, or "" if nothing is stored or it can no longer be decrypted (then it is deleted)
     */
    public synchronized String read() throws IOException {
        if (!Files.isRegularFile(file)) {
            return "";
        }
        try (VaultLock ignored = lock()) {
            return readLocked();
        }
    }

    private String readLocked() throws IOException {
        if (!Files.isRegularFile(file)) {
            return "";
        }
        byte[] raw = Files.readAllBytes(file);
        if (raw.length < MAGIC.length + 1 || !Arrays.equals(Arrays.copyOf(raw, MAGIC.length), MAGIC)) {
            Files.deleteIfExists(file); // not ours or truncated: unusable
            return "";
        }
        byte scheme = raw[MAGIC.length];
        byte[] payload = Arrays.copyOfRange(raw, MAGIC.length + 1, raw.length);
        try {
            byte[] plain = switch (scheme) {
                case SCHEME_DPAPI -> Dpapi.unprotect(payload, DPAPI_ENTROPY);
                case SCHEME_AES_GCM -> aesDecrypt(payload);
                default -> null;
            };
            if (plain == null) {
                Files.deleteIfExists(file); // unknown scheme or its AES key is gone: unusable
                return "";
            }
            try {
                return new String(plain, StandardCharsets.UTF_8);
            } finally {
                Arrays.fill(plain, (byte) 0);
            }
        } catch (AEADBadTagException e) {
            // Tampered with, or encrypted with another key: provably unusable, forget it
            Files.deleteIfExists(file);
            return "";
        } catch (GeneralSecurityException | RuntimeException | LinkageError e) {
            // Possibly temporary (for example DPAPI while the Windows profile is not loaded): keep the file, the user is
            // asked to sign in and a successful sign-in simply overwrites it
            return "";
        }
    }

    public synchronized void write(String text) throws IOException {
        if (text == null || text.isBlank()) {
            delete();
            return;
        }
        byte[] plain = text.getBytes(StandardCharsets.UTF_8);
        try (VaultLock ignored = lock()) {
            byte scheme = SCHEME_AES_GCM;
            byte[] protectedBytes = null;
            if (windows && Dpapi.available()) {
                try {
                    protectedBytes = Dpapi.protect(plain, DPAPI_ENTROPY);
                    scheme = SCHEME_DPAPI;
                } catch (RuntimeException | LinkageError e) {
                    protectedBytes = null; // JNA/DPAPI unusable here: fall back to AES-GCM below
                }
            }
            if (protectedBytes == null) {
                scheme = SCHEME_AES_GCM;
                protectedBytes = aesEncrypt(plain);
            }
            ByteBuffer out = ByteBuffer.allocate(MAGIC.length + 1 + protectedBytes.length);
            out.put(MAGIC).put(scheme).put(protectedBytes);
            writeAtomically(file, out.array());
        } catch (GeneralSecurityException e) {
            throw new IOException("Could not encrypt the Xbox sign-in", e);
        } finally {
            Arrays.fill(plain, (byte) 0);
        }
    }

    public synchronized void delete() throws IOException {
        if (!Files.exists(file)) {
            return;
        }
        try (VaultLock ignored = lock()) {
            Files.deleteIfExists(file);
        }
    }

    /** Exclusive lock shared by every process of this OS user (the lock file itself holds nothing). */
    private VaultLock lock() throws IOException {
        Path dir = lockFile.getParent();
        Files.createDirectories(dir);
        restrictToOwner(dir, true);
        java.util.concurrent.locks.ReentrantLock processLock =
            PROCESS_LOCKS.computeIfAbsent(lockFile.toAbsolutePath().normalize(), key -> new java.util.concurrent.locks.ReentrantLock());
        processLock.lock();
        FileChannel channel = null;
        try {
            channel = FileChannel.open(lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            return new VaultLock(processLock, channel, channel.lock());
        } catch (IOException | RuntimeException e) {
            if (channel != null) {
                channel.close();
            }
            processLock.unlock();
            throw e;
        }
    }

    private record VaultLock(java.util.concurrent.locks.ReentrantLock processLock, FileChannel channel, FileLock lock)
        implements AutoCloseable {
        @Override
        public void close() throws IOException {
            try {
                lock.release();
            } finally {
                try {
                    channel.close();
                } finally {
                    processLock.unlock();
                }
            }
        }
    }

    private byte[] aesEncrypt(byte[] plain) throws GeneralSecurityException, IOException {
        SecretKey key = loadOrCreateKey();
        byte[] iv = new byte[GCM_IV_BYTES];
        RANDOM.nextBytes(iv);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
        cipher.updateAAD(MAGIC);
        byte[] encrypted = cipher.doFinal(plain);
        return ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted).array();
    }

    private byte[] aesDecrypt(byte[] payload) throws GeneralSecurityException, IOException {
        if (payload.length <= GCM_IV_BYTES || !Files.isRegularFile(keyFile)) {
            return null;
        }
        SecretKey key = loadOrCreateKey();
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, payload, 0, GCM_IV_BYTES));
        cipher.updateAAD(MAGIC);
        return cipher.doFinal(payload, GCM_IV_BYTES, payload.length - GCM_IV_BYTES);
    }

    /** Must be called with the vault lock held. */
    private SecretKey loadOrCreateKey() throws IOException {
        if (Files.isRegularFile(keyFile)) {
            restrictToOwner(keyFile, false); // repair permissions if something loosened them
            byte[] key = Files.readAllBytes(keyFile);
            if (key.length == 32) {
                return new SecretKeySpec(key, "AES");
            }
        }
        byte[] key = new byte[32];
        RANDOM.nextBytes(key);
        writeAtomically(keyFile, key);
        return new SecretKeySpec(key, "AES");
    }

    private static void writeAtomically(Path target, byte[] data) throws IOException {
        Path dir = target.getParent();
        Files.createDirectories(dir);
        restrictToOwner(dir, true);
        Path temp = Files.createTempFile(dir, target.getFileName().toString(), ".tmp");
        try {
            restrictToOwner(temp, false);
            Files.write(temp, data);
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            restrictToOwner(target, false);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static void restrictToOwner(Path path, boolean directory) {
        if (!FileSystems.getDefault().supportedFileAttributeViews().contains("posix")) {
            return; // Windows: %APPDATA% is already per-user, and the content is DPAPI-protected
        }
        try {
            Set<PosixFilePermission> perms = PosixFilePermissions.fromString(directory ? "rwx------" : "rw-------");
            Files.setPosixFilePermissions(path, perms);
        } catch (IOException | UnsupportedOperationException ignored) {
            // Best effort
        }
    }
}
