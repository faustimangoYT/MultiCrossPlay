package io.github.faustimangoyt.multicrossplay.xbox;

import org.junit.jupiter.api.Test;
import org.slf4j.helpers.NOPLogger;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

class XboxLogTest {
    private static String clean(String message) throws Exception {
        XboxLog log = new XboxLog(NOPLogger.NOP_LOGGER);
        Method m = XboxLog.class.getDeclaredMethod("clean", String.class);
        m.setAccessible(true);
        return (String) m.invoke(log, message);
    }

    @Test
    void hidesSignInDataAndPayloads() throws Exception {
        for (String sensitive : new String[]{
            "To sign in, open https://microsoft.com/link and enter the code ABCD-1234",
            "Authorization: XBL3.0 x=123;abc",
            "Received offer:\nv=0\r\na=candidate:1 1 udp 2122 192.168.1.20 50000 typ host",
            "Generated nonce for XUID 2535412345678901: deadbeef",
            "RTA Websocket [1] event: {...}"}) {
            assertTrue(clean(sensitive).contains("message hidden"), sensitive);
        }
    }

    @Test
    void masksAddressesAndKeepsOneLine() throws Exception {
        String out = clean("Connected to 203.0.113.7 and 2001:db8::1 for 2535412345678901\nsecond line");
        assertFalse(out.contains("203.0.113.7"));
        assertFalse(out.contains("2001:db8::1"));
        assertFalse(out.contains("2535412345678901"));
        assertFalse(out.contains("second line"));
        assertTrue(out.contains("Connected to"));
    }
}
