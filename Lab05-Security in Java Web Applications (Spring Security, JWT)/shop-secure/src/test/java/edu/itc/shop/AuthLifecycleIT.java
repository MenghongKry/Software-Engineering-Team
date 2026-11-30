package edu.itc.shop;

import edu.itc.shop.domain.AuditType;
import edu.itc.shop.domain.SecurityAudit;
import edu.itc.shop.repository.RefreshTokenRepository;
import edu.itc.shop.repository.SecurityAuditRepository;
import edu.itc.shop.repository.UserAccountRepository;
import edu.itc.shop.service.LoginRateLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Challenge, end to end over real HTTP: refresh-token rotation and reuse detection, logout,
 * lockout, rate limiting, the audit log and its admin-only endpoint.
 * Every test registers its own user, so tests do not influence each other's counters.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {
        "JWT_SECRET=lifecycle-test-secret-0123456789-abcdefghijklmnop",   // test-only value
        "shop.seed.customer-password=Alice-pass-123",
        "shop.seed.admin-password=Admin-pass-123"
})
class AuthLifecycleIT {

    static final String PASSWORD = "Correct-Horse-9";

    @LocalServerPort int port;
    @Autowired LoginRateLimiter rateLimiter;
    @Autowired SecurityAuditRepository auditRows;
    @Autowired RefreshTokenRepository refreshRows;
    @Autowired UserAccountRepository users;

    @BeforeEach
    void freshLimiter() {
        rateLimiter.reset();      // all requests come from 127.0.0.1: start every test with an empty IP window
    }

    // ---------------------------------------------------------------- helpers

    private RestClient http() {
        return RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .defaultStatusHandler(status -> true, (req, res) -> { })   // assert on 4xx instead of throwing
                .build();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private ResponseEntity<Map<String, Object>> postJson(String uri, Object body) {
        return (ResponseEntity) http().post().uri(uri).contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().toEntity(Map.class);
    }

    private String newUser() {
        String name = "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        var res = postJson("/api/register", Map.of("username", name, "password", PASSWORD));
        assertThat(res.getStatusCode().value()).isEqualTo(201);
        return name;
    }

    private ResponseEntity<Map<String, Object>> login(String user, String pw) {
        return postJson("/api/auth/login", Map.of("username", user, "password", pw));
    }

    private ResponseEntity<Map<String, Object>> refresh(String refreshToken) {
        return postJson("/api/auth/refresh", Map.of("refreshToken", refreshToken));
    }

    private int getOrders(String accessToken) {
        return http().get().uri("/api/orders")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .retrieve().toBodilessEntity().getStatusCode().value();
    }

    private List<AuditType> auditTypes(String username) {
        return auditRows.findTop200ByUsernameOrderByIdDesc(username).stream()
                .map(SecurityAudit::getType).toList();
    }

    // ---------------------------------------------------------------- refresh tokens

    @Test
    void refreshRotationAndReuseDetectionRevokeTheWholeFamily() {
        String user = newUser();

        // login -> access + refresh token
        var login = login(user, PASSWORD);
        assertThat(login.getStatusCode().value()).isEqualTo(200);
        assertThat(login.getBody()).containsEntry("tokenType", "Bearer")
                .containsEntry("expiresIn", 900).containsEntry("refreshExpiresIn", 604800);
        String access1 = (String) login.getBody().get("token");
        String refresh1 = (String) login.getBody().get("refreshToken");
        assertThat(refresh1).matches("[A-Za-z0-9_-]{43}");                         // 32 bytes, base64url
        assertThat(refreshRows.findAll()).noneMatch(t -> t.getTokenHash().equals(refresh1));   // stored hashed

        // access works
        assertThat(getOrders(access1)).isEqualTo(200);

        // refresh -> new pair; the old refresh token is now used up
        var rotated = refresh(refresh1);
        assertThat(rotated.getStatusCode().value()).isEqualTo(200);
        String access2 = (String) rotated.getBody().get("token");
        String refresh2 = (String) rotated.getBody().get("refreshToken");
        assertThat(refresh2).isNotEqualTo(refresh1);
        assertThat(access2).isNotEqualTo(access1);
        assertThat(getOrders(access2)).isEqualTo(200);

        // reuse of the OLD refresh token -> 401 and the whole family is revoked (theft detected)
        var reuse = refresh(refresh1);
        assertThat(reuse.getStatusCode().value()).isEqualTo(401);
        assertThat(reuse.getBody()).containsEntry("detail", "Refresh token invalid");

        // ... so even the newest refresh token no longer works
        assertThat(refresh(refresh2).getStatusCode().value()).isEqualTo(401);

        assertThat(auditTypes(user)).contains(AuditType.LOGIN_OK, AuditType.TOKEN_REFRESHED,
                AuditType.REFRESH_REUSE_DETECTED);
    }

    @Test
    void logoutRevokesTheFamily() {
        String user = newUser();
        String refresh1 = (String) login(user, PASSWORD).getBody().get("refreshToken");
        String refresh2 = (String) refresh(refresh1).getBody().get("refreshToken");

        var logout = http().post().uri("/api/auth/logout").contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("refreshToken", refresh2)).retrieve().toBodilessEntity();
        assertThat(logout.getStatusCode().value()).isEqualTo(204);

        assertThat(refresh(refresh2).getStatusCode().value()).isEqualTo(401);
        assertThat(auditTypes(user)).contains(AuditType.LOGOUT);
    }

