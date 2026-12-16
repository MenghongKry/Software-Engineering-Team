package edu.itc.shop.testing;

import java.util.concurrent.atomic.AtomicInteger;
import edu.itc.shop.domain.Product;
import org.springframework.test.util.ReflectionTestUtils;

public class ProductBuilder {

    private static final AtomicInteger SEQ = new AtomicInteger();

    private Long id;
    private String sku = "SKU-" + SEQ.incrementAndGet();   // unique default
    private String name = "Test product";
    private long priceCents = 1000;
    private int stock = 10;

    public static ProductBuilder aProduct() { return new ProductBuilder(); }

    public ProductBuilder withId(Long id)              { this.id = id; return this; }
    public ProductBuilder withSku(String sku)          { this.sku = sku; return this; }
    public ProductBuilder withName(String name)        { this.name = name; return this; }
    public ProductBuilder withPriceCents(long cents)   { this.priceCents = cents; return this; }
    public ProductBuilder withStock(int stock)         { this.stock = stock; return this; }

    public Product build() {
        Product p = new Product(sku, name, (int) priceCents);
        ReflectionTestUtils.setField(p, "stock", stock);
        if (id != null) ReflectionTestUtils.setField(p, "id", id);
        return p;
    }
}
