package edu.itc.library.usecases;

import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Test plan for UC-04; scenarios from specs/UC-04-pay-fine.md. */
@Tag("UC-04") @Tag("R4") @Tag("R5") @Tag("R10")
@DisplayName("UC-04 Pay fine")
class PayFineTest {

    @Test @DisplayName("main success scenario: fine paid through CampusPay")
    void mainSuccessScenario() { fail("not implemented"); }

    @Test @DisplayName("2a authentication fails")
    void ext2aAuthenticationFails() { fail("not implemented"); }

    @Test @DisplayName("3a the member has no outstanding fine")
    void ext3aNoOutstandingFine() { fail("not implemented"); }

    @Test @DisplayName("4a the member decides not to pay")
    void ext4aMemberDecidesNotToPay() { fail("not implemented"); }

    @Test @DisplayName("5a CampusPay is unreachable")
    void ext5aCampusPayUnreachable() { fail("not implemented"); }

    @Test @DisplayName("6a CampusPay declines the payment")
    void ext6aPaymentDeclined() { fail("not implemented"); }

    @Test @DisplayName("6b no confirmation within 30 seconds: payment pending")
    void ext6bNoConfirmation() { fail("not implemented"); }
}
