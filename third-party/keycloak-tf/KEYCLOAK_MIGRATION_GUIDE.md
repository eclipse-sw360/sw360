# Liferay → Keycloak Migration Guide

> **SW360 v20 — Complete migration procedure from Liferay OAuth to Keycloak OIDC**

## Overview

This guide covers the end-to-end migration of SW360's authentication layer from
Liferay (OAuth2 client_credentials) to Keycloak (OIDC). The migration preserves
all existing API tokens by converting them to Keycloak clients while maintaining
backward compatibility for running automations.

### Migration order (mandatory)

```
1. CouchDB snapshot (rollback point)
2. Duplicate user cleanup (siemens_dedupe_users_by_email.py)
3. OAuth client owner backfill (siemens_migrate_oauth_client_owner_email.py)
4. Export clients to Terraform (export_clients.py)
5. Apply Terraform (tofu apply)
6. Configure SW360 backend → Keycloak issuer-uri
7. Verify user federation sync
8. Smoke-test token flow
```

---

## Pre-Migration Checklist

- [ ] SW360 v20 backend deployed (Thrift services running)
- [ ] Keycloak 26.x realm `sw360` provisioned (see `keycloak/README.md`)
- [ ] SW360 User Storage Provider installed in Keycloak
- [ ] CouchDB accessible (admin credentials available)
- [ ] Python 3.10+ with `ibmcloudant` package installed
- [ ] OpenTofu / Terraform CLI available
- [ ] Backup strategy confirmed (CouchDB snapshot or PITR window)

### Required credentials

| Credential | Where | Purpose |
|------------|-------|---------|
| CouchDB admin | `COUCHDB_URL`, `COUCHDB_USER`, `COUCHDB_PASSWORD` | Migration scripts |
| Keycloak admin | Keycloak Admin Console or `kcadm` | Realm + federation config |
| Terraform state access | `backend.tf` | Client provisioning |

---

## Step 1: CouchDB Snapshot

**Always take a snapshot before any migration step.**

```bash
# Option A: CouchDB replication to snapshot DB
curl -X POST http://admin:password@localhost:5984/_replicate \
  -H "Content-Type: application/json" \
  -d '{"source":"sw360users","target":"sw360users-pre-migration","create_target":true}'

curl -X POST http://admin:password@localhost:5984/_replicate \
  -H "Content-Type: application/json" \
  -d '{"source":"sw360oauthclients","target":"sw360oauthclients-pre-migration","create_target":true}'
```

---

## Step 2: Duplicate User Cleanup

**Why:** Keycloak User Federation requires exactly one user per email. Duplicate
users (from legacy Liferay case-insensitive handling) cause federation sync
failures.

```bash
export COUCHDB_URL="http://localhost:5984"
export COUCHDB_USER="admin"
export COUCHDB_PASSWORD="<password>"
export DRY_RUN="true"

# Dry-run first — review the report
python scripts/migrations/siemens_dedupe_users_by_email.py

# Review output:
# - duplicate_users_<timestamp>.json (winner/loser classification)
# - edge_cases_manual_fix_<timestamp>.json (manual fixes needed)

# After reviewing, execute live:
export DRY_RUN="false"
python scripts/migrations/siemens_dedupe_users_by_email.py
# Type 'yes' when prompted
```

### Expected outcome
- Mixed-case duplicate user docs deleted (lowercase kept)
- OAuth clients with free-form/test descriptions deleted
- OAuth clients with missing creator_email field fixed
- Edge case report generated for manual intervention

### Manual fixes (edge cases)
Review `edge_cases_manual_fix_<timestamp>.json`. For each entry:
1. Fix the `description` field in `sw360oauthclients` to match the format:
   `<GROUP>-<user_email>-<creator_email>-<yyyymmdd>[-suffix]`
2. Re-run the migration script after fixes.

---

## Step 3: OAuth Client Owner Backfill

**Why:** SW360 v20 resource server resolves the acting user from `owner_email`
on the OAuth client doc. Legacy clients don't have this field.

```bash
export COUCHDB_URL="http://localhost:5984"
export COUCHDB_USER="admin"
export COUCHDB_PASSWORD="<password>"
export DRY_RUN="true"

# Dry-run
python scripts/migrations/siemens_migrate_oauth_client_owner_email.py

# Verify: manual_action_required should be low (13 edge cases expected)
# pending_dry_run should match actionable count

# Execute live
export DRY_RUN="false"
python scripts/migrations/siemens_migrate_oauth_client_owner_email.py
```

### Expected outcome
- `owner_email` set on all parseable client docs
- `oidcClientInfos` entries added to owner user docs
- Residual PENDING list = edge cases only

---

## Step 4: Export Clients to Terraform

**Why:** Keycloak clients are managed via Terraform/OpenTofu. This script
generates the HCL locals block from CouchDB client data.

