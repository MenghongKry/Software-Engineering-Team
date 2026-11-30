package edu.itc.shop.web;

import edu.itc.shop.domain.Review;
import edu.itc.shop.service.ReviewService;
import edu.itc.shop.web.dto.ReviewRequest;
import edu.itc.shop.web.dto.ReviewResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/**
 * JSON API for reviews. Jackson writes the text as a JSON string (quotes and backslashes escaped),
 * the response is application/json and X-Content-Type-Options: nosniff stops a browser from
 * "guessing" it is HTML, so a stored payload cannot execute through this API.
 */
@RestController
public class ReviewController {

    private final ReviewService reviews;

    public ReviewController(ReviewService reviews) {
        this.reviews = reviews;
    }

    @PostMapping("/api/reviews")
    public ResponseEntity<ReviewResponse> add(@Valid @RequestBody ReviewRequest req, Authentication auth) {
        Review saved = reviews.add(auth.getName(), req.productId(), req.stars(), req.text());
        return ResponseEntity.created(URI.create("/api/products/" + saved.getProductId() + "/reviews"))
                .body(ReviewResponse.from(saved));
    }

    @GetMapping("/api/products/{id}/reviews")
    public List<ReviewResponse> forProduct(@PathVariable long id) {
        return reviews.forProduct(id).stream().map(ReviewResponse::from).toList();
    }
}
