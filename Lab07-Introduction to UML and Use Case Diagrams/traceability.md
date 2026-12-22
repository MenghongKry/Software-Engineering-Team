# Traceability - Campus Library System

The matrix answers two questions: does every requirement have a use case, and does every use case
have a requirement and a test?

## Requirements added by the challenge

R1-R10 are in the lab sheet. The inter-library loan (ILL) requirements are written here in the same style:

| Id | Requirement |
|----|-------------|
| R11 | A member can request a title the campus library does not own; the request goes to the partner libraries through the ILL Hub. |
| R12 | A librarian registers a partner item when it arrives, and the member is notified that it is ready. |
| R13 | A librarian sends a partner item back before the partner's due date; a member who still has an overdue partner item is reminded. |
| R14 | A partner library can ask for one of our copies through the ILL Hub; we lend it only if a copy is available and not reserved. |

## Matrix

- `x` = the use case covers the requirement.
- `x (3a)` = an extension of the use case covers it. `x (ext)` = it is covered where the use case extends another one.
- `i` = covered through «include» of UC-11 Authenticate.

| Req | UC01 | UC02 | UC03 | UC04 | UC05 | UC06 | UC07 | UC08 | UC09 | UC10 | UC11 | UC12 | UC13 | UC14 | UC15 | UC16 | Test class (JUnit 6) |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| R1 | x |  |  |  |  |  |  |  |  |  | x |  |  |  |  |  | BorrowBookTest, AuthenticateTest |
| R2 |  | x |  |  |  |  |  |  |  |  |  |  |  |  |  |  | ReturnBookTest |
| R3 | x (4a, 4b) | x (6b) | x |  |  |  |  |  |  |  |  |  |  |  |  |  | BorrowBookTest, ReturnBookTest, ReserveBookTest |
| R4 | x (3a) | x (5a) |  | x |  |  |  |  |  |  |  |  |  |  |  |  | BorrowBookTest, ReturnBookTest, PayFineTest |
| R5 |  |  |  | x |  |  |  |  |  |  |  |  |  |  |  |  | PayFineTest |
| R6 |  |  |  |  |  |  | x |  |  |  |  |  |  |  |  |  | ManageCatalogueTest |
| R7 |  |  |  |  |  |  |  | x | x |  |  |  |  |  |  |  | ExtendLoanTest, WaiveFineTest |
| R8 |  | x (5a) | x |  |  |  |  |  |  | x |  |  |  |  |  |  | ReturnBookTest, ReserveBookTest, SendDueDateRemindersTest |
| R9 |  |  |  |  | x | x |  |  |  |  |  |  |  |  |  |  | SearchCatalogueTest, ViewMyAccountTest |
| R10 | i | i | i | i |  | i |  |  |  |  | x | i | i |  |  |  | AuthenticateTest |
| R11 |  |  |  |  |  |  |  |  |  |  |  |  | x |  |  |  | RequestInterLibraryLoanTest |
| R12 |  |  |  |  |  |  |  |  |  |  |  |  |  | x |  |  | ReceivePartnerItemTest |
| R13 |  |  |  |  |  |  |  |  |  | x (ext) |  |  |  |  | x |  | SendDueDateRemindersTest, ReturnPartnerItemTest |
| R14 |  |  |  |  |  |  |  |  |  |  |  |  |  |  |  | x | LendCopyToPartnerTest |

## Test classes and scenario methods

All classes are in `src/test/java/edu/itc/library/usecases/`. For the specified use cases (UC-01, UC-02,
UC-04 and UC-13) there is one method per scenario, and `ext3a...` is extension 3a in the specification.
For the others the method names come from the requirements.