```bash
export COUCHDB_URL="http://localhost:5984"
export COUCHDB_USER="admin"
export COUCHDB_PASSWORD="<password>"

python third-party/keycloak-tf/export_clients.py > l-sw360-clients-list.tf
```

### Validation
```bash
# Count exported clients (should match: total - bootstrap - edge_cases)
grep -c "user_email" l-sw360-clients-list.tf

# Compare with migration script's already_set count
# Expected: exported_count ≈ already_set from Step 3
```

---

## Step 5: Apply Terraform

```bash
cd <sw360-keycloak-tf-repo>

# Copy generated client list
cp l-sw360-clients-list.tf .

# Plan (review changes)
tofu plan

# Apply
tofu apply
```

### Expected outcome
- Keycloak clients created matching CouchDB OAuth clients
- Each client has `client_id` + `client_secret` preserved from legacy
- Scope (READ/WRITE) mapped to Keycloak client scopes

---

## Step 6: Configure SW360 Backend → Keycloak

Update `application.yml` (or environment variables):

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: http://<keycloak-host>:8080/realms/sw360
```

Restart the SW360 resource server.

---

## Step 7: User Federation Sync

1. Open Keycloak Admin Console → `sw360` realm → **User federation**
2. Open the SW360 User Storage Provider
3. Click **Sync all users**
4. Verify: user count in Keycloak ≈ `sw360users` doc_count (minus deleted duplicates)

### Troubleshooting federation
- If sync fails with "duplicate user" errors → Step 2 was incomplete
- If user count is 0 → check provider Thrift URL configuration
- If partial sync → check Keycloak server logs for stack traces

---

## Step 8: Smoke-Test Token Flow

```bash
# Test client_credentials flow with a migrated client
TOKEN=$(curl -s -X POST \
  "http://<keycloak-host>:8080/realms/sw360/protocol/openid-connect/token" \
  -d "grant_type=client_credentials" \
  -d "client_id=<migrated_client_id>" \
  -d "client_secret=<migrated_client_secret>" \
  | jq -r '.access_token')

# Use token against SW360 API
curl -H "Authorization: Bearer $TOKEN" \
  "http://<sw360-host>:8080/api/projects?page=0&page_entries=5"
```

### Expected outcome
- JWT issued by Keycloak
- SW360 resolves acting user from `client_id` → `owner_email`
- API returns data scoped to the owner's permissions

---

## Handling Edge Cases

### Categories and actions

| Category | Count | Action |
|----------|-------|--------|
| EDGE_CASE (partial structure) | ~13 | Fix description manually, then re-run Step 3 |
| USER_NOT_FOUND (after dedupe) | ~1 | Delete client or create user doc |
| BOOTSTRAP (trusted-sw360-client) | 1 | No action — intentional skip |

### How to fix an edge case manually

```bash
# 1. Read the current doc
curl http://admin:password@localhost:5984/sw360oauthclients/<_id>

# 2. Fix the description to match convention
curl -X PUT http://admin:password@localhost:5984/sw360oauthclients/<_id> \
  -H "Content-Type: application/json" \
  -d '{"_id":"...","_rev":"...","description":"SI-user@siemens.com-creator@siemens.com-20230101-ProjectName",...}'

# 3. Re-run Step 3 (dry-run first)
```


## Rollback Strategy

### Before cutover (Steps 1–5)
- Restore CouchDB from snapshot taken in Step 1
- No Keycloak changes needed (Terraform state is separate)

### After cutover (Steps 6–8)
1. Revert `application.yml` to old issuer-uri
2. Restart SW360 resource server
3. Restore CouchDB snapshot if user docs were modified
4. `tofu destroy` to remove Keycloak clients (if needed)

---

## Troubleshooting

| Issue | Likely cause | Fix |
|-------|-------------|-----|
| `user_not_found` during migration | User deleted or duplicate not cleaned | Run dedupe script, check `sw360users` |
| Federation sync shows 0 users | Thrift URL misconfigured in Keycloak | Check `spi-storage-sw360-user-storage-jpa-thrift` |
| Token rejected by SW360 | `issuer-uri` mismatch or old token | Verify `issuer-uri` matches Keycloak realm URL |
| `owner_email` not resolving | Migration not run or client is edge case | Check `sw360oauthclients` doc has `owner_email` |
| Duplicate key error in Keycloak | Two users with same email (case diff) | Re-run dedupe cleanup |

---

## Post-Migration Verification

- [ ] All automated pipelines (CaPyCLI, CI/CD) can obtain tokens via Keycloak
- [ ] SW360 UI login works (authorization_code flow)
- [ ] "My Tokens" page in SW360 shows migrated `oidcClientInfos`
- [ ] No `user_not_found` errors in SW360 resource server logs
- [ ] Keycloak user count matches expected (sw360users - deleted_duplicates)
- [ ] JWKs rotation tested (see `JWKS_ROTATION.md`)



