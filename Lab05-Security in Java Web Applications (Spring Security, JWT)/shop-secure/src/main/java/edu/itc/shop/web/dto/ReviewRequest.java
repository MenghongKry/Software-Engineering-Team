package edu.itc.shop.web.dto;

import jakarta.validation.constraints.*;

/** Body of POST /api/reviews. Size-validated, but the content is NOT filtered: output encoding handles XSS. */
public record ReviewRequest(
        @NotNull Long productId,
        @Min(1) @Max(5) int stars,
        @NotBlank @Size(max = 1000) String text) {}
