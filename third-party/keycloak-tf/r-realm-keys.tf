# Copyright (c) Siemens AG 2026.
# SPDX-License-Identifier: EPL-2.0
# Part of the SW360 Portal Project.
#
# Realm signing key management.
# Keycloak signs JWTs with the highest-priority active RSA key.
# To rotate: bump var.realm_key_rotation_id (e.g. "2026-Q3"),
# then `tofu apply`. The old key becomes passive automatically.
# After the grace period (>= access_token_lifespan), remove the
# previous resource from state or let the next rotation supersede it.

resource "keycloak_realm_keystore_rsa_generated" "sw360_signing" {
  name      = "rsa-${var.realm_key_rotation_id}"
  realm_id  = keycloak_realm.sw360.id
  enabled   = true
  active    = true
  priority  = var.realm_key_priority
  key_size  = var.realm_key_size
  algorithm = var.realm_key_algorithm

  lifecycle {
    create_before_destroy = true
  }
}

# Optional: retain the previous key as passive for grace period.
# Uncomment and set the old rotation_id when transitioning.
#
# resource "keycloak_realm_keystore_rsa_generated" "sw360_signing_previous" {
#   name      = "rsa-${var.realm_key_previous_rotation_id}"
#   realm_id  = keycloak_realm.sw360.id
#   enabled   = true
#   active    = false   # passive — still validates, does not sign
#   priority  = var.realm_key_priority - 100
#   key_size  = var.realm_key_size
#   algorithm = var.realm_key_algorithm
# }

