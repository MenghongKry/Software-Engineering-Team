package edu.itc.shop.config;

import edu.itc.shop.domain.Product;
import edu.itc.shop.domain.ProductRepository;
import edu.itc.shop.domain.Role;
import edu.itc.shop.repository.UserAccountRepository;
import edu.itc.shop.service.AccountService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.Set;

@Configuration
public class DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    @Bean
    CommandLineRunner seedProducts(ProductRepository repository) {
        return args -> {
            repository.save(new Product(1, "USB-C cable", new BigDecimal("7.90"), 25));
            repository.save(new Product(2, "Keyboard", new BigDecimal("35.00"), 10));
            repository.save(new Product(3, "Mouse", new BigDecimal("19.90"), 15));
        };
    }

    /**
     * Seeds admin and alice idempotently. The passwords come ONLY from the environment
     * (SHOP_SEED_ADMIN_PASSWORD / SHOP_SEED_CUSTOMER_PASSWORD via application.yml placeholders);
     * when one is not set, that user is skipped instead of falling back to a literal in git.
     */
    @Bean
    CommandLineRunner seedUsers(AccountService accounts, UserAccountRepository repo,
                                @Value("${shop.seed.admin-password:}") String adminPw,
                                @Value("${shop.seed.customer-password:}") String customerPw) {
        return args -> {
            seed(accounts, repo, "admin", adminPw, Set.of(Role.ADMIN, Role.CUSTOMER), "SHOP_SEED_ADMIN_PASSWORD");
            seed(accounts, repo, "alice", customerPw, Set.of(Role.CUSTOMER), "SHOP_SEED_CUSTOMER_PASSWORD");
        };
    }

    private static void seed(AccountService accounts, UserAccountRepository repo, String username,
                             String rawPassword, Set<Role> roles, String envName) {
        if (repo.existsByUsername(username)) return;
        if (rawPassword == null || rawPassword.isBlank()) {
            log.warn("{} not set: user '{}' is not seeded", envName, username);
            return;
        }
        accounts.register(username, rawPassword, roles);
    }
}
