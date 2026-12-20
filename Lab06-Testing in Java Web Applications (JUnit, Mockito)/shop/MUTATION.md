# Mutation testing with PIT

Line coverage says which lines ran during the tests. It does not say whether a test would
notice if a line were wrong. PIT checks that: it makes small changes (**mutants**) to the
compiled code, for example `<` → `<=` or `return x` → `return null`, and runs the tests
against every mutant. If a test fails, the mutant is **killed**. If all tests still pass,
the mutant **survived**: the code could be wrong in that way and nobody would notice.

## Set-up

`pom.xml`: `pitest-maven` 1.31.0 with `pitest-junit5-plugin` 1.2.3 (works with JUnit
Platform 6), default mutators, target classes `edu.itc.shop.domain.*` and
`edu.itc.shop.service.*`, target tests `edu.itc.shop.*Test`, the `e2e` tag excluded.

```bash
./mvnw test-compile org.pitest:pitest-maven:mutationCoverage
open target/pit-reports/index.html
```

## Score before and after

Both runs are after the three bug fixes of the regression suite.

| | Mutations | Killed | Survived | No coverage | Mutation score | Test strength | Line coverage (domain + service) |
|--|--|--|--|--|--|--|--|
| **before** | 68 | 62 | 4 | 2 | **91 %** | 94 % | 95 % (133/140) |
| **after** | 68 | 68 | 0 | 0 | **100 %** | 100 % | 96 % (135/140) |

```text
before: >> Generated 68 mutations Killed 62 (91%)
        >> Mutations with no coverage 2. Test strength 94%
after:  >> Generated 68 mutations Killed 68 (100%)
        >> Mutations with no coverage 0. Test strength 100%
```

## The six mutants that were not killed

| # | Class | Line | Mutator | Mutant | Why it survived | What I changed |
|---|-------|------|---------|--------|-----------------|----------------|
| 1 | `domain.Product` | 61 | ConditionalsBoundary | `priceCents < 0` → `priceCents <= 0` | **Untested boundary.** No test created a product with price 0, so nothing showed that 0 is allowed. | New `ProductTest.priceZeroIsAllowed` (plus the negative-price and negative-stock messages). |
| 2 | `domain.Product` | 75 | EmptyObjectReturnVals | `id()` returns `0L` instead of the id | **Missing assertion.** Tests read the SKU of the DTO, never its id. | `ProductServiceTest.getReturnsExistingProduct` now asserts `dto.id() == 1L`. |
| 3 | `service.ProductService` | 70 | ConditionalsBoundary | `after < 0` → `after <= 0` (removing the last unit would be refused) | **Untested boundary.** The tests removed too many units or added units, never exactly all of them. | New `ProductServiceTest.restockMayRemoveTheLastUnit`: 5 − 5 = 0 is allowed and saved. |
| 4 | `service.ProductService` | 75 | NullReturnVals | `restock` returns `null` | **Missing assertion.** `restockAddsToTheStock` checked the entity but ignored the returned DTO, which is what the REST API sends back. | `restockAddsToTheStock` now asserts `dto.stock() == 15`. |
| 5 | `service.PricingService` | 54 | ConditionalsBoundary | a boundary of the "free by rounding" condition | **Untested branch (no coverage).** The 0.01 floor only runs when a discount rounds to 0.00. Before fix #103, 50 % off 0.01 = 0.005 rounded *half-even* to 0.00 and reached the floor; after the fix it rounds *half-up* to 0.01 and never does. The only other 0.00 case is 100 %, which stops at `off < 100`. The fix silently left the floor rule untested. | Two `discountCases` rows: 60 % off 0.01 (0.004 → 0.00 → floor 0.01) and 50 % off 0.00 (stays 0.00: a free product does not become 0.01). |
| 6 | `service.PricingService` | 54 | NegateConditionals | the same condition negated | Same as #5. | Same rows as #5. |

**Equivalent mutants:** none. Every surviving mutant changed behavior that a user can see
(a price, a stock level, a REST answer), so each was killed with a real assertion, not
excluded.

## What I learned

- 95 % line coverage still hid six weak spots; four were assertions that were simply
  missing (the line ran, nobody looked at the result).
- Boundaries (`<` vs `<=`) need a test **at** the boundary value: price 0, stock exactly 0.
- A bug fix can make an old test stop testing what it was written for (mutants #5 and #6).
  Mutation testing found that; line coverage did not.
