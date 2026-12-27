# Parameter Store keeps standard secrets free of charge. The values are also in the state file, which
# is why its bucket is private and encrypted.

locals {
  passwords = toset([
    "db-main-password",
    "db-identity-password",
    "db-content-password",
    "db-engagement-password",
    "admin-password",
  ])
}

resource "random_password" "secret" {
  for_each = local.passwords
  length   = 28
  special  = false
}

resource "tls_private_key" "session" {
  algorithm = "RSA"
  rsa_bits  = 2048
}

resource "aws_ssm_parameter" "password" {
  for_each = local.passwords
  name     = "/my-blog/${each.key}"
  type     = "SecureString"
  value    = random_password.secret[each.key].result
}

resource "aws_ssm_parameter" "session_key" {
  name  = "/my-blog/session-key"
  type  = "SecureString"
  value = tls_private_key.session.private_key_pem_pkcs8
}
