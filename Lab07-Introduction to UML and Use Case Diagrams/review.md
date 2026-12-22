# Review of library-draft.puml

Rules are quoted by their number in the six-point checklist, which is written out in `README.md`:
(1) boundary, (2) goals, (3) actors, (4) relationships, (5) readable in ten seconds, (6) ids.

## Mistakes

| # | Mistake in library-draft | Rule broken | Fix in PlantUML |
|---|--------------------------|-------------|-----------------|
| 1 | Database is an actor, and it is drawn inside the rectangle. | (3) actors are external roles | Delete `actor Database`. It is part of our system and does not appear in the diagram. |
| 2 | Kiosk is an actor. | (3) actors are external roles | Delete `actor Kiosk`. It is a channel; the actor is the person using it: `Member -- UC01`. |
| 3 | "Bob (head librarian)" is an actor next to Librarian. | (3) roles, not people | Delete Bob and keep `actor Librarian`. Bob is one person in that role. |
| 4 | Email Server is on the left next to Student. | (3) supporting actors on the right | `actor "Mail relay" as Mail <<system>>`, declared after the rectangle, with `UC03 -- Mail` and `UC10 -- Mail`. |
| 5 | The supporting actors University IdP and CampusPay are missing, although R5 and R10 name them. | (3) all external systems are shown | `actor "University IdP" as IdP <<system>>` with `UC11 -- IdP`, and `actor "CampusPay" as Pay <<system>>` with `UC04 -- Pay`. |
| 6 | The generalization triangle is at Student on the line to Staff. This says "a Staff member is a Student". | (4) the triangle is at the parent | Add the common parent: `Student --\|> Member` and `Staff --\|> Member`. |
| 7 | Login has «include» arrows to every other use case. | (4) include points from base to included | Turn the arrows round, and only where an identity is needed: `UC01 ..> UC11 : <<include>>`, and the same for UC02, UC03, UC04, UC06. Search gets none. |
| 8 | `Borrow book ..> Scan card «extend»`. The direction is wrong, and scanning is not optional. | (4) extend points from extension to base, and only for optional behaviour | Delete the arrow and the ellipse. Scanning is step 1 of the Borrow book scenario. |
| 9 | Return book includes Pay fine. This says that every return costs money. | (4) include means "always" | `UC04 ..> UC02 : <<extend>>\n[fine outstanding]`, with an extension point on Return book. |
| 10 | Pay fine -> Calculate fine -> Update loan table -> Send email are chained with «include» to show an order. | (4) no functional decomposition | Keep only `usecase "UC-04\nPay fine" as UC04`. The order belongs in the scenario or in an activity diagram. |
| 11 | Scan card, Click borrow and Print receipt are use cases. | (2) a use case is a goal, not a UI step | Delete the three ellipses. They are steps of `UC01`. |
| 12 | Calculate fine, Update loan table, Send email and Backup database are use cases. | (2) a use case is a goal, not an internal computation | Delete them. The first three are steps, and the backup is work of the IT operators. |
| 13 | "Library" is a use case, and "Search" has no object. | (2) name = verb + object | Delete Library (it is the system) and rename the other: `usecase "UC-05\nSearch catalogue" as UC05`. |
| 14 | Search is connected to nobody. | (4) every user goal has an actor | Add `actor Visitor`, `Visitor -- UC05` and `Member -- UC05`. |
| 15 | There is no named boundary, only a dashed box "Version 3". | (1) boundary drawn and named | `rectangle "Campus Library System" { ... }`. The version belongs in git, not in the diagram. |
| 16 | No use case has an id. | (6) stable ids | Put the id in the label and the alias: `usecase "UC-01\nBorrow book" as UC01`. |
| 17 | There are 14 ellipses and 21 arrows. | (5) readable in ten seconds, 5 to 12 ellipses | After fixes 8 to 13 only real goals are left. |

## What is good

Borrow book, Return book, Pay fine and Manage catalogue are real goals with good names. Librarian is a
correct actor. The author saw that Student and Staff are related and that the login is shared.

## Result of the fixes

Of the 14 ellipses, 5 stay: Borrow book, Return book, Pay fine, Manage catalogue, and Search as "Search
catalogue". Login becomes the included "Authenticate". The other 8 disappear. The goals that the draft
forgot are added: Reserve book, View my account, Extend loan, Waive fine and Send due-date reminders.
The result is `diagrams/library-final.puml`.

## Most important comment for the author

Ask for every ellipse: "Would somebody walk to the library for this?" Nobody comes to scan a card;
people come to borrow a book. That question alone removes half of the ellipses and most of the arrows.
