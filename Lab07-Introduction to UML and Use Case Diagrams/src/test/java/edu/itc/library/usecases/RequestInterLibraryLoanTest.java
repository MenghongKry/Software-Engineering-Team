package edu.itc.library.usecases;

import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Test plan for UC-13; scenarios from specs/UC-13-request-ill.md. */
@Tag("UC-13") @Tag("R11") @Tag("R10")
@DisplayName("UC-13 Request inter-library loan")
class RequestInterLibraryLoanTest {

    @Test @DisplayName("main success scenario: request forwarded to ILL Hub")
    void mainSuccessScenario() { fail("not implemented"); }

    @Test @DisplayName("3a title not available in the consortium")
    void ext3aTitleNotAvailable() { fail("not implemented"); }

    @Test @DisplayName("5a ILL Hub unreachable: request queued for retry")
    void ext5aHubUnreachable() { fail("not implemented"); }
}
