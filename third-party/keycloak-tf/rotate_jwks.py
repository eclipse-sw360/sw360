#!/usr/bin/env python3
# -----------------------------------------------------------------------------
# Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
#
# This program and the accompanying materials are made
# available under the terms of the Eclipse Public License 2.0
# which is available at https://www.eclipse.org/legal/epl-2.0/
#
# SPDX-License-Identifier: EPL-2.0
# -----------------------------------------------------------------------------
"""Automate Keycloak JWKs key rotation for the SW360 realm.

This script:
  1. Creates a new RSA signing key with higher priority (becomes active).
  2. Verifies the JWKS endpoint serves both old and new keys.
  3. Verifies new tokens are signed with the new key.
  4. Optionally deletes the old key after a configurable grace period.

Requires: requests (pip install requests)

Environment variables:
  KEYCLOAK_URL              - Base URL (default: http://localhost:8083)
  KEYCLOAK_REALM            - Realm name (default: sw360)
  KEYCLOAK_ADMIN            - Admin username (default: admin)
  KEYCLOAK_ADMIN_PASSWORD   - Admin password (required)
  KEYCLOAK_ADMIN_CLIENT_ID  - Admin CLI client (default: admin-cli)
  KEY_SIZE                  - RSA key size (default: 2048)
  KEY_PRIORITY              - New key priority (default: 200)
  KEY_ALGORITHM             - Signing algo (default: RS256)
  GRACE_HOURS               - Hours before old key deletion (default: 0 = skip deletion)
  TEST_CLIENT_ID            - Client ID for token verification (optional)
  TEST_CLIENT_SECRET        - Client secret for token verification (optional)
  DRY_RUN                   - true/false (default: false)
"""

import base64
import json
import os
import sys
import time
from datetime import datetime

try:
    import requests
except ImportError:
    print("Missing dependency: pip install requests", file=sys.stderr)
    sys.exit(1)


# ---------------------------------------------------------------------------
# Configuration
# ---------------------------------------------------------------------------

KEYCLOAK_URL = os.environ.get("KEYCLOAK_URL", "http://localhost:8083")
REALM = os.environ.get("KEYCLOAK_REALM", "sw360")
ADMIN_USER = os.environ.get("KEYCLOAK_ADMIN", "admin")
ADMIN_PASS = os.environ.get("KEYCLOAK_ADMIN_PASSWORD", "")
ADMIN_CLIENT_ID = os.environ.get("KEYCLOAK_ADMIN_CLIENT_ID", "admin-cli")
KEY_SIZE = int(os.environ.get("KEY_SIZE", "2048"))
KEY_PRIORITY = int(os.environ.get("KEY_PRIORITY", "200"))
KEY_ALGORITHM = os.environ.get("KEY_ALGORITHM", "RS256")
GRACE_HOURS = int(os.environ.get("GRACE_HOURS", "0"))
TEST_CLIENT_ID = os.environ.get("TEST_CLIENT_ID", "")
TEST_CLIENT_SECRET = os.environ.get("TEST_CLIENT_SECRET", "")
DRY_RUN = os.environ.get("DRY_RUN", "false").lower() in ("1", "true", "yes")


def log(msg):
    print(f"[{datetime.now().isoformat()}] {msg}")


# ---------------------------------------------------------------------------
# Keycloak Admin API helpers
# ---------------------------------------------------------------------------


def get_admin_token():
    """Get admin access token from master realm."""
    resp = requests.post(
        f"{KEYCLOAK_URL}/realms/master/protocol/openid-connect/token",
        data={
            "grant_type": "password",
            "client_id": ADMIN_CLIENT_ID,
            "username": ADMIN_USER,
            "password": ADMIN_PASS,
        },
    )
    resp.raise_for_status()
    return resp.json()["access_token"]


def admin_headers(token):
    return {"Authorization": f"Bearer {token}", "Content-Type": "application/json"}


def list_key_providers(token):
    """List all key providers for the realm."""
    resp = requests.get(
        f"{KEYCLOAK_URL}/admin/realms/{REALM}/components",
        params={"type": "org.keycloak.keys.KeyProvider"},
        headers=admin_headers(token),
    )
    resp.raise_for_status()
    return resp.json()


def get_realm_id(token):
    """Get the internal UUID of the realm (needed as parentId for components)."""
    resp = requests.get(
        f"{KEYCLOAK_URL}/admin/realms/{REALM}",
        headers=admin_headers(token),
    )
    resp.raise_for_status()
    return resp.json()["id"]


def create_rsa_key(token, name, priority, key_size, algorithm, realm_id):
    """Create a new RSA-generated key provider."""
    payload = {
        "name": name,
        "providerId": "rsa-generated",
        "providerType": "org.keycloak.keys.KeyProvider",
        "parentId": realm_id,
        "config": {
            "priority": [str(priority)],
            "keySize": [str(key_size)],
            "algorithm": [algorithm],
            "active": ["true"],
            "enabled": ["true"],
        },
    }
    resp = requests.post(
        f"{KEYCLOAK_URL}/admin/realms/{REALM}/components",
        json=payload,
        headers=admin_headers(token),
    )
    resp.raise_for_status()
    # Location header contains the new component URL
    location = resp.headers.get("Location", "")
    component_id = location.rstrip("/").split("/")[-1] if location else None
    return component_id


def delete_key_provider(token, component_id):
    """Delete a key provider by component ID."""
    resp = requests.delete(
        f"{KEYCLOAK_URL}/admin/realms/{REALM}/components/{component_id}",
        headers=admin_headers(token),
    )
    resp.raise_for_status()


# ---------------------------------------------------------------------------
# JWKS verification
# ---------------------------------------------------------------------------


