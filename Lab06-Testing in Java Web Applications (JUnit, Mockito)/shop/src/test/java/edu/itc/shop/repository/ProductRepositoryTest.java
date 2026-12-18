package edu.itc.shop.repository;

import edu.itc.shop.domain.Product;

import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ActiveProfiles;

import jakarta.persistence.PersistenceException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static edu.itc.shop.testing.ProductBuilder.aProduct;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
@DisplayName("ProductRepository")
class ProductRepositoryTest {

    @Autowired TestEntityManager em;

    @Autowired ProductRepository repo;

    @Test
    @DisplayName("findByNameContainingIgnoreCase finds a product whatever the case")
    void findsByNameIgnoringCase() {
        em.persist(aProduct().withSku("KB-01").withName("Mechanical Keyboard").build());
        em.persist(aProduct().withSku("MS-01").withName("Mouse").build());
        em.flush();
        em.clear();

        assertThat(repo.findByNameContainingIgnoreCase("KEYBOARD"))
                .extracting(Product::sku)
                .containsExactly("KB-01");
    }

    @Test
    @DisplayName("findBySku returns the matching product and empty for an unknown SKU")
    void findsBySku() {
        em.persist(aProduct().withSku("KB-01").withName("Mechanical Keyboard").build());
        em.persist(aProduct().withSku("MS-01").withName("Mouse").build());
        em.flush();
        em.clear();

        assertThat(repo.findBySku("KB-01"))
                .map(Product::name)
                .contains("Mechanical Keyboard");
        assertThat(repo.findBySku("nope")).isEmpty();
    }

    @Test
    @DisplayName("a duplicate SKU violates the unique constraint")
    void rejectsDuplicateSku() {
        em.persist(aProduct().withSku("KB-01").withName("Mechanical Keyboard").build());

        assertThatThrownBy(() ->
                em.persistAndFlush(aProduct().withSku("KB-01").withName("Second Keyboard").build()))
                .isInstanceOf(PersistenceException.class);
    }
}
