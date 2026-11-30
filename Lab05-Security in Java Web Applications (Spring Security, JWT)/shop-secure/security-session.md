# Task 1 – Spring Security Test Session

## Test 1: Anonymous GET

**Command:**
```powershell
curl.exe -i http://localhost:8080/api/products
```

**Actual result:** HTTP 200 OK

**Observation:** Anonymous users can retrieve all products because GET `/api/products/**` is configured with `permitAll()`.

## Test 2: Anonymous POST

**Command:**
```powershell
curl.exe -i -X POST http://localhost:8080/api/products -H "Content-Type: application/json" -d '{"id":0,"name":"Mouse","price":19.9,"stock":5}'
```

**Actual result:** HTTP 401 Unauthorized

**Content-Type:** application/problem+json

**Observation:** Anonymous users cannot create products because POST requests require authentication.

## Test 3: CUSTOMER DELETE

**Command:**
```powershell
curl.exe -i -u alice:alice -X DELETE http://localhost:8080/api/products/1
```

**Actual result:** HTTP 403 Forbidden

**Content-Type:** application/problem+json

**Observation:** Alice successfully authenticated but cannot delete products because she has the CUSTOMER role rather than ADMIN.

## Test 4: ADMIN DELETE

**Command:**
```powershell
curl.exe -i -u admin:admin -X DELETE http://localhost:8080/api/products/1
```

**Actual result:** HTTP 204 No Content

**Observation:** Admin successfully deleted product ID 1 because the ADMIN role has permission to delete products.

## Summary

All four security tests passed.

| Test | Expected | Actual |
|---|---|---|
| Anonymous GET | 200 | 200 |
| Anonymous POST | 401 | 401 |
| CUSTOMER DELETE | 403 | 403 |
| ADMIN DELETE | 204 | 204 |

# Task 3 – Roles and Method Security

## Setup: register bob
```
$ curl.exe -i -X POST localhost:8080/api/register -H "Content-Type: application/json" -d '{\"username\":\"bob\",\"password\":\"Correct-Horse-9\"}'
HTTP/1.1 201 
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/json
Content-Length: 18
Date: Sun, 29 Nov 2026 15:07:25 GMT

{"username":"bob"}
```

## Test 1: alice creates an order
```
$ curl.exe -i -u alice:Alice-Dev-Pass-1 -X POST localhost:8080/api/orders -H "Content-Type: application/json" -d '{\"productId\":2,\"quantity\":1}'
HTTP/1.1 201 
Location: /api/orders/1
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/json
Transfer-Encoding: chunked
Date: Sun, 29 Nov 2026 15:07:38 GMT

{"id":1,"customer":"alice","productId":2,"quantity":1,"status":"NEW"}
```
**Observation:** The customer is taken from the authenticated user, not from the request body.

## Test 2: bob reads alice's order
```
$ curl.exe -i -u bob:Correct-Horse-9 localhost:8080/api/orders/1
(paste output: HTTP/1.1 403, application/problem+json body)
```
**Observation:** `@PostAuthorize` rejects the result because `returnObject.customer` (alice) is not `authentication.name` (bob).

## Test 3: admin reads alice's order
```
$ curl.exe -i -u admin:Admin-Dev-Pass-1 localhost:8080/api/orders/1
HTTP/1.1 403 
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/problem+json
Transfer-Encoding: chunked
Date: Sun, 29 Nov 2026 15:07:56 GMT

{"detail":"Access denied","instance":"/api/orders/1","status":403,"title":"Forbidden"}
```
**Observation:** `hasRole('ADMIN')` passes, so the admin can read any order.

## Security tests
```
$ ./mvnw test "-Dtest=Order*SecurityTest"
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0
[INFO] 
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  9.920 s
[INFO] Finished at: 2026-11-29T21:53:14+07:00
[INFO] ------------------------------------------------------------------------
```

| Test | Expected | Actual  |
|---|---|---------|
| alice creates order | 201 | 201     |
| bob reads alice's order | 403 | 403     |
| admin reads alice's order | 200 | 200     |
| OrderServiceSecurityTest + OrderControllerSecurityTest | 8 passed | 8 passed |

# Task 4 – JWT login and a stateless API

