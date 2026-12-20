package edu.itc.shop.repository;

import edu.itc.shop.domain.Product;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static edu.itc.shop.testing.ProductBuilder.aProduct;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The repository on a real PostgreSQL 17 in Docker. {@code @ServiceConnection} hands the container's URL,
 * user and password to Spring, so there are no datasource properties here.
 *
 * <p>Without Docker the whole class is reported as skipped, not failed: that is the H2 fallback.
 */
@DataJpaTest
@Testcontainers(disabledWithoutDocker = true)
@DisplayName("ProductRepository on PostgreSQL")
class ProductRepositoryPostgresIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired TestEntityManager em;

    @Autowired ProductRepository repo;

    @Test
    @DisplayName("findByNameContainingIgnoreCase runs on real PostgreSQL")
    void derivedQueryRunsOnRealPostgres() {
        em.persist(aProduct().withSku("KB-01").withName("Mechanical Keyboard").build());
        em.persist(aProduct().withSku("MS-01").withName("Mouse").build());
        em.flush();
        em.clear();

        assertThat(repo.findByNameContainingIgnoreCase("KEYBOARD"))
                .extracting(Product::sku)
                .containsExactly("KB-01");
    }

    @Test
    @DisplayName("the native ILIKE query matches % and _ patterns, ignores case and sorts by name")
    void nativeIlikeQueryRunsOnPostgres() {
        em.persist(aProduct().withSku("KB-01").withName("Mechanical Keyboard").build());
        em.persist(aProduct().withSku("KB-02").withName("Compact keyboard").build());
        em.persist(aProduct().withSku("CB-01").withName("USB-C cable").build());
        em.flush();
        em.clear();

        assertThat(repo.searchByPattern("%KEY%"))
                .extracting(Product::name)
                .containsExactly("Compact keyboard", "Mechanical Keyboard");
        assertThat(repo.searchByPattern("usb-_ cable"))
                .extracting(Product::sku)
                .containsExactly("CB-01");
    }
}
