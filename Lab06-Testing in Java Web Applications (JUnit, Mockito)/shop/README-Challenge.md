# Challenge — regression suite, consumer contract, e2e test, mutation testing

The shop went live: three bug reports came in, the price API team wants a contract, product
management wants proof that the product page works in a real browser, and the lead
suspects that 80 % coverage hides weak assertions. This document explains all four parts.

## Files added or changed

```text
pom.xml                                    Pact, Playwright, PIT; e2e tag excluded by default; profile "e2e"
MUTATION.md                                PIT analysis
pacts/shop-price-api.json                  the generated contract, committed

src/main/java/edu/itc/shop/service/
├── ProductService.java                    fix #101 (restock), fix #102 (search trims)
└── PricingService.java                    fix #103 (HALF_UP)

src/test/java/edu/itc/shop/
├── regression/BugReportRegressionTest.java   bug101_, bug102_, bug103_
├── contract/PriceClientPactTest.java         Pact consumer test
├── e2e/ProductPageE2E.java                   Playwright, @Tag("e2e")
├── domain/ProductTest.java                   added after the mutation analysis
└── service/ProductServiceTest.java, PricingRulesParamTest.java   assertions added after the mutation analysis
```

## 1. Regression suite (red, then green)

One test per ticket in `regression/BugReportRegressionTest`, named `bug101_...`,
`bug102_...`, `bug103_...`, each with a Javadoc that quotes the report and names the cause.

| Ticket | Report | Cause | Fix in `src/main` |
|--------|--------|-------|-------------------|
| #101 | "Restocking with a negative delta larger than the stock leaves the stock negative." | `restock` computed `stock + delta + 1` and rejected only `< 0`, so 5 − 6 passed and left −1 | reject when `stock + delta < 0`; removing all units (0) stays allowed |
| #102 | "Searching 'keyboard ' with a trailing space returns nothing, although the product exists." | `search` passed the text to the repository untrimmed | `findByNameContainingIgnoreCase(query.strip())` |
| #103 | "A 33 % discount on 10.00 shows 6.69 in the cart but 6.70 on the invoice." | `PricingService.discounted` rounded `HALF_EVEN`, `Money.percentOff` (the invoice) rounds `HALF_UP` | `RoundingMode.HALF_UP` |

Note on #103: 33 % off 10.00 is exactly 6.70, so the numbers in the ticket do not show the
difference by themselves. Half-even and half-up only differ on an exact tie with an even
digit before it: 33 % off **1.50** = 1.005 → 1.00 (half-even) vs 1.01 (half-up). The test
uses 1.50 and also asserts that the cart equals `net.percentOff(off)`, the invoice value.

**Red first.** The tests were written before the fixes:

```text
$ ./mvnw -q test -Dtest='edu.itc.shop.regression.**'      # before the fixes
[ERROR] Tests run: 3, Failures: 2, Errors: 1, Skipped: 0
bug101_restockBelowZeroIsRejectedAndStockIsUnchanged   AssertionError: Expecting code to raise a throwable.
bug102_searchIgnoresSurroundingSpaces                  PotentialStubbingProblem: repo.findByNameContainingIgnoreCase("keyboard ")
bug103_discountRoundsLikeTheInvoice                    expected: Money[amount=1.01, ...] but was: Money[amount=1.00, ...]

$ ./mvnw -q test -Dtest='edu.itc.shop.regression.**'      # after the fixes
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0
```

(#102 is red through Mockito's strict stubs: the repository was stubbed for `"keyboard"`
and the service called it with `"keyboard "`.)

To show red-then-green in the history, commit in two steps:

```bash
git add src/test/java/edu/itc/shop/regression
git commit -m "challenge: regression tests for #101 #102 #103 (red)"
git add src/main/java/edu/itc/shop/service/ProductService.java src/main/java/edu/itc/shop/service/PricingService.java
git commit -m "challenge: fix #101 #102 #103 (green)"
```

## 2. Consumer-driven contract with Pact

`contract/PriceClientPactTest` uses Pact JVM 4.7.7 (`au.com.dius.pact.consumer:junit5`).
The shop is the **consumer**, the price API the **provider**.

- Each `@Pact(consumer = "shop")` method describes one request and the smallest answer
  the shop needs. The test then runs the **real** `PriceClient` against the Pact mock
  server (`new PriceClient(RestClient.create(mockServer.getUrl()))`).
- Interaction 1: `GET /prices/KB-01` → `200` with `amount` and `currency` only. `sku` is
  left out on purpose because `PriceClient` does not read it; the provider may still send
  it.
