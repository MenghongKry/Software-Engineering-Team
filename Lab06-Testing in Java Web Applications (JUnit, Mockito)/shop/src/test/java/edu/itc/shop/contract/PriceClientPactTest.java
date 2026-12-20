package edu.itc.shop.contract;

import edu.itc.shop.domain.Money;
import edu.itc.shop.service.PriceClient;
import edu.itc.shop.service.PriceUnavailableException;

import au.com.dius.pact.consumer.MockServer;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.dsl.PactDslWithProvider;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Consumer-driven contract between the shop (consumer) and the price API (provider).
 *
 * <p>Each {@code @Pact} method describes one request the shop sends and the smallest answer it needs. The test
 * then runs the real {@link PriceClient} against the Pact mock server. When all tests pass, Pact writes
 * {@code target/pacts/shop-price-api.json}; the price API team replays that file against their service.
 *
 * <p>The body contains only {@code amount} and {@code currency}, the two fields {@code PriceClient} reads.
 * The provider may send more (for example {@code sku}) without breaking the contract. Matchers say what kind
 * of value is expected, not the exact value, so the provider can return any price.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "price-api")
@DisplayName("Contract: shop -> price-api")
class PriceClientPactTest {

    @Pact(consumer = "shop")
    V4Pact priceOfAKnownProduct(PactDslWithProvider builder) {
        return builder
                .given("product KB-01 has a price")
                .uponReceiving("a request for the price of KB-01")
                    .path("/prices/KB-01")
                    .method("GET")
                    .matchHeader("Accept", "application/json.*", "application/json")
                .willRespondWith()
                    .status(200)
                    .matchHeader("Content-Type", "application/json.*", "application/json")
                    .body(new PactDslJsonBody()
                            .stringMatcher("amount", "\\d+\\.\\d{2}", "49.90")
                            .stringMatcher("currency", "[A-Z]{3}", "EUR"))
                .toPact(V4Pact.class);
    }

    @Pact(consumer = "shop")
    V4Pact priceApiFails(PactDslWithProvider builder) {
        return builder
                .given("the price API is down")
                .uponReceiving("a request for a price while the price API fails")
                    .path("/prices/KB-01")
                    .method("GET")
                .willRespondWith()
                    .status(503)
                .toPact(V4Pact.class);
    }

    @Test
    @PactTestFor(pactMethod = "priceOfAKnownProduct")
    @DisplayName("the client reads amount and currency from the contract's answer")
    void readsThePrice(MockServer mockServer) {
        PriceClient client = new PriceClient(RestClient.create(mockServer.getUrl()));

        Money price = client.currentPrice("KB-01");

        assertThat(price).isEqualTo(Money.of("49.90"));
    }

    @Test
    @PactTestFor(pactMethod = "priceApiFails")
    @DisplayName("a 5xx from the provider becomes a PriceUnavailableException")
    void serverErrorIsUnavailable(MockServer mockServer) {
        PriceClient client = new PriceClient(RestClient.create(mockServer.getUrl()));

        assertThatThrownBy(() -> client.currentPrice("KB-01"))
                .isInstanceOf(PriceUnavailableException.class);
    }
}
