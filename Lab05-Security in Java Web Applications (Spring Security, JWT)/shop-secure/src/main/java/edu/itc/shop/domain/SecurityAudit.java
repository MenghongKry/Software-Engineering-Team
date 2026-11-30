package edu.itc.shop.domain;

import jakarta.persistence.*;

import java.time.Instant;

/** One row of the security_audit table. Never contains a password, token or hash. */
@Entity
@Table(name = "security_audit", indexes = @Index(name = "ix_audit_username", columnList = "username"))
public class SecurityAudit {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Instant at;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AuditType type;

    @Column(length = 40)
    private String username;

    @Column(length = 64)
    private String ip;

    @Column(name = "request_id", length = 64)
    private String requestId;

    @Column(length = 255)
    private String detail;

    protected SecurityAudit() {}

    public SecurityAudit(Instant at, AuditType type, String username, String ip, String requestId, String detail) {
        this.at = at;
        this.type = type;
        this.username = username;
        this.ip = ip;
        this.requestId = requestId;
        this.detail = detail;
    }

    public Long getId() { return id; }
    public Instant getAt() { return at; }
    public AuditType getType() { return type; }
    public String getUsername() { return username; }
    public String getIp() { return ip; }
    public String getRequestId() { return requestId; }
    public String getDetail() { return detail; }
}
