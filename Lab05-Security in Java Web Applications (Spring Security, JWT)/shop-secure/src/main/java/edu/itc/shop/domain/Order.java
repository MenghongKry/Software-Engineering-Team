package edu.itc.shop.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "orders")              // ORDER is a reserved SQL word
public class Order {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String customer;         // username of the owner

    @Column(nullable = false)
    private long productId;

    @Column(nullable = false)
    private int quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.NEW;

    protected Order() {}             // for JPA

    public Order(String customer, long productId, int quantity) {
        this.customer = customer;
        this.productId = productId;
        this.quantity = quantity;
    }

    public void ship() {
        if (status != OrderStatus.NEW) {
            throw new IllegalStateException("Only NEW orders can be shipped");
        }
        status = OrderStatus.SHIPPED;
    }

    public Long getId() { return id; }
    public String getCustomer() { return customer; }   // used by returnObject.customer
    public long getProductId() { return productId; }
    public int getQuantity() { return quantity; }
    public OrderStatus getStatus() { return status; }

    @Override
    public String toString() {
        return "Order{id=" + id + ", customer='" + customer + "', productId=" + productId
                + ", quantity=" + quantity + ", status=" + status + "}";
    }
}