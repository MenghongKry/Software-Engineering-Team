# UC-02 Return book

| Field | Value |
|-------|-------|
| Scope | Campus Library System (system use case) |
| Level | User goal |
| Primary actor | Member |
| Supporting actors | University IdP (through UC-11), Mail relay (extension 5a) |
| Goal | The Member gives a copy back and is no longer responsible for it. |
| Trigger | The Member brings a borrowed copy to a desk terminal or kiosk. |
| Requirements | R2, R3, R4, R8, R10 |

**Stakeholders and interests**

- Member: the loan is closed at once, and there is no fine for a book that is already back.
- Library: the copy is available again quickly, and late returns are fined.
- Next member in the reservation queue: hears soon that the book is ready.
- Library director (offstage): fewer phone calls about "is my book back yet".

**Preconditions**

- The Member holds a university card.
- The copy belongs to the library.

**Minimal guarantee** (holds even when the use case fails)

- An open loan stays open and unchanged, so the copy is never recorded as "nobody has it".
- The Member is told the reason.

**Success guarantee**

- The loan is closed with today's date (R2).
- The copy has a new status: AVAILABLE, RESERVED or DAMAGED.
- If the return was late, a fine of 0.50 per day is recorded (R4).

## Main success scenario

1. Member presents the university card.
2. System authenticates the Member (UC-11 Authenticate, via University IdP).
3. Member hands in the copy.
4. System finds the open loan for the copy.
5. System closes the loan with today's date (R2). *Extension point: fine outstanding.*
6. System marks the copy AVAILABLE.
7. System confirms the return to the Member.

## Extensions

**2a. Authentication fails (the card is rejected or the IdP does not answer):**
1. System refuses the return and asks the Member to go to a librarian.
2. Use case fails. The loan stays open.

**4a. There is no open loan for the copy:**
1. System reports the copy to the librarians for checking.
2. Use case fails. No loan is changed.

**5a. The return is after the due date (R4):**
1. System records a fine of 0.50 for each day late.
2. System asks the Mail relay to deliver the "fine issued" e-mail (R8).
3. System offers the Member to pay now. If the Member accepts, UC-04 Pay fine extends this use case here.
4. Rejoins at step 6, whether the Member has paid or not.

**6a. The copy is reported as damaged:**
1. System marks the copy DAMAGED and reports it to the librarians, who may withdraw it (UC-07).
2. Rejoins at step 7.

**6b. Another member has reserved the title (R3):**
1. System marks the copy RESERVED and holds it for 3 days for the first member in the queue.
2. UC-03 Reserve book continues for that member with the "reservation ready" e-mail.
3. Rejoins at step 7.

## Further information

- **Business rules:** R3 (hold for 3 days). R4 (0.50 per day late). Example: 5 days late costs 2.50.
- **Special requirements:** the loan is closed before the fine is dealt with, so a payment problem can
  never keep a loan open.
- **Open issues:** OQ-7, may another person bring the book back with their own card?
