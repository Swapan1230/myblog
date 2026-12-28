output "server_address" {
  description = "Point swapanbhowmik.com and www.swapanbhowmik.com to this address with two A records."
  value       = oci_core_instance.server.public_ip
}

output "terminal" {
  value = "ssh ubuntu@${oci_core_instance.server.public_ip}"
}
