package edu.itc.shop.service;

/** Unknown, expired, revoked or reused refresh token. The reason is for logs/tests only; the client always sees the same 401. */
public class InvalidRefreshTokenException extends RuntimeException {
    private final String reason;

    public InvalidRefreshTokenException(String reason) {
        super("Refresh token invalid (" + reason + ")");
        this.reason = reason;
    }

    public String reason() { return reason; }
}
