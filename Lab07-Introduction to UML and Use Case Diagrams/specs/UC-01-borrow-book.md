# UC-01 Borrow book

| Field | Value |
|-------|-------|
| Scope | Campus Library System (system use case) |
| Level | User goal |
| Primary actor | Member |
| Supporting actor | University IdP (through UC-11) |
| Goal | The Member takes a copy home, and the library knows who has it and until when. |
| Trigger | The Member presents a copy and the university card at a desk terminal or kiosk. |
| Requirements | R1, R3, R4, R10 |

**Stakeholders and interests**

- Member: leaves quickly with the book and knows the due date.
- Library: every copy that leaves the building has a loan in the name of a real member.
- Other members: a copy that is held for them is not given to somebody else.
- Library director (offstage): self-service works without a librarian, and unpaid fines are respected.

**Preconditions**

- The Member holds a university card.
- The copy is registered in the catalogue and is not on loan.

The fine limit (R4) is not a precondition. The system has to check it, so it is step 3 and extension 3a.

**Minimal guarantee** (holds even when the use case fails)

- No loan exists for the copy, and the status of the copy is unchanged.
- The Member is told the reason.

**Success guarantee**

- A loan links the Member and the copy, with a due date 28 days from today.
- The copy is marked ON_LOAN.
- The Member has seen the due date.

## Main success scenario

1. Member presents the university card.
2. System authenticates the Member (UC-11 Authenticate, via University IdP).
3. System confirms that the Member may borrow (outstanding fines are not above 10.00, R4).
4. Member presents the copy.
5. System records a loan with a due date 28 days from today.
6. System marks the copy ON_LOAN.
7. System confirms the loan and shows the due date.

## Extensions

**2a. The IdP rejects the card:**
1. System refuses the loan with reason CARD_REJECTED.
2. Use case fails.

**2b. The IdP does not answer:**
1. System refuses the loan with reason IDP_UNAVAILABLE and asks the Member to try again later.
2. Use case fails.

**3a. The Member owes more than 10.00 (R4):**
1. System refuses the loan with reason FINE_LIMIT and shows the amount owed.
2. Use case fails. The Member can pay (UC-04) and start again.

**4a. The copy is reserved for another member (R3):**
1. System refuses the loan with reason RESERVED.
2. Use case fails. The copy stays on hold for the other member.

**4b. The copy is on hold for this Member (R3):**
1. System closes the reservation as COLLECTED.
2. Rejoins at step 5.

**5a. The loan cannot be saved:**
1. System undoes everything it has recorded for this loan and gives reason NOT_SAVED.
2. Use case fails.

## Further information

- **Business rules:** R3 (a reserved book is held for 3 days). R4 (0.50 per day late; borrowing is
  blocked *above* 10.00, so a Member who owes exactly 10.00 can still borrow).
- **Special requirements:** steps 2 to 7 take less than 3 seconds without the Member's own actions
  (proposed value). The dialogue can be used from a wheelchair and by people with low vision. The
  library never stores a password (R10).
- **Open issues:** OQ-4, the loan period of 28 days and a maximum number of loans are not in R1-R10
  (see `traceability.md`).
