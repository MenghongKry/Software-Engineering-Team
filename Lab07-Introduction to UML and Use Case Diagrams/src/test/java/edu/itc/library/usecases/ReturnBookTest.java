package edu.itc.library.usecases;

import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Test plan for UC-02; scenarios from specs/UC-02-return-book.md. */
@Tag("UC-02") @Tag("R2") @Tag("R3") @Tag("R4") @Tag("R8") @Tag("R10")
@DisplayName("UC-02 Return book")
class ReturnBookTest {

    @Test @DisplayName("main success scenario: loan closed, copy available")
    void mainSuccessScenario() { fail("not implemented"); }

    @Test @DisplayName("2a authentication fails")
    void ext2aAuthenticationFails() { fail("not implemented"); }

    @Test @DisplayName("4a there is no open loan for the copy")
    void ext4aNoOpenLoan() { fail("not implemented"); }

    @Test @DisplayName("5a late return: fine of 0.50 per day and e-mail")
    void ext5aLateReturnCreatesFine() { fail("not implemented"); }

    @Test @DisplayName("6a copy reported as damaged")
    void ext6aCopyDamaged() { fail("not implemented"); }

    @Test @DisplayName("6b title reserved: copy held for 3 days")
    void ext6bTitleReserved() { fail("not implemented"); }
}
