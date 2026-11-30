package edu.itc.shop.domain;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * A product review. The text is stored EXACTLY as submitted (no HTML stripping on input):
 * protection against XSS happens on output, by encoding for the context it is written into
 * (JSON by Jackson, HTML by Thymeleaf th:text).
 */
@Entity
@Table(name = "reviews")
public class Review {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private long productId;

    @Column(nullable = false, length = 40)
    private String author;               // username from the Authentication, never from the body

    @Column(nullable = false)
    private int stars;

    @Column(nullable = false, length = 1000)
    private String text;

    @Column(nullable = false)
    private Instant createdAt;

    protected Review() {}                 // for JPA

    public Review(long productId, String author, int stars, String text) {
        this.productId = productId;
        this.author = author;
        this.stars = stars;
        this.text = text;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public long getProductId() { return productId; }
    public String getAuthor() { return author; }
    public int getStars() { return stars; }
    public String getText() { return text; }
    public Instant getCreatedAt() { return createdAt; }
}
