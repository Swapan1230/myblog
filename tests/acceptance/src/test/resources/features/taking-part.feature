Feature: Taking part

  @AC-04
  Scenario: A comment shows after approval
    Given a published post titled "Open question"
    When a visitor comments "Good point" on "Open question"
    Then visitors see 0 comments on "Open question"
    When the owner approves the comment on "Open question"
    Then visitors see 1 comment on "Open question"

  @AC-04
  Scenario: A rejected comment never shows
    Given a published post titled "Open question"
    When a visitor comments "Buy my watches" on "Open question"
    And the owner rejects the comment on "Open question"
    Then visitors see 0 comments on "Open question"

  @AC-05
  Scenario: A message reaches the owner
    When a visitor sends the message "I liked your site"
    Then the owner's inbox has the message "I liked your site"
