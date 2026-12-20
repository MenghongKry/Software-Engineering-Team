package edu.itc.shop.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The rules of the {@link Product} constructor at their boundaries. Added after the mutation analysis
 * (MUTATION.md): no test showed that a price of 0 is allowed, so {@code priceCents < 0} could become
 * {@code priceCents <= 0} unnoticed.
 */
@DisplayName("Product")
class ProductTest {

    @Test
    @DisplayName("a free product (price 0) is allowed")
    void priceZeroIsAllowed() {
        Product free = new Product("FREE-01", "Sticker", 0);

        assertThat(free.priceCents()).isZero();
        assertThat(free.stock()).isZero();
    }

    @Test
    @DisplayName("a negative price is rejected with a message that names it")
    void negativePriceIsRejected() {
        assertThatThrownBy(() -> new Product("KB-01", "Keyboard", -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The price must not be negative: -1");
    }

    @Test
    @DisplayName("a negative stock is rejected")
    void negativeStockIsRejected() {
        assertThatThrownBy(() -> new Product("KB-01", "Keyboard", 100, -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The stock must not be negative: -1");
    }
}
