# Task 5 — Integration tests, coverage gate and CI

This document explains the Task 5 tests and build changes: a full-stack test on a random
port, the repository on real PostgreSQL in Docker, the external price API behind
`MockRestServiceServer`, the JaCoCo 80 % gate and the GitHub Actions workflow.

## The test pyramid, completed

| Level | Tasks | Starts | Speed |
|-------|-------|--------|-------|
| unit | 1–3 | nothing | milliseconds |
| slice | 4, `PriceClientTest` | one Spring layer | ~1 s per context |
| integration (`*IT`) | 5 | the whole application, or a real database | seconds |

Unit and slice tests (`*Test`) run in `./mvnw test` with **Surefire**. Integration tests
(`*IT`) run in `./mvnw verify` with **Failsafe**: Failsafe runs them in the
`integration-test` phase and fails the build only in its `verify` goal, so reports are
always written first.

## Files added or changed

```text
pom.xml                                         Surefire @{argLine}, Failsafe, JaCoCo 0.8.14 + 80 % gate
../../.github/workflows/ci.yml                  GitHub Actions (at the root of the team repository)

src/test/java/edu/itc/shop/
├── web/ProductApiIT.java                       @SpringBootTest(RANDOM_PORT) + TestRestTemplate + real JWT
├── repository/ProductRepositoryPostgresIT.java @DataJpaTest + Testcontainers PostgreSQL 17
└── service/PriceClientTest.java                @RestClientTest + MockRestServiceServer
```

## 1. `ProductApiIT` — the whole application over real HTTP

```java
@SpringBootTest(webEnvironment = RANDOM_PORT)
@AutoConfigureTestRestTemplate      // Boot 4: without it there is no TestRestTemplate bean
@ActiveProfiles("test")             // H2 in memory
class ProductApiIT {
    @Autowired TestRestTemplate rest;
    @Autowired JwtService jwt;
    @MockitoBean PriceClient prices;   // the only fake: the external price API
}
```

- Tomcat starts on a free port. `TestRestTemplate` already knows that port, so the tests
  write `/api/products` and nothing else.
- The token is a **real** JWT from the real `JwtService`, so the real `JwtFilter` and
  `SecurityConfig` check it.

| Test | What it proves |
|------|----------------|
| `createThenReadBack` | admin `POST /api/products` → `201`, a `Location` header `/api/products/{id}`; `GET` that location → `200`, same name, price 4990 from the stubbed price API |
| `unknownProductIs404` | `GET /api/products/999` → `404`, `application/problem+json`, `detail` = `Product 999 not found` |

## 2. `ProductRepositoryPostgresIT` — real PostgreSQL in Docker

```java
@DataJpaTest
@Testcontainers(disabledWithoutDocker = true)
class ProductRepositoryPostgresIT {
    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");
}
```

- `@Container` on a `static` field: one container for the whole class, started before
  the first test and stopped after the last.
- `@ServiceConnection` gives Spring the container's JDBC URL, user and password. There
  are **no datasource properties** in the test, and the class does not use the `test`
  profile (that would point at H2).
- `@DataJpaTest` does not replace a datasource that comes from a service connection, so
  the tests really run on PostgreSQL.
- Testcontainers 2 moved the class: the import is
  `org.testcontainers.postgresql.PostgreSQLContainer` (the old
  `org.testcontainers.containers.PostgreSQLContainer` is deprecated).

| Test | What it proves |
|------|----------------|
| `derivedQueryRunsOnRealPostgres` | `findByNameContainingIgnoreCase("KEYBOARD")` → `["KB-01"]` on PostgreSQL |
| `nativeIlikeQueryRunsOnPostgres` | the native query `searchByPattern` with `ILIKE`: `%KEY%` finds both keyboards sorted by name, `usb-_ cable` matches one character with `_` |

**Fallback without Docker.** `disabledWithoutDocker = true` reports the class as
*skipped*, not failed, so the build stays green on a laptop without Docker:

```text
[WARNING] Tests run: 2, Failures: 0, Errors: 0, Skipped: 2 -- in ProductRepository on PostgreSQL
```

## 3. `PriceClientTest` — the external API without a network

```java
@RestClientTest(PriceClient.class)
@TestPropertySource(properties = "shop.price-api.base-url=")   // relative URLs hit the mock server
class PriceClientTest {
    @Autowired PriceClient client;
    @Autowired MockRestServiceServer server;
}
```

`MockRestServiceServer` is plugged into the `RestClient.Builder` that `PriceClient`
receives. Each test declares the request it expects and the answer to give; every test
ends with `server.verify()`, which fails if an expected request was never sent.

