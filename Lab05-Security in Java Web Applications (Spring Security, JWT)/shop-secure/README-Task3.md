# shop-secure (Lab-05, Task 3: Roles and method security)

This file only covers Task 3. Transcripts are in [security-session.md](security-session.md#task-3--roles-and-method-security).

## Goal

After Task 2 every logged-in user could call every `/api/**` endpoint. In Task 3 I added orders that belong
to a customer and protected the business operations with **annotations on the service methods**
(`@PreAuthorize` / `@PostAuthorize`), including an owner check: alice may see her own orders, not bob's.
The admin may see and ship everything.

## Step 1: Orders

- `domain/Order`: id, `customer` (the username of the owner), `productId`, `quantity`, `status`.
  The table is called `orders` because `ORDER` is a reserved SQL word. A new order starts as `NEW`;
  `ship()` only works on a `NEW` order (otherwise `IllegalStateException` → 409).
- `domain/OrderStatus`: `NEW`, `SHIPPED`, `CANCELLED`.
- `repository/OrderRepository`: `List<Order> findByCustomer(String customer)`.
- `service/PlaceOrder`: the request body of `POST /api/orders` (`productId`, `quantity` 1–100).
  It deliberately has **no customer field**, so nobody can place an order in someone else's name.

## Step 2: Method security and the role hierarchy

`config/MethodSecurityConfig`:

- `@EnableMethodSecurity` turns on `@PreAuthorize` and `@PostAuthorize`.
- A `RoleHierarchy` bean: `ADMIN` implies `CUSTOMER`. So an admin passes every check that needs a customer,
  without giving the admin a second role in every rule.

## Step 3: The five rules in OrderService

All rules are annotations on `service/OrderService`, none are `if` statements in the controller:

| Method | Rule | Meaning |
|---|---|---|
| `place(customerId, cmd)` | `@PreAuthorize("#customerId == authentication.name")` | you can only order for yourself |
| `history(customerId)` | `@PreAuthorize("hasRole('ADMIN') or #customerId == authentication.name")` | your own history; admin sees anyone's |
| `get(id)` | `@PostAuthorize("hasRole('ADMIN') or returnObject.customer == authentication.name")` | checked **after** loading, because only the loaded order knows its owner |
| `ship(id)` | `@PreAuthorize("hasRole('ADMIN')")` | admin only |
| `all()` | `@PreAuthorize("hasRole('ADMIN')")` | admin only |

- `#customerId` is the method parameter, `authentication.name` is the logged-in username.
- `hasRole('ADMIN')` without the `ROLE_` prefix: Spring adds it (writing `ROLE_ADMIN` here would become
  `ROLE_ROLE_ADMIN` and never match).
- `@PreAuthorize` runs **before** the method, so a denied call never touches the database.
  `@PostAuthorize` runs after, so the order is loaded but not returned.

## Step 4: OrderController

`web/OrderController` only maps HTTP, it has no role checks:

- `POST /api/orders` → 201 + `Location: /api/orders/{id}`. The customer is `auth.getName()`, never from the body.
- `GET /api/orders` → own history; `?customer=bob` is allowed as a parameter, but `OrderService.history`
  rejects it unless you are ADMIN.
- `GET /api/orders/{id}` → one order (owner or admin).
- `POST /api/orders/{id}/ship` → 204 (admin). This one also has a URL rule in `SecurityConfig`
  (`hasRole("ADMIN")`) as defence in depth.
- Responses use `web/dto/OrderResponse`, not the entity.

## Step 5: Same 403 for URL and method denials

A denial from method security throws `AccessDeniedException` inside the controller call. I added a handler
for it in `ApiExceptionHandler` that returns the same `403` problem+json (`"detail":"Access denied"`) as the
filter chain's access-denied handler. Without it, the client would get a different body depending on
*where* the rule is.

## Step 6: Tests

`OrderServiceSecurityTest` (`@SpringBootTest`, `@MockitoBean OrderRepository`, `@WithMockUser`):

1. alice reads her own history → ok
2. alice reads bob's history → `AccessDeniedException`, and `verifyNoInteractions(orders)` proves the
   repository was never called
3. admin reads bob's history → ok
4. alice ships → `AccessDeniedException`
5. no user at all → `AuthenticationCredentialsNotFoundException`

`OrderControllerSecurityTest` (`@WebMvcTest(OrderController.class)` + `@Import(SecurityConfig.class, ...)`):
anonymous → 401, customer ships → 403 problem+json, admin ships → 204. (In Task 4 these were rewritten to
use Bearer tokens with the `jwt()` post-processor, plus own-orders and malformed-token cases.)

```bash
./mvnw -q test -Dtest='Order*SecurityTest'      # 10 tests since Task 4 (8 in Task 3)
```

## How to try it

With the Task 4 app (Bearer tokens instead of `-u user:password`), checked again on 2026-11-30:

```
alice  POST /api/orders {"productId":2,"quantity":1}  -> 201 {"id":1,"customer":"alice",...,"status":"NEW"}
bob    GET  /api/orders/1                             -> 403 {"detail":"Access denied",...}
admin  GET  /api/orders/1                             -> 200 {"id":1,"customer":"alice",...}
admin  GET  /api/orders?customer=alice                -> 200 [ ...alice's order... ]
admin  POST /api/orders/1/ship                        -> 204
```
