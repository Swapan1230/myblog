data "oci_identity_availability_domains" "all" {
  compartment_id = var.tenancy_ocid
}

data "oci_core_images" "ubuntu" {
  compartment_id           = var.compartment_ocid
  operating_system         = "Canonical Ubuntu"
  operating_system_version = "24.04"
  shape                    = "VM.Standard.A1.Flex"
  sort_by                  = "TIMECREATED"
  sort_order               = "DESC"
}

locals {
  zones = data.oci_identity_availability_domains.all.availability_domains
}

resource "oci_core_instance" "server" {
  compartment_id      = var.compartment_ocid
  availability_domain = local.zones[(var.availability_domain - 1) % length(local.zones)].name
  display_name        = "my-blog"
  shape               = "VM.Standard.A1.Flex"

  shape_config {
    ocpus         = var.cpus
    memory_in_gbs = var.memory_gb
  }

  source_details {
    source_type             = "image"
    source_id               = data.oci_core_images.ubuntu.images[0].id
    boot_volume_size_in_gbs = 50
  }

  create_vnic_details {
    subnet_id        = oci_core_subnet.main.id
    assign_public_ip = true
  }

  instance_options {
    are_legacy_imds_endpoints_disabled = true
  }

  metadata = {
    ssh_authorized_keys = var.ssh_public_key
    user_data = base64encode(templatefile("${path.module}/server/first-start.yaml", {
      domain         = var.domain
      repository_url = var.repository_url
      backup_url     = local.backup_url
    }))
  }

  lifecycle {
    # These would replace the server, and its database with it, on an unrelated change.
    ignore_changes = [source_details[0].source_id, metadata, availability_domain]
  }
}
