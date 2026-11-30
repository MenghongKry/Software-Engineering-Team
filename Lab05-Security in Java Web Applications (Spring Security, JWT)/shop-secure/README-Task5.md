# shop-secure (Lab-05, Task 5: Hardening)

This file only covers Task 5. Transcripts are in [security-session.md](security-session.md#task-5--hardening).

## Goal

After Task 4 the core security worked (JWT login, roles, method security). Task 5 closes the gaps
around it: the CSRF decision, CORS, security headers, XSS, secrets and logging.

## Step 1: CSRF strategy

I wrote [docs/csrf.md](docs/csrf.md). Short version: CSRF only works when the browser sends the credential
by itself (a cookie). Our `/api/**` chain only accepts the `Authorization: Bearer` header, which the browser
never adds on its own, so CSRF is disabled there (with the justification comment on that line). The new
second chain for HTML pages keeps CSRF on. The doc also shows how to configure
`CookieCsrfTokenRepository.withHttpOnlyFalse()` and the `X-XSRF-TOKEN` fetch call if a cookie-based SPA is added.

## Step 2: Two filter chains, both deny-by-default

Before, there was one chain. Now `SecurityConfig` has two:

1. `api` (`@Order(1)`, `securityMatcher("/api/**")`): the JSON API. Last rule `anyRequest().authenticated()`.
2. `pages` (`@Order(2)`, everything else): only `GET /products/*/reviews.html` and `/error` are allowed,
   last rule `anyRequest().denyAll()`.

Why the second chain: with `securityMatcher("/api/**")`, a request to `/products/2/reviews.html` would
match **no** chain and would not be protected at all. Now every URL is covered and the default is "deny".
(`/h2-console` → 403, tested in `HardeningIT`.)

## Step 3: CORS

`config/CorsConfig` registers a `CorsConfigurationSource` for `/api/**`:

- allowed origin: exactly `http://localhost:5173` (from `shop.security.cors-allowed-origin`, never `*`)
- methods `GET, POST, PUT, DELETE`, headers `Authorization, Content-Type`, exposed header `Location`
- max age 1 hour, no credentials (we use a header, not cookies)

`http.cors(Customizer.withDefaults())` in the chain picks it up. A preflight from `http://localhost:5173`
gets `Access-Control-Allow-Origin`; a preflight from `http://evil.example` gets `403 Invalid CORS request`
and no `Access-Control-Allow-Origin`, so the browser blocks it.

## Step 4: Security headers

Both chains call `hardenedHeaders(...)`:

| Header | Value | Protects against |
|---|---|---|
| `X-Content-Type-Options` | `nosniff` (default) | browser "guessing" JSON is HTML |
| `X-Frame-Options` | `DENY` | clickjacking (old browsers) |
| `Strict-Transport-Security` | `max-age=31536000 ; includeSubDomains` | downgrade to plain HTTP |
| `Content-Security-Policy` | `default-src 'self'; frame-ancestors 'none'; object-src 'none'` | injected scripts, framing, plugins |
| `Referrer-Policy` | `strict-origin-when-cross-origin` | leaking full URLs to other sites |

Note: Spring only sends HSTS over HTTPS by default. I set `requestMatcher(request -> true)` so the header is
also visible with `curl` on `http://localhost` (the browser ignores HSTS on plain HTTP anyway).

## Step 5: Stored XSS demo

New classes: `domain/Review`, `repository/ReviewRepository`, `service/ReviewService`,
`web/ReviewController`, `web/dto/ReviewRequest` + `ReviewResponse`, `web/ReviewPageController` and
`templates/reviews.html` (added `spring-boot-starter-thymeleaf`).

- `POST /api/reviews` (authenticated): the author is `authentication.name`, never from the body.
  `ReviewRequest` validates `productId` not null, `stars` 1–5, `text` not blank and max 1000 chars.
- `GET /api/products/{id}/reviews` (public, covered by the existing `GET /api/products/**` rule).
- `GET /products/{id}/reviews.html` (public HTML page).

The text is stored **unchanged**. The defence is on output:

- (a) JSON API: Jackson writes it as a JSON string, `Content-Type: application/json` + `nosniff`, so a
  browser never treats it as HTML.
- (b) HTML page: `th:text` turns `<` `>` `"` `'` into `&lt;` `&gt;` `&quot;` `&#39;`, so the payload is shown as
  text ([screenshot](docs/xss/xss-th-text.png)).

Counter-example (not in the code, do it on a branch you don't merge): change `th:text` to `th:utext`
in `reviews.html`. Then the `<img>` tag really is HTML ([screenshot](docs/xss/xss-th-utext.png)). In our
app the `onerror` handler is **still blocked by the CSP** (Chrome console: "Executing inline event handler
violates the following Content Security Policy directive"), so the title stays "Reviews of Keyboard".
Without the CSP the same HTML changes the title to `pwned`
([screenshot](docs/xss/xss-th-utext-no-csp.png)). So encoding is the real fix, CSP is the safety net.

## Step 6: Secrets

- `application.yml` now has only placeholders: `${JWT_SECRET}`, `${SHOP_SEED_ADMIN_PASSWORD:}`,
  `${SHOP_SEED_CUSTOMER_PASSWORD:}`. The old literal dev defaults are gone.
- If a seed password is not set, `DataSeeder` skips that user with a warning instead of using a literal.
  That is also why the tests need no environment variable except `JWT_SECRET`: they set test-only
  passwords with `@TestPropertySource`.
- `.env.example` lists the names only; `.env` is in `.gitignore`.
- Start-up fails fast without `JWT_SECRET` (the `@Validated SecurityProps` record), see the transcript and
  `SecurityPropsValidationTest`.

## Step 7: Security logging with request ids

- `security/RequestIdFilter` (`OncePerRequestFilter`): takes `X-Request-Id` if it is short and safe
  (`[A-Za-z0-9-]{1,64}`, so nobody can inject a fake log line), otherwise makes a new id; puts it in the MDC
  as `rid`, echoes it in the response header and removes it afterwards. It is added to both chains
  before the token check (so a rejected token is logged with its rid too, and that is still before
  `AuthorizationFilter`). It is not a `@Component`, otherwise Boot would register it twice.
- `logging.pattern.console` prints `rid=%X{rid:--}` on every line.
- `security/SecurityEventLogger` writes to the logger `SECURITY`: `login.failed`, `login.ok`,
  `access.denied` (and `token.rejected` for bad Bearer tokens). It never logs the token: for a Bearer
  token `getName()` would return the raw token, so only the exception class is logged.
- `SecurityConfig` registers a `SpringAuthorizationEventPublisher`, so URL and method denials are published.
- Important: our login `AuthenticationManager` in `JwtConfig` is built by hand. A hand-built
  `ProviderManager` publishes **no** events, so I added a `DefaultAuthenticationEventPublisher` bean and
  `manager.setAuthenticationEventPublisher(events)`. Without that, `login.failed` / `login.ok` never appear.

## Other small changes

- `ProblemAccessDeniedHandler` (403 problem+json) moved out of the lambda so both places use one class.
- `ApiExceptionHandler` also answers malformed JSON with a 400 problem+json.

## Tests

- `HardeningIT`: CORS (allowed + evil origin), all headers, the XSS flow (JSON + HTML), review validation,
  deny-by-default outside `/api`, the three log lines with request ids (and that no password/token is logged),
  forged request id.
- `SecurityPropsValidationTest`: blank or short secret → start-up fails.

```bash
JWT_SECRET=$(openssl rand -base64 48) ./mvnw -q verify
```