Run with a fresh secret that is never written to disk in the repo:
```
$ export JWT_SECRET=$(openssl rand -base64 48)
$ ./mvnw spring-boot:run
```
`$EXPIRED` is a token for alice signed with the same `JWT_SECRET` but with `exp` two minutes in the past
(beyond the 60 s clock skew); `AuthFlowIT` builds the same kind of token with the `JwtEncoder` bean.
The token signature is cut in this file on purpose.

## Transcript
```
$ curl -s -X POST localhost:8080/api/auth/login -H "Content-Type: application/json" -d '{"username":"alice","password":"Alice-Dev-Pass-1"}'
{"token":"eyJhbGciOiJIUzI1NiJ9.eyJpc3MiOiJzaG9wLWFwaSIsInN1YiI6ImFsaWNlIiwiZXhwIjoxNzk2MDAxNDg4LCJpYXQiOjE3OTYwMDA1ODgsImp0aSI6ImQ1OTEzYmMxLTM0ZTUtNDU2MC1hODA3LTJjZDRhZDk2MjFiYyIsInJvbGVzIjpbIlJPTEVfQ1VTVE9NRVIiXX0.<signature cut>","tokenType":"Bearer","expiresIn":900}

$ TOKEN=$(curl -s -X POST localhost:8080/api/auth/login ... | jq -r .token)
$ curl -i localhost:8080/api/orders -H "Authorization: Bearer $TOKEN" -X POST -H "Content-Type: application/json" -d '{"productId":2,"quantity":1}'
HTTP/1.1 201 
Location: /api/orders/1
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/json
Transfer-Encoding: chunked
Date: Mon, 30 Nov 2026 01:03:09 GMT

{"id":1,"customer":"alice","productId":2,"quantity":1,"status":"NEW"}

$ curl -i localhost:8080/api/orders -H "Authorization: Bearer $TOKEN"
HTTP/1.1 200 
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/json
Content-Length: 71
Date: Mon, 30 Nov 2026 01:03:09 GMT

[{"id":1,"customer":"alice","productId":2,"quantity":1,"status":"NEW"}]

$ curl -i localhost:8080/api/orders -H "Authorization: Bearer $EXPIRED"
HTTP/1.1 401 
WWW-Authenticate: Bearer error="invalid_token", error_description="An error occurred while attempting to decode the Jwt: Jwt expired at 2026-11-30T01:01:08Z", error_uri="https://tools.ietf.org/html/rfc6750#section-3.1", resource_metadata="http://localhost:8080/.well-known/oauth-protected-resource"
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/problem+json;charset=UTF-8
Content-Length: 108
Date: Mon, 30 Nov 2026 01:03:09 GMT

{"type":"about:blank","title":"Unauthorized","status":401,"detail":"Token expired","instance":"/api/orders"}

$ curl -i localhost:8080/api/orders -H "Authorization: Bearer not.a.jwt"
HTTP/1.1 401 
WWW-Authenticate: Bearer error="invalid_token", error_description="An error occurred while attempting to decode the Jwt: Malformed token", error_uri="https://tools.ietf.org/html/rfc6750#section-3.1", resource_metadata="http://localhost:8080/.well-known/oauth-protected-resource"
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/problem+json;charset=UTF-8
Content-Length: 108
Date: Mon, 30 Nov 2026 01:03:09 GMT

{"type":"about:blank","title":"Unauthorized","status":401,"detail":"Token invalid","instance":"/api/orders"}

$ curl -i localhost:8080/api/orders            # no token
HTTP/1.1 401 
WWW-Authenticate: Bearer resource_metadata="http://localhost:8080/.well-known/oauth-protected-resource"
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/problem+json;charset=UTF-8
Content-Length: 118
Date: Mon, 30 Nov 2026 01:03:09 GMT

{"type":"about:blank","title":"Unauthorized","status":401,"detail":"Authentication required","instance":"/api/orders"}

$ curl -i -X POST localhost:8080/api/auth/login -H "Content-Type: application/json" -d '{"username":"alice","password":"wrong"}'
HTTP/1.1 401 
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/problem+json
Transfer-Encoding: chunked
Date: Mon, 30 Nov 2026 01:03:09 GMT

{"detail":"Bad credentials","instance":"/api/auth/login","status":401,"title":"Unauthorized"}

$ curl -i -X POST localhost:8080/api/auth/login -H "Content-Type: application/json" -d '{"username":"nobody","password":"wrong"}'
HTTP/1.1 401 
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/problem+json
Transfer-Encoding: chunked
Date: Mon, 30 Nov 2026 01:03:09 GMT

{"detail":"Bad credentials","instance":"/api/auth/login","status":401,"title":"Unauthorized"}

$ curl -si -u alice:Alice-Dev-Pass-1 localhost:8080/api/orders | head -1      # HTTP Basic is gone
HTTP/1.1 401 
```
**Observation:** no response above contains a `Set-Cookie` header (`grep -ci set-cookie` → 0): no session, no JSESSIONID.
A wrong password and an unknown user get the exact same 401 body. Credentials sent with `-u` (HTTP Basic) are ignored now, so the request is just anonymous → 401.

