package edu.itc.shop.e2e;

import java.nio.file.Path;

import edu.itc.shop.domain.Product;
import edu.itc.shop.repository.ProductRepository;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.AriaRole;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/**
 * The product page in a real browser (headless Chromium, driven by Playwright).
 *
 * <p>Tagged {@code e2e}: the normal build leaves it out. Run it with
 * {@code ./mvnw test -Dgroups=e2e}. By default the test starts the application itself on a random port
 * (profile "test") and stores the keyboard KB-01. With {@code -Dshop.url=http://localhost:8080} it tests an
 * application you started yourself with {@code ./mvnw spring-boot:run} instead.
 *
 * <p>Elements are found the way a user sees them: by role and accessible name (the heading, the button), or by
 * a {@code data-testid} where the page has no better handle (price, cart counter). No CSS classes, no XPath.
 */
@Tag("e2e")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@DisplayName("Product page in a real browser")
class ProductPageE2E {

    static Playwright playwright;
    static Browser browser;

    @LocalServerPort int port;

    @Autowired ProductRepository products;

    Page page;

    @BeforeAll
    static void launchBrowser() {
        playwright = Playwright.create();
        BrowserType.LaunchOptions options = new BrowserType.LaunchOptions().setHeadless(true);
        // optional: use a Chromium that is already installed instead of the one Playwright downloads
        String executable = System.getProperty("playwright.chromium");
        if (executable != null && !executable.isBlank()) {
            options.setExecutablePath(Path.of(executable));
        }
        browser = playwright.chromium().launch(options);
    }

    @AfterAll
    static void closeBrowser() {
        browser.close();
        playwright.close();
    }

    @BeforeEach
    void openPage() {
        if (products.findBySku("KB-01").isEmpty()) {
            products.save(new Product("KB-01", "Mechanical Keyboard", 4990, 5));
        }
        page = browser.newContext().newPage();
    }

    @AfterEach
    void closePage() {
        page.context().close();
    }

    @Test
    @DisplayName("KB-01 shows its name and German price, and Add to cart counts up")
    void productPageShowsTheProductAndAddsToCart() {
        String baseUrl = System.getProperty("shop.url", "http://localhost:" + port);

        page.navigate(baseUrl + "/products/KB-01");

        assertThat(page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Mechanical Keyboard")))
                .isVisible();
        assertThat(page.getByTestId("price")).hasText("49,90 €");
        assertThat(page.getByTestId("cart-count")).hasText("0");

        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Add to cart")).click();

        assertThat(page.getByTestId("cart-count")).hasText("1");
    }
}
