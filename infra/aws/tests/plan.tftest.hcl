# Checks the plan without an AWS account.

mock_provider "aws" {
  mock_data "aws_iam_policy_document" {
    defaults = { json = "{}" }
  }
  mock_resource "aws_iam_role" {
    defaults = { arn = "arn:aws:iam::123456789012:role/mock" }
  }
  mock_data "aws_availability_zones" {
    defaults = { names = ["us-east-1a", "us-east-1b"] }
  }
}

variables {
  alert_email = "owner@example.com"
}

run "the_database_is_private_and_protected" {
  command = plan

  assert {
    condition     = !aws_db_instance.main.publicly_accessible && aws_db_instance.main.storage_encrypted && aws_db_instance.main.deletion_protection
    error_message = "The database must be private, encrypted and protected from deletion."
  }
}

run "only_web_ports_are_open" {
  command = plan

  assert {
    condition     = toset([for r in aws_vpc_security_group_ingress_rule.web : r.from_port]) == toset([80, 443])
    error_message = "Only ports 80 and 443 may be open."
  }
}

run "failed_deployments_roll_back" {
  command = plan

  assert {
    condition     = alltrue([for s in aws_ecs_service.service : s.deployment_circuit_breaker[0].rollback])
    error_message = "Every service must roll back a failed deployment."
  }
}

run "intel_servers_are_refused" {
  command = plan
  variables {
    instance_type = "t3.small"
  }
  expect_failures = [var.instance_type]
}
