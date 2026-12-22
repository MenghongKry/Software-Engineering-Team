# Actors and boundary - Campus Library System

An actor is a **role outside** the system that exchanges information with it. If we would write the
code for it, it is inside. If it never talks to the system, it is not an actor at all.

## Candidates

| Noun from R1-R10 | Actor / inside / not an actor | Reason |
|------------------|-------------------------------|--------|
| Student (R1) | actor | Person outside the system who borrows. Specialises Member. |
| Staff (R1) | actor | Person outside the system who borrows. Specialises Member. |
| Member (R2, R3, R4, R9) | actor | The common role of Student and Staff: same goals, same rules. |
| Librarian (R6, R7) | actor | Has goals of their own: catalogue, loan extensions, waivers. |
| Anonymous visitor (R9) | actor | Reaches one goal, searching, without an identity. |
| University identity provider, IdP (R10) | actor | External system. The library calls it and does not control it. |
| CampusPay (R5) | actor | External payment provider owned by somebody else. |
| University mail relay (R8) | actor | External system that delivers our e-mail. |
| Time (R8, "2 days before") | actor | Nobody presses anything: the calendar starts the reminder. See decision 2. |
| Book, title, copy (R1, R3, R6) | inside | Data the system stores and manages. |
| Loan (R2, R7) | inside | A record the system creates and closes. |
| Reservation (R3) | inside | A record the system creates and holds for 3 days. |
| Fine (R4, R5, R7) | inside | An amount the system calculates and stores. |
| Catalogue (R6, R9) | inside | The part of the system that librarians maintain. |
| E-mail notification (R8) | inside | We decide when and what to send. Only the delivery is outside. |
| Database (not in R1-R10, but often drawn) | inside | An implementation detail that no user can see. |
| Self-service kiosk, desk terminal (R1, R2) | not an actor | A channel, that is, a user interface of our system. See decision 1. |
| University card (R1, R10) | not an actor | The thing a Member shows. It has no goal and offers no service. |
| Password (R10) | not an actor | Data that never enters our system. |
| Library director (case study) | not an actor | A stakeholder: pays for the system but never uses it. |
| The university, the ITC Campus Library | not an actor | The organisations that own the system. |

## Actors

| Id | Actor | Kind (person/system) | Primary / supporting | Goals or service | From |
|----|-------|----------------------|----------------------|------------------|------|
| A1 | Member (Student, Staff) | person | primary | borrow, return, reserve, pay fine, search, view account | R1-R5, R9 |
| A2 | Librarian | person | primary | manage catalogue, extend loan, waive fine | R6, R7 |
| A3 | Visitor (anonymous) | person | primary | search catalogue | R9 |
| A4 | Time | system | primary | starts the due-date reminders every day | R8 |
| A5 | University IdP | system | supporting | authenticates the university card | R1, R10 |
| A6 | CampusPay | system | supporting | collects fine payments | R5 |
| A7 | Mail relay | system | supporting | delivers notification e-mails | R8 |

A **primary** actor starts a use case to reach a goal. A **supporting** actor is called by the system
to help with somebody else's goal.

The challenge adds A8, *Partner library (via ILL Hub)*. It is described in `docs/scope.md`.

## Boundary: "Campus Library System"

Inside:

- loans: record, close and extend them, calculate due dates;
- reservations: the queue and the 3-day hold;
- fines: calculate 0.50 per day, block borrowing above 10.00, waive with a reason;
- catalogue: titles, copies and their status, search;
- notification logic: deciding who gets which e-mail and when;
- the user interfaces for desk terminal, kiosk and web.

Out of scope (with reason):

1. Creating, blocking or changing IdP accounts: the university IT department owns them. The library never stores passwords (R10).
2. Refunds, card data and bookkeeping inside CampusPay: they belong to the payment provider (R5).
3. Delivering the e-mail (retries, spam, mailboxes): the mail relay does that. We only hand the message over (R8).
4. Purchasing new titles (orders, suppliers, invoices): this belongs to the university's purchasing process. No requirement asks for it.
5. Printing and replacing university cards: the university's card office does this.
6. Kiosk hardware such as scanners and printers: it is bought, not programmed by us.

## Decisions

**1. Is the self-service kiosk an actor? No.** The kiosk has no goal. A Member uses it to reach the
Member's goal, exactly as with the desk terminal. It runs our software, so it is inside the boundary.
If it were an actor, "Borrow book" would need two actors for one goal, and a later mobile app would
need a third.

**2. Is Time an actor? Yes.** The reminder in R8 is sent 2 days before the due date and no person asks
for it. Every use case needs something outside the system that triggers it, and here that is the
calendar. It is drawn on the left as `Time <<time>>` because it starts UC-10. The scheduler that
notices the time is our code, so the scheduler is *not* the actor.

**3. Is the anonymous visitor an actor? Yes.** R9 gives this person a goal (search), and different
rights from a Member (*only* search). Visitor is not a parent or child of Member: a Visitor is
somebody the system does not know. Visitor therefore has exactly one association.

## Context diagram

![Context diagram](diagrams/context.png)

Source: `diagrams/context.puml`. Primary actors are on the left, supporting actors on the right, and
there are no use cases yet.
