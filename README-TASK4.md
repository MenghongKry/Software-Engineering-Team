# Task 4 — Slice tests: `@WebMvcTest`, `@DataJpaTest` and the JWT filter

This document explains how the Task 4 tests work, what each class verifies, and how
they map to the lab's acceptance checklist.

## What is a slice test?

A slice test boots only the part of the Spring application it needs, instead of the
whole application:

- `@WebMvcTest` loads the web layer (controllers, `@RestControllerAdvice`, Spring
  Security and MockMvc) but not services, repositories or JPA.
- `@DataJpaTest` loads the JPA layer (entities, Spring Data repositories, an embedded
  H2 database, `TestEntityManager`) inside a transaction that rolls back after each
  test, but not controllers or security.

Anything outside the slice is either replaced by a mock (`@MockitoBean`) or left out.

## Files added

```text
src/test/java/edu/itc/shop/
├── web/ProductControllerTest.java        @WebMvcTest + MockMvcTester
├── repository/ProductRepositoryTest.java @DataJpaTest + TestEntityManager
├── repository/ProductQueryTest.java      @DataJpaTest + @Sql fixture
└── security/JwtFilterTest.java           @WebMvcTest + real security chain

src/test/resources/fixtures/products.sql  three rows used by ProductQueryTest
```

## 1. `ProductControllerTest` — web slice

```java
@WebMvcTest(ProductController.class)
@Import(SecurityConfig.class)
class ProductControllerTest
```

- `MockMvcTester mvc` sends fake HTTP requests and exposes AssertJ assertions
  (`hasStatusOk()`, `hasContentType(...)`, `bodyJson().extractingPath(...)`).
- `@MockitoBean ProductService service` replaces the real service with a Mockito mock.
  Every test stubs only the service call it needs and asserts the mock was called (or
  not called).
- `@Import(SecurityConfig.class)` adds the real security rules to the slice: stateless
  API, `POST`/`PATCH` require `ROLE_ADMIN`, other `/api/**` requests require a user.
  Because `SecurityConfig` imports `JwtFilter`, a `@MockitoBean JwtService` is also
  declared so the filter bean can be created; with `@WithMockUser` the request already
  has an authenticated user and no token is parsed.

Tests:

| Test | What it proves |
|------|----------------|
| `listReturnsProducts` (`@WithMockUser`) | `GET /api/products` → 200, `application/json`, `$[0].name == "Mechanical Keyboard"` |
| `getUnknownProductIs404` (`@WithMockUser`) | service throws `ProductNotFoundException` → 404, `application/problem+json`, detail `"Product 999 not found"` |
| `createWithBlankNameIs400` (`@WithMockUser(roles = "ADMIN")`) | bean validation rejects a blank name → 400, problem+json, `$.errors[0].field == "name"`, service never called |
| `createAsPlainUserIs403` (`@WithMockUser`) | a non-admin `POST` → 403 problem+json, service never called |
| `listWithoutUserIs401` (no user) | a request without authentication → 401 problem+json, service never called |

## 2. `ProductRepositoryTest` — JPA slice

```java
@DataJpaTest
@ActiveProfiles("test")
class ProductRepositoryTest
```

- The `test` profile points Spring at the in-memory H2 database
  (`src/test/resources/application-test.yml`) and `create-drop` schema generation.
- `TestEntityManager` persists entities directly without going through the service.
- `em.flush()` pushes pending inserts to the database; `em.clear()` detaches the
  entities so the next repository call must actually query the database instead of
  reading the first-level cache. Without `clear()`, a wrong query could still pass.
- Each test runs in a transaction that rolls back afterwards, so tests never share
  data.

Tests:

- `findsByNameIgnoringCase` — persists a keyboard and a mouse, flushes, clears, then
  asserts `findByNameContainingIgnoreCase("KEYBOARD")` returns exactly SKU `KB-01`.
- `findsBySku` — asserts `findBySku("KB-01")` returns the keyboard and
  `findBySku("nope")` is empty.
