Feature: Reading the blog

  @AC-01
  Scenario: Drafts stay private until the owner publishes them
    Given a draft titled "Spring plans"
    Then visitors cannot find "Spring plans"
    When the owner publishes "Spring plans"
    Then visitors can read "Spring plans"

  @AC-01
  Scenario: The newest post comes first
    Given a published post titled "Older"
    And a published post titled "Newer"
    Then visitors see "Newer" above "Older"

  @AC-03
  Scenario: A tag narrows the list
    Given a published post titled "Pipelines" with the tag "jenkins"
    And a published post titled "Records" with the tag "java"
    Then filtering by "jenkins" shows only "Pipelines"

  @AC-03
  Scenario: Search looks inside posts
    Given a published post titled "Rivers" that contains "slow water"
    And a published post titled "Hills" that contains "high ground"
    Then searching for "slow water" shows only "Rivers"

  @AC-09
  Scenario: Feeds list published posts only
    Given a published post titled "Public news"
    And a draft titled "Secret news"
    Then the RSS feed and the sitemap include "Public news" but not "Secret news"
