# Resource Manager fills in the first three by itself.
variable "tenancy_ocid" {
  type = string
}

variable "compartment_ocid" {
  type = string
}

variable "region" {
  description = "Must be the account's home region, because Oracle's free servers exist only there."
  type        = string
}

variable "ssh_public_key" {
  description = "Your public key, one line that starts with ssh-ed25519 or ssh-rsa. It lets you open a terminal on the server."
  type        = string

  validation {
    condition     = can(regex("^(ssh-ed25519|ssh-rsa|ecdsa-sha2-nistp256) [A-Za-z0-9+/=]+", var.ssh_public_key))
    error_message = "Paste the public key, which starts with ssh-ed25519 or ssh-rsa. Never paste the private key."
  }
}

variable "domain" {
  type    = string
  default = "swapanbhowmik.com"
}

variable "repository_url" {
  description = "SSH address of the private code. The server downloads it with its own read-only deploy key."
  type        = string
  default     = "git@github.com:Swapan1230/myblog.git"

  validation {
    condition     = can(regex("^git@github\\.com:[A-Za-z0-9._/-]+\\.git$", var.repository_url))
    error_message = "Use the SSH address, such as git@github.com:owner/name.git."
  }
}

variable "availability_domain" {
  description = "If Oracle answers \"Out of host capacity\", try 2 or 3. Some regions have only 1."
  type        = number
  default     = 1

  validation {
    condition     = contains([1, 2, 3], var.availability_domain)
    error_message = "Choose 1, 2 or 3."
  }
}

variable "cpus" {
  description = "The free limit is 2 for the whole account."
  type        = number
  default     = 1

  validation {
    condition     = contains([1, 2], var.cpus)
    error_message = "More than 2 CPUs is not free."
  }
}

variable "memory_gb" {
  description = "The free limit is 12 for the whole account. The site uses about 1, and less than 20% in use counts as idle."
  type        = number
  default     = 4

  validation {
    condition     = var.memory_gb >= 4 && var.memory_gb <= 12
    error_message = "Choose 4 to 12 GB. More than 12 GB is not free."
  }
}