    @Test
    void unknownRefreshTokenGetsTheSameGeneric401() {
        var res = refresh("this-token-was-never-issued");
        assertThat(res.getStatusCode().value()).isEqualTo(401);
        assertThat(res.getHeaders().getContentType().isCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)).isTrue();
        assertThat(res.getBody()).containsEntry("detail", "Refresh token invalid");
    }

    // ---------------------------------------------------------------- lockout + rate limit

    @Test
    void fiveFailuresLockTheAccountWithoutTellingTheClient() {
        String user = newUser();
        for (int i = 0; i < 5; i++) {
            var res = login(user, "Wrong-password-1");
            assertThat(res.getStatusCode().value()).isEqualTo(401);
            assertThat(res.getBody()).containsEntry("detail", "Bad credentials");
        }
        rateLimiter.reset();                                   // isolate the lockout from the rate limiter

        var correctButLocked = login(user, PASSWORD);
        assertThat(correctButLocked.getStatusCode().value()).isEqualTo(401);
        assertThat(correctButLocked.getBody()).containsEntry("detail", "Bad credentials");   // same as wrong pw

        var account = users.findByUsername(user).orElseThrow();
        assertThat(account.getLockedUntil()).isAfter(Instant.now().plusSeconds(14 * 60));
        assertThat(auditTypes(user)).contains(AuditType.LOGIN_FAILED, AuditType.LOCKED)
                .doesNotContain(AuditType.LOGIN_OK);
    }

    @Test
    void successfulLoginResetsTheFailureCounter() {
        String user = newUser();
        for (int i = 0; i < 3; i++) login(user, "Wrong-password-1");
        assertThat(users.findByUsername(user).orElseThrow().getFailedAttempts()).isEqualTo(3);

        assertThat(login(user, PASSWORD).getStatusCode().value()).isEqualTo(200);
        assertThat(users.findByUsername(user).orElseThrow().getFailedAttempts()).isZero();
    }

    @Test
    void sixthAttemptWithinAMinuteGets429WithRetryAfter() {
        String user = newUser();
        StringBuilder codes = new StringBuilder();
        ResponseEntity<Map<String, Object>> last = null;
        for (int i = 0; i < 6; i++) {
            last = login(user, "nope");
            codes.append(last.getStatusCode().value()).append(' ');
        }
        assertThat(codes.toString().trim()).isEqualTo("401 401 401 401 401 429");
        assertThat(last.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).matches("\\d+");
        assertThat(last.getHeaders().getContentType().isCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)).isTrue();
        assertThat(last.getBody()).containsEntry("status", 429);
    }

    // ---------------------------------------------------------------- audit log

    @Test
    void auditLogIsReadableByAdminOnlyAndRecordsDenialsAndRoleChanges() {
        String user = newUser();
        String userToken = (String) login(user, PASSWORD).getBody().get("token");

        // a customer tries an admin endpoint -> 403 + ACCESS_DENIED row
        var denied = http().get().uri("/api/admin/audit")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                .retrieve().toBodilessEntity();
        assertThat(denied.getStatusCode().value()).isEqualTo(403);

        String adminToken = (String) login("admin", "Admin-pass-123").getBody().get("token");

        // admin promotes the user -> ROLE_CHANGED
        var change = http().put().uri("/api/admin/users/{u}/roles", user)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("roles", List.of("CUSTOMER", "ADMIN")))
                .retrieve().toBodilessEntity();
        assertThat(change.getStatusCode().value()).isEqualTo(200);

        @SuppressWarnings({"unchecked", "rawtypes"})
        ResponseEntity<List<Map<String, Object>>> audit = (ResponseEntity) http().get()
                .uri("/api/admin/audit?username={u}", user)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .retrieve().toEntity(List.class);
        assertThat(audit.getStatusCode().value()).isEqualTo(200);
        assertThat(audit.getBody()).extracting(row -> row.get("type"))
                .contains("LOGIN_OK", "ACCESS_DENIED", "ROLE_CHANGED");
        assertThat(audit.getBody()).allSatisfy(row -> {
            assertThat(row.get("ip")).isEqualTo("127.0.0.1");
            assertThat(row.get("requestId")).isNotNull();
        });
        assertThat(audit.getBody().toString()).doesNotContain(PASSWORD).doesNotContain("bcrypt");
    }
}
