package edu.itc.shop.web;

import edu.itc.shop.config.JwtConfig;
import edu.itc.shop.config.PasswordConfig;
import edu.itc.shop.config.SecurityConfig;
import edu.itc.shop.config.SecurityProps;
import edu.itc.shop.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * URL-level security of the order API with Bearer tokens. jwt() puts a ready-made Jwt
 * authentication in the context (it bypasses the decoder); the "not.a.jwt" test goes through
 * the real JwtConfig decoder, which is why the secret is supplied as a test property.
 */
@WebMvcTest(OrderController.class)
@Import({SecurityConfig.class, JwtConfig.class, PasswordConfig.class})
@EnableConfigurationProperties(SecurityProps.class)
@TestPropertySource(properties = "JWT_SECRET=test-secret-0123456789-abcdefghijklmnopqrstuvwxyz")
class OrderControllerSecurityTest {

    @Autowired MockMvc mvc;
    @MockitoBean OrderService orders;
    @MockitoBean UserDetailsService users;     // needed by JwtConfig's AuthenticationManager only

    @Test
    void anonymousGets401() throws Exception {
        mvc.perform(get("/api/orders"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", startsWith("Bearer")))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        verifyNoInteractions(orders);
    }

    @Test
    void customerReadsOwnOrders() throws Exception {
        when(orders.history("alice")).thenReturn(List.of());
        mvc.perform(get("/api/orders")
                        .with(jwt().jwt(j -> j.subject("alice").claim("roles", List.of("ROLE_CUSTOMER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isOk());
        verify(orders).history("alice");
    }

    @Test
    void customerCannotShip() throws Exception {
        mvc.perform(post("/api/orders/1/ship")
                        .with(jwt().jwt(j -> j.subject("alice").claim("roles", List.of("ROLE_CUSTOMER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Access denied"));
        verifyNoInteractions(orders);
    }

    @Test
    void adminShips() throws Exception {
        mvc.perform(post("/api/orders/1/ship")
                        .with(jwt().jwt(j -> j.subject("admin").claim("roles", List.of("ROLE_ADMIN")))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isNoContent());
        verify(orders).ship(1L);
    }

    @Test
    void malformedBearerTokenGets401ProblemJson() throws Exception {
        mvc.perform(get("/api/orders").header("Authorization", "Bearer not.a.jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", containsString("error=\"invalid_token\"")))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail").value("Token invalid"));
        verifyNoInteractions(orders);
    }
}
