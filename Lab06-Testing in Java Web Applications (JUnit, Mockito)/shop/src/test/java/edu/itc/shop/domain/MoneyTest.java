package edu.itc.shop.domain;

import java.math.BigDecimal;
import java.util.Currency;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Money")
class MoneyTest {

    @Test
    @DisplayName("of() keeps two decimals")
    void ofKeepsScale() {
        Money m = Money.of("10");

        assertEquals(2, m.amount().scale());
        assertEquals(new BigDecimal("10.00"), m.amount());
    }

    @Test
    @DisplayName("of(\"10.00\") is 10.00 euro")
    void ofParsesAnAmountInEuro() {
        Money m = Money.of("10.00");

        assertEquals(new BigDecimal("10.00"), m.amount());
        assertEquals(Money.EUR, m.currency());
    }

    @Test
    @DisplayName("plus() adds two amounts of the same currency")
    void plusAddsTwoAmounts() {
        Money sum = Money.of("10.00").plus(Money.of("5.50"));

        assertEquals(Money.of("15.50"), sum);
    }

    @Test
    @DisplayName("times(3) is three times the amount")
    void timesMultipliesTheAmount() {
        Money total = Money.of("2.50").times(3);

        assertEquals(Money.of("7.50"), total);
    }

    @Test
    @DisplayName("a negative amount is rejected with a message that says \"negative\"")
    void negativeAmountIsRejected() {
        IllegalArgumentException ex =
                assertThrows(IllegalArgumentException.class, () -> Money.of("-1.00"));

        assertThat(ex.getMessage()).contains("negative");
    }

    @Test
    @DisplayName("adding two different currencies is rejected")
    void addingDifferentCurrenciesIsRejected() {
        Money euros = Money.of("1.00");
        Money dollars = new Money(new BigDecimal("1.00"), Currency.getInstance("USD"));

        assertThrows(IllegalArgumentException.class, () -> euros.plus(dollars));
    }

    @Nested
    @DisplayName("rounding")
    class Rounding {

        @Test
        @DisplayName("10.005 is rounded half-up to 10.01")
        void roundsHalfUp() {
            Money m = Money.of("10.005");

            assertEquals(new BigDecimal("10.01"), m.amount());
        }

        @Test
        @DisplayName("15 % off 100.00 is 85.00")
        void percentOffReducesTheAmount() {
            Money reduced = Money.of("100.00").percentOff(Percent.of(15));

            assertEquals(Money.of("85.00"), reduced);
        }
    }
}
