package edu.itc.shop.config;

import edu.itc.shop.security.ProblemAccessDeniedHandler;
import edu.itc.shop.security.ProblemAuthenticationEntryPoint;
import edu.itc.shop.security.RequestIdFilter;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationEventPublisher;
import org.springframework.security.authorization.SpringAuthorizationEventPublisher;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

/**
 * Two filter chains, both deny-by-default:
 * <ol>
 *   <li>{@code /api/**}: stateless JSON API, Bearer JWT only (no cookies, no session, CSRF off).</li>
 *   <li>everything else: the public server-rendered review page and the error page; any other URL is denied.</li>
 * </ol>
 * See docs/csrf.md for the per-chain CSRF decision.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    static final String CSP = "default-src 'self'; frame-ancestors 'none'; object-src 'none'";

    @Bean
    @Order(1)
    SecurityFilterChain api(HttpSecurity http, JwtAuthenticationConverter conv) throws Exception {

        // one 401 writer for "no token" (exceptionHandling) and "bad/expired token" (resource server)
        AuthenticationEntryPoint unauthorized = new ProblemAuthenticationEntryPoint();

        http.securityMatcher("/api/**")
                .authorizeHttpRequests(auth -> auth
                        // CORS preflights carry no credentials; the CorsFilter answers them before this rule
                        .requestMatchers(HttpMethod.GET, "/api/products/**").permitAll()   // incl. /api/products/{id}/reviews
                        .requestMatchers("/api/auth/**").permitAll()                       // login, refresh, logout
                        .requestMatchers(HttpMethod.POST, "/api/register").permitAll()
                        .requestMatchers(HttpMethod.DELETE, "/api/products/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/orders/*/ship").hasRole("ADMIN")
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")                 // challenge: audit log
                        .anyRequest().authenticated())

                // Task 5: only http://localhost:5173 (CorsConfig)
                .cors(Customizer.withDefaults())

                // Bearer JWT validated by our JwtDecoder (HTTP Basic is gone); "roles" claim -> authorities
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.jwtAuthenticationConverter(conv))
                        .authenticationEntryPoint(unauthorized))

                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())

                // CSRF disabled: this chain accepts Bearer tokens only, never cookies (see docs/csrf.md).
                // The browser never attaches the Authorization header by itself, so a cross-site
                // request cannot ride on the victim's credentials.
                .csrf(csrf -> csrf.disable())

                // Stateless: no HttpSession is created or used, so no JSESSIONID / Set-Cookie
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .headers(SecurityConfig::hardenedHeaders)

                .exceptionHandling(e -> e
                        .authenticationEntryPoint(unauthorized)               // 401 problem+json
                        .accessDeniedHandler(new ProblemAccessDeniedHandler())) // 403 problem+json

                // request id first, so even a rejected Bearer token is logged with its rid
                .addFilterBefore(new RequestIdFilter(), BearerTokenAuthenticationFilter.class);

        return http.build();
    }

    /** Everything outside /api/**: the Thymeleaf review page is public, the rest is denied. */
    @Bean
    @Order(2)
    SecurityFilterChain pages(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/products/*/reviews.html").permitAll()
                        .requestMatchers("/error").permitAll()      // Boot's error page must stay reachable
                        .anyRequest().denyAll())
                // no login of any kind on this chain: it accepts no credentials at all.
                // CSRF stays ENABLED (default): the chain only allows GET, and if a form is ever added
                // the token protection is already on.
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(SecurityConfig::hardenedHeaders)
                .addFilterBefore(new RequestIdFilter(), AuthorizationFilter.class);
        return http.build();
    }

    /** X-Frame-Options DENY, HSTS 1 year incl. subdomains, CSP, Referrer-Policy (nosniff is on by default). */
    private static void hardenedHeaders(HeadersConfigurer<HttpSecurity> h) {
        h.frameOptions(f -> f.deny())
         .httpStrictTransportSecurity(hsts -> hsts
                 .includeSubDomains(true)
                 .maxAgeInSeconds(31_536_000)
                 // HSTS is only meaningful over HTTPS; also send it on plain HTTP so the header
                 // can be verified with curl against localhost in this lab
                 .requestMatcher(request -> true))
         .contentSecurityPolicy(csp -> csp.policyDirectives(CSP))
         .referrerPolicy(r -> r.policy(ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN));
    }

    /** Publishes AuthorizationDeniedEvent (URL and method level) so SecurityEventLogger can log it. */
    @Bean
    AuthorizationEventPublisher authorizationEventPublisher(ApplicationEventPublisher publisher) {
        return new SpringAuthorizationEventPublisher(publisher);
    }
}
