package edu.itc.shop.domain;

import jakarta.persistence.*;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
public class UserAccount {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String username;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private boolean enabled = true;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "role")
    private Set<Role> roles = new HashSet<>();

    /** Challenge: consecutive failed logins since the last success or lock. */
    @Column(name = "failed_attempts", nullable = false)
    private int failedAttempts;

    /** Challenge: while now < lockedUntil the account is locked (null = not locked). */
    @Column(name = "locked_until")
    private Instant lockedUntil;

    protected UserAccount() {}

    public UserAccount(String username, String passwordHash, Set<Role> roles) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.roles = new HashSet<>(roles);
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public Set<Role> getRoles() { return roles; }
    public void setRoles(Set<Role> roles) { this.roles = new HashSet<>(roles); }
    public int getFailedAttempts() { return failedAttempts; }
    public Instant getLockedUntil() { return lockedUntil; }

    public boolean isLocked(Instant now) {
        return lockedUntil != null && now.isBefore(lockedUntil);
    }

    /**
     * One more wrong password. When the threshold is reached the account locks for {@code lockFor}
     * and the counter starts again, so the next lock needs another full series of failures.
     * @return true if THIS failure locked the account
     */
    public boolean registerFailure(Instant now, int maxFailures, Duration lockFor) {
        failedAttempts++;
        if (failedAttempts >= maxFailures) {
            lockedUntil = now.plus(lockFor);
            failedAttempts = 0;
            return true;
        }
        return false;
    }

    /** Successful login: forget earlier failures and any expired lock. */
    public void registerSuccess() {
        failedAttempts = 0;
        lockedUntil = null;
    }

    @Override
    public String toString() {   // never print the hash
        return "UserAccount{id=" + id + ", username='" + username + "', roles=" + roles + "}";
    }
}