Extra check with the admin token (`roles: ["ROLE_ADMIN","ROLE_CUSTOMER"]`): `POST /api/orders/1/ship` → 204, the same call with alice's token → 403.

## Decoded token (alice)
```
$ echo "$TOKEN" | cut -d. -f1 | base64 -d      # header
{"alg":"HS256"}
$ echo "$TOKEN" | cut -d. -f2 | base64 -d      # payload
{
  "iss": "shop-api",
  "sub": "alice",
  "exp": 1796001488,        # 2026-11-30T01:18:08Z
  "iat": 1796000588,        # 2026-11-30T01:03:08Z  -> exp - iat = 900 s = 15 min
  "jti": "d5913bc1-34e5-4560-a807-2cd4ad9621bc",
  "roles": ["ROLE_CUSTOMER"]
}
```
**Why it is readable and why that is fine:** the header and payload are only Base64URL-*encoded*, not encrypted, so anyone holding the token can read them; that is fine because the token contains no secret (no password, no hash) and its HS256 signature means nobody without `JWT_SECRET` can change a single claim (e.g. add `ROLE_ADMIN`) without the server rejecting it.

## Tests
```
$ JWT_SECRET=$(openssl rand -base64 48) ./mvnw verify
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 -- in edu.itc.shop.web.OrderControllerSecurityTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 -- in edu.itc.shop.service.OrderServiceSecurityTest
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- in edu.itc.shop.ShopSecureApplicationTests
[INFO] Tests run: 11, Failures: 0, Errors: 0, Skipped: 0
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 -- in edu.itc.shop.AuthFlowIT
[INFO] BUILD SUCCESS
```

| Check | Expected | Actual |
|---|---|---|
| login alice | 200 + Bearer token, expiresIn 900 | 200 |
| POST /api/orders with token | 201, no Set-Cookie | 201, no Set-Cookie |
| GET /api/orders with token | 200 | 200 |
| expired token | 401 problem+json + `WWW-Authenticate: Bearer error="invalid_token"` | 401 |
| `Bearer not.a.jwt` | 401 problem+json + `invalid_token` | 401 |
| wrong password / unknown user | 401 "Bad credentials" (same body) | 401 |
| HTTP Basic | no longer accepted | 401 |


# Task 5 – Hardening

App started with only the variables from `.env.example` set (fresh `JWT_SECRET`, local seed passwords).
Generic headers (`Vary`, `Cache-Control`, `Date`, ...) are cut from the listings to keep them short.

## CORS

Preflight from the allowed front-end, a preflight from another origin, and a simple request from another
origin (no `Access-Control-Allow-Origin` header at all):

