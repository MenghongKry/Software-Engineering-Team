package edu.itc.shop.repository;

import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@Sql("/fixtures/products.sql")
@DisplayName("Product derived queries with an SQL fixture")
class ProductQueryTest {

    @Autowired ProductRepository repo;

    @Test
    @DisplayName("countByPriceCentsLessThan(2000) counts the two cheap products")
    void countsProductsCheaperThan2000() {
        assertThat(repo.countByPriceCentsLessThan(2000)).isEqualTo(2);
    }
}
