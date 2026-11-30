package edu.itc.shop;

import edu.itc.shop.config.JwtConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** End-to-end over real HTTP: login -> token -> protected call -> expired token. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {
        "JWT_SECRET=test-secret-0123456789-abcdefghijklmnopqrstuvwxyz",   // 48 test chars
        "shop.seed.customer-password=Alice-pass-123",
        "shop.seed.admin-password=Admin-pass-123"
})
class AuthFlowIT {

    @LocalServerPort int port;
    @Autowired JwtEncoder encoder;
    @Autowired JwtDecoder decoder;

    private RestClient http() {
        return RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .defaultStatusHandler(status -> true, (req, res) -> { })   // assert on 4xx instead of throwing
                .build();
    }

    @SuppressWarnings("unchecked")
    private ResponseEntity<Map<String, Object>> login(String username, String password) {
        return (ResponseEntity<Map<String, Object>>) (ResponseEntity<?>) http().post().uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("username", username, "password", password))
                .retrieve().toEntity(Map.class);
    }

    @Test
    void loginReturnsSignedTokenWithExpectedClaims() {
        var res = login("alice", "Alice-pass-123");

        assertThat(res.getStatusCode().value()).isEqualTo(200);
        assertThat(res.getHeaders().get(HttpHeaders.SET_COOKIE)).isNull();
        assertThat(res.getBody()).containsEntry("tokenType", "Bearer").containsEntry("expiresIn", 900);

        Jwt jwt = decoder.decode((String) res.getBody().get("token"));
        assertThat(jwt.getHeaders()).containsEntry("alg", "HS256");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo(JwtConfig.ISSUER);
        assertThat(jwt.getSubject()).isEqualTo("alice");
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("ROLE_CUSTOMER");
        assertThat(jwt.getId()).isNotBlank();
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(15));
    }

    @Test
    void tokenGrantsAccessWithoutSession() {
        String token = (String) login("alice", "Alice-pass-123").getBody().get("token");

        var res = http().get().uri("/api/orders")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve().toEntity(String.class);

        assertThat(res.getStatusCode().value()).isEqualTo(200);
        assertThat(res.getHeaders().get(HttpHeaders.SET_COOKIE)).isNull();
    }

    @Test
    void wrongPasswordGetsGeneric401() {
        var wrongPw = login("alice", "wrong");
        var unknownUser = login("nobody", "wrong");

        for (var res : List.of(wrongPw, unknownUser)) {
            assertThat(res.getStatusCode().value()).isEqualTo(401);
            assertThat(res.getHeaders().getContentType().isCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)).isTrue();
            assertThat(res.getBody()).containsEntry("detail", "Bad credentials");
        }
    }

    @Test
    void expiredTokenGets401MentioningExpiry() {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtConfig.ISSUER).subject("alice")
                .issuedAt(now.minusSeconds(1000))
                .expiresAt(now.minusSeconds(120))          // beyond the 60 s clock skew
                .claim("roles", List.of("ROLE_CUSTOMER"))
                .build();
        String expired = encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();

        var res = http().get().uri("/api/orders")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + expired)
                .retrieve().toEntity(Map.class);

        assertThat(res.getStatusCode().value()).isEqualTo(401);
        assertThat(res.getHeaders().getFirst(HttpHeaders.WWW_AUTHENTICATE))
                .startsWith("Bearer").contains("error=\"invalid_token\"");
        assertThat(res.getHeaders().getContentType().isCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)).isTrue();
        assertThat((String) res.getBody().get("detail")).containsIgnoringCase("expired");
    }
}