| Test | What it proves |
|------|----------------|
| `parsesThePrice` | `GET /prices/KB-01` with `Accept: application/json`; `{"amount":"49.90","currency":"EUR"}` → `Money.of("49.90")` |
| `parsesANumberAmount` | the amount may also be a JSON number (`19.9` → 19.90) |
| `serverErrorBecomesPriceUnavailable` | `withServerError()` (500) → `PriceUnavailableException("The price API answered 500 for KB-01")` |
| `connectionFailureBecomesPriceUnavailable` | an `IOException` (API unreachable) → `PriceUnavailableException` |

**The wrong-path experiment** (done once, then removed, as the lab asks): with
`server.expect(requestTo("/price/KB-01"))` (missing `s`) the test fails immediately with
`java.lang.AssertionError: Request URI expected:</price/KB-01> but was:</prices/KB-01>` —
proof that the mock server really checks the URL.

## 4. JaCoCo coverage gate

`pom.xml` now has:

- Surefire and Failsafe with `<argLine>@{argLine}</argLine>`: the `@{...}` form is filled in
  late, after `jacoco:prepare-agent` has put the JaCoCo agent into `argLine`, so unit
  **and** integration tests are measured.
- `jacoco-maven-plugin` 0.8.14: `prepare-agent`, `report` (phase `verify`) and `check`
  with a `BUNDLE` rule `LINE COVEREDRATIO >= 0.80`. `ShopApplication` and `**/dto/*` are
  excluded (start-up code and plain records).

Result of `./mvnw verify` at the end of Task 5 (`target/site/jacoco/index.html`):

| | Line coverage |
|--|--|
| **whole project** | **89.6 %** (242 of 270 lines) — gate passes |
| `ProductPageController` (lowest) | 33.3 % — only the challenge's e2e test opens the HTML page |
| `ApiExceptionHandler` | 75.0 % — 409 and 503 handlers are not called by any test |
| `Percent` | 80.0 % — the "outside 0..100" exception is never triggered |

No exclusions were added to reach the gate. After the challenge's extra tests the total
is 91.5 %.

## 5. GitHub Actions

The Lab06 project lives in a sub-folder of the team repository, and GitHub only reads
workflows from `.github/workflows/` at the **repository root**. So the workflow is
`Software-Engineering-Team/.github/workflows/ci.yml`, and every step runs inside the
Lab06 folder (`defaults.run.working-directory`).

- Triggers: `push` and `pull_request` when something under the Lab06 `shop` folder (or the
  workflow) changes, plus a manual "Run workflow" button.
- `ubuntu-latest`, `actions/checkout@v5`, `actions/setup-java@v5` (Temurin 25, Maven cache).
- `chmod +x mvnw`, then `./mvnw -B --no-transfer-progress verify`.
- `target/surefire-reports`, `target/failsafe-reports` and `target/site/jacoco` are
  uploaded as the artifact `reports` with `if: always()`, so they exist even when a test
  fails.
- GitHub's runners have Docker, so `ProductRepositoryPostgresIT` really runs there.

After pushing, open **Actions → CI**, open the green run and paste its URL into the
"CI status" line of `README.md`.

## Running

```bash
./mvnw test       # unit and slice tests only (Surefire)
./mvnw verify     # + *IT with Failsafe, JaCoCo report and the 80 % gate
```

Expected output (with Docker running):

```text
[INFO] Tests run: 269, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running edu.itc.shop.repository.ProductRepositoryPostgresIT
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0 -- in ProductRepository on PostgreSQL
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0 -- in Product API over real HTTP
[INFO] --- jacoco:0.8.14:check (coverage-gate) @ shop ---
[INFO] All coverage checks have been met.
[INFO] BUILD SUCCESS
```

Without Docker the same command is green too, with `Skipped: 2` for the PostgreSQL IT.
Both runs were checked.

## Acceptance checklist mapping

| Checklist item | Where it is satisfied |
|----------------|------------------------|
| `ProductApiIT` runs on a random port with `TestRestTemplate`, covers the 201 + Location + GET round trip and a 404 problem detail; `*IT` classes run under Failsafe | `ProductApiIT`; `maven-failsafe-plugin` in `pom.xml` |
| `ProductRepositoryPostgresIT` uses `@Testcontainers`, `@Container`, `@ServiceConnection`, no datasource properties, and is skipped (not failed) without Docker | `ProductRepositoryPostgresIT` |
| `PriceClientTest` uses `@RestClientTest` and `MockRestServiceServer` with `server.verify()` and an error-mapping case | `PriceClientTest` — 500 and connection failure |
| JaCoCo check enforces 80 % lines and passes; the GitHub Actions run is green and linked from `README.md` | `coverage-gate` execution (89.6 %); `.github/workflows/ci.yml` — link the run after pushing |
