package edu.itc.shop.security;

import java.util.List;

import edu.itc.shop.service.ProductService;
import edu.itc.shop.web.ProductController;
import edu.itc.shop.web.dto.ProductDto;

import io.jsonwebtoken.JwtException;

import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@Import({SecurityConfig.class, JwtFilter.class})
@DisplayName("JwtFilter")
class JwtFilterTest {

    @Autowired MockMvc mvc;

    @MockitoBean ProductService service;

    @MockitoBean JwtService jwt;

    @Test
    @DisplayName("no header is 401 and the token service is never called")
    void noHeaderIs401() throws Exception {
        mvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        then(jwt).shouldHaveNoInteractions();
        then(service).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("a valid bearer token authenticates the user and allows the request")
    void validTokenAuthenticates() throws Exception {
        given(jwt.parse("good")).willReturn(new JwtClaims("alice", List.of("ROLE_USER")));
        given(service.search(null)).willReturn(List.of(
                new ProductDto(1L, "KB-01", "Mechanical Keyboard", 4990, 5)));

        mvc.perform(get("/api/products").header(HttpHeaders.AUTHORIZATION, "Bearer good"))
                .andExpect(status().isOk())
                .andExpect(authenticated().withUsername("alice"));

        then(jwt).should().parse("good");
    }

    @Test
    @DisplayName("an expired token is 401 problem+json with the exception message as detail")
    void expiredTokenIs401() throws Exception {
        given(jwt.parse("old")).willThrow(new JwtException("expired"));

        mvc.perform(get("/api/products").header(HttpHeaders.AUTHORIZATION, "Bearer old"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("expired"));

        then(service).shouldHaveNoInteractions();
    }
}
