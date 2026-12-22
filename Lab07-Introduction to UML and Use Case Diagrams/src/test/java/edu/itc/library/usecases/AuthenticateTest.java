package edu.itc.library.usecases;

import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Test plan for UC-11; no full specification yet, scenarios come from the requirements in traceability.md. */
@Tag("UC-11") @Tag("R1") @Tag("R10")
@DisplayName("UC-11 Authenticate")
class AuthenticateTest {

    @Test @DisplayName("main success scenario: the IdP confirms the card")
    void mainSuccessScenario() { fail("not implemented"); }

    @Test @DisplayName("the IdP rejects the card")
    void cardRejected() { fail("not implemented"); }

    @Test @DisplayName("the IdP does not answer")
    void idpUnavailable() { fail("not implemented"); }
}
