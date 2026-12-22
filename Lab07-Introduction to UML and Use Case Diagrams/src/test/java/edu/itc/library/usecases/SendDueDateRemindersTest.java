package edu.itc.library.usecases;

import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Test plan for UC-10; no full specification yet, scenarios come from the requirements in traceability.md. */
@Tag("UC-10") @Tag("R8") @Tag("R13")
@DisplayName("UC-10 Send due-date reminders")
class SendDueDateRemindersTest {

    @Test @DisplayName("main success scenario: e-mail 2 days before the due date (fixed Clock)")
    void mainSuccessScenario() { fail("not implemented"); }

    @Test @DisplayName("extends UC-15: reminder for an overdue partner item")
    void partnerItemOverdue() { fail("not implemented"); }
}
