package edu.itc.shop.web;

import java.net.URI;
import java.util.List;

import edu.itc.shop.domain.Money;
import edu.itc.shop.security.JwtService;
import edu.itc.shop.service.PriceClient;
import edu.itc.shop.web.dto.CreateProduct;
import edu.itc.shop.web.dto.ProductDto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

/**
 * The whole application on a random port: real HTTP, the real security chain with a real JWT, the real
 * controller, service and repository on H2 (profile "test"). Only the external price API is replaced.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@ActiveProfiles("test")
@DisplayName("Product API over real HTTP")
class ProductApiIT {

    @Autowired TestRestTemplate rest;

    @Autowired JwtService jwt;

    @MockitoBean PriceClient prices;

    @Test
    @DisplayName("an admin creates a product (201 + Location) and reads it back from that location")
    void createThenReadBack() {
        given(prices.currentPrice("IT-01")).willReturn(Money.of("49.90"));
        HttpHeaders headers = bearer(jwt.issue("admin", List.of("ROLE_ADMIN")));
        headers.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<ProductDto> created = rest.exchange("/api/products", HttpMethod.POST,
                new HttpEntity<>(new CreateProduct("IT-01", "Integration Keyboard"), headers), ProductDto.class);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        URI location = created.getHeaders().getLocation();
        assertThat(location).isNotNull();
        assertThat(location.getPath()).isEqualTo("/api/products/" + created.getBody().id());

        ResponseEntity<ProductDto> read = rest.exchange(location, HttpMethod.GET,
                new HttpEntity<>(headers), ProductDto.class);

        assertThat(read.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(read.getBody().name()).isEqualTo("Integration Keyboard");
        assertThat(read.getBody().priceCents()).isEqualTo(4990);
    }

    @Test
    @DisplayName("an unknown product is 404 with the problem detail \"Product 999 not found\"")
    void unknownProductIs404() {
        HttpHeaders headers = bearer(jwt.issue("alice", List.of("ROLE_USER")));

        ResponseEntity<ProblemDetail> answer = rest.exchange("/api/products/999", HttpMethod.GET,
                new HttpEntity<>(headers), ProblemDetail.class);

        assertThat(answer.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(answer.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(answer.getBody().getDetail()).isEqualTo("Product 999 not found");
    }

    private static HttpHeaders bearer(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }
}
