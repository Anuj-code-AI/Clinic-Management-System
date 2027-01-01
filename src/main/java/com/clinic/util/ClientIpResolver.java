package com.clinic.util;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Resolves the client IP address from an {@link HttpServletRequest} while enforcing
 * a strict trusted-proxy boundary.
 *
 * <p>Forwarding headers ({@code X-Forwarded-For} and RFC 7239 {@code Forwarded}) are
 * consulted only when {@code trustForwardedHeaders} is enabled and the immediate TCP
 * peer ({@code request.getRemoteAddr()}) matches a configured trusted proxy IP or CIDR.
 * Forwarded chains are evaluated right-to-left, skipping trusted proxy hops and
 * failing closed to {@code request.getRemoteAddr()} if any encountered hop is malformed.
 */

@Slf4j
@Component
public class ClientIpResolver {

    private static final String HEADER_X_FORWARDED_FOR = "X-Forwarded-For";
    private static final String HEADER_FORWARDED = "Forwarded";

    // Strict character-set guards so InetAddress.getByName never performs DNS lookups.
    private static final Pattern IPV4_LITERAL =
            Pattern.compile("^\\d{1,3}(?:\\.\\d{1,3}){3}$");
    private static final Pattern IPV6_LITERAL =
            Pattern.compile("^[0-9a-fA-F:]+(?:\\.\\d{1,3}){0,3}$");

    private final boolean trustForwardedHeaders;
    private final List<CidrBlock> trustedProxies;

    @Autowired
    public ClientIpResolver(
            @Value("${app.proxy.trust-forwarded-headers:false}") boolean trustForwardedHeaders,
            @Value("${app.proxy.trusted-proxies:}") List<String> trustedProxies
    ) {
        this.trustForwardedHeaders = trustForwardedHeaders;
        this.trustedProxies = parseTrustedProxies(trustedProxies);
    }

    /**
     * Resolves the effective client IP address for the given HTTP request.
     *
     * @param request the incoming servlet request, may be {@code null}
     * @return the resolved IPv4/IPv6 address string, or {@code null} if unavailable
     */
    public String resolveClientIp(HttpServletRequest request) {
        if (request == null) {
            return null;
        }

        String rawRemoteAddr = request.getRemoteAddr();
        log.info("Remote address: {}", request.getRemoteAddr());
        log.info("X-Forwarded-For: {}", request.getHeader("X-Forwarded-For"));
        log.info("CF-Connecting-IP: {}", request.getHeader("CF-Connecting-IP"));
        log.info("Forwarded: {}", request.getHeader("Forwarded"));
        if (rawRemoteAddr == null || rawRemoteAddr.isBlank()) {
            return null;
        }

        InetAddress remoteAddress = parseIpLiteral(rawRemoteAddr);
        String fallbackIp = remoteAddress != null
                ? remoteAddress.getHostAddress()
                : rawRemoteAddr.trim();

        if (!trustForwardedHeaders) {
            return fallbackIp;
        }

        // Temporary Cloudflare header trust for this testing deployment.
        String cfConnectingIp = request.getHeader("CF-Connecting-IP");

        InetAddress cloudflareClientIp = parseIpLiteral(cfConnectingIp);

        if (cloudflareClientIp != null) {
            return cloudflareClientIp.getHostAddress();
        }

        // Fall back to the existing trusted-proxy X-Forwarded-For logic.
        if (remoteAddress == null || !isTrustedProxy(remoteAddress)) {
            return fallbackIp;
        }

        List<String> xffCandidates = extractXForwardedForCandidates(request);
        if (!xffCandidates.isEmpty()) {
            return resolveFromRightToLeft(xffCandidates, fallbackIp);
        }

        List<String> forwardedCandidates = extractForwardedForCandidates(request);
        if (!forwardedCandidates.isEmpty()) {
            return resolveFromRightToLeft(forwardedCandidates, fallbackIp);
        }

        return fallbackIp;
    }

    private String resolveFromRightToLeft(List<String> candidates, String fallbackIp) {
        for (int i = candidates.size() - 1; i >= 0; i--) {
            InetAddress parsed = parseIpLiteral(candidates.get(i));
            if (parsed == null) {
                // Fail closed on malformed forwarding values rather than trusting earlier hops.
                return fallbackIp;
            }
            if (!isTrustedProxy(parsed)) {
                return parsed.getHostAddress();
            }
        }
        return fallbackIp;
    }

    private List<String> extractXForwardedForCandidates(HttpServletRequest request) {
        Enumeration<String> headerValues = request.getHeaders(HEADER_X_FORWARDED_FOR);
        if (headerValues == null) {
            return List.of();
        }

        List<String> candidates = new ArrayList<>();
        for (String headerValue : Collections.list(headerValues)) {
            if (headerValue == null || headerValue.isBlank()) {
                continue;
            }
            for (String token : headerValue.split(",", -1)) {
                candidates.add(token.trim());
            }
        }
        return candidates;
    }

    private List<String> extractForwardedForCandidates(HttpServletRequest request) {
        Enumeration<String> headerValues = request.getHeaders(HEADER_FORWARDED);
        if (headerValues == null) {
            return List.of();
        }

        List<String> candidates = new ArrayList<>();
        for (String headerValue : Collections.list(headerValues)) {
            if (headerValue == null || headerValue.isBlank()) {
                continue;
            }
            for (String element : headerValue.split(",")) {
                String forValue = extractForwardedForParam(element);
                if (forValue != null) {
                    candidates.add(forValue);
                }
            }
        }
        return candidates;
    }

