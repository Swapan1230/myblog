Feature: Running the site

  @AC-05 @AC-06
  Scenario Outline: Visitors cannot open private addresses
    When a visitor asks for <address>
    Then the site refuses

    Examples:
      | address                        |
      | /api/content/admin/posts       |
      | /api/engagement/admin/comments |
      | /api/engagement/admin/messages |
      | /api/identity/me               |

  @AC-06
  Scenario: A wrong password is refused
    When someone signs in with the password "not the password"
    Then the site refuses

  @AC-06
  Scenario: Signing out closes the admin area
    When the owner signs out
    Then the owner's browser can no longer open the admin area

  @AC-07
  Scenario: A new title keeps the old address
    Given a published post titled "First try"
    When the owner changes the title of "First try" to "Second try"
    Then the old address of "First try" shows the title "Second try"

  @AC-07
  Scenario: The owner can take a post down
    Given a published post titled "Too early"
    When the owner unpublishes "Too early"
    Then visitors cannot find "Too early"

  @AC-07
  Scenario: The owner can delete a post
    Given a published post titled "Mistake"
    When the owner deletes "Mistake"
    Then visitors cannot find "Mistake"

  @AC-08
  Scenario Outline: The owner can change page text without a deployment
    When the owner changes the <page> page to "Fresh words"
    Then visitors read "Fresh words" on the <page> page

    Examples:
      | page  |
      | home  |
      | about |
