package io.github.faustimangoyt.multicrossplay.net;

import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.URI;

import static org.junit.jupiter.api.Assertions.*;

class UpnpPortMapperTest {
    @Test
    void onlyPrivateLiteralAddressesAreAccepted() {
        assertNotNull(UpnpPortMapper.literalAddress(URI.create("http://192.168.1.1:5000/rootDesc.xml")));
        assertNotNull(UpnpPortMapper.literalAddress(URI.create("http://10.0.0.1/ctl")));
        assertNotNull(UpnpPortMapper.literalAddress(URI.create("http://[fe80::1]:49000/igd.xml")));
        assertNull(UpnpPortMapper.literalAddress(URI.create("http://127.0.0.1/x")), "loopback is never a router");
        assertNull(UpnpPortMapper.literalAddress(URI.create("http://8.8.8.8/x")), "public address");
        assertNull(UpnpPortMapper.literalAddress(URI.create("http://router.local/x")), "names would need DNS");
        assertNull(UpnpPortMapper.literalAddress(URI.create("http://169.254.169.254.nip.io/x")));
        assertNull(UpnpPortMapper.literalAddress(URI.create("file:///etc/passwd")));
    }

    @Test
    void carrierGradeNatCountsAsLocal() throws Exception {
        assertTrue(UpnpPortMapper.isLocal(InetAddress.getByName("100.64.0.1")));
        assertFalse(UpnpPortMapper.isLocal(InetAddress.getByName("100.128.0.1")));
    }
}
