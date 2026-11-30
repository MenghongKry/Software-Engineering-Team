package edu.itc.shop.config;

import edu.itc.shop.security.ProblemAuthenticationEntryPoint;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;

import java.nio.charset.StandardCharsets;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain api(HttpSecurity http, JwtAuthenticationConverter conv) throws Exception {

        // one 401 writer for "no token" (exceptionHandling) and "bad/expired token" (resource server)
        AuthenticationEntryPoint unauthorized = new ProblemAuthenticationEntryPoint();

        http.authorizeHttpRequests(auth -> auth

                        // Public GET requests
                        .requestMatchers(HttpMethod.GET, "/api/products/**").permitAll()

                        // Public login and registration (must be BEFORE the /api/** rule)
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/register").permitAll()

                        // Only ADMIN can DELETE
                        .requestMatchers(HttpMethod.DELETE, "/api/products/**").hasRole("ADMIN")

                        // Shipping is admin-only (URL rule = defence in depth; OrderService also checks it)
                        .requestMatchers(HttpMethod.POST, "/api/orders/*/ship").hasRole("ADMIN")

                        // Other API requests require authentication
                        .requestMatchers("/api/**").authenticated()

                        // Deny all remaining requests
                        .anyRequest().denyAll()
                )

                // Bearer JWT validated by our JwtDecoder (HTTP Basic is gone); "roles" claim -> authorities
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.jwtAuthenticationConverter(conv))
                        .authenticationEntryPoint(unauthorized))

                // Disable form login
                .formLogin(form -> form.disable())

                // CSRF disabled: this chain authenticates ONLY via the Authorization: Bearer header.
                // The browser never attaches that header on its own (no cookies, no session), so a
                // cross-site request cannot ride on the victim's credentials.
                .csrf(csrf -> csrf.disable())

                // Stateless: no HttpSession is created or used, so no JSESSIONID / Set-Cookie
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // Custom 401 and 403 responses
                .exceptionHandling(exceptions -> exceptions

                        // 401 Unauthorized (problem+json + WWW-Authenticate: Bearer)
                        .authenticationEntryPoint(unauthorized)

                        // 403 Forbidden
                        .accessDeniedHandler((request, response, ex) -> {
                            response.setStatus(403);
                            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                            response.setContentType("application/problem+json");
                            response.getWriter().write("""
                        {"type":"about:blank","title":"Forbidden","status":403,\
                        "detail":"Access denied","instance":"%s"}
                        """.formatted(request.getRequestURI()));
                        })
                );

        return http.build();
    }
}
