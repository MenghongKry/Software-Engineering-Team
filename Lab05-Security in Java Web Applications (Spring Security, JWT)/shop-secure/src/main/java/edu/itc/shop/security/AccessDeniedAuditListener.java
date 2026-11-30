package edu.itc.shop.security;

import edu.itc.shop.domain.AuditType;
import edu.itc.shop.service.AuditService;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authorization.event.AuthorizationDeniedEvent;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/** Challenge: every access denial of a logged-in user lands in security_audit as ACCESS_DENIED. */
@Component
public class AccessDeniedAuditListener {

    private final AuditService audit;

    public AccessDeniedAuditListener(AuditService audit) {
        this.audit = audit;
    }

    @EventListener
    public void onDenied(AuthorizationDeniedEvent<?> e) {
        Authentication auth = e.getAuthentication().get();
        if (auth == null || auth instanceof AnonymousAuthenticationToken) return;   // -> 401, not a denial
        audit.record(AuditType.ACCESS_DENIED, auth.getName(), SecurityEventLogger.describe(e.getSource()));
    }
}
