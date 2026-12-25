package com.clinic.security;

import com.clinic.util.ClientIpResolver;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

/** Distributed sliding-window limiter backed by Redis. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RateLimitFilter extends OncePerRequestFilter {

    private static final String LUA = """
            local key = KEYS[1]
            local now = tonumber(ARGV[1])
            local window = tonumber(ARGV[2])
            local max = tonumber(ARGV[3])
            local member = ARGV[4]
            local cutoff = now - window
            redis.call('ZREMRANGEBYSCORE', key, '-inf', cutoff)
            local count = redis.call('ZCARD', key)
            if count >= max then
              local oldest = redis.call('ZRANGE', key, 0, 0, 'WITHSCORES')
              local retry = math.max(1, math.ceil((tonumber(oldest[2]) + window - now) / 1000))
              redis.call('PEXPIRE', key, window)
              return {0, retry}
            end
            redis.call('ZADD', key, now, member)
            redis.call('PEXPIRE', key, window)
            return {1, 0}
            """;

    private static final DefaultRedisScript<List> SCRIPT = new DefaultRedisScript<>(LUA, List.class);

    private record Rule(String name, String method, String path, boolean prefix,
                        int max, Duration window) {
        boolean matches(HttpServletRequest request) {
            if (!method.equals(request.getMethod())) return false;
            String uri = request.getRequestURI();
            return prefix ? uri.startsWith(path) : uri.equals(path);
        }
    }

    private static final List<Rule> RULES = List.of(
            new Rule("login", "POST", "/api/v1/auth/login", false, 10, Duration.ofMinutes(15)),
            new Rule("refresh", "POST", "/api/v1/auth/refresh", false, 30, Duration.ofMinutes(1)),
            new Rule("otp-send", "POST", "/api/v1/booking/otp/send", false, 10, Duration.ofHours(1)),
            new Rule("otp-verify", "POST", "/api/v1/booking/otp/verify", false, 20, Duration.ofMinutes(15)),
            new Rule("booking", "POST", "/api/v1/booking", false, 10, Duration.ofHours(1)),
            new Rule("availability", "GET", "/api/v1/booking/availability", false, 60, Duration.ofMinutes(1)),
            new Rule("rx-pdf", "GET", "/public/prescriptions/", true, 30, Duration.ofMinutes(1))
    );

    private final StringRedisTemplate redis;
    private final ClientIpResolver ipResolver;
    private final boolean enabled;

    public RateLimitFilter(StringRedisTemplate redis, ClientIpResolver ipResolver,
                           @Value("${app.rate-limit.enabled:true}") boolean enabled) {
        this.redis = redis;
        this.ipResolver = ipResolver;
        this.enabled = enabled;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !enabled;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        for (Rule rule : RULES) {
            if (!rule.matches(request)) continue;
            String ip = ipResolver.resolveClientIp(request);
            String identity = ip == null || ip.isBlank() ? "unknown" : sha256(ip);
            String key = "clinic:ratelimit:v1:" + rule.name() + ":" + identity;
            try {
                List<?> result = redis.execute(SCRIPT, List.of(key),
                        Long.toString(System.currentTimeMillis()),
                        Long.toString(rule.window().toMillis()),
                        Integer.toString(rule.max()), UUID.randomUUID().toString());
                if (result == null || result.size() < 2) {
                    serviceUnavailable(response);
                    return;
                }
                long allowed = asLong(result.get(0));
                long retryAfter = asLong(result.get(1));
                if (allowed != 1L) {
                    response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                    response.setHeader("Retry-After", Long.toString(Math.max(1, retryAfter)));
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                    response.getWriter().write("{\"success\":false,\"message\":\"Too many requests. Please try again later.\",\"errorCode\":\"RATE_LIMITED\"}");
                    return;
                }
            } catch (RuntimeException ex) {
                // Fail closed: Redis failure must not silently disable protection on sensitive routes.
                serviceUnavailable(response);
                return;
            }
            break;
        }
        chain.doFilter(request, response);
    }

    private static long asLong(Object value) {
        if (value instanceof Number number) return number.longValue();
        return Long.parseLong(value.toString());
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    private static void serviceUnavailable(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        response.setHeader("Retry-After", "5");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"success\":false,\"message\":\"Request protection is temporarily unavailable. Please retry shortly.\",\"errorCode\":\"RATE_LIMITER_UNAVAILABLE\"}");
    }
}
