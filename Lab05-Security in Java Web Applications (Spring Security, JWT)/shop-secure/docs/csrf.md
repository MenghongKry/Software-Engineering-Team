# CSRF strategy (Task 5)

## What CSRF needs

A CSRF attack works when the **browser attaches the credential by itself**: a cookie (session cookie,
"remember me") or HTTP Basic credentials it has cached. An evil page then submits a form or a `fetch`
to our site and the browser sends the victim's cookie along. If no credential is sent automatically,
there is nothing to forge.

## Which credentials each filter chain accepts

| Chain (`SecurityConfig`) | Matches | Credentials accepted | Session | CSRF |
|---|---|---|---|---|
| `api` (`@Order(1)`) | `/api/**` | **only** `Authorization: Bearer <JWT>` (resource server). HTTP Basic and form login are disabled. | `STATELESS`, no `JSESSIONID`, no `Set-Cookie` | **disabled** |
| `pages` (`@Order(2)`) | everything else | **none** (no login of any kind); only `GET /products/*/reviews.html` and `/error` are allowed, the rest is `denyAll()` | `STATELESS` | **enabled** (default) |

### Why disabling CSRF is safe on the `/api/**` chain

The only credential this chain understands is the `Authorization` header. A browser **never adds that
header on its own**: the JavaScript of *our* front-end must read the token and set the header in every
request. A page on `evil.example` cannot read our token (same-origin policy, and CORS only allows
`http://localhost:5173`), so its forged request arrives without a token and gets `401`. A CSRF token would
protect nothing here, so the chain disables it, with that justification as a comment on the
`.csrf(csrf -> csrf.disable())` line.

This only stays true as long as **no cookie ever authenticates on this chain**. If someone adds a session
or a token-in-a-cookie to `/api/**`, CSRF protection must be turned back on (see below).

### Why it stays enabled on the `pages` chain

That chain has no state-changing endpoint today, so CSRF costs nothing there. Leaving it on means
a future form (for example "post a review" from the HTML page) is protected from the first day.

## If a same-origin SPA with a session cookie were added

Then the browser would send the cookie automatically and CSRF protection is required. The setup would be:

```java
@Bean
@Order(0)
SecurityFilterChain spa(HttpSecurity http) throws Exception {
    http.securityMatcher("/app-api/**")
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
        .csrf(csrf -> csrf
            // token in a cookie named XSRF-TOKEN that JavaScript may read (HttpOnly=false) ...
            .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
            // ... and the plain (not BREACH-masked) value is accepted from the X-XSRF-TOKEN header
            .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
        .authorizeHttpRequests(a -> a.anyRequest().authenticated())
        .formLogin(Customizer.withDefaults());
    return http.build();
}
```

The session cookie itself should be `HttpOnly; Secure; SameSite=Lax` (`server.servlet.session.cookie.*`).
The SPA copies the cookie value into a header on every state-changing request; an attacker's page cannot,
because it cannot read our cookies:

```js
function xsrfToken() {
  return document.cookie.split('; ')
    .find(c => c.startsWith('XSRF-TOKEN='))?.split('=')[1];
}

await fetch('/app-api/orders', {
  method: 'POST',
  credentials: 'same-origin',                 // send the session cookie
  headers: {
    'Content-Type': 'application/json',
    'X-XSRF-TOKEN': decodeURIComponent(xsrfToken())
  },
  body: JSON.stringify({ productId: 2, quantity: 1 })
});
```

A missing or wrong `X-XSRF-TOKEN` then gets `403` from `CsrfFilter`.
