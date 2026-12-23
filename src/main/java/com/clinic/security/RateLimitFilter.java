package com.clinic.security;

import com.clinic.util.ClientIpResolver;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Per-IP sliding-window limiter for the sensitive endpoints. In memory, so it is per application
 * instance and resets on restart; fine for a single clinic server. Cloudflare rules sit in front of it.
 * The IP comes from ClientIpResolver, so trusted-proxy settings must be correct in production.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RateLimitFilter extends OncePerRequestFilter {

    record Rule(String name, String method, String path, boolean prefix, int max, Duration window) {
        boolean matches(HttpServletRequest r) {
            if (!method.equals(r.getMethod())) return false;
            String uri = r.getRequestURI();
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

    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();
    private final AtomicInteger calls = new AtomicInteger();
    private final ClientIpResolver ipResolver;
    private final boolean enabled;

    public RateLimitFilter(ClientIpResolver ipResolver,
                           @Value("${app.rate-limit.enabled:true}") boolean enabled) {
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
            long retryAfter = tryAcquire(rule.name() + "|" + (ip == null ? "unknown" : ip),
                    rule.max(), rule.window());
            if (retryAfter > 0) {
                response.setStatus(429);
                response.setHeader("Retry-After", String.valueOf(retryAfter));
                response.setContentType("application/json");
                response.getWriter().write(
                        "{\"success\":false,\"message\":\"Too many requests. Please try again later.\","
                                + "\"errorCode\":\"RATE_LIMITED\"}");
                return;
            }
            break;
        }
        chain.doFilter(request, response);
    }

    /** Returns 0 if allowed, otherwise seconds until the oldest hit leaves the window. */
    long tryAcquire(String key, int max, Duration window) {
        long now = System.currentTimeMillis();
        long cutoff = now - window.toMillis();
        if (calls.incrementAndGet() % 1000 == 0) prune(now);

        Deque<Long> q = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && q.peekFirst() < cutoff) q.pollFirst();
            if (q.size() >= max) {
                return Math.max(1, (q.peekFirst() + window.toMillis() - now) / 1000 + 1);
            }
            q.addLast(now);
            return 0;
        }
    }

    private void prune(long now) {
        long longest = Duration.ofHours(1).toMillis();
        hits.entrySet().removeIf(e -> {
            synchronized (e.getValue()) {
                return e.getValue().isEmpty() || e.getValue().peekLast() < now - longest;
            }
        });
    }
}
