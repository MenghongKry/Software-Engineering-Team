# Lab-06 notes

Fill this file in while you work. The grader reads it.

## Bugs found in `src/main` (Tasks 1 to 5)

Do not fix them yet: write down the class, what you expected and what happened. The challenge is where you fix bugs.

- `ProductService.restock` (#101): stock 5, delta −6. Expected `InsufficientStockException` and stock 5;
  happened: no exception, stock −1. The check `stock + delta + 1 < 0` lets one unit too many through.
- `ProductService.search` (#102): `search("keyboard ")`. Expected the keyboard (the Javadoc says spaces around the
  text do not matter); happened: empty list, because the text is passed to the repository untrimmed.
- `PricingService.discounted` (#103): 33 % off 1.50. Expected 1.01 (half-up, like `Money.percentOff` and the
  Javadoc); happened: 1.00, because it rounds `HALF_EVEN`.

All three were fixed in the challenge, test first (see `README-Challenge.md`).

## Task 3: the strict-stubs failure

Paste the `UnnecessaryStubbingException` message here, then say how you fixed the test.

```
While running `ProductServiceTest`, Mockito's strict stubs failed the test
`getThrowsWhenProductDoesNotExist`, even though its assertions passed:

```text
org.mockito.exceptions.misusing.UnnecessaryStubbingException:
Unnecessary stubbings detected.
Clean & maintainable test code requires zero unnecessary code.
Following stubbings are unnecessary (click to navigate to relevant line of code):
  1. -> at edu.itc.shop.service.ProductServiceTest.getThrowsWhenProductDoesNotExist(ProductServiceTest.java:93)
Please remove unnecessary stubbings or use 'lenient' strictness.
```

The stub `when(repo.findById(42L)).thenReturn(Optional.empty())` was never used.
A Mockito mock already returns `Optional.empty()` by default, so the stub added nothing.

Fix: I removed the stub. The test now passes without it. I only used `lenient()`
once, in `restockAddsToTheStock`, because `restock` may save through JPA dirty
checking, so the `save` stub is optional there.
```

## Task 4: how long do the tests take?

| Test class | Kind | Time |
|------------|------|------|
| MoneyTest | unit | 0.02 s |
| ProductControllerTest | web slice | 2.09 s |
| ProductRepositoryTest | JPA slice | 0.11 s |
| ProductQueryTest | JPA slice with @Sql | 1.34 s |
| JwtFilterTest | web slice with security | 0.23 s |

The unit test finishes in hundredths of a second; the slice tests start a Spring
context (web slice, JPA slice), so they take roughly 1–2 seconds for the first test
of a new context. `ProductQueryTest` pays for its own context because `@Sql` changes
the context cache key; `ProductRepositoryTest` reuses the JPA context and is fast.

## Task 5: coverage

Line coverage of the whole project: **89.6 %** (242 of 270 lines, `./mvnw verify`, JaCoCo 0.8.14; `ShopApplication`
and `dto/*` excluded). The 80 % gate passes. After the challenge's extra tests: 91.5 %.

The three classes with the lowest coverage:

1. `web.ProductPageController` — 33.3 %: no Task 1–5 test opens the HTML page; only the challenge's e2e test does,
   and it is excluded from the default build.
2. `web.ApiExceptionHandler` — 75.0 %: the 409 (duplicate SKU, insufficient stock) and 503 (price API down)
   handlers are never reached through HTTP.
3. `domain.Percent` — 80.0 %: no test builds a percentage outside 0..100.

## Challenge

- Regression suite: 3 tests, red before the fixes (2 failures, 1 error), green after.
- Contract: `pacts/shop-price-api.json`, only `amount` and `currency`, regex matchers.
- E2E: `./mvnw test -Dgroups=e2e`, 1 test green in headless Chromium.
- PIT: 62/68 killed (91 %) before, 68/68 (100 %) after; analysis in `MUTATION.md`.

## Other observations

- `ProductRepositoryPostgresIT` takes about 8 s (container start); `ProductApiIT` about 4 s (whole application on
  Tomcat). The unit tests together take well under a second.
- The 50 % off 0.01 case in `PricingRulesParamTest` stopped exercising the 0.01 floor after fix #103: PIT found it,
  line coverage did not (`MUTATION.md`, mutants 5 and 6).
- Testcontainers 2 moved `PostgreSQLContainer` to `org.testcontainers.postgresql`; the old package is deprecated.
- GitHub only reads workflows at the repository root, so `ci.yml` is in `Software-Engineering-Team/.github/workflows/`
  and runs inside the Lab06 folder.
