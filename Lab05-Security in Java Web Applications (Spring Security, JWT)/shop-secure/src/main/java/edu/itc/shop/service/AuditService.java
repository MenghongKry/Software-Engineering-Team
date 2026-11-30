package edu.itc.shop.service;

import edu.itc.shop.domain.AuditType;
import edu.itc.shop.domain.SecurityAudit;
import edu.itc.shop.repository.SecurityAuditRepository;
import edu.itc.shop.security.RequestIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;
import java.util.List;

/**
 * Writes the security_audit table. REQUIRES_NEW: the audit row is committed in its OWN transaction,
 * so it survives even when the surrounding business transaction rolls back (a failed refresh,
 * a denied method call, ...).
 */
@Service
public class AuditService {

    private final SecurityAuditRepository audit;

    public AuditService(SecurityAuditRepository audit) {
        this.audit = audit;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(AuditType type, String username, String detail) {
        audit.save(new SecurityAudit(Instant.now(), type, truncate(username, 40), clientIp(),
                MDC.get(RequestIdFilter.MDC_KEY), truncate(detail, 255)));
    }

    /** GET /api/admin/audit – admins only (also protected by the /api/admin/** URL rule). */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<SecurityAudit> find(String username) {
        return (username == null || username.isBlank())
                ? audit.findTop200ByOrderByIdDesc()
                : audit.findTop200ByUsernameOrderByIdDesc(username);
    }

    /** The TCP peer address. X-Forwarded-For is NOT trusted: any client can set it. */
    private static String clientIp() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest req = attrs.getRequest();
            return req.getRemoteAddr();
        }
        return null;
    }

    private static String truncate(String s, int max) {
        return (s == null || s.length() <= max) ? s : s.substring(0, max);
    }
}
