# 01 — Current Implementation and Code Contracts

This file records the latest agreed design and code contracts. Confirm exact package names and source files in the repository before editing.

## Package structure

The project uses the root package `com.clinic`. The intended layers include:

- `controller`
- `service`
- `service.impl`
- `repository`
- `model.entity`
- `model.enums`
- `dto.request`
- `dto.response`
- `security`
- `config`
- `exception`
- `payload`

Keep controllers thin. Business rules belong in services. Controllers must not call repositories directly.

## Role model

```java
public enum Role {
    ADMIN,
    DOCTOR,
    STAFF
}
```

Use `@Enumerated(EnumType.STRING)` on `User.role`. Authorities are created as `ROLE_` + `role.name()`. Therefore method security should use `hasRole("ADMIN")` (or `hasAuthority("ROLE_ADMIN")`), not `hasAuthority("ADMIN")`.

Do not reintroduce a Role entity, role seeder, role repository, `roles` table or `user_roles` table.

## User entity contract

Latest user model fields:

- `UUID id`
- `String username`
- `String email`
- `String passwordHash`
- `Role role`
- `boolean active` mapped to database column `is_active`
- `Instant createdAt`
- `Instant updatedAt`

Expected entity conventions:

- Lombok `@Getter`.
- `@NoArgsConstructor(access = AccessLevel.PROTECTED)`.
- No class-level `@Setter`.
- Explicit domain methods such as `activate()`, `deactivate()`, `updatePasswordHash(...)`, and `updateEmail(...)`.
- Static factory `User.create(username, email, passwordHash, role)`.
- `isActive()` is the boolean accessor used in current service/security code.
- No `mustChangePassword`, `enabled`, `fullName`, `getRoles()` or `getSystemRole()` in the latest model.

Do not paste code using obsolete accessors from the previous Role-entity design.

## UserRepository contract

The repository ID type must be UUID, not Long:

```java
public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByUsernameIgnoreCase(String username);
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByUsernameIgnoreCase(String username);
    boolean existsByEmailIgnoreCase(String email);
    long countByRoleAndActiveTrue(Role role);
}
```

Add other query methods only when a concrete use case requires them. Check actual entity property names when deriving Spring Data method names.

## RefreshToken entity contract

- UUID primary key.
- Lazy, required `ManyToOne` relationship to `User`.
- Persist only a SHA-256 hash of the opaque refresh token; never persist the raw token.
- Include expiry, revocation timestamp and creation timestamp.
- Domain operations include checking usability and revoking.
- Keep `@NoArgsConstructor(access = AccessLevel.PROTECTED)`.
- Do not add public setters merely to make service construction easier.

Because a protected constructor cannot be called from an unrelated service package, expose a static factory on the entity:

```java
public static RefreshToken create(
        User user,
        String tokenHash,
        Instant expiresAt
) {
    RefreshToken token = new RefreshToken();
    token.assignUser(user);
    token.updateTokenHash(tokenHash);
    token.updateExpiry(expiresAt);
    return token;
}
```

Then service code should use:

```java
private RefreshToken persistToken(User user, String rawToken) {
    RefreshToken token = RefreshToken.create(
            user,
            hash(rawToken),
            Instant.now().plus(refreshTokenDays, ChronoUnit.DAYS)
    );
    return refreshTokens.save(token);
}
```

If the factory is adopted, `assignUser`, `updateTokenHash` and `updateExpiry` can be made private if no other legitimate caller needs them. Keep `@PrePersist` creation timestamp behavior.

## AuditLog entity contract

The audit log stores an actor snapshot, not a mandatory JPA relationship to `User`:

- `actorUserId` UUID, nullable for unauthenticated/unknown actors.
- `actorUsername` snapshot.
- `action`.
- `entityType`, `entityId`.
- `ipAddress`.
- safe `details`.
- `createdAt`.

There should be no foreign key from `audit_logs.actor_user_id` to `users.id`, so audit history survives user deletion.

## AdminService contract

The service methods must carry actor context consistently:

```java
CreatedUser createUser(
        CreateUser request,
        UUID actorUserId,
        String actorUsername,
        String ipAddress
);

List<UserSummary> getAllUsers(
        UUID actorUserId,
        String actorUsername,
        String ipAddress
);

UserSummary updateUserStatus(
        UUID targetUserId,
        boolean active,
        UUID actorUserId,
        String actorUsername,
        String ipAddress
);
```

The controller obtains the actor from `@AuthenticationPrincipal CustomUserDetails` and the client address from `HttpServletRequest`. Use `request.getRemoteAddr()` unless a trusted reverse proxy has been explicitly configured. Do not trust arbitrary `X-Forwarded-For` values.

Admin service behavior:

- Only ADMIN can access `/api/v1/admin/users` (enforce both request authorization and method authorization where configured).
- Create DOCTOR/STAFF only. Reject `Role.ADMIN` creation in this workflow.
- Normalize username/email consistently and perform case-insensitive duplicate checks.
- Generate a cryptographically random temporary password using `SecureRandom`.
- Hash it before persistence; return the raw temporary password once in the create response only.
- Never audit or log the temporary password.
- Prevent self-deactivation.
- Prevent deactivation of the last active ADMIN.
- Avoid writing duplicate activation/deactivation audit events if the status is unchanged.
- Audit successful creation, activation, deactivation and list viewing.

Concurrency note: `existsBy...` checks do not prevent concurrent duplicate creation; database unique constraints are mandatory. The last-admin count check can race under concurrent requests; add suitable locking/serialization before production.

## Authentication classes discussed

The current design discussed these classes; verify their presence and exact packages in the repository:

- `CustomUserDetails`
- `ClinicUserDetailsService`
- `JwtUtil`
- `JwtFilter`
- `RefreshCookieFactory`
- `SecurityConfig`
- `AuthController`
- `AuthService` / `AuthServiceImpl`
- `RefreshTokenRepository`
- `RefreshTokenService` / `RefreshTokenServiceImpl`
- `AuditLogService`

`CustomUserDetails` carries UUID, username, email, password hash, enum role and active state. It returns one authority: `ROLE_` + role name. `isEnabled()` reflects `User.isActive()`.

`ClinicUserDetailsService` supports username or email login using case-insensitive repository methods. It must use the current enum role model, not `user.getRoles()`.

`JwtFilter` must not trust role claims from the token. Load the current user from the database and derive authorities from the current database role and active flag. Invalid access tokens should leave the request unauthenticated; protected routes then return 401. Do not log raw tokens.

Refresh-token rotation must validate and revoke the presented token and issue a replacement atomically. Use a row lock (for example, a repository query with `PESSIMISTIC_WRITE`) to prevent concurrent reuse/rotation races. Store only token hashes. Ensure the service interface and implementation signatures match exactly.

## Temporary password lifecycle — open design item

The latest `User` model described by the owner does not contain `mustChangePassword`. The older docs said it existed and needed enforcement, but that is superseded. Before production, decide and implement a secure first-login password-change mechanism (for example, a dedicated password-reset/credential-state model or a deliberately reintroduced field with migration). Do not silently assume forced change is implemented.