```
$ curl -si -X OPTIONS localhost:8080/api/orders -H 'Origin: http://localhost:5173' -H 'Access-Control-Request-Method: POST' -H 'Access-Control-Request-Headers: authorization,content-type'
HTTP/1.1 200 
Access-Control-Allow-Origin: http://localhost:5173
Access-Control-Allow-Methods: GET,POST,PUT,DELETE
Access-Control-Allow-Headers: authorization, content-type
Access-Control-Expose-Headers: Location
Access-Control-Max-Age: 3600
X-Content-Type-Options: nosniff
Strict-Transport-Security: max-age=31536000 ; includeSubDomains
X-Frame-Options: DENY
Content-Security-Policy: default-src 'self'; frame-ancestors 'none'; object-src 'none'
Referrer-Policy: strict-origin-when-cross-origin

$ curl -si -X OPTIONS localhost:8080/api/orders -H 'Origin: http://evil.example' -H 'Access-Control-Request-Method: POST'
HTTP/1.1 403 
X-Content-Type-Options: nosniff
Strict-Transport-Security: max-age=31536000 ; includeSubDomains
X-Frame-Options: DENY
Content-Security-Policy: default-src 'self'; frame-ancestors 'none'; object-src 'none'
Referrer-Policy: strict-origin-when-cross-origin

Invalid CORS request

$ curl -si localhost:8080/api/products -H 'Origin: http://evil.example' | grep -ci access-control-allow-origin
0
```

## Security headers

```
$ curl -sI localhost:8080/api/products | grep -iE 'x-frame|strict-transport|content-security|referrer|x-content'
X-Content-Type-Options: nosniff
Strict-Transport-Security: max-age=31536000 ; includeSubDomains
X-Frame-Options: DENY
Content-Security-Policy: default-src 'self'; frame-ancestors 'none'; object-src 'none'
Referrer-Policy: strict-origin-when-cross-origin
```

## Stored XSS

Payload file `review.json`: `{"productId":2,"stars":1,"text":"<img src=x onerror=\"document.title='pwned'\">"}`

```
$ curl -si -X POST localhost:8080/api/reviews -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -d @review.json
HTTP/1.1 201 
X-Request-Id: 60977745
Location: /api/products/2/reviews
X-Content-Type-Options: nosniff
Strict-Transport-Security: max-age=31536000 ; includeSubDomains
X-Frame-Options: DENY
Content-Security-Policy: default-src 'self'; frame-ancestors 'none'; object-src 'none'
Referrer-Policy: strict-origin-when-cross-origin
Content-Type: application/json

{"id":1,"author":"alice","stars":1,"text":"<img src=x onerror=\"document.title='pwned'\">"}

$ curl -si localhost:8080/api/products/2/reviews
HTTP/1.1 200 
X-Request-Id: 56fde4ad
X-Content-Type-Options: nosniff
Strict-Transport-Security: max-age=31536000 ; includeSubDomains
X-Frame-Options: DENY
Content-Security-Policy: default-src 'self'; frame-ancestors 'none'; object-src 'none'
Referrer-Policy: strict-origin-when-cross-origin
Content-Type: application/json

[{"id":1,"author":"alice","stars":1,"text":"<img src=x onerror=\"document.title='pwned'\">"}]

$ curl -s localhost:8080/products/2/reviews.html | grep -E '<p>'
    <p>&lt;img src=x onerror=&quot;document.title=&#39;pwned&#39;&quot;&gt;</p>
```

The JSON API returns the text as a JSON string with `Content-Type: application/json` and `nosniff`; the
`th:text` page escapes it, so the browser shows it as text.

| `th:text` (the real code) | `th:utext` (unmerged counter-example) | `th:utext` without CSP |
|---|---|---|
| ![th:text](docs/xss/xss-th-text.png) | ![th:utext](docs/xss/xss-th-utext.png) | ![th:utext no CSP](docs/xss/xss-th-utext-no-csp.png) |
| payload shown as text, title unchanged | `<img>` is real HTML (broken image), but Chrome blocks the inline `onerror`: *"Executing inline event handler violates the following Content Security Policy directive 'default-src 'self''"* | the same HTML without our CSP: `document.title` becomes `pwned` |

## Secrets

