# UC-13 Request inter-library loan

| Field | Value |
|-------|-------|
| Scope | Campus Library System (system use case) |
| Level | User goal |
| Primary actor | Member |
| Supporting actors | Partner library (via ILL Hub), University IdP (through UC-11) |
| Goal | The Member gets a title that the campus library does not own. |
| Trigger | The Member searched the catalogue and the title is not in it. |
| Requirements | R11, R10 |

**Stakeholders and interests**

- Member: gets the title without contacting other libraries.
- Partner library: receives complete requests in the format of the hub.
- Library director (offstage): the consortium is used and requests do not get lost.

**Preconditions**

- The Member holds a university card.
- The campus library does not own the title.

**Minimal guarantee:** no request is lost. It is forwarded, queued or refused with a reason.

**Success guarantee:** the request is registered at the ILL Hub, and the Member has a request number.

## Main success scenario

1. Member asks for a title that the campus library does not own.
2. System authenticates the Member (UC-11 Authenticate, via University IdP).
3. System finds the title in the consortium's title list. *Extension point: title not available.*
4. Member confirms the request.
5. System forwards the request to the ILL Hub.
6. System confirms the request and gives the Member the request number.

## Extensions

**3a. The title is not available in the consortium:**
1. System tells the Member that no partner can supply it. If the Member is Staff, UC-12 Request
   purchase may extend this use case here.
2. Use case fails.

**5a. The ILL Hub is unreachable:**
1. System queues the request and tries again later.
2. Rejoins at step 6.

## Further information

- **Assumption:** the consortium publishes its title list as a daily copy, so step 3 works without the hub.
- **Later steps:** UC-14 Receive partner item and UC-15 Return partner item.
- **Open issues:** OQ-5, who pays when a partner item comes back late?
