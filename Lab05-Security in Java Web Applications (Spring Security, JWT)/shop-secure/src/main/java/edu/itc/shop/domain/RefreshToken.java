package edu.itc.shop.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * An opaque refresh token. Only the SHA-256 hash is stored: a database leak does not leak usable
 * tokens. All tokens created from one login share a familyId; rotation revokes the presented token
 * and links it to its successor (replacedBy).
 */
@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(nullable = false, length = 40)
    private String username;

    @Column(name = "family_id", nullable = false)
    private UUID familyId;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "replaced_by")
    private Long replacedBy;

    protected RefreshToken() {}

    public RefreshToken(String tokenHash, String username, UUID familyId, Instant expiresAt) {
        this.tokenHash = tokenHash;
        this.username = username;
        this.familyId = familyId;
        this.expiresAt = expiresAt;
    }

    public boolean isRevoked() { return revokedAt != null; }
    public boolean isExpired() { return Instant.now().isAfter(expiresAt); }

    /** Rotation: this token is used up and replaced by {@code successorId}. */
    public void revoke(Long successorId) {
        if (revokedAt == null) revokedAt = Instant.now();
        if (successorId != null) replacedBy = successorId;
    }

    public Long getId() { return id; }
    public String getTokenHash() { return tokenHash; }
    public String getUsername() { return username; }
    public UUID getFamilyId() { return familyId; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getRevokedAt() { return revokedAt; }
    public Long getReplacedBy() { return replacedBy; }

    @Override
    public String toString() {      // never print the hash
        return "RefreshToken{id=" + id + ", username='" + username + "', family=" + familyId
                + ", revoked=" + isRevoked() + "}";
    }
}