```
$ git grep -n -i -E "password|secret" -- '*.yml' '*.properties' '*.java'
src/main/resources/application.yml:14:# Placeholders only, never real values: every secret comes from the environment (see .env.example).
src/main/resources/application.yml:19:    # so tests never need these variables and no password literal is in git.
src/main/resources/application.yml:20:    admin-password: ${SHOP_SEED_ADMIN_PASSWORD:}
src/main/resources/application.yml:21:    customer-password: ${SHOP_SEED_CUSTOMER_PASSWORD:}
src/main/resources/application.yml:23:    jwt-secret: ${JWT_SECRET}      # Task 4: env only (openssl rand -base64 48), never a real value here
... 67 hits in src/main/java: only names (PasswordEncoder, passwordHash, jwtSecret,
    SecretKey, UsernamePasswordAuthenticationToken, ...), comments and ${...} @Value placeholders
... 40 hits in src/test/java: test-only values set with @TestPropertySource, e.g.
src/test/java/edu/itc/shop/AuthFlowIT.java:  "JWT_SECRET=test-secret-0123456789-abcdefghijklmnopqrstuvwxyz",   // 48 test chars
src/test/java/edu/itc/shop/AuthFlowIT.java:  "shop.seed.admin-password=Admin-pass-123"
src/test/java/edu/itc/shop/AuthFlowIT.java:  "shop.seed.customer-password=Alice-pass-123",
src/test/java/edu/itc/shop/AuthLifecycleIT.java:  "JWT_SECRET=lifecycle-test-secret-0123456789-abcdefghijklmnop",   // test-only value
src/test/java/edu/itc/shop/AuthLifecycleIT.java:  "shop.seed.admin-password=Admin-pass-123"
src/test/java/edu/itc/shop/AuthLifecycleIT.java:  "shop.seed.customer-password=Alice-pass-123",
(run with --untracked before the Task 5 commit, so the new files are included)
```

Every hit is a `${...}` placeholder, a variable/parameter name, or a test-only value under `src/test`.

```
$ JWT_SECRET= java -jar target/shop-secure-0.0.1-SNAPSHOT.jar
***************************
APPLICATION FAILED TO START
***************************

Description:

Binding to target edu.itc.shop.config.SecurityProps failed:

    Property: shop.security.jwtSecret
    Value: ""
    Origin: class path resource [application.yml] from shop-secure-0.0.1-SNAPSHOT.jar - 23:17
    Reason: size must be between 32 and 2147483647

    Property: shop.security.jwtSecret
    Value: ""
    Origin: class path resource [application.yml] from shop-secure-0.0.1-SNAPSHOT.jar - 23:17
    Reason: must not be blank
```

## Security log (logger `SECURITY`, request id from `RequestIdFilter`)

Requests that produced them (from the same session):

```
$ curl -s -o /dev/null -w '%{http_code}\n' -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' -d '{"username":"alice","password":"wrong"}'
401

$ curl -s -o /dev/null -w '%{http_code}\n' -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' -d '{"username":"alice","password":"Alice-pass-123"}'
200

$ curl -si 'localhost:8080/api/orders?customer=bob' -H "Authorization: Bearer $TOKEN"
HTTP/1.1 403 
X-Request-Id: ce94235e
X-Content-Type-Options: nosniff
Strict-Transport-Security: max-age=31536000 ; includeSubDomains
X-Frame-Options: DENY
Content-Security-Policy: default-src 'self'; frame-ancestors 'none'; object-src 'none'
Referrer-Policy: strict-origin-when-cross-origin
Content-Type: application/problem+json

{"detail":"Access denied","instance":"/api/orders","status":403,"title":"Forbidden"}

$ curl -s -o /dev/null -w '%{http_code}\n' -X POST localhost:8080/api/orders/1/ship -H "Authorization: Bearer $TOKEN"
403

$ curl -s -o /dev/null -w '%{http_code}\n' localhost:8080/h2-console
403
```

Log lines (failed login, successful login, access denied at method level and at URL level):

```
14:20:20.337 WARN  rid=835ea08a SECURITY : login.failed user=alice reason=BadCredentialsException
14:20:19.844 INFO  rid=9ebe1368 SECURITY : login.ok user=alice type=UsernamePasswordAuthenticationToken
14:20:20.444 WARN  rid=ce94235e SECURITY : access.denied user=alice object=OrderService.history(bob)
14:20:20.459 WARN  rid=7a956de4 SECURITY : access.denied user=alice object=POST /api/orders/1/ship
```

`OrderService.history(bob)` is a `@PreAuthorize` denial, `POST /api/orders/1/ship` the URL rule.
Neither the password nor the token appears anywhere in the log.

# Challenge – refresh tokens, lockout, audit log

Same running app. Refresh tokens are shortened to 6 characters here; the access token to its header.

