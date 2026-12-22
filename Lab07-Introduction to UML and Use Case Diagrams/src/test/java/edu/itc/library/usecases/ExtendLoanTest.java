package edu.itc.library.usecases;

import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Test plan for UC-08; no full specification yet, scenarios come from the requirements in traceability.md. */
@Tag("UC-08") @Tag("R7")
@DisplayName("UC-08 Extend loan")
class ExtendLoanTest {

    @Test @DisplayName("main success scenario: new due date and reason recorded")
    void mainSuccessScenario() { fail("not implemented"); }

    @Test @DisplayName("extension without a reason is refused")
    void reasonMissing() { fail("not implemented"); }
}
