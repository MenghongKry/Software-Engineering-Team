package edu.itc.shop.service;

import edu.itc.shop.config.SecurityProps;
import edu.itc.shop.domain.AuditType;
import edu.itc.shop.domain.RefreshToken;
import edu.itc.shop.repository.RefreshTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

/**
 * Opaque refresh tokens with rotation and reuse detection.
 * <ul>
 *   <li>issue: 32 random bytes, base64url; only sha256(raw) is stored.</li>
 *   <li>rotate: the presented token is revoked and replaced by a new one of the same family.</li>
 *   <li>a token that was already rotated is presented again -> someone holds a copy (theft):
 *       the WHOLE family is revoked, so both the thief and the victim must log in again.</li>
 * </ul>
 */
@Service
public class RefreshTokenService {

    private final RefreshTokenRepository repo;
    private final AuditService audit;
    private final Duration ttl;
    private final SecureRandom random = new SecureRandom();

    public RefreshTokenService(RefreshTokenRepository repo, AuditService audit, SecurityProps props) {
        this.repo = repo;
        this.audit = audit;
        this.ttl = props.refreshTokenTtl();
    }

    public record Issued(String rawToken, RefreshToken entity) {}

    public Duration ttl() { return ttl; }

    @Transactional
    public Issued issue(String username, UUID family) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        RefreshToken t = new RefreshToken(sha256(raw), username, family, Instant.now().plus(ttl));
        return new Issued(raw, repo.save(t));
    }

    /** noRollbackFor: the family revocation on reuse MUST be committed although we throw. */
    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public Issued rotate(String raw) {
        RefreshToken current = repo.findByTokenHash(sha256(raw))
                .orElseThrow(() -> new InvalidRefreshTokenException("unknown"));
        if (current.isRevoked()) {
            revokeFamily(current.getFamilyId());
            audit.record(AuditType.REFRESH_REUSE_DETECTED, current.getUsername(),
                    "family=" + current.getFamilyId());
            throw new InvalidRefreshTokenException("reuse");
        }
        if (current.isExpired()) throw new InvalidRefreshTokenException("expired");
        Issued next = issue(current.getUsername(), current.getFamilyId());
        current.revoke(next.entity().getId());
        return next;
    }

    /** Logout: revoke the family of this token. Unknown tokens are ignored (no oracle). */
    @Transactional
    public Optional<RefreshToken> revokeFamilyOf(String raw) {
        Optional<RefreshToken> token = repo.findByTokenHash(sha256(raw));
        token.ifPresent(t -> revokeFamily(t.getFamilyId()));
        return token;
    }

    @Transactional
    public void revokeFamily(UUID familyId) {
        repo.findByFamilyIdAndRevokedAtIsNull(familyId).forEach(t -> t.revoke(null));
    }

    static String sha256(String s) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
