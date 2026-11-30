package edu.itc.shop.repository;

import edu.itc.shop.domain.AuditType;
import edu.itc.shop.domain.SecurityAudit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SecurityAuditRepository extends JpaRepository<SecurityAudit, Long> {
    List<SecurityAudit> findTop200ByOrderByIdDesc();
    List<SecurityAudit> findTop200ByUsernameOrderByIdDesc(String username);
    List<SecurityAudit> findByUsernameAndType(String username, AuditType type);
}
