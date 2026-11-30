package edu.itc.shop.service;

import edu.itc.shop.domain.ProductService;
import edu.itc.shop.domain.Review;
import edu.itc.shop.repository.ReviewRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReviewService {

    private final ReviewRepository reviews;
    private final ProductService products;

    public ReviewService(ReviewRepository reviews, ProductService products) {
        this.reviews = reviews;
        this.products = products;
    }

    /** Any logged-in customer may review, but only under their own name. */
    @PreAuthorize("hasRole('CUSTOMER') and #author == authentication.name")
    @Transactional
    public Review add(String author, long productId, int stars, String text) {
        products.findById(productId);                       // 404 for an unknown product
        return reviews.save(new Review(productId, author, stars, text));
    }

    @Transactional(readOnly = true)
    public List<Review> forProduct(long productId) {
        products.findById(productId);
        return reviews.findByProductIdOrderByIdAsc(productId);
    }
}
