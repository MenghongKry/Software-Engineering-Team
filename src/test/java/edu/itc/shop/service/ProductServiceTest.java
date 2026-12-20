package edu.itc.shop.service;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import edu.itc.shop.domain.Money;
import edu.itc.shop.domain.Product;
import edu.itc.shop.repository.ProductRepository;
import edu.itc.shop.web.dto.CreateProduct;
import edu.itc.shop.web.dto.ProductDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static edu.itc.shop.testing.ProductBuilder.aProduct;
import static edu.itc.shop.testing.Products.keyboard;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductService")
class ProductServiceTest {

    @Mock ProductRepository repo;
    @Mock PriceClient prices;
    @Captor ArgumentCaptor<Product> savedProduct;

    final Clock clock = Clock.fixed(Instant.parse("2026-09-25T10:00:00Z"), ZoneOffset.UTC);
    ProductService service;

    @BeforeEach
    void setUp() {
        service = new ProductService(repo, prices, clock);
    }

    @Test
    void createFetchesThePriceThenSavesTheProduct() {
        when(prices.currentPrice("KB-01")).thenReturn(Money.of("49.90"));
        when(repo.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductDto dto = service.create(new CreateProduct("KB-01", "Mechanical Keyboard"));

        verify(repo).save(savedProduct.capture());
        Product saved = savedProduct.getValue();
        assertThat(saved.sku()).isEqualTo("KB-01");
        assertThat(saved.priceCents()).isEqualTo(4990);
        assertThat(saved.createdAt()).isEqualTo(clock.instant());

        InOrder inOrder = inOrder(prices, repo);
        inOrder.verify(prices).currentPrice("KB-01");
        inOrder.verify(repo).save(any(Product.class));

        assertThat(dto.priceCents()).isEqualTo(4990);
    }

    @Test
    void createDoesNotSaveWhenThePriceApiIsDown() {
        when(prices.currentPrice("KB-01")).thenThrow(new PriceUnavailableException("503"));

        assertThatThrownBy(() -> service.create(new CreateProduct("KB-01", "Mechanical Keyboard")))
                .isInstanceOf(PriceUnavailableException.class);

        verify(repo, never()).save(any());
    }

    @Test
    void getReturnsExistingProduct() {
        when(repo.findById(1L)).thenReturn(Optional.of(keyboard()));

        ProductDto dto = service.get(1L);

        assertThat(dto.id()).isEqualTo(1L);
        assertThat(dto.sku()).isEqualTo("KB-01");
    }

    @Test
    void getThrowsWhenProductDoesNotExist() {
        // no stub needed: the mock returns Optional.empty() by default
        assertThatThrownBy(() -> service.get(42L))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessage("Product 42 not found");
    }

    @Test
    void restockRejectsAQuantityThatMakesStockNegative() {
        Product p = aProduct().withId(7L).withStock(5).build();
        when(repo.findById(7L)).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> service.restock(7L, -10))
                .isInstanceOf(InsufficientStockException.class);

        verifyNoInteractions(prices);
    }

    @Test
    void restockAddsToTheStock() {
        Product p = aProduct().withId(7L).withStock(5).build();
        when(repo.findById(7L)).thenReturn(Optional.of(p));
        // lenient on purpose: restock saves explicitly today, but with JPA dirty checking it may stop
        // calling save(); this test is about the stock, not about how it is persisted
        lenient().when(repo.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductDto dto = service.restock(7L, 10);

        assertThat(p.stock()).isEqualTo(15);
        assertThat(dto.stock()).isEqualTo(15);
        verifyNoInteractions(prices);
    }

    @Test
    void restockMayRemoveTheLastUnit() {
        // added after the mutation analysis (MUTATION.md): "after < 0" must not become "after <= 0"
        Product p = aProduct().withId(7L).withStock(5).build();
        when(repo.findById(7L)).thenReturn(Optional.of(p));

        ProductDto dto = service.restock(7L, -5);

        assertThat(dto.stock()).isZero();
        verify(repo).save(p);
    }

    @Test
    void restockThrowsWhenProductDoesNotExist() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.restock(99L, 5))
                .isInstanceOf(ProductNotFoundException.class);
    }
}