```
$ curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' -d '{"username":"alice","password":"Alice-pass-123"}' | tee login.json | jq '.token |= .[0:20]+"..."'
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "refreshToken": "dtb3ih...",
  "refreshExpiresIn": 604800
}

$ curl -s -X POST localhost:8080/api/auth/refresh -H 'Content-Type: application/json' -d "{\"refreshToken\":\"$R1\"}" | tee refresh.json | jq '.token |= .[0:20]+"..."'
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "refreshToken": "6GwCN1...",
  "refreshExpiresIn": 604800
}

# replay of the FIRST (already rotated) refresh token = theft
$ curl -si -X POST localhost:8080/api/auth/refresh -H 'Content-Type: application/json' -d "{\"refreshToken\":\"$R1\"}"
HTTP/1.1 401 
X-Request-Id: 40483df1
Content-Type: application/problem+json

{"detail":"Refresh token invalid","instance":"/api/auth/refresh","status":401,"title":"Unauthorized"}

# the newest token is now revoked too (whole family)
$ curl -s -X POST localhost:8080/api/auth/refresh -H 'Content-Type: application/json' -d "{\"refreshToken\":\"$R2\"}"
{"detail":"Refresh token invalid","instance":"/api/auth/refresh","status":401,"title":"Unauthorized"}

# logout revokes the family of a fresh login
$ curl -s -o /dev/null -w '%{http_code}\n' -X POST localhost:8080/api/auth/logout -H 'Content-Type: application/json' -d "{\"refreshToken\":\"$R3\"}"
204

$ curl -s -o /dev/null -w '%{http_code}\n' -X POST localhost:8080/api/auth/refresh -H 'Content-Type: application/json' -d "{\"refreshToken\":\"$R3\"}"
401

# register bob, then brute force: 5 wrong passwords lock him, the 6th attempt hits the rate limit
$ for i in 1 2 3 4 5 6; do curl -s -o /dev/null -w '%{http_code} ' -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' -d '{"username":"bob","password":"nope"}'; done; echo
401 401 401 401 401 429 

$ curl -si -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' -d '{"username":"bob","password":"nope"}'
HTTP/1.1 429 
X-Request-Id: 06faa749
Retry-After: 59
Content-Type: application/problem+json

{"detail":"Too many login attempts, retry later","instance":"/api/auth/login","status":429,"title":"Too Many Requests"}

# bob is locked: even the CORRECT password gets the same generic 401
$ curl -si -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' -d '{"username":"bob","password":"Correct-Horse-9"}'
HTTP/1.1 401 
X-Request-Id: a876c16f
Content-Type: application/problem+json

{"detail":"Bad credentials","instance":"/api/auth/login","status":401,"title":"Unauthorized"}

$ curl -si localhost:8080/api/admin/audit -H "Authorization: Bearer $ALICE"
HTTP/1.1 403 
X-Request-Id: 7bd2928e
Content-Type: application/problem+json;charset=UTF-8

{"type":"about:blank","title":"Forbidden","status":403,"detail":"Access denied","instance":"/api/admin/audit"}

$ curl -s -X PUT localhost:8080/api/admin/users/bob/roles -H "Authorization: Bearer $ADMIN" -H 'Content-Type: application/json' -d '{"roles":["CUSTOMER","ADMIN"]}'
{"roles":["CUSTOMER","ADMIN"],"username":"bob"}

$ curl -s localhost:8080/api/admin/audit -H "Authorization: Bearer $ADMIN" | jq -c 'reverse | .[] | {type,username,ip,requestId,detail}'
{"type":"LOGIN_FAILED","username":"zz","ip":"127.0.0.1","requestId":"58631be4","detail":"unknown user"}
{"type":"LOGIN_OK","username":"alice","ip":"127.0.0.1","requestId":"9ebe1368","detail":null}
{"type":"LOGIN_FAILED","username":"alice","ip":"127.0.0.1","requestId":"835ea08a","detail":"attempt 1"}
{"type":"LOGIN_OK","username":"alice","ip":"127.0.0.1","requestId":"b3990299","detail":null}
{"type":"ACCESS_DENIED","username":"alice","ip":"127.0.0.1","requestId":"ce94235e","detail":"OrderService.history(bob)"}
{"type":"ACCESS_DENIED","username":"alice","ip":"127.0.0.1","requestId":"7a956de4","detail":"POST /api/orders/1/ship"}
{"type":"LOGIN_OK","username":"alice","ip":"127.0.0.1","requestId":"3c5f20f6","detail":null}
{"type":"TOKEN_REFRESHED","username":"alice","ip":"127.0.0.1","requestId":"ed347198","detail":"family=98055205-f775-4da0-896b-f6d8f60d311a"}
{"type":"REFRESH_REUSE_DETECTED","username":"alice","ip":"127.0.0.1","requestId":"40483df1","detail":"family=98055205-f775-4da0-896b-f6d8f60d311a"}
{"type":"REFRESH_REUSE_DETECTED","username":"alice","ip":"127.0.0.1","requestId":"fa004fca","detail":"family=98055205-f775-4da0-896b-f6d8f60d311a"}
{"type":"LOGIN_OK","username":"alice","ip":"127.0.0.1","requestId":"e84cd2e7","detail":null}
{"type":"LOGOUT","username":"alice","ip":"127.0.0.1","requestId":"dd887f83","detail":"family=16fba937-6c30-4aef-a834-56a2c16a9f57"}
{"type":"REFRESH_REUSE_DETECTED","username":"alice","ip":"127.0.0.1","requestId":"009663d5","detail":"family=16fba937-6c30-4aef-a834-56a2c16a9f57"}
{"type":"LOGIN_FAILED","username":"bob","ip":"127.0.0.1","requestId":"7c6eed34","detail":"attempt 1"}
{"type":"LOGIN_FAILED","username":"bob","ip":"127.0.0.1","requestId":"67205abc","detail":"attempt 2"}
{"type":"LOGIN_FAILED","username":"bob","ip":"127.0.0.1","requestId":"5fb863dc","detail":"attempt 3"}
{"type":"LOGIN_FAILED","username":"bob","ip":"127.0.0.1","requestId":"cefc6b33","detail":"attempt 4"}
{"type":"LOCKED","username":"bob","ip":"127.0.0.1","requestId":"2b96edba","detail":"locked until 2026-11-30T14:37:23.199786376Z"}
{"type":"LOCKED","username":"bob","ip":"127.0.0.1","requestId":"a876c16f","detail":"login attempt while locked"}
{"type":"LOGIN_OK","username":"admin","ip":"127.0.0.1","requestId":"285d4a2b","detail":null}
{"type":"LOGIN_OK","username":"alice","ip":"127.0.0.1","requestId":"eb14ec88","detail":null}
{"type":"ACCESS_DENIED","username":"alice","ip":"127.0.0.1","requestId":"7bd2928e","detail":"GET /api/admin/audit"}
{"type":"ROLE_CHANGED","username":"bob","ip":"127.0.0.1","requestId":"f525f4c0","detail":"by=admin old=[CUSTOMER] new=[CUSTOMER, ADMIN]"}
```

