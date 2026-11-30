# shop-secure — Lab-05: Security in Java Web Applications

Spring Boot 4.1.1 · Spring Security 7.1 · JDK 25 · Maven 3.9

## How to run

```bash
cp .env.example .env                       # fill in values locally (.env is git-ignored)
export JWT_SECRET=$(openssl rand -base64 48)
export SHOP_SEED_ADMIN_PASSWORD='...' SHOP_SEED_CUSTOMER_PASSWORD='...'
./mvnw spring-boot:run                     # http://localhost:8080
./mvnw -q verify                           # build + all tests
```

## Environment variables

| Variable | Needed from | Purpose |
|---|---|---|
| `JWT_SECRET` | Task 4 | HS256 signing key, at least 32 bytes (`openssl rand -base64 48`). Start-up fails without it. |
| `SHOP_SEED_ADMIN_PASSWORD` | Task 2/5 | Password of the seeded `admin` account (not set = admin is not seeded). |
| `SHOP_SEED_CUSTOMER_PASSWORD` | Task 2/5 | Password of the seeded `alice` account (not set = alice is not seeded). |

## Task 1 — Default security (auto-configuration)

_TODO: quote the `Using generated security password: …` line here._

_TODO: explain which auto-configuration produced the default behaviour
(`SecurityAutoConfiguration` / `SpringBootWebSecurityConfiguration` → default filter chain,
`UserDetailsServiceAutoConfiguration` → in-memory `user` with a generated password). Use `--debug` (conditions report)._

## Task 2 — Users and passwords

_TODO_

## Task 3 — Roles and method security

See [README-Task3.md](README-Task3.md): orders owned by a customer, five `@PreAuthorize`/`@PostAuthorize`
rules in `OrderService` (incl. owner checks), role hierarchy ADMIN > CUSTOMER, and the security tests.

## Task 4 — JWT login

See [README-Task4.md](README-Task4.md): `POST /api/auth/login` issues a 15-minute HS256 JWT
(`iss`, `sub`, `iat`, `exp`, `jti`, `roles`); the API is a stateless OAuth2 resource server (no HTTP Basic, no session).

## Task 5 — Hardening

See [README-Task5.md](README-Task5.md): CSRF decision per chain ([docs/csrf.md](docs/csrf.md)), CORS for
`http://localhost:5173` only, security headers (CSP, HSTS, Referrer-Policy, X-Frame-Options), a stored-XSS
demo defeated by output encoding (`th:text`), every secret from the environment, and a `SECURITY` logger with
request ids.

## Challenge — refresh tokens, lockout, audit log, OWASP

See [README-Challenge.md](README-Challenge.md): rotating opaque refresh tokens with reuse detection,
`POST /api/auth/refresh` and `/logout`, login rate limit (429), account lockout, the `security_audit` table
with `GET /api/admin/audit` (ADMIN), and the [OWASP Top 10 checklist](docs/owasp-checklist.md).

## Tests

`JWT_SECRET=$(openssl rand -base64 48) ./mvnw -q verify` runs 38 tests; no other environment variable is needed.

| Test | Covers |
|---|---|
| `OrderServiceSecurityTest`, `OrderControllerSecurityTest` | Task 3/4 method + URL security, `jwt()` post-processor |
| `AuthFlowIT` | Task 4 login → token → access → expired token |
| `HardeningIT`, `SecurityPropsValidationTest` | Task 5 CORS, headers, XSS, deny-by-default, logging, fail-fast secret |
| `AuthLifecycleIT`, `LoginRateLimiterTest`, `UserAccountLockoutTest` | Challenge |

## Transcripts

All curl transcripts, the decoded JWT, header block and XSS screenshots: [security-session.md](security-session.md).
