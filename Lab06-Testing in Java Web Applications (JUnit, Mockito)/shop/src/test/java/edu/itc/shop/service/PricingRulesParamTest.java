package edu.itc.shop.service;

import edu.itc.shop.domain.Money;
import edu.itc.shop.domain.OrderStatus;
import edu.itc.shop.domain.Percent;
import edu.itc.shop.domain.Product;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

@DisplayName("Pricing & domain parameterized rules")
class PricingRulesParamTest {

    static final TaxTable taxes = TaxTable.load("eu-2026");
    final PricingService pricing = new PricingService(taxes);

    @ParameterizedTest(name = "[{index}] {0} → {1} %")
    @CsvSource({
            "DE, 19",
            "FR, 20",
            "IE, 23",
            "'', 0"
    })
    void vatRatePerCountry(String country, int expectedRate) {
        assertEquals(expectedRate, taxes.rateFor(country));
    }

    @ParameterizedTest(name = "[{index}] gross({0}, \"{1}\") == {2}")
    @CsvFileSource(resources = "/fixtures/tax-rates.csv", numLinesToSkip = 1)
    void grossFromCsvFile(String net, String country, String expectedGross) {
        String normalizedCountry = country == null ? "" : country;
        Money actual = pricing.gross(Money.of(net), normalizedCountry);
        assertEquals(Money.of(expectedGross), actual);
    }

    @ParameterizedTest(name = "[{index}] {0} with {1} off -> {2}")
    @MethodSource("discountCases")
    void discountIsApplied(Money net, Percent off, Money expected) {
        assertEquals(expected, pricing.discounted(net, off));
    }

    static Stream<Arguments> discountCases() {
        return Stream.of(
                arguments(Money.of("100.00"), Percent.of(0), Money.of("100.00")),
                arguments(Money.of("100.00"), Percent.of(15), Money.of("85.00")),
                arguments(Money.of("0.01"), Percent.of(50), Money.of("0.01")),
                arguments(Money.of("100.00"), Percent.of(100), Money.of("0.00")),
                arguments(Money.of("10.00"), Percent.of(33), Money.of("6.70")),
                // added after the mutation analysis (MUTATION.md): the 0.01 floor, and no floor for 0.00
                arguments(Money.of("0.01"), Percent.of(60), Money.of("0.01")),
                arguments(Money.of("0.00"), Percent.of(50), Money.of("0.00"))
        );
    }

    @ParameterizedTest(name = "[{index}] blank sku [{0}] rejected")
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void blankSkuIsRejected(String sku) {
        assertThatThrownBy(() -> new Product(sku, "Name", 100))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "[{index}] {0} is not editable")
    @EnumSource(value = OrderStatus.class, names = {"PAID", "SHIPPED", "CANCELLED"})
    void closedStatusesAreNotEditable(OrderStatus status) {
        assertFalse(status.isEditable());
    }

    @ParameterizedTest(name = "[{index}] {0} is editable")
    @EnumSource(
            value = OrderStatus.class,
            mode = EnumSource.Mode.EXCLUDE,
            names = {"PAID", "SHIPPED", "CANCELLED"}
    )
    void openStatusesAreEditable(OrderStatus status) {
        assertTrue(status.isEditable());
    }
}