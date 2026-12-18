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
package io.github.faustimangoyt.multicrossplay.net;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Minimal, dependency-free UPnP IGD client that forwards UDP ports on the home router while a world is hosted.
 * <p>
 * Safety: it only talks to the private/link-local device that answered the discovery itself, by IP literal (no DNS),
 * parses XML with external entities disabled, reads at most {@value #MAX_RESPONSE_BYTES} bytes of any response, caps
 * every timeout, uses a lease (so a crash never leaves ports open forever) and deletes its mappings when hosting stops.
 */
public final class UpnpPortMapper {
    private static final String[] SERVICE_TYPES = {
        "urn:schemas-upnp-org:service:WANIPConnection:2",
        "urn:schemas-upnp-org:service:WANIPConnection:1",
        "urn:schemas-upnp-org:service:WANPPPConnection:1"
    };
    private static final int LEASE_SECONDS = 3600;
    private static final int MAX_RESPONSE_BYTES = 256 * 1024;
    private static final Duration HTTP_TIMEOUT = Duration.ofSeconds(4);
    private static final String DESCRIPTION = "MultiCrossPlay++ (Minecraft Bedrock crossplay)";

    private record Gateway(URI controlUrl, String serviceType, InetAddress localAddress) {
    }

    private final Logger logger;
    private final HttpClient http = HttpClient.newBuilder()
        .connectTimeout(HTTP_TIMEOUT)
        .followRedirects(HttpClient.Redirect.NEVER)
        .proxy(java.net.ProxySelector.of(null))
        .build();
    private final List<Integer> mappedUdpPorts = new ArrayList<>();
    private @Nullable Gateway gateway;

    public UpnpPortMapper(Logger logger) {
        this.logger = logger;
    }

    /**
     * Forwards the given UDP ports to this computer. Blocking: call from a background thread.
     *
     * @return the router's external IP, or null if UPnP is unavailable
     */
    public synchronized @Nullable String mapUdp(int... ports) {
        try {
            if (gateway == null) {
                gateway = discover();
            }
            if (gateway == null) {
                logger.info("[MultiCrossPlay++] No UPnP router found; friends outside your network may need the Bedrock ports forwarded");
                return null;
            }
            for (int port : ports) {
                if (mappedUdpPorts.contains(port)) {
                    continue;
                }
                if (addMapping(gateway, port)) {
                    mappedUdpPorts.add(port);
                }
            }
            String external = externalIp(gateway);
            if (!mappedUdpPorts.isEmpty()) {
                logger.info("[MultiCrossPlay++] Router forwarded UDP {} to this PC", mappedUdpPorts);
            }
            return external;
        } catch (Exception e) {
            logger.info("[MultiCrossPlay++] UPnP not available: {}", e.getMessage());
            return null;
        }
    }

    /** Renews the leases. Blocking. */
    public synchronized void renew() {
        Gateway current = gateway;
        if (current == null) {
            return;
        }
        for (int port : List.copyOf(mappedUdpPorts)) {
            addMapping(current, port);
        }
    }

    /** Removes every mapping this instance created. Blocking. */
    public synchronized void unmapAll() {
        Gateway current = gateway;
        if (current != null) {
            for (int port : mappedUdpPorts) {
                try {
                    soap(current, "DeletePortMapping",
                        "<NewRemoteHost></NewRemoteHost><NewExternalPort>" + port + "</NewExternalPort><NewProtocol>UDP</NewProtocol>");
                } catch (Exception e) {
                    logger.debug("[MultiCrossPlay++] Could not remove UPnP mapping for {}: {}", port, e.getMessage());
                }
            }
        }
        mappedUdpPorts.clear();
    }

    public synchronized boolean hasMappings() {
        return !mappedUdpPorts.isEmpty();
    }

    private boolean addMapping(Gateway gw, int port) {
        try {
            String body = "<NewRemoteHost></NewRemoteHost>"
                + "<NewExternalPort>" + port + "</NewExternalPort>"
                + "<NewProtocol>UDP</NewProtocol>"
                + "<NewInternalPort>" + port + "</NewInternalPort>"
                + "<NewInternalClient>" + gw.localAddress().getHostAddress() + "</NewInternalClient>"
                + "<NewEnabled>1</NewEnabled>"
                + "<NewPortMappingDescription>" + DESCRIPTION + "</NewPortMappingDescription>"
                + "<NewLeaseDuration>" + LEASE_SECONDS + "</NewLeaseDuration>";
            soap(gw, "AddPortMapping", body);
            return true;
        } catch (Exception e) {
            logger.info("[MultiCrossPlay++] Router refused to forward UDP {}: {}", port, e.getMessage());
            return false;
        }
    }

    private @Nullable String externalIp(Gateway gw) {
        try {
            Document response = soap(gw, "GetExternalIPAddress", "");
            String ip = firstText(response, "NewExternalIPAddress");
            return ip != null && ip.matches("[0-9a-fA-F.:]{3,45}") ? ip : null;
        } catch (Exception e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ discovery

    private @Nullable Gateway discover() throws IOException {
        // location URL -> the address of the device that sent it (a reply may only point at its own sender)
        Map<String, InetAddress> locations = new LinkedHashMap<>();
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setSoTimeout(1500);
            for (String st : new String[]{"urn:schemas-upnp-org:device:InternetGatewayDevice:1", "urn:schemas-upnp-org:device:InternetGatewayDevice:2"}) {
                String search = "M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\nMAN: \"ssdp:discover\"\r\nMX: 2\r\nST: " + st + "\r\n\r\n";
                byte[] data = search.getBytes(StandardCharsets.US_ASCII);
                socket.send(new DatagramPacket(data, data.length, InetAddress.getByName("239.255.255.250"), 1900));
            }
            byte[] buffer = new byte[2048];
            long deadline = System.nanoTime() + Duration.ofSeconds(3).toNanos();
            while (System.nanoTime() < deadline && locations.size() < 8) {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                try {
                    socket.receive(packet);
                } catch (SocketTimeoutException e) {
                    break;
                }
                InetAddress sender = packet.getAddress();
                if (!isLocal(sender)) {
                    continue;
                }
                String reply = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.US_ASCII);
                for (String line : reply.split("\r\n")) {
                    if (line.toLowerCase(Locale.ROOT).startsWith("location:")) {
                        locations.putIfAbsent(line.substring(9).trim(), sender);
                    }
                }
            }
        }
        for (Map.Entry<String, InetAddress> entry : locations.entrySet()) {
            String location = entry.getKey();
            try {
                URI uri = URI.create(location);
                InetAddress host = literalAddress(uri);
                // Only plain HTTP, only an IP literal, and only the very device that answered the discovery
                if (host == null || !"http".equalsIgnoreCase(uri.getScheme()) || !host.equals(entry.getValue())) {
                    continue;
                }
                Gateway gw = parseDescription(uri, host);
                if (gw != null) {
                    return gw;
                }
            } catch (Exception e) {
                logger.debug("[MultiCrossPlay++] Ignoring UPnP device {}: {}", location, e.getMessage());
            }
        }
        return null;
    }

    private @Nullable Gateway parseDescription(URI location, InetAddress device) throws Exception {
        HttpResponse<InputStream> response = http.send(HttpRequest.newBuilder(location).timeout(HTTP_TIMEOUT).GET().build(),
            HttpResponse.BodyHandlers.ofInputStream());
        byte[] body = readBounded(response);
        if (response.statusCode() != 200) {
            return null;
        }
        Document document = parseXml(body);
        NodeList services = document.getElementsByTagNameNS("*", "service");
        for (String wanted : SERVICE_TYPES) {
            for (int i = 0; i < services.getLength(); i++) {
                Element service = (Element) services.item(i);
                String type = childText(service, "serviceType");
                String control = childText(service, "controlURL");
                if (wanted.equals(type) && control != null) {
                    URI controlUri = location.resolve(control.trim());
                    if (!device.equals(literalAddress(controlUri)) || !"http".equalsIgnoreCase(controlUri.getScheme())) {
                        continue; // the control endpoint must live on the same router
                    }
                    InetAddress local = localAddressTowards(controlUri);
                    if (local != null) {
                        return new Gateway(controlUri, wanted, local);
                    }
                }
            }
        }
        return null;
    }

    private static @Nullable InetAddress localAddressTowards(URI uri) {
        int port = uri.getPort() > 0 ? uri.getPort() : 80;
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(uri.getHost(), port), (int) HTTP_TIMEOUT.toMillis());
            InetAddress address = socket.getLocalAddress();
            return address instanceof Inet4Address ? address : null;
        } catch (IOException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ SOAP

    private Document soap(Gateway gw, String action, String arguments) throws Exception {
        String envelope = "<?xml version=\"1.0\"?>"
            + "<s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\">"
            + "<s:Body><u:" + action + " xmlns:u=\"" + gw.serviceType() + "\">" + arguments + "</u:" + action + "></s:Body></s:Envelope>";
        HttpRequest request = HttpRequest.newBuilder(gw.controlUrl())
            .timeout(HTTP_TIMEOUT)
            .header("Content-Type", "text/xml; charset=\"utf-8\"")
            .header("SOAPAction", "\"" + gw.serviceType() + "#" + action + "\"")
            .POST(HttpRequest.BodyPublishers.ofString(envelope, StandardCharsets.UTF_8))
            .build();
        HttpResponse<InputStream> response = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
        byte[] body = readBounded(response);
        if (response.statusCode() != 200) {
            String code = null;
            try {
                code = firstText(parseXml(body), "errorDescription");
            } catch (Exception ignored) {
                // No readable fault
            }
            throw new IOException("HTTP " + response.statusCode() + (code != null ? " (" + code + ")" : ""));
        }
        return parseXml(body);
    }

    /** Reads a response body, refusing (without buffering it) anything bigger than {@link #MAX_RESPONSE_BYTES}. */
    private static byte[] readBounded(HttpResponse<InputStream> response) throws IOException {
        long declared = response.headers().firstValueAsLong("Content-Length").orElse(-1L);
        try (InputStream in = response.body()) {
            if (declared > MAX_RESPONSE_BYTES) {
                throw new IOException("response too large");
            }
            byte[] body = in.readNBytes(MAX_RESPONSE_BYTES + 1);
            if (body.length > MAX_RESPONSE_BYTES) {
                throw new IOException("response too large");
            }
            return body;
        }
    }

    /** @return the URI's host if it is a literal private/link-local IPv4/IPv6 address, else null (never does DNS) */
    static @Nullable InetAddress literalAddress(URI uri) {
        String host = uri.getHost();
        if (host == null) {
            return null;
        }
        if (host.startsWith("[") && host.endsWith("]")) {
            host = host.substring(1, host.length() - 1);
        }
        try {
            InetAddress address = ipLiteral(host);
            return address != null && isLocal(address) ? address : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ helpers

    private static final java.util.regex.Pattern IPV4_LITERAL =
        java.util.regex.Pattern.compile("^(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)(\\.(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)){3}$");
    private static final java.util.regex.Pattern IPV6_LITERAL = java.util.regex.Pattern.compile("^[0-9A-Fa-f:.]+$");

    /**
     * Parses an IP address literal without ever doing a DNS lookup (a router's answer must not make this PC resolve
     * names it chose). Equivalent to Java 22's {@code InetAddress.ofLiteral}, which Minecraft 1.21.11's Java 21 lacks.
     *
     * @return the address, or null when {@code host} is not an IPv4 or IPv6 literal
     */
    static @Nullable InetAddress ipLiteral(String host) {
        if (host == null || host.isEmpty() || host.length() > 45) {
            return null;
        }
        boolean v4 = IPV4_LITERAL.matcher(host).matches();
        boolean v6 = !v4 && host.indexOf(':') >= 0 && IPV6_LITERAL.matcher(host).matches();
        if (!v4 && !v6) {
            return null;
        }
        try {
            // A literal is parsed directly; getByName only resolves names, which the checks above already excluded
            return InetAddress.getByName(host);
        } catch (java.net.UnknownHostException e) {
            return null;
        }
    }

    /** A home router is a private, link-local or carrier-grade-NAT address; never loopback or public. */
    static boolean isLocal(InetAddress address) {
        return address.isSiteLocalAddress() || address.isLinkLocalAddress()
            || (address instanceof Inet4Address && (address.getAddress()[0] & 0xFF) == 100 && ((address.getAddress()[1] & 0xC0) == 64)); // 100.64.0.0/10
    }

    private static Document parseXml(byte[] xml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        DocumentBuilder builder = factory.newDocumentBuilder();
        return builder.parse(new ByteArrayInputStream(xml));
    }

    private static @Nullable String childText(Element parent, String localName) {
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child.getNodeType() == Node.ELEMENT_NODE && localName.equals(child.getLocalName())) {
                return child.getTextContent();
            }
        }
        return null;
    }

    private static @Nullable String firstText(Document document, String localName) {
        NodeList nodes = document.getElementsByTagNameNS("*", localName);
        return nodes.getLength() > 0 ? nodes.item(0).getTextContent() : null;
    }
}
