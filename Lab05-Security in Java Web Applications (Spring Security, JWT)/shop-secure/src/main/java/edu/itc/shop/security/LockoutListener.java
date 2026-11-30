package edu.itc.shop.security;

import edu.itc.shop.config.SecurityProps;
import edu.itc.shop.domain.AuditType;
import edu.itc.shop.repository.UserAccountRepository;
import edu.itc.shop.service.AuditService;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationFailureLockedEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Lockout driven by authentication events, not by the controller. Only username/password logins
 * count (Bearer-token requests are authentications too, but their "name" is the raw token).
 *
 * <p>The client never learns about the lock: DaoAuthenticationProvider throws LockedException,
 * which ApiExceptionHandler turns into the same "Bad credentials" 401 as a wrong password.
 */
@Component
public class LockoutListener {

    private final UserAccountRepository users;
    private final AuditService audit;
    private final SecurityProps props;

    public LockoutListener(UserAccountRepository users, AuditService audit, SecurityProps props) {
        this.users = users;
        this.audit = audit;
        this.props = props;
    }

    @EventListener
    @Transactional
    public void onBadCredentials(AuthenticationFailureBadCredentialsEvent e) {
        if (!(e.getAuthentication() instanceof UsernamePasswordAuthenticationToken)) return;
        String username = e.getAuthentication().getName();
        users.findByUsername(username).ifPresentOrElse(u -> {
            boolean lockedNow = u.registerFailure(Instant.now(), props.maxFailedLogins(), props.lockoutDuration());
            if (lockedNow) {
                audit.record(AuditType.LOCKED, username, "locked until " + u.getLockedUntil());
            } else {
                audit.record(AuditType.LOGIN_FAILED, username, "attempt " + u.getFailedAttempts());
            }
        }, () -> audit.record(AuditType.LOGIN_FAILED, username, "unknown user"));
    }

    /** A login attempt while the account is locked (right or wrong password alike). */
    @EventListener
    public void onLocked(AuthenticationFailureLockedEvent e) {
        if (!(e.getAuthentication() instanceof UsernamePasswordAuthenticationToken)) return;
        audit.record(AuditType.LOCKED, e.getAuthentication().getName(), "login attempt while locked");
    }

    @EventListener
    @Transactional
    public void onSuccess(AuthenticationSuccessEvent e) {
        if (!(e.getAuthentication() instanceof UsernamePasswordAuthenticationToken)) return;
        String username = e.getAuthentication().getName();
        users.findByUsername(username).ifPresent(u -> u.registerSuccess());
        audit.record(AuditType.LOGIN_OK, username, null);
    }
}
