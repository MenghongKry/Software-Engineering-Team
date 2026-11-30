package edu.itc.shop.web;

import edu.itc.shop.domain.ProductService;
import edu.itc.shop.service.ReviewService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Tiny server-rendered page (templates/reviews.html) used for the stored-XSS demo. */
@Controller
public class ReviewPageController {

    private final ReviewService reviews;
    private final ProductService products;

    public ReviewPageController(ReviewService reviews, ProductService products) {
        this.reviews = reviews;
        this.products = products;
    }

    @GetMapping("/products/{id}/reviews.html")
    public String page(@PathVariable long id, Model model) {
        model.addAttribute("product", products.findById(id));
        model.addAttribute("reviews", reviews.forProduct(id));
        return "reviews";
    }
}
