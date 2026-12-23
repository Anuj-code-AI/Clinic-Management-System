# Redis-backed rate limiting changes

## What changed

- Replaced the process-local `ConcurrentHashMap` limiter with a Redis sorted-set sliding window.
- The Lua script performs pruning, counting, admission, insertion, and TTL refresh atomically. Concurrent app instances therefore share one limit.
- Rate-limit keys include the route rule and a SHA-256 hash of the resolved client IP; raw IP addresses are not stored in Redis keys.
- `Retry-After` is returned for HTTP 429 responses.
- Redis failures fail closed with HTTP 503 for matched sensitive routes. The application does not silently bypass protection when Redis is down.
- Existing OTP service database checks by phone/IP and resend cooldown remain as a second, business-level control. They are not replaced by the IP-level HTTP filter.
- Client IP resolution still depends on the existing trusted-proxy configuration. Do not enable forwarded headers unless the immediate proxy is explicitly trusted and the app port cannot be reached directly by clients.

## Required Maven dependency

The uploaded `src(8).zip` contains source files only and does not include `pom.xml` or Gradle files. Add this dependency to the actual project build file, using the version managed by your Spring Boot dependency management:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-redis</artifactId>
</dependency>
```

Do not add a manually pinned Lettuce version when Spring Boot dependency management already supplies it.

## .env additions

Generate a long random password and add:

```dotenv
REDIS_PASSWORD=replace_with_a_long_random_secret
REDIS_HOST=redis
REDIS_PORT=6379
APP_RATE_LIMIT_ENABLED=true
```

For running the app directly on the host (outside Compose), use `REDIS_HOST=localhost` and ensure the Redis port is intentionally exposed only to localhost if needed. The provided Compose file does not publish Redis's port to the host or the public network.

## Compose changes

- Adds Redis 7 Alpine with AOF persistence, password authentication, a health check, and a named data volume.
- App waits for both PostgreSQL and Redis health checks.
- Redis is only reachable on the Compose network; no host port is published.

## Operational notes

- Use a dedicated Redis instance/database for production where practical; configure memory limits and an eviction policy appropriate to the deployment. Avoid `allkeys-*` eviction for rate-limit keys if possible; eviction can weaken enforcement.
- Restrict Redis network access and credentials, rotate the password, and use TLS when Redis traffic crosses an untrusted network.
- Monitor Redis availability, command latency, memory, and HTTP 429/503 rates.
- Current limits are retained from the previous filter. Review them against real traffic before production. IP-only limits can affect users behind the same NAT; add account/phone-level limits for sensitive actions where appropriate.
- Redis AOF persistence is enabled, but rate-limit state is still operational state. A Redis restart or deliberate key loss can reset active windows; persistence does not make rate limiting a substitute for durable business controls.

## Verification status

The uploaded source archive did not include the project build descriptor or Dockerfile, so this package cannot validate dependency resolution or run the complete application build. The unit tests in this source package were updated for the Redis-backed filter, but they have not been executed here.