- **Matchers**, not fixed values: `amount` must match `\d+\.\d{2}`, `currency` must match
  `[A-Z]{3}`, the `Content-Type` and `Accept` headers `application/json.*`. The provider can
  return any price and still fulfil the contract.
- Interaction 2: the provider state "the price API is down" → `503`, and the client turns
  it into `PriceUnavailableException`.

```bash
./mvnw -q test -Dtest=PriceClientPactTest && ls target/pacts
shop-price-api.json
```

`pom.xml` sets `pact.rootDir=target/pacts` (and `pact_do_not_track=true`, so Pact sends no
usage data). Because `target/` is not committed, a copy of the file is committed as
`pacts/shop-price-api.json`; it is what the price API team replays against their service.

## 3. End-to-end test with Playwright

`e2e/ProductPageE2E` drives the product page in headless Chromium (Playwright for Java
1.66.1).

- By default it starts the application itself:
  `@SpringBootTest(webEnvironment = RANDOM_PORT)` with profile `test`, and stores
  KB-01 (Mechanical Keyboard, 49.90, stock 5).
- Steps: open `/products/KB-01`, assert the heading, the price `49,90 €` and the cart
  counter `0`, click **Add to cart**, assert the counter is `1`.
- Elements are found the way a user sees them: `getByRole(HEADING, name "Mechanical Keyboard")`,
  `getByRole(BUTTON, name "Add to cart")`, and `getByTestId("price")` /
  `getByTestId("cart-count")` where there is no better handle. No CSS classes, no XPath.
- Playwright's `assertThat(locator).hasText(..)` waits until the text appears, so there is
  no `sleep`.

**Excluded from the default build.** The class is tagged `@Tag("e2e")` and Surefire has
`<excludedGroups>${test.excludedGroups}</excludedGroups>` with `test.excludedGroups=e2e`, so
`./mvnw test` and `./mvnw verify` (and CI) never start a browser. `-Dgroups=e2e` switches on
the Maven profile `e2e`, which clears the exclusion:

```bash
./mvnw test -Dgroups=e2e                                   # starts the app itself on a random port
./mvnw test -Dgroups=e2e -Dshop.url=http://localhost:8080  # against ./mvnw spring-boot:run in another terminal
```

```text
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- in Product page in a real browser
```

The first run downloads Chromium (about 150 MB) into Playwright's cache folder
(`~/Library/Caches/ms-playwright` on macOS). To use a
Chromium that is already installed instead, add `-Dplaywright.chromium=/path/to/chrome`.

## 4. Mutation testing with PIT

Full analysis in [`MUTATION.md`](MUTATION.md). Summary:

```bash
./mvnw test-compile org.pitest:pitest-maven:mutationCoverage
```

| | Mutations | Killed | Score |
|--|--|--|--|
| before | 68 | 62 | 91 % |
| after | 68 | 68 | 100 % |

Six mutants were not killed: four missing assertions or untested boundaries
(`Product` price 0, `Product.id()`, restock to exactly 0, the DTO returned by `restock`),
and two in the 0.01 discount floor, which the #103 fix had silently left untested. All
six were killed with new assertions; none was equivalent.

## Running everything

```bash
./mvnw verify                                              # 269 unit/slice + 4 IT, 80 % gate (e2e excluded)
./mvnw test -Dtest='edu.itc.shop.regression.**'            # regression suite
./mvnw test -Dtest=PriceClientPactTest                     # contract -> target/pacts/shop-price-api.json
./mvnw test -Dgroups=e2e                                   # browser test
./mvnw test-compile org.pitest:pitest-maven:mutationCoverage   # target/pit-reports/index.html
```

## Acceptance checklist mapping

| Checklist item | Where it is satisfied |
|----------------|------------------------|
| Three regression tests, each committed red first and then green with the fix; Javadoc quotes the report | `BugReportRegressionTest`; commit in the two steps above |
| A consumer contract test passes against the Pact mock server and the generated contract file is committed and contains only the consumed fields | `PriceClientPactTest`; `pacts/shop-price-api.json` (`amount`, `currency`, regex matchers) |
| A Playwright e2e test drives the product page in a real browser, is tagged e2e, excluded from the default build and documented | `ProductPageE2E`; `excludedGroups` + profile `e2e` in `pom.xml`; this file and `README.md` |
| `MUTATION.md` reports the PIT score before and after and analyses at least five survivors; non-equivalent survivors are killed by new assertions | `MUTATION.md` — 6 mutants, 91 % → 100 % |
