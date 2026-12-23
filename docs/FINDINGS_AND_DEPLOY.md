# Review of src.zip: findings and deployment notes

Not compiled or run: the zip has no pom.xml. Treat everything in additions/ as untested until `mvn test` passes.

## Fix before going live (in order)
1. **application.yml OTP values look like test values and apply in prod** (no override in application-prod.yml):
   length 8, expiry 50 min, max-attempts 50, phone-hourly-limit 30, ip-hourly-limit 100.
   Suggested: expiry 5-10 min, max-attempts 5, phone-hourly-limit 5, ip-hourly-limit 20.
   Each OTP costs a Twilio WhatsApp message, so 30/hour per phone is a billing and abuse risk.
2. **Login has no throttling or lockout** (AuthServiceImpl only audits LOGIN_FAILED). RateLimitFilter adds per-IP limits.
   Per-username lockout is still missing; add it before real patient data goes in.
3. **WebConfig serves /templates/** from classpath, and SecurityConfig ends with anyRequest().permitAll().**
   Raw template source is downloadable at /templates/admin.html. Delete that resource handler.
4. **No Content-Security-Policy** (Spring Security's default headers are on, but no CSP). Pages load Google Fonts and inline
   scripts may exist; add a CSP once the UI is polished, in report-only mode first.
5. **Rate limiter and ClientIpResolver depend on trusted-proxy settings.** Behind Cloudflare and nginx, set
   APP_TRUST_FORWARDED_HEADERS=true and APP_TRUSTED_PROXIES to your nginx IP plus Cloudflare's published ranges
   (cloudflare.com/ips). Wrong values mean every user shares one IP (everyone gets blocked) or IPs can be spoofed.
   Firewall the app port so only nginx/Cloudflare can reach it.
6. Public pages /doctor, /staff, /admin are permitAll. That is fine since data APIs are protected, but don't put anything sensitive in the HTML.

## Done well
- Method-level @PreAuthorize on every controller; role looked up from the DB on each request, so deactivating a user works immediately.
- JWT: secret length check, issuer and token-type checks, 10-minute access tokens, refresh rotation, SameSite=Strict cookie.
- Signed, expiring prescription PDF links with constant-time comparison; OTP hashed with HMAC; swagger and actuator closed in prod.
- Careful ClientIpResolver (right-to-left, CIDR trust).

## Cloudflare checklist
- DNS proxied (orange cloud); SSL/TLS mode **Full (strict)** with an origin certificate on nginx.
- Always Use HTTPS, HSTS on, minimum TLS 1.2.
- Rate limiting rule: /api/v1/auth/login and /api/v1/booking/otp/* , e.g. 10 requests per minute per IP, action Block.
- Bot Fight Mode on; consider Turnstile on the booking form.
- Origin: allow inbound 443 only from Cloudflare ranges; Twilio webhook (/api/v1/webhooks/twilio/**) must still be reachable
  (it is checked by signature; keep TWILIO_VALIDATE_SIGNATURE=true).
- Cache: bypass for /api/* and /public/prescriptions/*.

## What these additions contain
- RateLimitFilter + test (copy into src/main/java/com/clinic/security and src/test/...).
- Stock module: V9 migration, entities, repositories, service, controller (/api/v1/stock/items).
  Stock changes use one atomic SQL update, so two staff members cannot push stock below zero.
  Limits: one expiry date per item (not per batch) and no UI yet (staff.js/staff.html still need a Stock tab).
