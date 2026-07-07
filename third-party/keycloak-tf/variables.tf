# Copyright (c) Siemens AG 2025.
# SPDX-License-Identifier: EPL-2.0
# Part of the SW360 Portal Project.
# Variables used by the TF scripts

variable "kc_client_id" {
  description = "ClientID of master realm"
  type        = string
  default     = null
}

variable "kc_client_secret" {
  description = "ClientSecret of master realm"
  type        = string
  default     = null
}

variable "kc_base_url" {
  description = "Base URL of KC. e.g. http://localhost:8083"
  type        = string
  default     = null
}

variable "smtp_from" {
  description = "SMTP from email"
  type        = string
  default     = null
}

variable "smtp_username" {
  description = "SMTP login username"
  type        = string
  default     = null
}

variable "smtp_password" {
  description = "SMTP login password"
  type        = string
  default     = null
}

variable "smtp_host" {
  description = "SMTP Hostname"
  type        = string
  default     = null
}

variable "smtp_port" {
  description = "SMTP Port"
  type        = number
  default     = 25
}

variable "redirect_uris" {
  description = "Valid redirect URIs for client login"
  type        = set(string)
  default     = null
}

variable "tenant" {
  description = "Azure tenant ID"
  type        = string
  default     = "common"
}

variable "azure_client_id" {
  description = "ClientID from Azure"
  type        = string
  default     = null
}

variable "azure_client_secret" {
  description = "ClientSecret from Azure"
  type        = string
  default     = null
}

variable "frontend_base_url" {
  description = "Home URL for frontend"
  type        = string
  default     = null
}

variable "dashboard_base_url" {
  description = "Home URL for grafana dashboard"
  type        = string
  default     = null
}

variable "azure_idp_alias" {
  description = "Alias for Azure EntraID Identity Provider"
  type        = string
  default     = "azure-sw360"
}

# --- JWKs key rotation ---
# These variables control the realm signing key managed by r-realm-keys.tf.
# To rotate: change realm_key_rotation_id (e.g. "2026-Q3" → "2026-Q4"),
# then run `tofu apply`. Keycloak will create the new key and sign all
# new tokens with it. For zero-downtime rotation in production, also set
# realm_key_previous_rotation_id to keep the old key passive during the
# grace period (see r-realm-keys.tf comments).

variable "realm_key_rotation_id" {
  description = <<-EOT
    Rotation identifier used as the key name suffix (e.g. "2026-Q3").
    Changing this value triggers Terraform to replace the signing key.
    Use a convention like YYYY-QN (quarterly) or YYYY-MM-DD for ad-hoc.
    Example: tofu apply -var="realm_key_rotation_id=2026-Q4"
  EOT
  type        = string
  default     = "2026-Q3"
}

variable "realm_key_priority" {
  description = <<-EOT
    Priority of the managed signing key. Keycloak uses the highest-priority
    active key to sign new tokens. The built-in default key has priority=100,
    so any value > 100 ensures this managed key is the active signer.
    Increase when multiple custom keys exist and you need explicit ordering.
  EOT
  type        = number
  default     = 200
}

variable "realm_key_size" {
  description = <<-EOT
    RSA key size in bits. 2048 is the industry standard minimum.
    Use 4096 for higher security (slightly slower token signing).
    Must be one of: 1024, 2048, 4096.
  EOT
  type        = number
  default     = 2048
}

variable "realm_key_algorithm" {
  description = <<-EOT
    JWT signing algorithm. RS256 is the most widely supported.
    Other options: RS384, RS512, PS256, PS384, PS512.
    Must match what SW360 resource server expects in application.yml.
  EOT
  type        = string
  default     = "RS256"
}

variable "realm_key_previous_rotation_id" {
  description = <<-EOT
    Set this to the PREVIOUS rotation ID during a grace-period transition.
    When set (non-null), uncomment the sw360_signing_previous resource in
    r-realm-keys.tf to keep the old key passive (validates existing tokens
    but does not sign new ones). After the grace period (>= access_token_lifespan),
    set back to null and re-comment the resource to delete the old key.
    Leave as null for immediate rotation (no grace period).
  EOT
  type        = string
  default     = null
}

