package edu.itc.library.usecases;

import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Test plan for UC-16; no full specification yet, scenarios come from the requirements in traceability.md. */
@Tag("UC-16") @Tag("R14")
@DisplayName("UC-16 Lend copy to partner")
class LendCopyToPartnerTest {

    @Test @DisplayName("main success scenario: available copy lent to the partner")
    void mainSuccessScenario() { fail("not implemented"); }

    @Test @DisplayName("no free copy: request refused through the hub")
    void copyNotAvailable() { fail("not implemented"); }
}
