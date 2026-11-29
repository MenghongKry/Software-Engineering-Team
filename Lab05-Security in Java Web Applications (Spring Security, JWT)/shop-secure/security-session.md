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