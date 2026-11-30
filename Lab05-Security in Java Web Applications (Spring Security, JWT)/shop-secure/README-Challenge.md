# shop-secure (Lab-05, Challenge: refresh tokens, lockout, audit log, OWASP checklist)

Transcripts are in [security-session.md](security-session.md#challenge--refresh-tokens-lockout-audit-log).
OWASP table: [docs/owasp-checklist.md](docs/owasp-checklist.md).

## 1. Refresh tokens with rotation

`POST /api/auth/login` now returns two tokens:

```json
{"token":"eyJ...","tokenType":"Bearer","expiresIn":900,"refreshToken":"kX9x...","refreshExpiresIn":604800}
```

- The access token (JWT) stays short: 15 minutes.
- The refresh token is **opaque**: 32 random bytes (`SecureRandom`) in base64url. It means nothing by itself.
- Only its **SHA-256 hash** is stored in `refresh_tokens` (`domain/RefreshToken`: id, tokenHash, username,
  familyId, expiresAt (7 days), revokedAt, replacedBy). If the database leaks, the tokens can't be used.
- Every login starts a new **family** (`familyId`, a UUID).

`POST /api/auth/refresh {"refreshToken": "..."}` (`RefreshTokenService.rotate`):

1. find the token by its hash; unknown → 401
2. already revoked → **reuse detected**: someone has a copy (a thief or the victim). Revoke the whole
   family, write `REFRESH_REUSE_DETECTED` to the audit log, answer 401. Now the thief and the victim must both
   log in again, and the thief's newest token is dead too.
3. expired → 401
4. otherwise: issue a new refresh token in the same family, revoke the old one (`replacedBy` = new id),
   issue a new access token. Roles are **read again from the database**, so a role change or a lock takes
   effect at the next refresh.

Detail: `rotate` is `@Transactional(noRollbackFor = InvalidRefreshTokenException.class)`. Without that, the
exception thrown after the reuse detection would roll back the family revocation.

`POST /api/auth/logout {"refreshToken": "..."}` revokes the family and answers 204 (also for unknown tokens,
so it can't be used to test tokens).

All refresh errors give the same body: `401 {"detail":"Refresh token invalid"}`.

## 2. Rate limiting

`service/LoginRateLimiter`: a simple fixed window with a `ConcurrentHashMap`. At most **5 login attempts per
minute per client IP and per username** (both counters must have room). The 6th → `RateLimitedException` →
`429 Too Many Requests` problem+json with `Retry-After: <seconds>`. It is checked in `AuthService.login`
**before** the password check, so it also stops slow bcrypt work.

The IP is `request.getRemoteAddr()`. I don't trust `X-Forwarded-For`, because any client can set it.

## 3. Account lockout

`UserAccount` got `failedAttempts` and `lockedUntil`. `security/LockoutListener` listens to the
authentication events (not the controller):

- `AuthenticationFailureBadCredentialsEvent` → `registerFailure()`; at 5 failures the account is locked for
  15 minutes → audit `LOCKED` (otherwise `LOGIN_FAILED`).
- `AuthenticationFailureLockedEvent` (a login while locked) → audit `LOCKED`.
- `AuthenticationSuccessEvent` → counter reset → audit `LOGIN_OK`.

`JpaUserDetailsService` sets `.accountLocked(...)`, so `DaoAuthenticationProvider` throws `LockedException`.
`ApiExceptionHandler` turns that into the **same** `401 "Bad credentials"` as a wrong password: the client
can't tell the account is locked (no enumeration), only the audit log knows.

`AuthService.login` is deliberately **not** `@Transactional`, so the failure counter is committed even though
`authenticate()` throws. The listener only handles `UsernamePasswordAuthenticationToken`, because a Bearer
request is also an "authentication" and its name would be the token.

## 4. Audit log

`domain/SecurityAudit` → table `security_audit (at, type, username, ip, requestId, detail)`.
`service/AuditService.record(...)` runs in `@Transactional(propagation = REQUIRES_NEW)`: the audit row has its
own transaction and survives a rollback of the business transaction.

The 8 types (`domain/AuditType`) and who writes them:

| Type | Written by |
|---|---|
| `LOGIN_OK`, `LOGIN_FAILED`, `LOCKED` | `LockoutListener` |
| `TOKEN_REFRESHED`, `LOGOUT` | `AuthService` |
| `REFRESH_REUSE_DETECTED` | `RefreshTokenService.rotate` |
| `ACCESS_DENIED` | `AccessDeniedAuditListener` (`AuthorizationDeniedEvent`, URL and method level) |
| `ROLE_CHANGED` | `AccountService.changeRoles` (new endpoint `PUT /api/admin/users/{username}/roles`, ADMIN) |

`GET /api/admin/audit?username=alice` shows the newest 200 rows; ADMIN only (URL rule `/api/admin/**`
+ `@PreAuthorize("hasRole('ADMIN')")` on `AuditService.find`). Passwords, tokens and hashes are never written.

## 5. OWASP checklist

[docs/owasp-checklist.md](docs/owasp-checklist.md): all ten 2021 categories, the class or config line that
handles it, and the test or transcript that proves it. A06 (outdated components) and A10 (SSRF) are honest
gaps with a plan.

## 6. Code structure

Login/refresh/logout logic is in `service/AuthService`; `AuthController` only maps HTTP. New classes:

```
domain/      RefreshToken, SecurityAudit, AuditType  (+ UserAccount: failedAttempts, lockedUntil)
repository/  RefreshTokenRepository, SecurityAuditRepository
service/     AuthService, RefreshTokenService, LoginRateLimiter, AuditService,
             InvalidRefreshTokenException, RateLimitedException  (+ AccountService.changeRoles)
security/    LockoutListener, AccessDeniedAuditListener
web/         AdminController; dto/ RefreshRequest, RoleChangeRequest, AuditEntryResponse
```

Limits can be changed in `application.yml` (`shop.security.login-attempts-per-minute`, `max-failed-logins`,
`lockout-duration`, `refresh-token-ttl`).

## 7. Tests

`AuthLifecycleIT` (`RANDOM_PORT`, real HTTP), each test with its own freshly registered user:

1. login → access → refresh (new pair) → access with the new token → reuse of the old refresh token → 401
   → the newest refresh token is also 401 (family revoked); audit has the 3 events
2. logout revokes the family
3. unknown refresh token → generic 401
4. 5 failures → locked; the correct password then gets the same 401; `lockedUntil` ≈ now + 15 min
5. success resets the counter
6. `401 401 401 401 401 429` with `Retry-After`
7. audit endpoint: customer → 403 (`ACCESS_DENIED`), admin changes roles (`ROLE_CHANGED`), admin reads the log;
   every row has ip + requestId and no password

Plus unit tests `LoginRateLimiterTest` (fixed clock) and `UserAccountLockoutTest`.

```bash
JWT_SECRET=$(openssl rand -base64 48) ./mvnw -q verify     # 38 tests
```
