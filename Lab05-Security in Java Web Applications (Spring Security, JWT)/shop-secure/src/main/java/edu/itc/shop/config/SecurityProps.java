package edu.itc.shop.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * {@code shop.security.*} – bound from application.yml, whose values are placeholders only.
 * The secret itself comes from the {@code JWT_SECRET} environment variable and never lives in git.
 * Start-up fails fast if it is missing or shorter than 32 characters (HS256 needs at least 256 bits).
 *
 * <p>The other values are not secrets; they have safe defaults so a test context does not need them.
 */
@Validated
@ConfigurationProperties("shop.security")
public record SecurityProps(
        @NotBlank @Size(min = 32) String jwtSecret,
        @NotNull Duration accessTokenTtl,
        String corsAllowedOrigin,          // Task 5: the ONE front-end origin allowed by CORS
        Integer loginAttemptsPerMinute,    // challenge: rate limit per IP and per username
        Integer maxFailedLogins,           // challenge: lockout threshold
        Duration lockoutDuration,          // challenge: how long a locked account stays locked
        Duration refreshTokenTtl) {        // challenge: lifetime of an opaque refresh token

    public SecurityProps {
        if (corsAllowedOrigin == null) corsAllowedOrigin = "http://localhost:5173";
        if (loginAttemptsPerMinute == null) loginAttemptsPerMinute = 5;
        if (maxFailedLogins == null) maxFailedLogins = 5;
        if (lockoutDuration == null) lockoutDuration = Duration.ofMinutes(15);
        if (refreshTokenTtl == null) refreshTokenTtl = Duration.ofDays(7);
    }
}
