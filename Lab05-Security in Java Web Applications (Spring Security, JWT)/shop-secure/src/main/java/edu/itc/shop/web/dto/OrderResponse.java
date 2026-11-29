package edu.itc.shop.web.dto;

import edu.itc.shop.domain.Order;
import edu.itc.shop.domain.OrderStatus;

public record OrderResponse(Long id, String customer, long productId, int quantity, OrderStatus status) {
    public static OrderResponse from(Order o) {
        return new OrderResponse(o.getId(), o.getCustomer(), o.getProductId(), o.getQuantity(), o.getStatus());
    }
}