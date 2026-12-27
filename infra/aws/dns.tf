resource "aws_route53_zone" "new" {
  count = var.create_dns_zone ? 1 : 0
  name  = var.domain
}

data "aws_route53_zone" "existing" {
  count = var.create_dns_zone ? 0 : 1
  name  = var.domain
}

locals {
  dns_zone = var.create_dns_zone ? aws_route53_zone.new[0] : data.aws_route53_zone.existing[0]
}

resource "aws_route53_record" "site" {
  for_each = toset([var.domain, "www.${var.domain}"])
  zone_id  = local.dns_zone.zone_id
  name     = each.key
  type     = "A"
  ttl      = 300
  records  = [aws_eip.server.public_ip]
}
