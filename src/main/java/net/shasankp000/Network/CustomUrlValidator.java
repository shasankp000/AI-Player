package net.shasankp000.Network;

import java.net.InetAddress;
import java.net.URI;
import java.util.Locale;

/**
 * Validates user supplied custom API endpoints before they are stored, to limit SSRF and credential
 * leakage. Only http/https endpoints with a host are accepted; link-local / cloud-metadata addresses
 * (169.254.0.0/16, fe80::/10, fd00:ec2::254, metadata.google.internal) and URLs with embedded credentials
 * are rejected. Loopback and LAN hosts stay allowed because self-hosted LLM servers commonly live there.
 */
public final class CustomUrlValidator {

    private static final int MAX_LENGTH = 2048;

    private CustomUrlValidator() {
    }

    /** Returns {@code null} if the URL is acceptable (or blank = unset), otherwise a human readable reason. */
    public static String validate(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        String trimmed = url.trim();
        if (trimmed.length() > MAX_LENGTH) {
            return "URL is too long";
        }

        URI uri;
        try {
            uri = URI.create(trimmed);
        } catch (IllegalArgumentException e) {
            return "URL is malformed";
        }

        String scheme = uri.getScheme();
        if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
            return "Only http and https URLs are allowed";
        }
        if (uri.getUserInfo() != null) {
            return "URLs with embedded credentials are not allowed";
        }
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            return "URL has no host";
        }

        String lowerHost = host.toLowerCase(Locale.ROOT);
        if (lowerHost.equals("metadata.google.internal") || lowerHost.equals("metadata")) {
            return "Cloud metadata hosts are not allowed";
        }

        try {
            for (InetAddress address : InetAddress.getAllByName(host)) {
                if (address.isLinkLocalAddress() || address.isAnyLocalAddress() || address.isMulticastAddress()) {
                    return "Link-local, wildcard and multicast addresses are not allowed";
                }
                byte[] raw = address.getAddress();
                // AWS IPv6 metadata endpoint fd00:ec2::254
                if (raw.length == 16 && (raw[0] & 0xFF) == 0xFD && raw[1] == 0x00 && raw[2] == 0x0E && raw[3] == (byte) 0xC2) {
                    return "Cloud metadata addresses are not allowed";
                }
            }
        } catch (Exception e) {
            // Unresolvable at save time: allow, the client will simply fail to connect.
        }
        return null;
    }
}
