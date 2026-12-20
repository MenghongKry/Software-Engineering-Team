# Task 1 — Unit tests with JUnit 6: `Money` and `PricingService`

This document explains the Task 1 tests, what each one proves, and how they map to the
lab's acceptance checklist.

## What is a plain unit test?

A unit test checks one class on its own, with no Spring context, no database and no
mocks. `Money` and `PricingService` are pure classes (they only compute values), so the
tests create them with `new` and call their methods directly. That is why they run in
hundredths of a second.

Every test follows **arrange / act / assert**: build the input, call the method once,
check the result. Every test has a `@DisplayName` that reads like a sentence, so the
test report reads like a list of rules.

## Files added

```text
src/test/java/edu/itc/shop/
├── domain/MoneyTest.java             8 tests, one @Nested "rounding" class
└── service/PricingServiceTest.java   4 tests, lifecycle methods, @Nested unknown country

src/test/resources/application-test.yml   the test profile from the Setup step (used from Task 4 on)
```

## 1. `MoneyTest`

```java
@DisplayName("Money")
class MoneyTest
```

| Test | What it proves |
|------|----------------|
| `of() keeps two decimals` | `Money.of("10")` has scale 2 and equals `10.00` |
| `of("10.00") is 10.00 euro` | the amount is parsed and the currency is `EUR` |
| `plus() adds two amounts of the same currency` | `10.00 + 5.50 == 15.50` |
| `times(3) is three times the amount` | `2.50 × 3 == 7.50` |
| `a negative amount is rejected with a message that says "negative"` | `assertThrows(IllegalArgumentException.class, ...)`, then the message is checked |
| `adding two different currencies is rejected` | EUR + USD throws `IllegalArgumentException` |
| `rounding` → `10.005 is rounded half-up to 10.01` | the constructor rounds half-up |
| `rounding` → `15 % off 100.00 is 85.00` | `percentOff(Percent.of(15))` |

`assertThrows` returns the exception, so the test can look inside it:

```java
IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> Money.of("-1.00"));
assertThat(ex.getMessage()).contains("negative");
```

`Money.of()` always creates euro, so the USD amount is built with the record constructor:
`new Money(new BigDecimal("1.00"), Currency.getInstance("USD"))`.

## 2. `PricingServiceTest`

### Lifecycle

```java
static TaxTable taxes;          // @BeforeAll: loaded once for the whole class
PricingService service;         // @BeforeEach: a fresh service for every test
                                // @AfterEach: set back to null
```

- `@BeforeAll` must be `static` because it runs before any test object exists. Reading
  the tax file once is enough: the table never changes.
- `@BeforeEach` gives every test its own `PricingService`, so no test can influence
  another.
- `@AfterEach` sets the field to `null` and prints nothing.

### Tests

| Test | What it proves |
|------|----------------|
| `gross of 10.00 in DE is 11.90 euro with a three-line breakdown` | one `assertAll("gross", ...)` with three checks: amount `11.90`, currency `EUR`, breakdown has 3 lines |
| `breakdown of 100.00 in FR is net, VAT 20 % and gross` | AssertJ `extracting(PriceLine::label, PriceLine::amount).containsExactly(tuple(...), ...)` |
| `the empty country adds no VAT` | `gross(10.00, "") == 10.00` |
| `when the country is unknown` → `gross is rejected with a message that names the country` | `@Nested class WhenCountryIsUnknown`, `assertThrows` for `"XX"`, message contains `XX` |

`assertAll` runs **all** its checks and reports every failure together, instead of
stopping at the first one. If one check is made wrong on purpose the report looks like
this:

```text
org.opentest4j.MultipleFailuresError: gross (1 failure)
    org.opentest4j.AssertionFailedError: expected: <Money[amount=11.90, currency=EUR]>
                                         but was: <Money[amount=11.19, currency=EUR]>
```

AssertJ's `extracting` turns each `PriceLine` into a `(label, amount)` tuple, so the
whole breakdown is checked in order in one statement:

```java
assertThat(lines)
        .extracting(PriceLine::label, PriceLine::amount)
        .containsExactly(
                tuple("net", Money.of("100.00")),
                tuple("VAT 20 %", Money.of("20.00")),
                tuple("gross", Money.of("120.00")));
```

## Running the tests

```bash
./mvnw test -Dtest='MoneyTest,PricingServiceTest'
```

```text
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0 -- in Money
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 -- in PricingService
```

Surefire names the classes by their `@DisplayName` ("Money", "PricingService", "rounding",
"when the country is unknown"); open `target/surefire-reports/TEST-*.xml` to see the
sentence names of every test case.

## Acceptance checklist mapping

| Checklist item | Where it is satisfied |
|----------------|------------------------|
| `MoneyTest` has at least 7 tests including a `@Nested` rounding class; all pass | `MoneyTest` — 8 tests, `@Nested class Rounding` |
| `PricingServiceTest` uses `@BeforeAll` (static), `@BeforeEach`, `@AfterEach` and a `@Nested` unknown-country context | `loadTaxTable`, `createService`, `dropService`, `WhenCountryIsUnknown` |
| One `assertAll` with three checks and one `assertThrows` that inspects the message | `grossInGermany`; `negativeAmountIsRejected` and `WhenCountryIsUnknown.grossIsRejected` |
| AssertJ `extracting(...).containsExactly(...)` on the breakdown; every test has a meaningful name or `@DisplayName` | `breakdownInFrance`; every test has a `@DisplayName` |
