package edu.itc.shop.service;

import edu.itc.shop.domain.AuditType;
import edu.itc.shop.domain.Role;
import edu.itc.shop.domain.UserAccount;
import edu.itc.shop.repository.UserAccountRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.TreeSet;

@Service
public class AccountService {
    private final UserAccountRepository users;
    private final PasswordEncoder encoder;
    private final AuditService audit;

    public AccountService(UserAccountRepository users, PasswordEncoder encoder, AuditService audit) {
        this.users = users;
        this.encoder = encoder;
        this.audit = audit;
    }

    /** Challenge: admins change roles; every change is audited as ROLE_CHANGED. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public UserAccount changeRoles(String username, Set<Role> roles, String changedBy) {
        UserAccount acc = users.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("User not found: " + username));
        Set<Role> old = Set.copyOf(acc.getRoles());
        acc.setRoles(roles);
        audit.record(AuditType.ROLE_CHANGED, username,
                "by=" + changedBy + " old=" + new TreeSet<>(old) + " new=" + new TreeSet<>(roles));
        return acc;
    }

    @Transactional
    public UserAccount register(String username, String rawPassword, Set<Role> roles) {
        if (users.existsByUsername(username)) throw new UsernameTakenException(username);
        return users.save(new UserAccount(username, encoder.encode(rawPassword), roles));
    }
}
