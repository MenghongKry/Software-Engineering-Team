# Gherkin version of specs/UC-01-borrow-book.md
#
# How to read it next to the specification:
#   "# step n" above a line = that line is step n of the main success scenario
#   the number at the start of a scenario title = the extension id
#   every guarantee is a Then (or an And that follows a Then)

Feature: UC-01 Borrow book
  The Member takes a copy home, and the library knows who has it and until when.

  Background:
    Given member "s1234" holds a university card
    And copy "C-778" of "Clean Code" is registered in the catalogue and AVAILABLE

  Scenario: Main success scenario
    Given "s1234" has no outstanding fine
    # step 1
    When "s1234" presents the university card
    # step 2
    Then the University IdP authenticates "s1234"
    # step 3
    And "s1234" may borrow
    # step 4
    When "s1234" presents copy "C-778"
    # step 5
    Then a loan for "C-778" exists with due date 28 days from today
    # step 6
    And copy "C-778" is marked ON_LOAN
    # step 7
    And "s1234" sees the due date

  Scenario: 2a Card rejected by the IdP
    Given the University IdP rejects the card of "s1234"
    When "s1234" borrows copy "C-778"
    Then the loan is refused with reason CARD_REJECTED
    And no loan for "C-778" exists
    And copy "C-778" is still AVAILABLE

  Scenario: 2b IdP does not answer
    Given the University IdP does not answer
    When "s1234" borrows copy "C-778"
    Then the loan is refused with reason IDP_UNAVAILABLE
    And no loan for "C-778" exists
    And copy "C-778" is still AVAILABLE

  Scenario: 3a Outstanding fine above the limit
    Given "s1234" owes a fine of 12.50
    When "s1234" borrows copy "C-778"
    Then the loan is refused with reason FINE_LIMIT
    And no loan for "C-778" exists
    And copy "C-778" is still AVAILABLE

  Scenario: 4a Copy reserved for another member
    Given copy "C-778" is RESERVED for "s9999"
    When "s1234" borrows copy "C-778"
    Then the loan is refused with reason RESERVED
    And no loan for "C-778" exists
    And copy "C-778" is still RESERVED for "s9999"

  Scenario: 4b Copy on hold for this member
    Given copy "C-778" is RESERVED for "s1234"
    When "s1234" borrows copy "C-778"
    Then the reservation of "s1234" is closed as COLLECTED
    And a loan for "C-778" exists with due date 28 days from today
    And copy "C-778" is marked ON_LOAN

  Scenario: 5a Loan cannot be saved
    Given the system cannot save a new loan
    When "s1234" borrows copy "C-778"
    Then the loan is refused with reason NOT_SAVED
    And no loan for "C-778" exists
    And copy "C-778" is still AVAILABLE
