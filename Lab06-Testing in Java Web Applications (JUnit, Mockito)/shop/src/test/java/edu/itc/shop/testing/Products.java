package edu.itc.shop.testing;

import edu.itc.shop.domain.Product;
import static edu.itc.shop.testing.ProductBuilder.aProduct;

public final class Products {
    private Products() {}

    public static Product keyboard() {
        return aProduct().withId(1L).withSku("KB-01")
                .withName("Mechanical Keyboard").withPriceCents(4990).withStock(20).build();
    }

    public static Product soldOutMouse() {
        return aProduct().withId(2L).withSku("MS-01")
                .withName("Wireless Mouse").withPriceCents(2590).withStock(0).build();
    }
}