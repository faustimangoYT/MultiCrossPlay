package io.github.faustimangoyt.multicrossplay.geyser;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FloodgateConfigPatcherTest {
    @Test
    void turnsMetricsOffAndKeepsEverythingElse() {
        String in = "player-link:\n  enabled: true\n\nmetrics:\n  # bStats\n\n  enabled: true   # comment\n  uuid: abc\nconfig-version: 3\n";
        String out = FloodgateConfigPatcher.withMetricsOff(in);
        assertEquals("player-link:\n  enabled: true\n\nmetrics:\n  # bStats\n\n  enabled: false   # comment\n  uuid: abc\nconfig-version: 3\n", out);
    }

    @Test
    void keepsWindowsLineEndings() {
        String out = FloodgateConfigPatcher.withMetricsOff("metrics:\r\n  enabled: true\r\n  uuid: x\r\n");
        assertEquals("metrics:\r\n  enabled: false\r\n  uuid: x\r\n", out);
    }

    @Test
    void alreadyOffOrMissingIsUnchanged() {
        String off = "metrics:\n  enabled: false\n";
        assertEquals(off, FloodgateConfigPatcher.withMetricsOff(off));
        String none = "key-file-name: key.pem\n";
        assertEquals(none, FloodgateConfigPatcher.withMetricsOff(none));
    }

    @Test
    void defaultConfigHasMetricsOff() {
        String config = FloodgateConfigPatcher.defaultConfig();
        assertTrue(config.contains("metrics:\n  enabled: false"));
        assertEquals(config, FloodgateConfigPatcher.withMetricsOff(config));
    }

    @Test
    void keyFingerprintIsStable() {
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", FloodgateKeyGuard.sha256(new byte[0]));
    }
}
