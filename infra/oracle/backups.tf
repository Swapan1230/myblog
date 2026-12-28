# Database backups are kept outside the server, because Oracle can take back an idle free server.

data "oci_objectstorage_namespace" "main" {
  compartment_id = var.tenancy_ocid
}

resource "oci_objectstorage_bucket" "backups" {
  compartment_id = var.compartment_ocid
  namespace      = data.oci_objectstorage_namespace.main.namespace
  name           = "my-blog-backups"
  access_type    = "NoPublicAccess"
}

# The server can add backups with this address, but cannot read or delete them.
resource "oci_objectstorage_preauthrequest" "add_backup" {
  namespace    = data.oci_objectstorage_namespace.main.namespace
  bucket       = oci_objectstorage_bucket.backups.name
  name         = "server-adds-backups"
  access_type  = "AnyObjectWrite"
  time_expires = "2036-12-31T00:00:00Z"
}

locals {
  backup_url = "https://objectstorage.${var.region}.oraclecloud.com${oci_objectstorage_preauthrequest.add_backup.access_uri}"
}

resource "oci_identity_policy" "delete_old_backups" {
  compartment_id = var.tenancy_ocid
  name           = "my-blog-delete-old-backups"
  description    = "Lets Object Storage delete old My Blog backups"
  statements = [
    "Allow service objectstorage-${var.region} to manage object-family in tenancy where target.bucket.name = 'my-blog-backups'",
  ]
}

resource "oci_objectstorage_object_lifecycle_policy" "backups" {
  namespace = data.oci_objectstorage_namespace.main.namespace
  bucket    = oci_objectstorage_bucket.backups.name

  rules {
    name        = "keep-30-days"
    action      = "DELETE"
    target      = "objects"
    is_enabled  = true
    time_amount = 30
    time_unit   = "DAYS"
  }

  depends_on = [oci_identity_policy.delete_old_backups]
}
