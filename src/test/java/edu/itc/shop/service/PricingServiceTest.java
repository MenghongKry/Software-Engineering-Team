package edu.itc.shop.service;

import java.util.List;

import edu.itc.shop.domain.Money;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("PricingService")
class PricingServiceTest {

    /** Read once for the whole class: the table never changes. */
    static TaxTable taxes;

    /** A fresh service for every test, so no test can affect another. */
    PricingService service;

    @BeforeAll
    static void loadTaxTable() {
        taxes = TaxTable.load("eu-2026");
    }

    @BeforeEach
    void createService() {
        service = new PricingService(taxes);
    }

    @AfterEach
    void dropService() {
        service = null;
    }

    @Test
    @DisplayName("gross of 10.00 in DE is 11.90 euro with a three-line breakdown")
    void grossInGermany() {
        Money net = Money.of("10.00");

        Money gross = service.gross(net, "DE");
        List<PriceLine> lines = service.breakdown(net, "DE");

        assertAll("gross",
                () -> assertEquals(Money.of("11.90"), gross),
                () -> assertEquals(Money.EUR, gross.currency()),
                () -> assertEquals(3, lines.size()));
    }

    @Test
    @DisplayName("breakdown of 100.00 in FR is net, VAT 20 % and gross")
    void breakdownInFrance() {
        List<PriceLine> lines = service.breakdown(Money.of("100.00"), "FR");

        assertThat(lines)
                .extracting(PriceLine::label, PriceLine::amount)
                .containsExactly(
                        tuple("net", Money.of("100.00")),
                        tuple("VAT 20 %", Money.of("20.00")),
                        tuple("gross", Money.of("120.00")));
    }

    @Test
    @DisplayName("the empty country adds no VAT")
    void emptyCountryAddsNoVat() {
        Money gross = service.gross(Money.of("10.00"), "");

        assertEquals(Money.of("10.00"), gross);
    }

    @Nested
    @DisplayName("when the country is unknown")
    class WhenCountryIsUnknown {

        @Test
        @DisplayName("gross is rejected with a message that names the country")
        void grossIsRejected() {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> service.gross(Money.of("10.00"), "XX"));

            assertThat(ex.getMessage()).contains("XX");
        }
    }
}
