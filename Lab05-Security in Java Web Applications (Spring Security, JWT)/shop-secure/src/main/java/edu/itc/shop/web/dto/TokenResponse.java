package edu.itc.shop.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * expiresIn is in seconds (900 for the default 15 min TTL).
 * Challenge: login and refresh also return an opaque refreshToken (7 days = 604800 s).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TokenResponse(String token, String tokenType, long expiresIn,
                            String refreshToken, Long refreshExpiresIn) {

    public TokenResponse(String token, String tokenType, long expiresIn) {
        this(token, tokenType, expiresIn, null, null);
    }

    public TokenResponse withRefresh(String refreshToken, long refreshExpiresIn) {
        return new TokenResponse(token, tokenType, expiresIn, refreshToken, refreshExpiresIn);
    }

    /** Never print the tokens. */
    @Override
    public String toString() {
        return "TokenResponse[tokenType=" + tokenType + ", expiresIn=" + expiresIn + ", tokens=***]";
    }
}
