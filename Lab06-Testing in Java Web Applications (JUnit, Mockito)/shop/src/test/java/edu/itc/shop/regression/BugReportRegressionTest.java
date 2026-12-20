package edu.itc.shop.regression;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import edu.itc.shop.domain.Money;
import edu.itc.shop.domain.Percent;
import edu.itc.shop.domain.Product;
import edu.itc.shop.repository.ProductRepository;
import edu.itc.shop.service.InsufficientStockException;
import edu.itc.shop.service.PriceClient;
import edu.itc.shop.service.PricingService;
import edu.itc.shop.service.ProductService;
import edu.itc.shop.service.TaxTable;
import edu.itc.shop.web.dto.ProductDto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static edu.itc.shop.testing.ProductBuilder.aProduct;
import static edu.itc.shop.testing.Products.keyboard;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * One test per bug report from production. Each test was committed red first (it reproduced the bug),
 * then {@code src/main} was fixed and the same test went green. The tests stay forever so that the bugs
 * cannot come back.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Regression: bug reports #101 to #103")
class BugReportRegressionTest {

    @Mock ProductRepository repo;
    @Mock PriceClient prices;

    final Clock clock = Clock.fixed(Instant.parse("2026-09-25T10:00:00Z"), ZoneOffset.UTC);
    ProductService service;
    final PricingService pricing = new PricingService(TaxTable.load("eu-2026"));

    @BeforeEach
    void setUp() {
        service = new ProductService(repo, prices, clock);
    }

    /**
     * Bug #101: "Restocking with a negative delta larger than the stock leaves the stock negative."
     * Reported 2026-09-18 by support.
     *
     * <p>Cause: {@code ProductService.restock} computed {@code stock + delta + 1} and rejected it only
     * when it was {@code < 0}, so removing exactly one unit too many (5 - 6) slipped through.
     */
    @Test
    @DisplayName("#101 removing 6 units from a stock of 5 is rejected and the stock stays 5")
    void bug101_restockBelowZeroIsRejectedAndStockIsUnchanged() {
        Product p = aProduct().withStock(5).build();
        when(repo.findById(1L)).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> service.restock(1L, -6))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessage("Product 1 has 5 in stock, cannot remove 6");
        assertThat(p.stock()).isEqualTo(5);
        verify(repo, never()).save(any());
    }

    /**
     * Bug #102: "Searching 'keyboard ' with a trailing space returns nothing, although the product exists."
     * Reported 2026-09-20 by a customer.
     *
     * <p>Cause: {@code ProductService.search} passed the query to the repository without trimming it.
     */
    @Test
    @DisplayName("#102 a search with a trailing space finds the product")
    void bug102_searchIgnoresSurroundingSpaces() {
        when(repo.findByNameContainingIgnoreCase("keyboard")).thenReturn(List.of(keyboard()));

        List<ProductDto> found = service.search("keyboard ");

        assertThat(found).extracting(ProductDto::sku).containsExactly("KB-01");
    }

    /**
     * Bug #103: "A 33 % discount on 10.00 shows 6.69 in the cart but 6.70 on the invoice."
     * Reported 2026-09-22 by accounting.
     *
     * <p>Cause: {@code PricingService.discounted} rounded with {@code HALF_EVEN} (banker's rounding) while
     * {@code Money.percentOff}, which the invoice uses, rounds {@code HALF_UP}. The two only differ on an exact
     * tie: 33 % off 1.50 is 1.005, which is 1.00 half-even but 1.01 half-up. (33 % off 10.00 is exactly 6.70,
     * so the numbers in the report alone do not reproduce it; 1.50 does.)
     */
    @Test
    @DisplayName("#103 the cart discount rounds half-up, exactly like the invoice")
    void bug103_discountRoundsLikeTheInvoice() {
        Money net = Money.of("1.50");
        Percent off = Percent.of(33);

        Money cart = pricing.discounted(net, off);

        assertThat(cart).isEqualTo(Money.of("1.01"))
                .isEqualTo(net.percentOff(off));
    }
}
