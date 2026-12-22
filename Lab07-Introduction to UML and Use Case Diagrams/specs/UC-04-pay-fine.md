# UC-04 Pay fine

| Field | Value |
|-------|-------|
| Scope | Campus Library System (system use case) |
| Level | User goal |
| Primary actor | Member |
| Supporting actors | CampusPay, University IdP (through UC-11) |
| Goal | The Member settles outstanding fines and can borrow again. |
| Trigger | The Member asks to pay, or accepts the offer after a late return (UC-02, extension 5a). |
| Requirements | R4, R5, R10 |

**Stakeholders and interests**

- Member: pays the right amount exactly once and can borrow again at once.
- Library: gets the money, and can prove which fine each payment belongs to.
- CampusPay: receives a clear amount and a unique reference.
- Library director (offstage): fines are collected without work at the desk.

**Preconditions**

- The Member holds a university card.
- The library has recorded the Member's fines.

**Minimal guarantee** (holds even when the use case fails)

- No fine is marked PAID without a confirmation from CampusPay.
- The Member is never charged twice for the same fine.

**Success guarantee**

- The chosen fines are marked PAID, with the CampusPay reference.
- The amount the Member owes is lower by the amount paid. If it is not above 10.00, the Member can
  borrow again (R4).

## Main success scenario

1. Member asks to pay outstanding fines.
2. System authenticates the Member (UC-11 Authenticate, via University IdP).
3. System shows the outstanding fines and their total.
4. Member chooses the fines to pay and agrees to the amount.
5. System asks CampusPay to collect the amount.
6. CampusPay confirms the payment with a reference.
7. System marks the chosen fines PAID and stores the reference.
8. System confirms the payment and shows the amount still owed.

When this use case extends UC-02, the Member is already authenticated and step 2 needs no new action.

## Extensions

**2a. Authentication fails (the card is rejected or the IdP does not answer):**
1. System shows no fines and gives the reason.
2. Use case fails.

**3a. The Member has no outstanding fine:**
1. System tells the Member that there is nothing to pay.
2. Use case fails without a payment, because there is nothing to pay.

**4a. The Member decides not to pay:**
1. System leaves all fines OUTSTANDING.
2. Use case fails. If it extended UC-02, the return continues there.

**5a. CampusPay is unreachable:**
1. System leaves the fines OUTSTANDING and asks the Member to try again later.
2. Use case fails.

**6a. CampusPay declines the payment:**
1. System leaves the fines OUTSTANDING and shows the reason given by CampusPay.
2. Rejoins at step 4.

**6b. CampusPay accepted the request but does not confirm within 30 seconds:**
1. System marks the payment PENDING and does not allow a second payment for the same fines.
2. System asks CampusPay again later with the same reference and records the result.
3. Use case fails for now. The Member is told that the payment is being checked.

## Further information

- **Business rules:** R4 (0.50 per day late; borrowing is blocked above 10.00).
- **Special requirements:** the library never sees or stores card data. The 30 seconds in 6b are a
  proposed value.
- **Open issues:** OQ-3, may a Member pay cash at the desk? If yes, it becomes an extension of step 4
  that a Librarian records.
