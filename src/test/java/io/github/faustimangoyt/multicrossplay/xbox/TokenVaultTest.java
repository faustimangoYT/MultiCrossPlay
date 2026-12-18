package io.github.faustimangoyt.multicrossplay.xbox;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

class TokenVaultTest {
    @TempDir
    Path dir;

    @Test
    void roundTripIsEncryptedAndOwnerOnly() throws Exception {
        TokenVault vault = new TokenVault(dir);
        String secret = "{\"refresh_token\":\"super-secret-value\"}";
        vault.write(secret);
        assertEquals(secret, vault.read());
        byte[] raw = Files.readAllBytes(vault.file());
        assertFalse(new String(raw, java.nio.charset.StandardCharsets.ISO_8859_1).contains("super-secret-value"));
        if (Files.getFileStore(dir).supportsFileAttributeView("posix")) {
            assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(vault.file())));
            assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(dir.resolve("xbox-account.key"))));
        }
    }

    @Test
    void tamperedFileIsDropped() throws Exception {
        TokenVault vault = new TokenVault(dir);
        vault.write("{\"a\":1}");
        byte[] raw = Files.readAllBytes(vault.file());
        raw[raw.length - 1] ^= 1;
        Files.write(vault.file(), raw);
        assertEquals("", vault.read());
        assertFalse(vault.exists());
    }

    @Test
    void garbageIsDropped() throws Exception {
        TokenVault vault = new TokenVault(dir);
        Files.writeString(vault.file(), "not a vault");
        assertTrue(vault.exists());
        assertEquals("", vault.read());
        assertFalse(vault.exists());
    }

    @Test
    void blankWriteDeletes() throws Exception {
        TokenVault vault = new TokenVault(dir);
        vault.write("{\"a\":1}");
        vault.write("  ");
        assertFalse(vault.exists());
        assertEquals("", vault.read());
    }

    @Test
    void concurrentFirstWritesShareOneKey() throws Exception {
        // Two "instances" starting at once must not create two different keys
        var pool = Executors.newFixedThreadPool(8);
        List<Future<?>> results = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            int n = i;
            results.add(pool.submit((Callable<Void>) () -> {
                new TokenVault(dir).write("{\"n\":" + n + "}");
                return null;
            }));
        }
        for (Future<?> result : results) {
            result.get();
        }
        pool.shutdown();
        String read = new TokenVault(dir).read();
        assertTrue(read.startsWith("{\"n\":"), "the last write must still decrypt, got: " + read);
    }
}
