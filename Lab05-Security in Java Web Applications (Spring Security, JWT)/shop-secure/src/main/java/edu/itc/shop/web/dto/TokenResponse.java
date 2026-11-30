package edu.itc.shop.web.dto;

/** expiresIn is in seconds (900 for the default 15 min TTL). */
public record TokenResponse(String token, String tokenType, long expiresIn) {
}
