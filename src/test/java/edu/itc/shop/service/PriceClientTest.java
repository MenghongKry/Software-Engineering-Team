package edu.itc.shop.service;

import java.io.IOException;

import edu.itc.shop.domain.Money;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * {@link PriceClient} against {@link MockRestServiceServer}: no network, no second server. Every test ends
 * with {@code server.verify()}, which fails when an expected request was never sent.
 */
@RestClientTest(PriceClient.class)
@TestPropertySource(properties = "shop.price-api.base-url=")   // relative URLs hit the mock server
@DisplayName("PriceClient")
class PriceClientTest {

    @Autowired PriceClient client;

    @Autowired MockRestServiceServer server;

    @Test
    @DisplayName("a 200 answer with a string amount is parsed into Money")
    void parsesThePrice() {
        server.expect(requestTo("/prices/KB-01"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Accept", MediaType.APPLICATION_JSON_VALUE))
                .andRespond(withSuccess("""
                        {"sku":"KB-01","amount":"49.90","currency":"EUR"}
                        """, MediaType.APPLICATION_JSON));

        Money price = client.currentPrice("KB-01");

        assertThat(price).isEqualTo(Money.of("49.90"));
        server.verify();
    }

    @Test
    @DisplayName("a 200 answer with a number amount is parsed too")
    void parsesANumberAmount() {
        server.expect(requestTo("/prices/MS-01"))
                .andRespond(withSuccess("""
                        {"amount":19.9,"currency":"EUR"}
                        """, MediaType.APPLICATION_JSON));

        Money price = client.currentPrice("MS-01");

        assertThat(price).isEqualTo(Money.of("19.90"));
        server.verify();
    }

    @Test
    @DisplayName("a 5xx answer becomes a PriceUnavailableException that names the status and the SKU")
    void serverErrorBecomesPriceUnavailable() {
        server.expect(requestTo("/prices/KB-01")).andRespond(withServerError());

        assertThatThrownBy(() -> client.currentPrice("KB-01"))
                .isInstanceOf(PriceUnavailableException.class)
                .hasMessage("The price API answered 500 for KB-01");
        server.verify();
    }

    @Test
    @DisplayName("an API that cannot be reached becomes a PriceUnavailableException")
    void connectionFailureBecomesPriceUnavailable() {
        server.expect(requestTo("/prices/KB-01")).andRespond(withException(new IOException("Connection refused")));

        assertThatThrownBy(() -> client.currentPrice("KB-01"))
                .isInstanceOf(PriceUnavailableException.class)
                .hasMessageStartingWith("The price API cannot be reached");
        server.verify();
    }
}