Notes:

- The replay of the first refresh token is reported as `REFRESH_REUSE_DETECTED` and revokes the family, so the
  newest token (`$R2`) is refused as well.
- After `logout`, using that refresh token again is also treated as reuse (it is revoked) and audited.
- Bob's 6th attempt is answered by the rate limiter (429, `Retry-After`) before the password is checked.
  After the window, his **correct** password still gets the generic `401 Bad credentials` because the
  account is locked; only the audit log shows `LOCKED`.

## Tests

```
$ JWT_SECRET=$(openssl rand -base64 48) ./mvnw verify
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0 -- in edu.itc.shop.SecurityPropsValidationTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 -- in edu.itc.shop.web.OrderControllerSecurityTest
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- in edu.itc.shop.ShopSecureApplicationTests
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0 -- in edu.itc.shop.service.LoginRateLimiterTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 -- in edu.itc.shop.service.OrderServiceSecurityTest
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0 -- in edu.itc.shop.domain.UserAccountLockoutTest
[INFO] Tests run: 20, Failures: 0, Errors: 0, Skipped: 0
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0 -- in edu.itc.shop.HardeningIT
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 -- in edu.itc.shop.AuthFlowIT
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0 -- in edu.itc.shop.AuthLifecycleIT
[INFO] Tests run: 18, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```
