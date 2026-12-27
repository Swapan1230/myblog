output "site" {
  value = "https://www.${var.domain}"
}

output "server_ip" {
  value = aws_eip.server.public_ip
}

output "name_servers" {
  description = "Enter these where the domain was bought, unless that was Route 53."
  value       = local.dns_zone.name_servers
}