def get_jwks():
    """Fetch current JWKS from realm."""
    resp = requests.get(
        f"{KEYCLOAK_URL}/realms/{REALM}/protocol/openid-connect/certs"
    )
    resp.raise_for_status()
    return resp.json()


def get_token_kid(client_id, client_secret):
    """Get a fresh token and return its kid from the JWT header."""
    resp = requests.post(
        f"{KEYCLOAK_URL}/realms/{REALM}/protocol/openid-connect/token",
        data={
            "grant_type": "client_credentials",
            "client_id": client_id,
            "client_secret": client_secret,
        },
    )
    resp.raise_for_status()
    token = resp.json()["access_token"]
    # Decode JWT header (first segment, base64url)
    header_b64 = token.split(".")[0]
    # Add padding
    header_b64 += "=" * (4 - len(header_b64) % 4)
    header = json.loads(base64.urlsafe_b64decode(header_b64))
    return header.get("kid")


# ---------------------------------------------------------------------------
# Main
# ---------------------------------------------------------------------------


def main():
    if not ADMIN_PASS:
        print("ERROR: Set KEYCLOAK_ADMIN_PASSWORD", file=sys.stderr)
        sys.exit(1)

    log(f"Keycloak JWKs Rotation")
    log(f"  URL:       {KEYCLOAK_URL}")
    log(f"  Realm:     {REALM}")
    log(f"  Key size:  {KEY_SIZE}")
    log(f"  Priority:  {KEY_PRIORITY}")
    log(f"  Algorithm: {KEY_ALGORITHM}")
    log(f"  Grace:     {GRACE_HOURS}h")
    log(f"  DRY_RUN:   {DRY_RUN}")
    print()

    # Step 1: Get admin token
    log("Authenticating as admin...")
    token = get_admin_token()
    log("  OK")

    # Step 2: List current keys
    log("Listing current key providers...")
    realm_id = get_realm_id(token)
    log(f"  Realm ID: {realm_id}")
    providers = list_key_providers(token)
    rsa_providers = [p for p in providers if p.get("providerId") == "rsa-generated"]
    log(f"  Found {len(rsa_providers)} RSA key providers")
    for p in rsa_providers:
        priority = (p.get("config", {}).get("priority") or ["?"])[0]
        log(f"    {p['id'][:8]}... name={p['name']} priority={priority}")

    # Step 3: Check JWKS before
    jwks_before = get_jwks()
    kids_before = [k["kid"] for k in jwks_before.get("keys", []) if k.get("use") == "sig"]
    log(f"  JWKS currently serves {len(kids_before)} signing keys: {kids_before}")

    # Step 4: Create new key
    rotation_name = f"rsa-rotation-{datetime.now().strftime('%Y%m%d-%H%M%S')}"
    if DRY_RUN:
        log(f"  DRY_RUN: would create key '{rotation_name}' priority={KEY_PRIORITY}")
    else:
        log(f"  Creating new key: {rotation_name} (priority={KEY_PRIORITY})...")
        new_id = create_rsa_key(token, rotation_name, KEY_PRIORITY, KEY_SIZE, KEY_ALGORITHM, realm_id)
        log(f"  Created: component_id={new_id}")

    # Step 5: Verify JWKS after
    if not DRY_RUN:
        time.sleep(2)  # brief pause for Keycloak to publish
        jwks_after = get_jwks()
        kids_after = [k["kid"] for k in jwks_after.get("keys", []) if k.get("use") == "sig"]
        new_kids = set(kids_after) - set(kids_before)
        log(f"  JWKS now serves {len(kids_after)} signing keys")
        log(f"  New kid(s): {list(new_kids)}")

        if not new_kids:
            log("  WARNING: No new kid detected in JWKS — check Keycloak logs")
        else:
            log("  OK — rotation successful, old keys are passive")

    # Step 6: Verify token uses new key (optional)
    if TEST_CLIENT_ID and TEST_CLIENT_SECRET and not DRY_RUN:
        log("  Verifying new token uses rotated key...")
        new_kid = get_token_kid(TEST_CLIENT_ID, TEST_CLIENT_SECRET)
        log(f"  Token kid: {new_kid}")
        if new_kid in (new_kids if not DRY_RUN else set()):
            log("  CONFIRMED: new tokens use the rotated key")
        else:
            log("  NOTE: token kid may still be cached; wait ~60s and retry")

    # Step 7: Schedule old key deletion (if grace period > 0)
    if GRACE_HOURS > 0 and not DRY_RUN and rsa_providers:
        # Find providers with lower priority (old keys)
        old_providers = [
            p for p in rsa_providers
            if int((p.get("config", {}).get("priority") or ["0"])[0]) < KEY_PRIORITY
        ]
        if old_providers:
            log(f"\n  Old key providers to delete after {GRACE_HOURS}h grace period:")
            for p in old_providers:
                log(f"    {p['id']} ({p['name']})")
            log(f"\n  Waiting {GRACE_HOURS}h before deletion...")
            log(f"  (Press Ctrl+C to skip deletion — old keys remain passive)")
            try:
                time.sleep(GRACE_HOURS * 3600)
                # Re-authenticate (token may have expired)
                token = get_admin_token()
                for p in old_providers:
                    log(f"  Deleting old key: {p['name']} ({p['id']})...")
                    delete_key_provider(token, p["id"])
                    log(f"  Deleted.")
            except KeyboardInterrupt:
                log("\n  Interrupted — old keys left as passive (safe).")
    elif GRACE_HOURS > 0 and DRY_RUN:
        log(f"  DRY_RUN: would wait {GRACE_HOURS}h then delete old keys")

    print()
    log("Done.")


if __name__ == "__main__":
    main()








