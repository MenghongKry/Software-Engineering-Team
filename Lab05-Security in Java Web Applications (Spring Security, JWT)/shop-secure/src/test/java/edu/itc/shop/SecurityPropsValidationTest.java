package edu.itc.shop;

import edu.itc.shop.config.SecurityProps;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

/** Task 5: the app must refuse to start without a (long enough) JWT secret. */
class SecurityPropsValidationTest {

    @Configuration
    @EnableConfigurationProperties(SecurityProps.class)
    static class Props {}

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(Props.class)
            .withPropertyValues("shop.security.access-token-ttl=15m");

    @Test
    void blankSecretFailsFast() {
        runner.withPropertyValues("shop.security.jwt-secret=").run(ctx -> {
            assertThat(ctx).hasFailed();
            assertThat(ctx.getStartupFailure()).rootCause().hasMessageContaining("jwtSecret");
        });
    }

    @Test
    void shortSecretFailsFast() {
        runner.withPropertyValues("shop.security.jwt-secret=too-short").run(ctx -> assertThat(ctx).hasFailed());
    }

    @Test
    void longSecretStarts() {
        runner.withPropertyValues("shop.security.jwt-secret=" + "x".repeat(48)).run(ctx -> {
            assertThat(ctx).hasNotFailed();
            assertThat(ctx.getBean(SecurityProps.class).loginAttemptsPerMinute()).isEqualTo(5);
        });
    }
}
