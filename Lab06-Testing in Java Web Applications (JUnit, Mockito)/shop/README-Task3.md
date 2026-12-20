# Task 3 — Mockito: isolating `ProductService`

This document explains how `ProductService` is tested as a unit with Mockito, what each
test proves, and how the strict-stubs failure was handled.

## Why mock?

`ProductService` talks to two *boundaries*: the database (`ProductRepository`) and an
external HTTP API (`PriceClient`). A unit test must not need either, so both are
replaced by Mockito **mocks**: objects that return what the test tells them to and
record every call. Everything else stays real: the `ProductService` itself, `Money`,
`Product`, the DTOs. Time is a boundary too, so the service gets a fixed clock:

```java
final Clock clock = Clock.fixed(Instant.parse("2026-09-25T10:00:00Z"), ZoneOffset.UTC);
```

## Files added

```text
src/test/java/edu/itc/shop/
├── testing/ProductBuilder.java        test data builder: aProduct().withSku(..).withStock(..).build()
├── testing/Products.java              object mother: keyboard(), soldOutMouse()
├── service/ProductServiceTest.java    MockitoExtension, @Mock, @Captor, InOrder
└── util/MoneyFormatterSpyTest.java    @Spy on the real MoneyFormatter
```

## 1. Test data: builder and object mother

- `ProductBuilder.aProduct()` starts with sensible defaults and a **unique SKU**
  (`SKU-1`, `SKU-2`, ...), so a test only states what matters to it:
  `aProduct().withId(7L).withStock(5).build()`.
- `Products` is an *object mother*: named, ready-made products used in many tests
  (`keyboard()` = KB-01, 49.90, stock 20; `soldOutMouse()` = stock 0).
- `Product` has no setter for `id` and `stock`, so the builder sets them with
  `ReflectionTestUtils.setField` (test code only).

## 2. `ProductServiceTest`

```java
@ExtendWith(MockitoExtension.class)
class ProductServiceTest {
    @Mock ProductRepository repo;
    @Mock PriceClient prices;
    @Captor ArgumentCaptor<Product> savedProduct;
    ...
    @BeforeEach void setUp() { service = new ProductService(repo, prices, clock); }
}
```

| Test | Mockito feature | What it proves |
|------|-----------------|----------------|
| `createFetchesThePriceThenSavesTheProduct` | `thenReturn`, `thenAnswer`, `ArgumentCaptor`, `InOrder` | the saved product has SKU `KB-01`, `priceCents` 4990 and `createdAt == clock.instant()`; the price is fetched **before** the save |
| `createDoesNotSaveWhenThePriceApiIsDown` | `thenThrow`, `never()` | `PriceUnavailableException` propagates and `repo.save` is never called |
| `getReturnsExistingProduct` | `thenReturn(Optional.of(..))` | the DTO carries id 1 and SKU `KB-01` |
| `getThrowsWhenProductDoesNotExist` | default answer | `ProductNotFoundException` with message `Product 42 not found` |
| `restockRejectsAQuantityThatMakesStockNegative` | `verifyNoInteractions` | `restock(7, -10)` on stock 5 throws `InsufficientStockException`; the price API is never touched |
| `restockAddsToTheStock` | `lenient()` | +10 on stock 5 gives 15, in the entity and in the returned DTO |
| `restockMayRemoveTheLastUnit` | `verify(repo).save(p)` | removing all 5 units is allowed (added in the challenge, see `MUTATION.md`) |
| `restockThrowsWhenProductDoesNotExist` | `thenReturn(Optional.empty())` | unknown id → `ProductNotFoundException` |

### Why each feature is used

- **`thenAnswer(inv -> inv.getArgument(0))`** makes `save` return the product it was
  given, like the real repository does.
- **`ArgumentCaptor`** grabs the `Product` that the service built internally and passed
  to `save`. Without it, the test could only check the DTO, not what was stored.
- **`InOrder`** proves the order of calls: the price must be known before the product
  is saved, otherwise a failing price API could leave a product without a price.
- **`never()`** and **`verifyNoInteractions`** are *negative verification*: they prove
  that something did **not** happen (no save when the price API is down, no HTTP call
  when only the stock changes).

## 3. `MoneyFormatterSpyTest`

A **spy** wraps a real object: every call runs the real code unless the test stubs it.

```java
@Spy MoneyFormatter formatter = new MoneyFormatter(Locale.GERMANY);
```

- `spyCallsTheRealMethodByDefault`: `format(49.90)` really returns `"49,90 €"`.
- `doReturnOverridesOnlyTheStubbedCall`: after `doReturn("n/a").when(formatter).format(Money.ZERO)`
  only `Money.ZERO` returns `"n/a"`; 49.90 is still formatted for real;
  `verify(formatter, times(2)).format(any(Money.class))`.

On a spy, always write `doReturn(..).when(spy).method(..)`. The form
`when(spy.method(..))` would call the real method once while stubbing it.

## 4. The strict-stubs incident

`MockitoExtension` uses **strict stubs**: a stub that the test never uses fails the test,
because it is dead code that makes the test lie about what it needs. On purpose, the
test `getThrowsWhenProductDoesNotExist` first had this stub:

```java
when(repo.findById(42L)).thenReturn(Optional.empty());
```

Running it failed although its assertions passed:

```text
org.mockito.exceptions.misusing.UnnecessaryStubbingException:
Unnecessary stubbings detected.
Clean & maintainable test code requires zero unnecessary code.
Following stubbings are unnecessary (click to navigate to relevant line of code):
  1. -> at edu.itc.shop.service.ProductServiceTest.getThrowsWhenProductDoesNotExist(ProductServiceTest.java:93)
Please remove unnecessary stubbings or use 'lenient' strictness.
```

**Fix:** the stub was removed. A Mockito mock already returns `Optional.empty()` for a
method returning `Optional`, so the stub added nothing. `lenient()` is used only once,
in `restockAddsToTheStock`, with a comment: `restock` saves explicitly today, but with
JPA dirty checking a future version might not call `save` at all, so that stub is
optional on purpose. The full excerpt is in `NOTES.md`.

## Running the tests

```bash
./mvnw test -Dtest='ProductServiceTest,MoneyFormatterSpyTest'
```

```text
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0 -- in ProductService
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0 -- in edu.itc.shop.util.MoneyFormatterSpyTest
```

(7 tests at the end of Task 3; `restockMayRemoveTheLastUnit` was added in the challenge.)

## Acceptance checklist mapping

| Checklist item | Where it is satisfied |
|----------------|------------------------|
| `ProductServiceTest` uses `MockitoExtension`, `@Mock`, `thenReturn`, `thenAnswer` and `thenThrow`; the class under test and value objects are real | `ProductServiceTest` — only `ProductRepository` and `PriceClient` are mocks |
| An `ArgumentCaptor` checks the saved product; `InOrder` proves price-before-save; `never()` and `verifyNoInteractions` are used | `createFetchesThePriceThenSavesTheProduct`, `createDoesNotSaveWhenThePriceApiIsDown`, `restockRejectsAQuantityThatMakesStockNegative` |
| A `@Spy` on `MoneyFormatter` shows real behavior and a `doReturn` partial stub | `MoneyFormatterSpyTest` |
| `NOTES.md` contains the `UnnecessaryStubbingException` excerpt and the history shows the fix; `ProductBuilder` and `Products` exist and are used | `NOTES.md`, commit `task3: ProductService unit tests with Mockito`; `aProduct()` and `keyboard()` in the tests |
