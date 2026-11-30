package edu.itc.shop.web;

import edu.itc.shop.service.AccountService;
import edu.itc.shop.service.AuditService;
import edu.itc.shop.web.dto.AuditEntryResponse;
import edu.itc.shop.web.dto.RoleChangeRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Admin-only endpoints (URL rule /api/admin/** hasRole('ADMIN') + @PreAuthorize in the services). */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AuditService audit;
    private final AccountService accounts;

    public AdminController(AuditService audit, AccountService accounts) {
        this.audit = audit;
        this.accounts = accounts;
    }

    @GetMapping("/audit")
    public List<AuditEntryResponse> audit(@RequestParam(required = false) String username) {
        return audit.find(username).stream().map(AuditEntryResponse::from).toList();
    }

    @PutMapping("/users/{username}/roles")
    public Map<String, Object> changeRoles(@PathVariable String username,
                                           @Valid @RequestBody RoleChangeRequest req, Authentication auth) {
        var acc = accounts.changeRoles(username, req.roles(), auth.getName());
        return Map.of("username", acc.getUsername(), "roles", acc.getRoles());
    }
}
