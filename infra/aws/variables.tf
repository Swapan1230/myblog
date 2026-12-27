variable "region" {
  type    = string
  default = "us-east-1"
}

variable "domain" {
  type    = string
  default = "swapanbhowmik.com"
}

variable "create_dns_zone" {
  description = "Set to false if the domain was bought in Route 53, which already made a zone for it."
  type        = bool
  default     = true
}

variable "alert_email" {
  description = "Where AWS sends budget warnings."
  type        = string
}

variable "monthly_budget_usd" {
  type    = number
  default = 40
}

variable "admin_username" {
  type    = string
  default = "swapan"
}

variable "instance_type" {
  description = "An ARM (t4g or t9g) type, because the images are built for ARM."
  type        = string
  default     = "t4g.small"

  validation {
    condition     = can(regex("^[a-z]+[0-9]+g[a-z]*\\.", var.instance_type))
    error_message = "Choose an ARM instance type, such as t4g.small."
  }
}

variable "backup_days" {
  description = "Days of database backups. AWS Free plan accounts may be limited to 1."
  type        = number
  default     = 1
}

variable "image_tag" {
  description = "Used only when the services are first created. Later versions come from scripts/deploy.sh."
  type        = string
  default     = "first"
}

variable "start_services" {
  description = "Set to false only while the databases are being created."
  type        = bool
  default     = true
}
