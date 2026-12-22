# Lab 07 - UML and use case diagrams: ITC Campus Library System

- **Name:** Hong (GitHub: MenghongKry)
- **Tool:** PlantUML 1.2026.10 (`tools/plantuml.jar`), text sources in `diagrams/*.puml`, PNG exports next to them
- **Needs:** JDK 25. Graphviz is not needed, because the built-in Smetana layout is used.

## How to render and check

Run these commands inside `lab-07/`:

```bash
java -jar tools/plantuml.jar -checkonly diagrams/*.puml               # prints nothing when all sources are valid
java -jar tools/plantuml.jar -Playout=smetana -tpng diagrams/*.puml   # writes every PNG again
./mvnw -q test -Dgroups=UC-01                                         # challenge: runs only the UC-01 test plan
```

The last command ends with 7 failures, "not implemented". That is expected: the classes are a test
*plan*, and there is no library code yet.

## Contents

| Task | Files |
|------|-------|
| Setup | `diagrams/hello.puml` |
| 1 Actors and boundary | `actors.md`, `diagrams/context.puml` |
| 2 First diagram | use case table below, `diagrams/library-v1.puml` |
| 3 Include, extend, generalization | justification table below, `diagrams/library-v2.puml` |
| 4 Specifications and Gherkin | `specs/UC-01-borrow-book.md` and `.feature`, `specs/UC-02-return-book.md`, `specs/UC-04-pay-fine.md` |
| 5 Traceability and review | `traceability.md`, `review.md`, `diagrams/library-final.puml`, checklist below |
| Challenge | `diagrams/ill.puml`, `diagrams/packages.puml`, `docs/scope.md`, `specs/UC-13-request-ill.md`, `pom.xml`, `src/test/java` |

## Task 2: use cases

| Id | Use case | Primary actor | Goal | Requirements |
|----|----------|---------------|------|--------------|
| UC-01 | Borrow book | Member | Take a copy home with a registered loan. | R1, R3, R4, R10 |
| UC-02 | Return book | Member | Give a copy back so that the loan is closed at once. | R2, R3, R4, R8, R10 |
| UC-03 | Reserve book | Member | Get a book that is on loan as soon as it is back. | R3, R8, R10 |
| UC-04 | Pay fine | Member | Settle outstanding fines and be able to borrow again. | R4, R5, R10 |
| UC-05 | Search catalogue | Member (also Visitor) | Find out whether the library has a title. | R9 |
| UC-06 | View my account | Member | See current loans, reservations and fines. | R9, R10 |
| UC-07 | Manage catalogue | Librarian | Keep titles and copies correct, including withdrawals. | R6 |
| UC-08 | Extend loan | Librarian | Give a member more time and record the reason. | R7 |
| UC-09 | Waive fine | Librarian | Cancel a fine and record the reason. | R7 |
| UC-10 | Send due-date reminders | Time | Remind members 2 days before the due date. | R8 |

Two more use cases were added in Task 3:

| Id | Use case | Primary actor | Goal | Requirements |
|----|----------|---------------|------|--------------|
| UC-11 | Authenticate | none (subfunction, included by others) | Know which member is asking. | R1, R10 |
| UC-12 | Request purchase | Staff | Suggest a title that the library should buy. | none, open question OQ-1 |

**Left out, because they are steps and not goals:** scan card, calculate fine, send one e-mail,
update the loan record, print a receipt.

**Read aloud:** "A Member borrows a book, authenticated by the University IdP." "A Member pays a fine,
collected by CampusPay." "A Visitor searches the catalogue." "Time starts the due-date reminders,
delivered by the Mail relay."

![First diagram](diagrams/library-v1.png)

## Task 3: relationships in library-v2

