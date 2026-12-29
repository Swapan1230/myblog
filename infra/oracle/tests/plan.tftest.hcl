# Checks the plan without an Oracle account.

mock_provider "oci" {
  mock_data "oci_identity_availability_domains" {
    defaults = { availability_domains = [{ name = "AD-1", id = "1", compartment_id = "t" }] }
  }
  mock_data "oci_core_images" {
    defaults = {
      images = [{
        id                       = "ubuntu"
        agent_features           = []
        base_image_id            = ""
        billable_size_in_gbs     = ""
        compartment_id           = ""
        create_image_allowed     = true
        defined_tags             = {}
        display_name             = ""
        freeform_tags            = {}
        image_source_details     = []
        instance_id              = ""
        launch_mode              = ""
        launch_options           = []
        listing_type             = ""
        operating_system         = ""
        operating_system_version = ""
        size_in_mbs              = ""
        state                    = ""
        time_created             = ""
      }]
    }
  }
}

variables {
  tenancy_ocid     = "tenancy"
  compartment_ocid = "compartment"
  region           = "us-ashburn-1"
  ssh_public_key   = "ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIExample owner"
}

run "the_server_fits_the_free_limits" {
  command = plan

  assert {
    condition = (
      oci_core_instance.server.shape == "VM.Standard.A1.Flex" &&
      oci_core_instance.server.shape_config[0].ocpus <= 2 &&
      oci_core_instance.server.shape_config[0].memory_in_gbs <= 12 &&
      tonumber(oci_core_instance.server.source_details[0].boot_volume_size_in_gbs) <= 200
    )
    error_message = "The server must stay within Oracle's Always Free limits."
  }
}

run "larger_servers_are_refused" {
  command = plan
  variables {
    cpus      = 4
    memory_gb = 24
  }
  expect_failures = [var.cpus, var.memory_gb]
}

run "only_web_and_ssh_ports_are_open" {
  command = plan

  assert {
    condition = toset(flatten([
      for r in oci_core_security_list.main.ingress_security_rules : r.tcp_options[*].min
    ])) == toset([22, 80, 443])
    error_message = "Only ports 22, 80 and 443 may be open."
  }
}

run "backups_are_private_and_write_only" {
  command = plan

  assert {
    condition = (
      oci_objectstorage_bucket.backups.access_type == "NoPublicAccess" &&
      oci_objectstorage_preauthrequest.add_backup.access_type == "AnyObjectWrite"
    )
    error_message = "Nobody may read backups without signing in."
  }
}

run "private_keys_are_refused" {
  command = plan
  variables {
    ssh_public_key = "-----BEGIN OPENSSH PRIVATE KEY-----"
  }
  expect_failures = [var.ssh_public_key]
}

run "the_code_needs_an_ssh_address" {
  command = plan
  variables {
    repository_url = "https://github.com/owner/name.git"
  }
  expect_failures = [var.repository_url]
}
