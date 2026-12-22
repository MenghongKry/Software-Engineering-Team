package edu.itc.library.usecases;

import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Test plan for UC-03; no full specification yet, scenarios come from the requirements in traceability.md. */
@Tag("UC-03") @Tag("R3") @Tag("R8") @Tag("R10")
@DisplayName("UC-03 Reserve book")
class ReserveBookTest {

    @Test @DisplayName("main success scenario: reservation recorded, member notified when ready")
    void mainSuccessScenario() { fail("not implemented"); }

    @Test @DisplayName("hold expires after 3 days: next member or AVAILABLE")
    void holdExpiresAfterThreeDays() { fail("not implemented"); }
}
