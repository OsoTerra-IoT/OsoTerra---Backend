Feature: US14 Invite a family member to view my plots
  As a farmer
  I want to invite a relative to see my plots
  So that my family can follow the state of the farm without changing anything

  Scenario: The relative accepts the invitation
    Given a farmer with a plot and a registered relative
    When the farmer invites the relative by email
    And the relative accepts the invitation
    Then the response status is 200
    And the relative sees the plot among the shared plots
    And the relative can read the plot and its alerts
    But the relative cannot change the plot

  Scenario: The invitation is older than 7 days
    Given a farmer with a plot and a registered relative
    And the farmer invited the relative 8 days ago
    When the relative accepts the invitation
    Then the response status is 410
    And the body says the farmer must send a new invitation
    And the relative cannot read the plot
