# Keycloak JWKs Key Rotation

## What is key rotation?

Keycloak signs JWTs (access tokens) using RSA keys. Periodic rotation limits
the impact of a compromised key. SW360's Spring Boot resource server
auto-refreshes keys from the JWKS endpoint — **no restart required**.

## How it works

```
1. New key created (priority=200, active=true) → signs new tokens
2. Old key becomes passive (priority=100)     → still validates in-flight tokens
3. JWKS endpoint serves both keys             → zero downtime
4. After grace period, old key deleted        → only new key remains
```

## Usage

### Prerequisites

```bash
pip install requests
```

### Environment variables

| Variable | Required | Default | Description |
|----------|----------|---------|-------------|
| `KEYCLOAK_URL` | No | `http://localhost:8083` | Keycloak base URL |
| `KEYCLOAK_REALM` | No | `sw360` | Target realm |
| `KEYCLOAK_ADMIN` | No | `admin` | Admin username |
| `KEYCLOAK_ADMIN_PASSWORD` | **Yes** | — | Admin password |
| `KEYCLOAK_ADMIN_CLIENT_ID` | No | `admin-cli` | Admin CLI client ID |
| `KEY_SIZE` | No | `2048` | RSA key size (bits) |
| `KEY_PRIORITY` | No | `200` | New key priority (higher = active) |
| `KEY_ALGORITHM` | No | `RS256` | Signing algorithm |
| `GRACE_HOURS` | No | `0` | Hours to wait before deleting old key (0 = skip) |
| `TEST_CLIENT_ID` | No | — | Client to verify token signing |
| `TEST_CLIENT_SECRET` | No | — | Secret for test client |
| `DRY_RUN` | No | `false` | Preview mode (no changes) |

### Dry-run

```powershell
$env:KEYCLOAK_ADMIN_PASSWORD="<password>"
$env:DRY_RUN="true"
python rotate_jwks.py
```

### Live rotation

```powershell
$env:KEYCLOAK_ADMIN_PASSWORD="<password>"
$env:DRY_RUN="false"
python rotate_jwks.py
```

### With grace period (production recommended)

```powershell
$env:KEYCLOAK_ADMIN_PASSWORD="<password>"
$env:GRACE_HOURS="24"
python rotate_jwks.py
# Script waits 24h then deletes old key
# Press Ctrl+C to abort deletion (old key stays passive — safe)
```

### With token verification

```powershell
$env:KEYCLOAK_ADMIN_PASSWORD="<password>"
$env:TEST_CLIENT_ID="<client_id>"
$env:TEST_CLIENT_SECRET="<client_secret>"
python rotate_jwks.py
```

## Terraform alternative

For declarative management, use `r-realm-keys.tf`:

```hcl
# Change realm_key_rotation_id to trigger rotation
terraform apply -var="realm_key_rotation_id=2026-Q4"
```

See `r-realm-keys.tf` and `variables.tf` for configuration.

## Rotation schedule (recommended)

| Environment | Frequency | Grace period |
|-------------|-----------|--------------|
| Production | 90 days | 24 hours |
| Staging | 30 days | 1 hour |
| Development | On-demand | 0 (immediate) |

## SW360 compatibility

Spring Boot's `NimbusJwtDecoder` caches JWKS for ~5 minutes. On `kid` mismatch
it re-fetches automatically. No application restart is needed for rotation.

## Verification after rotation

```powershell
# Check JWKS serves both keys during grace period
curl http://<keycloak>/realms/sw360/protocol/openid-connect/certs | jq '.keys | length'
# Expected: 2 (during grace), 1 (after old key deleted)
```

