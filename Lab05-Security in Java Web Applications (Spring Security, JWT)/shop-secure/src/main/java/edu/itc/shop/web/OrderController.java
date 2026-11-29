package edu.itc.shop.web;

import edu.itc.shop.domain.Order;
import edu.itc.shop.service.OrderService;
import edu.itc.shop.service.PlaceOrder;
import edu.itc.shop.web.dto.OrderResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/** No role checks here: every rule lives in OrderService annotations. */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orders;

    public OrderController(OrderService orders) {
        this.orders = orders;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> place(@Valid @RequestBody PlaceOrder cmd, Authentication auth) {
        // the customer ALWAYS comes from the authenticated principal, never from the body
        Order saved = orders.place(auth.getName(), cmd);
        return ResponseEntity.created(URI.create("/api/orders/" + saved.getId()))
                .body(OrderResponse.from(saved));
    }

    /** Own history; ?customer=bob is allowed, but OrderService rejects it unless you are ADMIN. */
    @GetMapping
    public List<OrderResponse> history(@RequestParam(required = false) String customer, Authentication auth) {
        String target = (customer != null) ? customer : auth.getName();
        return orders.history(target).stream().map(OrderResponse::from).toList();
    }

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable long id) {
        return OrderResponse.from(orders.get(id));
    }

    @PostMapping("/{id}/ship")
    public ResponseEntity<Void> ship(@PathVariable long id) {
        orders.ship(id);
        return ResponseEntity.noContent().build();
    }
}