| Id | Use case | Test class | Test methods |
|---|---|---|---|
| UC-01 | Borrow book | `BorrowBookTest` | `mainSuccessScenario`, `ext2aCardRejected`, `ext2bIdpUnavailable`, `ext3aFineAboveLimit`, `ext4aCopyReserved`, `ext4bCopyOnHoldForThisMember`, `ext5aLoanNotSaved` |
| UC-02 | Return book | `ReturnBookTest` | `mainSuccessScenario`, `ext2aAuthenticationFails`, `ext4aNoOpenLoan`, `ext5aLateReturnCreatesFine`, `ext6aCopyDamaged`, `ext6bTitleReserved` |
| UC-03 | Reserve book | `ReserveBookTest` | `mainSuccessScenario`, `holdExpiresAfterThreeDays` |
| UC-04 | Pay fine | `PayFineTest` | `mainSuccessScenario`, `ext2aAuthenticationFails`, `ext3aNoOutstandingFine`, `ext4aMemberDecidesNotToPay`, `ext5aCampusPayUnreachable`, `ext6aPaymentDeclined`, `ext6bNoConfirmation` |
| UC-05 | Search catalogue | `SearchCatalogueTest` | `mainSuccessScenario` |
| UC-06 | View my account | `ViewMyAccountTest` | `mainSuccessScenario` |
| UC-07 | Manage catalogue | `ManageCatalogueTest` | `mainSuccessScenario`, `damagedCopyWithdrawn` |
| UC-08 | Extend loan | `ExtendLoanTest` | `mainSuccessScenario`, `reasonMissing` |
| UC-09 | Waive fine | `WaiveFineTest` | `mainSuccessScenario`, `reasonMissing` |
| UC-10 | Send due-date reminders | `SendDueDateRemindersTest` | `mainSuccessScenario`, `partnerItemOverdue` |
| UC-11 | Authenticate | `AuthenticateTest` | `mainSuccessScenario`, `cardRejected`, `idpUnavailable` |
| UC-12 | Request purchase | `RequestPurchaseTest` | `mainSuccessScenario` |
| UC-13 | Request inter-library loan | `RequestInterLibraryLoanTest` | `mainSuccessScenario`, `ext3aTitleNotAvailable`, `ext5aHubUnreachable` |
| UC-14 | Receive partner item | `ReceivePartnerItemTest` | `mainSuccessScenario` |
| UC-15 | Return partner item | `ReturnPartnerItemTest` | `mainSuccessScenario` |
| UC-16 | Lend copy to partner | `LendCopyToPartnerTest` | `mainSuccessScenario`, `copyNotAvailable` |

## Findings

### Forward: requirement to use case

| Id | Finding | Resolution |
|----|---------|------------|
| F-1 | R8 names three e-mails. "Fine issued" is sent in UC-02 (extension 5a), but in `library-v2` UC-02 had no line to the Mail relay. | **Changed:** `library-final.puml` has the association UC-02 -- Mail relay. |
| F-2 | R3 says a book is held for 3 days. No use case said what happens when nobody collects it. | **Changed:** this is a scenario of UC-03, not a new use case. Planned test: `holdExpiresAfterThreeDays`. The copy goes to the next member in the queue, or becomes AVAILABLE. |
| F-3 | Every requirement R1-R14 has at least one `x`. | No action. |

### Backward: use case to requirement

| Id | Finding | Resolution |
|----|---------|------------|
| F-4 | UC-12 Request purchase has no requirement of its own. The `i` only says that it authenticates. It comes from an interview with the director. Gold plating? | **Open question OQ-1.** It stays in the model with priority Could. |
| F-5 | UC-07, UC-08 and UC-09 change data, but R10 speaks only about *member* identity. Nothing says how a librarian signs in. | **Open question OQ-2.** No «include» is drawn until it is answered. |
| F-6 | UC-11 Authenticate is not a goal of any actor. | Accepted. It is a subfunction that exists only because other use cases include it (R10). |

### Use case to test

| Id | Finding | Resolution |
|----|---------|------------|
| F-7 | UC-10 depends on today's date, and so do the due date in UC-01, the fine in UC-02 and the hold in UC-03. | The code receives a `java.time.Clock`. The tests pass `Clock.fixed(...)` as in Chapter 06. |
| F-8 | The IdP, CampusPay, the Mail relay and the ILL Hub cannot be called from a test. | Each one is behind an interface that Mockito replaces. "Unreachable" is a mock that throws. |
| F-9 | Every use case has a test class. | No action. |

## Open questions

| Id | Question | Owner |
|----|----------|-------|
| OQ-1 | May staff suggest titles to buy, and does this belong in the first release? (UC-12) | Library director |
| OQ-2 | How do librarians prove who they are: with the same university card and IdP? (UC-07, UC-08, UC-09) | University IT department |
| OQ-3 | May a Member pay a fine in cash at the desk? R5 only mentions online payment. (UC-04) | Library director |
| OQ-4 | Is the loan period 28 days for students and staff, and is there a maximum number of loans? (UC-01) | Head librarian |
| OQ-5 | Who pays when a partner item comes back late? (UC-15) | Consortium office |
| OQ-6 | May a librarian extend a loan when another member has reserved the title? (UC-08) | Head librarian |
| OQ-7 | May another person return a book with their own card? (UC-02) | Head librarian |
