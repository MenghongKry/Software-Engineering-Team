package edu.itc.shop.config;

import edu.itc.shop.domain.Product;
import edu.itc.shop.domain.ProductRepository;
import edu.itc.shop.domain.Role;
import edu.itc.shop.repository.UserAccountRepository;
import edu.itc.shop.service.AccountService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.Set;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedProducts(ProductRepository repository) {
        return args -> {
            repository.save(new Product(1, "USB-C cable", new BigDecimal("7.90"), 25));
            repository.save(new Product(2, "Keyboard", new BigDecimal("35.00"), 10));
            repository.save(new Product(3, "Mouse", new BigDecimal("19.90"), 15));
        };
    }

    @Bean
    CommandLineRunner seedUsers(AccountService accounts, UserAccountRepository repo,
                                @Value("${shop.seed.admin-password}") String adminPw,
                                @Value("${shop.seed.customer-password}") String customerPw) {
        return args -> {
            if (!repo.existsByUsername("admin")) accounts.register("admin", adminPw, Set.of(Role.ADMIN, Role.CUSTOMER));
            if (!repo.existsByUsername("alice")) accounts.register("alice", customerPw, Set.of(Role.CUSTOMER));
        };
    }
}