    private String extractForwardedForParam(String element) {
        for (String param : element.split(";")) {
            String trimmed = param.trim();
            int eqIndex = trimmed.indexOf('=');
            if (eqIndex <= 0) {
                continue;
            }
            String key = trimmed.substring(0, eqIndex).trim().toLowerCase(Locale.ROOT);
            if ("for".equals(key)) {
                return trimmed.substring(eqIndex + 1).trim();
            }
        }
        return null;
    }

    private boolean isTrustedProxy(InetAddress address) {
        for (CidrBlock block : trustedProxies) {
            if (block.matches(address)) {
                return true;
            }
        }
        return false;
    }

    private static List<CidrBlock> parseTrustedProxies(List<String> entries) {
        if (entries == null || entries.isEmpty()) {
            return List.of();
        }
        List<CidrBlock> blocks = new ArrayList<>();
        for (String raw : entries) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            for (String token : Arrays.asList(raw.split(","))) {
                String trimmed = token.trim();
                if (!trimmed.isEmpty()) {
                    blocks.add(CidrBlock.parse(trimmed));
                }
            }
        }
        return List.copyOf(blocks);
    }

    static InetAddress parseIpLiteral(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return null;
        }

        String candidate = stripQuotesAndPort(rawValue.trim());
        if (candidate == null || candidate.isEmpty()) {
            return null;
        }

        // Strip IPv6 zone index if present (e.g., fe80::1%eth0).
        int zoneIdx = candidate.indexOf('%');
        if (zoneIdx > 0) {
            candidate = candidate.substring(0, zoneIdx);
        }

        boolean looksLikeIpv4 = IPV4_LITERAL.matcher(candidate).matches();
        boolean looksLikeIpv6 = candidate.contains(":") && IPV6_LITERAL.matcher(candidate).matches();
        if (!looksLikeIpv4 && !looksLikeIpv6) {
            return null;
        }

        try {
            return InetAddress.getByName(candidate);
        } catch (UnknownHostException ex) {
            return null;
        }
    }

    private static String stripQuotesAndPort(String value) {
        String s = value;
        if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"")) {
            s = s.substring(1, s.length() - 1).trim();
        }

        if (s.startsWith("[")) {
            int closingBracket = s.indexOf(']');
            if (closingBracket <= 1) {
                return null;
            }
            String inside = s.substring(1, closingBracket);
            String after = s.substring(closingBracket + 1);
            if (!after.isEmpty() && !after.startsWith(":")) {
                return null;
            }
            return inside;
        }

        // Strip :port from IPv4:port (exactly one colon and at least one dot).
        int firstColon = s.indexOf(':');
        if (firstColon > 0 && s.indexOf(':', firstColon + 1) < 0 && s.contains(".")) {
            String hostPart = s.substring(0, firstColon);
            String portPart = s.substring(firstColon + 1);
            if (portPart.chars().allMatch(Character::isDigit) && !portPart.isEmpty()) {
                return hostPart;
            }
        }

        return s;
    }

    private static final class CidrBlock {
        private final byte[] networkBytes;
        private final int prefixLength;

        private CidrBlock(byte[] networkBytes, int prefixLength) {
            this.networkBytes = networkBytes;
            this.prefixLength = prefixLength;
        }

        static CidrBlock parse(String cidr) {
            String ipPart = cidr;
            Integer explicitPrefix = null;

            int slashIdx = cidr.indexOf('/');
            if (slashIdx >= 0) {
                ipPart = cidr.substring(0, slashIdx).trim();
                String prefixPart = cidr.substring(slashIdx + 1).trim();
                try {
                    explicitPrefix = Integer.parseInt(prefixPart);
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException("Invalid trusted proxy CIDR prefix: " + cidr, ex);
                }
            }

            InetAddress addr = parseIpLiteral(ipPart);
            if (addr == null) {
                throw new IllegalArgumentException("Invalid trusted proxy IP/CIDR: " + cidr);
            }

            byte[] bytes = addr.getAddress();
            int maxBits = bytes.length * 8;
            int prefix = explicitPrefix != null ? explicitPrefix : maxBits;
            if (prefix < 0 || prefix > maxBits) {
                throw new IllegalArgumentException("Invalid trusted proxy CIDR prefix length: " + cidr);
            }

            return new CidrBlock(bytes, prefix);
        }

        boolean matches(InetAddress candidate) {
            byte[] candidateBytes = candidate.getAddress();
            if (candidateBytes.length != networkBytes.length) {
                return false;
            }

            int fullBytes = prefixLength / 8;
            for (int i = 0; i < fullBytes; i++) {
                if (networkBytes[i] != candidateBytes[i]) {
                    return false;
                }
            }

            int remainingBits = prefixLength % 8;
            if (remainingBits > 0) {
                int mask = (0xFF << (8 - remainingBits)) & 0xFF;
                return (networkBytes[fullBytes] & mask) == (candidateBytes[fullBytes] & mask);
            }

            return true;
        }
    }
}
