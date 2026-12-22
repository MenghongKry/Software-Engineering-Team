package edu.itc.library.usecases;

import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Test plan for UC-01; scenarios from specs/UC-01-borrow-book.md. */
@Tag("UC-01") @Tag("R1") @Tag("R3") @Tag("R4") @Tag("R10")
@DisplayName("UC-01 Borrow book")
class BorrowBookTest {

    @Test @DisplayName("main success scenario: loan recorded, due in 28 days")
    void mainSuccessScenario() { fail("not implemented"); }

    @Test @DisplayName("2a the IdP rejects the card")
    void ext2aCardRejected() { fail("not implemented"); }

    @Test @DisplayName("2b the IdP does not answer")
    void ext2bIdpUnavailable() { fail("not implemented"); }

    @Test @DisplayName("3a outstanding fine above 10.00")
    void ext3aFineAboveLimit() { fail("not implemented"); }

    @Test @DisplayName("4a copy reserved for another member")
    void ext4aCopyReserved() { fail("not implemented"); }

    @Test @DisplayName("4b copy on hold for this member")
    void ext4bCopyOnHoldForThisMember() { fail("not implemented"); }

    @Test @DisplayName("5a the loan cannot be saved")
    void ext5aLoanNotSaved() { fail("not implemented"); }
}
