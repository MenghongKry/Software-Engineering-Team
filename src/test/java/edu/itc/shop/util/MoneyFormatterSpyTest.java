package edu.itc.shop.util;

import java.util.Locale;
import edu.itc.shop.domain.Money;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MoneyFormatterSpyTest {

    @Spy MoneyFormatter formatter = new MoneyFormatter(Locale.GERMANY);

    @Test
    void spyCallsTheRealMethodByDefault() {
        assertThat(formatter.format(Money.of("49.90"))).isEqualTo("49,90 €");
        verify(formatter).format(Money.of("49.90"));
    }

    @Test
    void doReturnOverridesOnlyTheStubbedCall() {
        assertThat(formatter.format(Money.of("49.90"))).isEqualTo("49,90 €"); // real
        doReturn("n/a").when(formatter).format(Money.ZERO);                    // partial stub
        assertThat(formatter.format(Money.ZERO)).isEqualTo("n/a");

        verify(formatter, times(2)).format(any(Money.class));
    }
}