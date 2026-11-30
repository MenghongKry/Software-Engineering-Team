package edu.itc.shop.web.dto;

import edu.itc.shop.domain.AuditType;
import edu.itc.shop.domain.SecurityAudit;

import java.time.Instant;

public record AuditEntryResponse(Long id, Instant at, AuditType type, String username,
                                 String ip, String requestId, String detail) {
    public static AuditEntryResponse from(SecurityAudit a) {
        return new AuditEntryResponse(a.getId(), a.getAt(), a.getType(), a.getUsername(),
                a.getIp(), a.getRequestId(), a.getDetail());
    }
}
