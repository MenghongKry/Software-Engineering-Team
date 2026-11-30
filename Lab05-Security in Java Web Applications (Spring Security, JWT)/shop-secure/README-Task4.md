# shop-secure (Lab-05, Task 4: JWT login and a stateless API)

This file only covers Task 4.

## Goal

Before this task, the client sent the username and password on every request (HTTP Basic).
In Task 4 I replaced that with a login endpoint. The client logs in once, gets a signed token (JWT),
and then sends only that token on every request. The server checks the token and keeps no session.

## Step 1: The secret and SecurityProps

The token is signed with a secret key. The secret must never be in git, so it only comes from an
environment variable:

```bash
export JWT_SECRET=$(openssl rand -base64 48)
```

I created `config/SecurityProps`, a record bound to `shop.security` in `application.yml`:

- `jwtSecret` with `@NotBlank @Size(min = 32)`, because HS256 needs a key of at least 256 bits (32 bytes).
- `accessTokenTtl` (a `Duration`), how long a token is valid.

In `application.yml` I only put placeholders:

```yaml
shop:
  security:
    jwt-secret: ${JWT_SECRET}
    access-token-ttl: 15m
```

I added `@ConfigurationPropertiesScan` to `ShopSecureApplication` so Spring finds the record.
Because the record is `@Validated` and `${JWT_SECRET}` has no default, the app refuses to start if the
secret is missing or shorter than 32 characters.

## Step 2: JwtConfig

I created `config/JwtConfig` with these beans:

- `SecretKey`: the secret turned into an HmacSHA256 key.
- `JwtEncoder` (`NimbusJwtEncoder`): signs new tokens with that key.
- `JwtDecoder` (`NimbusJwtDecoder`): checks tokens on every request. It only accepts HS256, and
  `JwtValidators.createDefaultWithIssuer("shop-api")` makes it check that the token is not expired
  and that `iss` is `shop-api`.
- `JwtAuthenticationConverter`: reads the `roles` claim from the token and turns it into Spring
  authorities. The prefix is empty because the claim already contains `ROLE_CUSTOMER`, so it does
  not become `ROLE_ROLE_CUSTOMER` or `SCOPE_...`.
- `AuthenticationManager`: a `ProviderManager` with a `DaoAuthenticationProvider` that uses our
  `JpaUserDetailsService` and bcrypt encoder from Task 2. The login endpoint uses it to check the password.

## Step 3: The login endpoint

I created `web/AuthController` with `POST /api/auth/login`.

- Request: `LoginRequest(username, password)`.
- Response: `TokenResponse(token, tokenType = "Bearer", expiresIn)`. `expiresIn` is in seconds (900 = 15 min).

The controller only checks the password with the `AuthenticationManager` and then asks
`security/TokenService` to build the token. I put the token code in a service so the controller has no
business logic. The token contains these claims:

- `iss`: `shop-api`
- `sub`: the username
- `iat`: when it was issued
- `exp`: `iat` + 15 minutes
- `roles`: the user's roles, for example `["ROLE_CUSTOMER"]`
- `jti`: a random UUID, so every token has a unique id

If the password is wrong, `authenticate(...)` throws an `AuthenticationException`. I catch it in
`ApiExceptionHandler` and always return the same 401 problem+json with `"detail":"Bad credentials"`.
A wrong password and an unknown username give exactly the same answer, so an attacker cannot find out
which usernames exist.

Note: in Spring Security 7 a password login also gets the authority `FACTOR_PASSWORD`. It is not a role,
so `TokenService` only puts authorities that start with `ROLE_` into the `roles` claim.

## Step 4: Changing the filter chain

In `config/SecurityConfig` I:

- Added `permitAll()` for `/api/auth/**` (you must be able to log in without a token) and kept it for
  `POST /api/register`.
- Removed `httpBasic`, so a username and password are no longer accepted on normal requests.
- Added `oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(conv)))`. Now every
  `Authorization: Bearer <token>` header is checked by our `JwtDecoder`.
- Kept `SessionCreationPolicy.STATELESS`, so no session and no `JSESSIONID` cookie are created.
- Kept CSRF disabled, with an updated reason: the API only reads the `Authorization: Bearer` header,
  and a browser never adds that header by itself (unlike cookies), so a cross-site request has no
  credentials to abuse.

For 401 errors I created `security/ProblemAuthenticationEntryPoint` and used it in both
`exceptionHandling` and `oauth2ResourceServer`. That way every 401 has the same format:

- No token → 401, `WWW-Authenticate: Bearer`, detail `Authentication required`.
- Malformed or changed token → 401, `WWW-Authenticate: Bearer error="invalid_token"`, detail `Token invalid`.
- Expired token → 401, `WWW-Authenticate: Bearer error="invalid_token", error_description="... Jwt expired at ..."`,
  detail `Token expired`.

All of them are `application/problem+json` and none of them tell the caller exactly which check failed.

## Step 5: Decoding the token

I logged in as alice and decoded the token with `base64 -d`. The header is `{"alg":"HS256"}` and the
payload holds `iss`, `sub`, `iat`, `exp`, `jti` and `roles`. The full output is in
[security-session.md](security-session.md).

**Why the payload is readable and why that is fine:** a JWT is only Base64URL-encoded, not encrypted,
so anyone can read it. That is fine because it contains no secret (no password, no hash), and the HS256
signature means nobody without `JWT_SECRET` can change a claim (for example add `ROLE_ADMIN`) without
the server rejecting the token.

## Step 6: Tests

**`OrderControllerSecurityTest`** (MockMvc). I rewrote it to use the `jwt()` post-processor instead of
`@WithMockUser`:

```java
.with(jwt().jwt(j -> j.subject("alice").claim("roles", List.of("ROLE_CUSTOMER")))
           .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
```

It tests:

- No token → 401 problem+json with `WWW-Authenticate: Bearer`.
- Customer reads their own orders → 200.
- Customer tries to ship → 403.
- Admin ships → 204.
- `Authorization: Bearer not.a.jwt` → 401 problem+json with `invalid_token`.

`jwt()` skips the decoder, but the `not.a.jwt` test goes through the real one. That is why the test
imports `JwtConfig` and sets a test secret with `@TestPropertySource`.

**`AuthFlowIT`** (`@SpringBootTest(webEnvironment = RANDOM_PORT)`, test secret from `@TestPropertySource`).
It starts the real app and uses real HTTP:

1. Login as alice → 200 with a token. It checks `alg`, `iss`, `sub`, `roles`, `jti` and that `exp - iat` is 15 minutes.
2. That token on `GET /api/orders` → 200, with no `Set-Cookie` header.
3. Wrong password and unknown user → the same 401 `Bad credentials`.
4. A token signed with the same `JwtEncoder` but with `exp` 120 seconds in the past (more than the
   60 second clock skew) → 401 with `invalid_token`, and the detail mentions that it expired.

`*IT` classes are only run by the Maven failsafe plugin, so I added it to `pom.xml`. Now
`./mvnw verify` runs both the normal tests and `AuthFlowIT`:

```bash
JWT_SECRET=$(openssl rand -base64 48) ./mvnw verify
```

Result: 11 tests + 4 `AuthFlowIT` tests, all green.

## Step 7: Transcript

I ran the app and recorded the curl commands in [security-session.md](security-session.md):

- Login → 200 with the token, `"tokenType":"Bearer"`, `"expiresIn":900`.
- `GET /api/orders` with the token → 200.
- `POST /api/orders` with the token → 201, with no `Set-Cookie` header anywhere.
- Expired token → 401 problem+json with `WWW-Authenticate: Bearer error="invalid_token"`.
- Wrong password → 401 `Bad credentials`.

## How to try it

```bash
export JWT_SECRET=$(openssl rand -base64 48)
./mvnw spring-boot:run

TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
        -d '{"username":"alice","password":"<alice password>"}' | jq -r .token)
curl -i localhost:8080/api/orders -H "Authorization: Bearer $TOKEN"
```

## Acceptance checklist

- [x] `POST /api/auth/login` returns an HS256 JWT with `iss`, `sub`, `iat`, `exp` (15 min), `jti` and `roles`; the secret comes from `JWT_SECRET` and is at least 32 bytes.
- [x] The API is a resource server: Bearer tokens are validated by `NimbusJwtDecoder`, roles map to authorities, HTTP Basic is gone, no `Set-Cookie` ever appears.
- [x] Expired or malformed tokens and wrong passwords all answer 401 problem+json (plus `WWW-Authenticate` for tokens) without revealing which part failed.
- [x] MockMvc tests use the `jwt()` post-processor; `AuthFlowIT` covers login → access → expired token; the decoded token is documented in `security-session.md`.