| Relationship | From -> To | Reason | Alternative considered |
|--------------|------------|--------|------------------------|
| include | UC-01, UC-02, UC-03, UC-04, UC-06, UC-12 -> UC-11 | R10: each of them needs the member's identity every time, with the same steps. | Copy the steps into six specifications: six places to change. |
| extend | UC-04 -> UC-02 [fine outstanding] | R4: optional, only after a late return. Return book is complete without it. | «include» from UC-02 to UC-04: wrong, because not every return has a fine. |
| generalization | Student --\|> Member | Same goals and rules as every Member. | One actor "Student or Staff": hides who may do UC-12. |
| generalization | Staff --\|> Member | Same goals as Member, plus UC-12 Request purchase, which is linked only to Staff. | Two unrelated actors: 13 association lines (2 x 6 + 1) instead of 7. |
| **rejected** generalization | Pay online / Pay at desk --\|> Pay fine | Only the payment step differs, and R5 asks only for online payment. If cash is allowed (OQ-3), it becomes an extension of step 4 in the UC-04 specification. | Two child use cases: two more ellipses and almost the same text twice. |
| **rejected** include | UC-05 Search catalogue -> UC-11 | R9: an anonymous visitor can search, so no identity is needed. | Authenticate everybody: breaks R9. |
| **rejected** include | UC-07, UC-08, UC-09 -> UC-11 | R10 is about *member* identity. How librarians sign in is not stated (OQ-2). | Draw it as an assumption: would hide an open question. |

**Counts in library-v2:** associations 16, include 6, extend 1, generalization 2.
Associations still outnumber includes and extends together (16 to 7).

Pay fine stays linked directly to Member, so a fine can be paid at any time and not only at a return.

![Second diagram](diagrams/library-v2.png)

## Task 5: final diagram

The traceability matrix showed one missing line (finding F-1): Return book sends the "fine issued"
e-mail, so UC-02 is now linked to the Mail relay. That makes 17 associations. The Time actor was
already there from Task 1.

![Final diagram](diagrams/library-final.png)

### Checklist for library-final

- [x] **1. Boundary:** one rectangle, named "Campus Library System"; every use case inside, every actor outside.
- [x] **2. Goals:** every use case is verb + object and a goal, not a click or an internal computation. UC-11 is the one subfunction, and it is included six times.
- [x] **3. Actors:** roles or external systems only; primary actors on the left, supporting actors on the right.
- [x] **4. Relationships:** «include» points from base to included, «extend» from extension to base with a condition, the triangle is at the parent; no chains that show an order of steps.
- [x] **5. Readable in ten seconds:** 12 use cases, no crossing lines that could be avoided.
- [x] **6. Ids:** every use case has a stable id, the same in diagrams, specifications, matrix and tests.

## Challenge

**`ill.puml`.** The Partner library talks to us through the ILL Hub, so it is one external system
actor. It is primary in UC-16 (it asks us for a copy) and supporting in UC-13, UC-14 and UC-15 (we ask
or inform it). It stands on the right because it is supporting in most of them.

| Relationship | From -> To | Reason | Alternative considered |
|--------------|------------|--------|------------------------|
| include | UC-13 -> UC-11 | The library must know which member asks (R10). | none |
| extend | UC-12 -> UC-13 [title not available in the consortium] | If no partner has the title, buying it is the next idea. It is optional and only for Staff. | «include»: wrong, most requests succeed. |
| extend | UC-10 -> UC-15 [partner item overdue] | The librarian cannot send back an item that the member still has, so the member is reminded (R13). It is the exception. | A new use case "Recall item": the same goal as UC-10. |

![Inter-library loans](diagrams/ill.png)

**`packages.puml`.** The 16 use cases are in the five packages named in the task. An arrow A -> B means
that a use case in A includes or extends one in B. All arrows end in Circulation and there is no cycle.
UC-11 Authenticate is in Circulation: the skeleton shows a sixth package "Identity", but the
task asks for five packages, and most use cases that include UC-11 are in Circulation.

![Packages](diagrams/packages.png)

**Test plan.** There are 16 classes with 43 methods, one class per use case. The requirements are tags
too, so `./mvnw test -Dgroups=R4` runs everything that has to do with fines.
