package io.github.faustimangoyt.multicrossplay.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class McpConfigTest {
    @Test
    void defaultsAreValid() {
        McpConfig config = new McpConfig();
        assertFalse(config.sanitize());
        assertEquals(19132, config.bedrockPort);
        assertTrue(config.bedrockAchievements);
    }

    @Test
    void bedrockPortNeedsRoomForWebRtcPort() {
        McpConfig config = new McpConfig();
        config.bedrockPort = 65535;
        assertTrue(config.sanitize());
        assertEquals(McpConfig.DEFAULT_BEDROCK_PORT, config.bedrockPort);
        config.bedrockPort = 65534;
        assertFalse(config.sanitize());
        config.bedrockPort = 80;
        assertTrue(config.sanitize());
        assertEquals(McpConfig.DEFAULT_BEDROCK_PORT, config.bedrockPort);
    }

    @Test
    void serverPortMapIsCleaned() {
        McpConfig config = new McpConfig();
        config.serverBedrockPorts.put(" Play.Example.COM ", 19133);
        config.serverBedrockPorts.put("bad host!", 19133);
        config.serverBedrockPorts.put("example.org", 5);
        config.serverBedrockPorts.put(null, 19133);
        assertTrue(config.sanitize());
        assertEquals(1, config.serverBedrockPorts.size());
        assertEquals(19133, config.serverBedrockPorts.get("play.example.com"));
    }

    @Test
    void nullMapIsRepaired() {
        McpConfig config = new McpConfig();
        config.serverBedrockPorts = null;
        assertTrue(config.sanitize());
        assertNotNull(config.serverBedrockPorts);
    }

    @Test
    void copyIsDeep() {
        McpConfig config = new McpConfig();
        config.bedrockAchievements = false;
        McpConfig copy = config.copy();
        copy.serverBedrockPorts.put("a.b", 19132);
        assertTrue(config.serverBedrockPorts.isEmpty());
        assertFalse(copy.bedrockAchievements);
    }
}
