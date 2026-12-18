# Lab-06 notes

Fill this file in while you work. The grader reads it.

## Bugs found in `src/main` (Tasks 1 to 5)

Do not fix them yet: write down the class, what you expected and what happened. The challenge is where you fix bugs.

-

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

Line coverage of the whole project: ... %

The three classes with the lowest coverage:

1.
2.
3.

## Other observations

-
