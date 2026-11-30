package edu.itc.shop;

import edu.itc.shop.service.LoginRateLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Task 5: CORS, security headers, stored XSS, deny-by-default outside /api, security log with request ids. */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "JWT_SECRET=hardening-test-secret-0123456789-abcdefghijklmnop",   // test-only value
        "shop.seed.customer-password=Alice-pass-123",
        "shop.seed.admin-password=Admin-pass-123"
})
@ExtendWith(OutputCaptureExtension.class)
class HardeningIT {

    static final String XSS = "<img src=x onerror=\"document.title='pwned'\">";

    @Autowired MockMvc mvc;
    @Autowired LoginRateLimiter rateLimiter;

    @BeforeEach
    void freshLimiter() {
        rateLimiter.reset();
    }

    private String login(String user, String pw) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(user, pw)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Matcher m = Pattern.compile("\"token\":\"([^\"]+)\"").matcher(body);
        assertThat(m.find()).isTrue();
        return m.group(1);
    }

    @Test
    void corsPreflightAllowsOnlyTheFrontEndOrigin() throws Exception {
        mvc.perform(options("/api/orders")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().string("Access-Control-Allow-Methods", containsString("POST")))
                .andExpect(header().string("Access-Control-Max-Age", "3600"));

        mvc.perform(options("/api/orders")
                        .header("Origin", "http://evil.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void securityHeadersAreSent() throws Exception {
        mvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Strict-Transport-Security", "max-age=31536000 ; includeSubDomains"))
                .andExpect(header().string("Content-Security-Policy",
                        "default-src 'self'; frame-ancestors 'none'; object-src 'none'"))
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"))
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(header().doesNotExist("Set-Cookie"));
    }

    @Test
    void storedXssIsStoredUnchangedButRenderedHarmlessly() throws Exception {
        String token = login("alice", "Alice-pass-123");
        mvc.perform(post("/api/reviews").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":2,\"stars\":1,\"text\":\"<img src=x onerror=\\\"document.title='pwned'\\\">\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.author").value("alice"));

        // (a) JSON API: same characters, JSON-encoded, served as application/json + nosniff
        mvc.perform(get("/api/products/2/reviews"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(jsonPath("$[-1:].text").value(XSS));

        // (b) HTML page with th:text: the payload is visible text, not markup
        mvc.perform(get("/products/2/reviews.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString(
                        "&lt;img src=x onerror=&quot;document.title=&#39;pwned&#39;&quot;&gt;")))
                .andExpect(content().string(not(containsString(XSS))));
    }

    @Test
    void reviewValidationAndAuthentication() throws Exception {
        mvc.perform(post("/api/reviews").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":2,\"stars\":5,\"text\":\"anon\"}"))
                .andExpect(status().isUnauthorized());

        String token = login("alice", "Alice-pass-123");
        mvc.perform(post("/api/reviews").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":2,\"stars\":9,\"text\":\"" + "x".repeat(1001) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void everythingOutsideTheApiAndTheReviewPageIsDenied() throws Exception {
        mvc.perform(get("/h2-console")).andExpect(status().isForbidden());
        mvc.perform(get("/actuator/env")).andExpect(status().isForbidden());
    }

    @Test
    void securityLoggerWritesFailedLoginSuccessAndDenialWithRequestIds(CapturedOutput output) throws Exception {
        mvc.perform(post("/api/auth/login").header("X-Request-Id", "rid-fail-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("X-Request-Id", "rid-fail-1"));
        String token = login("alice", "Alice-pass-123");
        mvc.perform(post("/api/orders/1/ship").header("Authorization", "Bearer " + token)
                        .header("X-Request-Id", "rid-deny-1"))
                .andExpect(status().isForbidden());

        assertThat(output.getOut())
                .contains("rid=rid-fail-1 SECURITY : login.failed user=alice reason=BadCredentialsException")
                .containsPattern("rid=\\S+ SECURITY : login.ok user=alice type=UsernamePasswordAuthenticationToken")
                .contains("rid=rid-deny-1 SECURITY : access.denied user=alice object=POST /api/orders/1/ship")
                .doesNotContain("wrong-password")
                .doesNotContain(token);
    }

    @Test
    void forgedRequestIdIsReplaced() throws Exception {
        mvc.perform(get("/api/products").header("X-Request-Id", "evil\nINFO fake log line"))
                .andExpect(header().string("X-Request-Id", not(containsString("evil"))));
    }
}
