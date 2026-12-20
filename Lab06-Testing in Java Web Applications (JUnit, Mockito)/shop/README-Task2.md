# Task 2 — Parameterized and repeated tests

This document explains the Task 2 tests: data-driven tests for the tax and discount
rules, explicit edge cases, and a repeated test for the random `IdGenerator`.

## What is a parameterized test?

A `@ParameterizedTest` is one test method that JUnit runs once per row of data. The
rows come from a *source*: inline CSV, a CSV file, a factory method, an enum, or a list
of values. Each run (an *invocation*) is reported on its own, so a failing row is easy to
find. The `name` attribute decides how each invocation is shown, for example
`[1] DE → 19 %`.

A `@RepeatedTest` runs the same test many times. It is useful for code that uses random
numbers, where one run proves little.

## Files added

```text
src/test/java/edu/itc/shop/service/
├── PricingRulesParamTest.java    6 parameterized tests, 23 invocations
└── IdGeneratorTest.java          @RepeatedTest(200)

src/test/resources/fixtures/tax-rates.csv   net, country, gross (with a header line)
```

## 1. `PricingRulesParamTest`

| Test | Source | Rows | What it proves |
|------|--------|------|----------------|
| `vatRatePerCountry` | `@CsvSource` | DE 19, FR 20, IE 23, `''` 0 | the VAT rate of each country, including the quoted empty country |
| `grossFromCsvFile` | `@CsvFileSource(resources = "/fixtures/tax-rates.csv", numLinesToSkip = 1)` | 4 | `gross(net, country)` for a net column too |
| `discountIsApplied` | `@MethodSource("discountCases")` | 7 | 0 %, 15 % on 100.00, 50 % on 0.01 (stays 0.01), 100 % (0.00), 33 % on 10.00 (6.70 half-up) — plus two cases added in the challenge's mutation analysis |
| `blankSkuIsRejected` | `@NullAndEmptySource` + `@ValueSource(strings = {" ", "\t"})` | 4 | `new Product(sku, "Name", 100)` rejects `null`, `""`, `" "` and a tab |
| `closedStatusesAreNotEditable` | `@EnumSource(names = {"PAID", "SHIPPED", "CANCELLED"})` | 3 | `isEditable()` is false |
| `openStatusesAreEditable` | `@EnumSource(mode = EXCLUDE, names = {...})` | 1 (NEW) | every other status is editable |

### Details worth knowing

- **The empty country.** In `@CsvSource`, `''` is an empty string; a missing value would
  be `null`. In the CSV *file* an empty column (`10.00,,10.00`) arrives as `null`, so
  `grossFromCsvFile` turns `null` into `""` before calling `gross`.
- **`@MethodSource` with objects.** `discountCases()` returns `Stream<Arguments>` with
  real `Money` and `Percent` objects, not strings, so the test needs no conversion:

  ```java
  arguments(Money.of("0.01"), Percent.of(50), Money.of("0.01"))   // the 0.01 floor
  ```

- **`@EnumSource` with `mode = EXCLUDE`** lists the statuses to leave out. If a new
  status is added to `OrderStatus` later, it is automatically tested as "editable", and
  the test fails if that is wrong.

## 2. `IdGeneratorTest`

```java
@RepeatedTest(value = 200, name = "id {currentRepetition}/{totalRepetitions}")
void generatesUniqueFormattedOrderIds(RepetitionInfo info)
```

- Every repetition asks for one order id and checks it matches `ORD-[0-9A-Z]{8}`.
- A `static Set<String>` keeps every id seen so far. `Set.add` returns `false` for a
  duplicate, so the test fails if two of the 200 ids are equal.
- `RepetitionInfo` is injected by JUnit; its numbers go into the failure message
  (`duplicate id ORD-... at repetition 57/200`), so a failure says *which* run broke.
- The set is static because JUnit creates a new test object for every repetition; an
  instance field would start empty every time.

## Running the tests

```bash
./mvnw test -Dtest='*ParamTest,IdGeneratorTest'
```

```text
[INFO] Tests run: 23, Failures: 0, Errors: 0, Skipped: 0 -- in Pricing & domain parameterized rules
[INFO] Tests run: 200, Failures: 0, Errors: 0, Skipped: 0 -- in IdGenerator
```

The IDE test tree shows one line per invocation: `[1] DE → 19 %`, ..., `id 1/200` ...
`id 200/200`.

## Acceptance checklist mapping

| Checklist item | Where it is satisfied |
|----------------|------------------------|
| VAT rules are tested from `@CsvSource` and from `fixtures/tax-rates.csv`, including the empty country | `vatRatePerCountry` (`'', 0`), `grossFromCsvFile` (`10.00,,10.00`) |
| `@MethodSource` covers 0 %, 100 %, the 0.01 floor and a half-up rounding case | `discountCases()` |
| Blank SKU edge cases use `@NullAndEmptySource`; `@EnumSource` is used with names and with `mode = EXCLUDE` | `blankSkuIsRejected`, `closedStatusesAreNotEditable`, `openStatusesAreEditable` |
| `IdGeneratorTest` runs 200 repetitions, checks the format and uniqueness, and uses `RepetitionInfo` in its message | `generatesUniqueFormattedOrderIds` |
