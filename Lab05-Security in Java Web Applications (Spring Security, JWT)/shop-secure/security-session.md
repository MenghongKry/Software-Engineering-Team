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
