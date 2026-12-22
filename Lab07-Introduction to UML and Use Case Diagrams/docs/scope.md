# Scope: Campus Library System with inter-library loans

For the consortium meeting. Ids (UC-nn, Rn, OQ-n) are the same as in the diagrams and in `traceability.md`.

## 1. Purpose and business goals

The ITC Campus Library serves about 6 000 students and 400 staff in two buildings with a spreadsheet and a
paper card file. The new system replaces both and connects the library to the regional consortium.

| Goal | Reached by |
|------|-----------|
| Members borrow and return without waiting for a librarian | UC-01, UC-02 |
| Fewer phone calls about "is my book back yet" | UC-03, UC-06, UC-10 |
| Fines are calculated and collected automatically | UC-02, UC-04 |
| Librarians maintain the catalogue themselves | UC-07 |
| Members get titles that we do not own, and partners can use ours | UC-13 to UC-16 |

## 2. Actors

| Actor | Kind | Role |
|-------|------|------|
| Member (Student, Staff) | person | primary: UC-01 to UC-06, UC-13; Staff also UC-12 |
| Librarian | person | primary: UC-07, UC-08, UC-09, UC-14, UC-15 |
| Visitor | person | primary: UC-05 |
| Time | system | primary: UC-10 |
| Partner library (via ILL Hub) | system | primary: UC-16; supporting: UC-13, UC-14, UC-15 |
| University IdP | system | supporting: UC-11 |
| CampusPay | system | supporting: UC-04 |
| Mail relay | system | supporting: UC-02, UC-03, UC-10, UC-14 |

## 3. In scope

The priorities are our proposal. The director decides.

| Id | Use case | Primary actor | Goal | Priority |
|----|----------|---------------|------|----------|
| UC-01 | Borrow book | Member | Take a copy home with a registered loan | Must |
| UC-02 | Return book | Member | Give a copy back; the loan closes at once | Must |
| UC-03 | Reserve book | Member | Get a book on loan as soon as it is back | Must |
| UC-04 | Pay fine | Member | Settle fines online and borrow again | Must |
| UC-05 | Search catalogue | Member, Visitor | Find out whether we have a title | Must |
| UC-06 | View my account | Member | See loans, reservations and fines | Should |
| UC-07 | Manage catalogue | Librarian | Keep titles and copies correct | Must |
| UC-08 | Extend loan | Librarian | Give a member more time, with a reason | Should |
| UC-09 | Waive fine | Librarian | Cancel a fine, with a reason | Should |
| UC-10 | Send due-date reminders | Time | Remind members before the due date | Should |
| UC-11 | Authenticate | (included) | Know which member is asking | Must |
| UC-12 | Request purchase | Staff | Suggest a title to buy | Could |
| UC-13 | Request inter-library loan | Member | Get a title that we do not own | Should |
| UC-14 | Receive partner item | Librarian | Register an item and notify the member | Should |
| UC-15 | Return partner item | Librarian | Send an item back before its due date | Should |
| UC-16 | Lend copy to partner | Partner library | Borrow one of our available copies | Should |

UC-13 to UC-16 belong together: the consortium lends to us because we lend to them. We propose to
deliver them in a second release, after all Must use cases.

## 4. Out of scope

| # | Not included | Reason |
|---|--------------|--------|
| 1 | Managing IdP accounts and passwords | Owned by the university IT department (UC-11 only asks) |
| 2 | Refunds and card data | Handled inside CampusPay (UC-04) |
| 3 | Delivering e-mail | Done by the mail relay (UC-10) |
| 4 | Buying titles: orders, suppliers, invoices | University purchasing process; UC-12 only records a suggestion |
| 5 | Transport between libraries | Done by the consortium's courier (UC-14, UC-15) |
| 6 | Running or changing the ILL Hub | Owned by the consortium; we only use its API |
| 7 | E-books and digital licences | Different rules, and not in R1-R14 |

## 5. Assumptions and dependencies

| Dependency | Needed by | Assumption | If it is not available |
|------------|-----------|------------|------------------------|
| University IdP | UC-11 and every use case that includes it | Supports OpenID Connect and the card at the kiosk | No borrowing or returning; search still works |
| CampusPay | UC-04 | Confirms a payment with a unique reference | Fines stay open and nobody is charged twice |
| Mail relay | UC-02, UC-03, UC-10, UC-14 | Accepts messages from our system | Notifications wait; loans are not affected |
| ILL Hub | UC-13 to UC-16 | Test access before development; title list copied daily | Requests are queued and sent later |

We also assume that the consortium uses a courier, and that the spreadsheet can be imported once.

## 6. Open questions

| Id | Question | Use case | Owner |
|----|----------|----------|-------|
| OQ-1 | May staff suggest titles to buy in the first release? | UC-12 | Library director |
| OQ-2 | How do librarians prove who they are? | UC-07 to UC-09 | University IT department |
| OQ-3 | May a fine be paid in cash at the desk? | UC-04 | Library director |
| OQ-4 | Is the loan period 28 days for all, with a maximum number of loans? | UC-01 | Head librarian |
| OQ-5 | Who pays when a partner item comes back late? | UC-15 | Consortium office |

Two smaller desk rules (OQ-6, OQ-7) are in `traceability.md`.

**Decision needed at the meeting:** OQ-5, and a date for test access to the ILL Hub.
