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
 */
@Validated
@ConfigurationProperties("shop.security")
public record SecurityProps(
        @NotBlank @Size(min = 32) String jwtSecret,
        @NotNull Duration accessTokenTtl) {
}
