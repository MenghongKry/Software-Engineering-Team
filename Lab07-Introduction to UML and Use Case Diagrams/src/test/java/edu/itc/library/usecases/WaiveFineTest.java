package edu.itc.library.usecases;

import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Test plan for UC-09; no full specification yet, scenarios come from the requirements in traceability.md. */
@Tag("UC-09") @Tag("R7")
@DisplayName("UC-09 Waive fine")
class WaiveFineTest {

    @Test @DisplayName("main success scenario: fine waived and reason recorded")
    void mainSuccessScenario() { fail("not implemented"); }

    @Test @DisplayName("waiver without a reason is refused")
    void reasonMissing() { fail("not implemented"); }
}
