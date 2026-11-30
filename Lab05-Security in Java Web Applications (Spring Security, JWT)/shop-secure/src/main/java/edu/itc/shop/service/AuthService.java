package edu.itc.shop.service;

import edu.itc.shop.domain.AuditType;
import edu.itc.shop.security.TokenService;
import edu.itc.shop.web.dto.TokenResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Login, refresh and logout. Kept out of AuthController so the controller only maps HTTP.
 *
 * <p>login is deliberately NOT @Transactional: the lockout listener must commit the failed-attempt
 * counter even though authenticate(...) throws.
 */
@Service
public class AuthService {

    private final AuthenticationManager authManager;
    private final TokenService tokens;
    private final RefreshTokenService refreshTokens;
    private final LoginRateLimiter rateLimiter;
    private final UserDetailsService users;
    private final AuditService audit;

    public AuthService(AuthenticationManager authManager, TokenService tokens, RefreshTokenService refreshTokens,
                       LoginRateLimiter rateLimiter, UserDetailsService users, AuditService audit) {
        this.authManager = authManager;
        this.tokens = tokens;
        this.refreshTokens = refreshTokens;
        this.rateLimiter = rateLimiter;
        this.users = users;
        this.audit = audit;
    }

    /** @throws RateLimitedException (429) before the password is even checked
     *  @throws org.springframework.security.core.AuthenticationException (generic 401) */
    public TokenResponse login(String username, String password, String clientIp) {
        rateLimiter.check(clientIp, username);
        Authentication auth = authManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(username, password));
        var refresh = refreshTokens.issue(auth.getName(), UUID.randomUUID());   // new family per login
        return tokens.issue(auth).withRefresh(refresh.rawToken(), refreshTokens.ttl().toSeconds());
    }

    /** Old refresh token -> new access token + new refresh token (rotation). */
    public TokenResponse refresh(String rawRefreshToken) {
        var next = refreshTokens.rotate(rawRefreshToken);
        String username = next.entity().getUsername();

        // roles are re-read from the database: a role change or a lock takes effect at the next refresh
        UserDetails user;
        try {
            user = users.loadUserByUsername(username);
        } catch (UsernameNotFoundException e) {
            refreshTokens.revokeFamily(next.entity().getFamilyId());
            throw new InvalidRefreshTokenException("user gone");
        }
        if (!user.isEnabled() || !user.isAccountNonLocked()) {
            refreshTokens.revokeFamily(next.entity().getFamilyId());
            throw new InvalidRefreshTokenException("account disabled or locked");
        }

        Authentication auth = UsernamePasswordAuthenticationToken.authenticated(
                user.getUsername(), null, user.getAuthorities());
        audit.record(AuditType.TOKEN_REFRESHED, username, "family=" + next.entity().getFamilyId());
        return tokens.issue(auth).withRefresh(next.rawToken(), refreshTokens.ttl().toSeconds());
    }

    /** Revokes the whole family of the presented refresh token. Always succeeds (no token oracle). */
    public void logout(String rawRefreshToken) {
        refreshTokens.revokeFamilyOf(rawRefreshToken).ifPresent(t ->
                audit.record(AuditType.LOGOUT, t.getUsername(), "family=" + t.getFamilyId()));
    }
}