- `rejectsDuplicateSku` — persists two products with SKU `KB-01`; `persistAndFlush`
  violates the `unique = true` constraint on `product.sku` and throws Hibernate's
  `PersistenceException`.

## 3. `ProductQueryTest` — derived query with an SQL fixture

```java
@DataJpaTest
@ActiveProfiles("test")
@Sql("/fixtures/products.sql")
class ProductQueryTest
```

- `fixtures/products.sql` inserts three products: 4990, 1990 and 790 cents.
- `@Sql` runs the script before the test inside the test transaction, and the
  transaction rolls back afterwards, so the fixture never leaks into other tests.
- The test asserts `countByPriceCentsLessThan(2000)` returns `2` (1990 and 790).

## 4. `JwtFilterTest` — JWT filter inside the real security chain

```java
@WebMvcTest(ProductController.class)
@Import({SecurityConfig.class, JwtFilter.class})
class JwtFilterTest
```

Here the real `JwtFilter` runs in the real `SecurityFilterChain`; only
`ProductService` and `JwtService` are mocked. Classic `MockMvc` is used because
`SecurityMockMvcResultMatchers.authenticated().withUsername(...)` works with it.

Tests:

- `noHeaderIs401` — `GET /api/products` without `Authorization` → 401 problem+json,
  and `JwtService` is never called (the filter skips requests with no bearer header).
- `validTokenAuthenticates` — `jwt.parse("good")` is stubbed to
  `new JwtClaims("alice", List.of("ROLE_USER"))`; the request with
  `Authorization: Bearer good` → 200 and the security context holds an authenticated
  principal named `alice`. The test also verifies `parse("good")` was called.
- `expiredTokenIs401` — `jwt.parse("old")` throws `new JwtException("expired")`; the
  filter writes 401 problem+json itself with `$.detail == "expired"` and the request
  never reaches the controller (`ProductService` has no interactions).

Note: the filter sets the response character encoding to UTF-8, so those responses
have content type `application/problem+json;charset=UTF-8`. The tests therefore use
`contentTypeCompatibleWith` / `hasContentTypeCompatibleWith` for responses written by
the filter, while controller responses are checked for exact `application/problem+json`.

## Running the tests

```bash
./mvnw test                                             # everything (unit + slice)
./mvnw test -Dtest='ProductControllerTest,ProductRepositoryTest,ProductQueryTest,JwtFilterTest'
./mvnw test -Dtest=JwtFilterTest                        # one class
```

## Acceptance checklist mapping

| Checklist item | Where it is satisfied |
|----------------|------------------------|
| `ProductControllerTest` covers 200, 404 (problem+json), 400 with field error, 403 and 401 using `MockMvcTester` and a `@MockitoBean` | `ProductControllerTest` — all five tests, `@MockitoBean ProductService` |
| `@DataJpaTest` tests use `TestEntityManager` with flush/clear, cover the derived query, `findBySku` and the unique constraint | `ProductRepositoryTest` — `findsByNameIgnoringCase`, `findsBySku`, `rejectsDuplicateSku` |
| `@Sql` fixture `products.sql` drives `ProductQueryTest`; no test depends on another test's data | `ProductQueryTest` + `fixtures/products.sql`; H2 rollback per test and fixture inserted by `@Sql` |
| `JwtFilterTest` proves 401 without token, 200 + authenticated principal with a valid token, 401 with detail for an expired one | `JwtFilterTest` — `noHeaderIs401`, `validTokenAuthenticates`, `expiredTokenIs401` |

## Timing

From the Surefire reports:

| Test class | Kind | Time |
|------------|------|------|
| `MoneyTest` | unit | ~0.02 s |
| `ProductControllerTest` | web slice | ~2.1 s |
| `ProductRepositoryTest` | JPA slice | ~0.1 s |
| `ProductQueryTest` | JPA slice with `@Sql` | ~1.3 s |
| `JwtFilterTest` | web slice with security | ~0.2 s |

Unit tests run in milliseconds. Slice tests pay for starting a Spring context, so
the first test of a new context takes about 1–2 seconds; later tests in the same
context are fast.
