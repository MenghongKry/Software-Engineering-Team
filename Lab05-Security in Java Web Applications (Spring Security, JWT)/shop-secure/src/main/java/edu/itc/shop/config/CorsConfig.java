package edu.itc.shop.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.Duration;
import java.util.List;

/**
 * CORS for exactly one front-end origin (the Vite dev server). Any other Origin gets no
 * Access-Control-Allow-Origin header, so the browser refuses to hand the response to that page.
 * Picked up by http.cors(Customizer.withDefaults()) in SecurityConfig.
 */
@Configuration
public class CorsConfig {

    @Bean
    CorsConfigurationSource corsConfigurationSource(SecurityProps props) {
        CorsConfiguration api = new CorsConfiguration();
        api.setAllowedOrigins(List.of(props.corsAllowedOrigin()));   // never "*"
        api.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));
        api.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        api.setExposedHeaders(List.of("Location"));
        api.setAllowCredentials(false);                               // Bearer header, no cookies
        api.setMaxAge(Duration.ofHours(1));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", api);
        return source;
    }
}
