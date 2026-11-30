package edu.itc.shop.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.AuthenticationEntryPoint;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Single 401 entry point for the whole chain (missing token and rejected token alike).
 * BearerTokenAuthenticationEntryPoint sets the status and the RFC 6750 header
 * ({@code WWW-Authenticate: Bearer} or {@code Bearer error="invalid_token", ...});
 * we add a problem+json body whose detail stays generic: it only says "expired" when
 * the token was otherwise valid but past its exp, never which check failed.
 */
public class ProblemAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final BearerTokenAuthenticationEntryPoint bearer = new BearerTokenAuthenticationEntryPoint();

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException ex) throws IOException {
        bearer.commence(request, response, ex);   // 401 + WWW-Authenticate

        String detail;
        if (ex instanceof InvalidBearerTokenException) {
            String msg = String.valueOf(ex.getMessage());
            detail = msg.contains("expired") ? "Token expired" : "Token invalid";
        } else {
            detail = "Authentication required";
        }

        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/problem+json");
        response.getWriter().write("""
                {"type":"about:blank","title":"Unauthorized","status":401,\
                "detail":"%s","instance":"%s"}"""
                .formatted(detail, request.getRequestURI()));
    }
}
