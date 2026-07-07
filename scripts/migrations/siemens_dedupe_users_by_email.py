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
"""Duplicate user cleanup and OAuth client failure remediation script.

This script performs two related tasks:

**Part 1 — Identification & Reporting**
  a) Scans ``sw360users`` for case-insensitive email duplicates.
  b) Scans ``sw360oauthclients`` and classifies docs that cannot be migrated
     by ``siemens_migrate_oauth_client_owner_email.py``.

Both produce a timestamped JSON report for audit.

**Part 2 — Remediation**
After operator confirmation, applies the following rules:

Duplicate users:
  1. Keep the record with lowercase email.
  2. If tie, keep the record with an external ID.
  3. If still tied, keep the oldest ``_id`` (first created).

OAuth client failures (dynamically classified):
  - FREE_FORM: Description has no recognizable structure -> delete.
  - TOBEDELETED: Description contains "tobedeleted" or "tobe_deleted" -> delete.
  - MISSING_CREATOR: Matches <group>-<email>-<date> but missing creator -> fix
    by inserting default creator email.
  - INVALID_DATE: Date segment is malformed (month>12, dd-mm-yyyy swap) -> delete.
  - BROKEN_DOMAIN: Creator/user email has domain typo -> delete.
  - USER_NOT_FOUND: Description parses cleanly but owner has no sw360users doc -> delete.
  - EDGE_CASE: Partially matches but fails on group/email casing -> skip (manual).

Configure via env vars:
  COUCHDB_URL, COUCHDB_USER, COUCHDB_PASSWORD,
  DRY_RUN (true/false, default true),
  DEFAULT_CREATOR_EMAIL (for MISSING_CREATOR fix),
  BATCH_SIZE (default 50).
"""

from __future__ import annotations

import json
import os
import re
import sys
from collections import defaultdict
from datetime import datetime

try:
    from ibmcloudant.cloudant_v1 import CloudantV1
    from ibm_cloud_sdk_core.authenticators import (
        BasicAuthenticator,
        NoAuthAuthenticator,
    )
except ImportError:
    print("Missing dependency: pip install ibmcloudant", file=sys.stderr)
    sys.exit(1)

# ---------------------------------------------------------------------------
# Configuration
# ---------------------------------------------------------------------------

DRY_RUN = os.environ.get("DRY_RUN", "true").lower() in ("1", "true", "yes")
COUCHSERVER = os.environ.get("COUCHDB_URL", "http://localhost:5984")
COUCHDB_USER = os.environ.get("COUCHDB_USER")
COUCHDB_PASSWORD = os.environ.get("COUCHDB_PASSWORD")
DEFAULT_CREATOR_EMAIL = os.environ.get("DEFAULT_CREATOR_EMAIL", "mishra.gaurav@siemens.com")
BATCH_SIZE = int(os.environ.get("BATCH_SIZE", "50"))

USERS_DBNAME = "sw360users"
CLIENTS_DBNAME = "sw360oauthclients"

HERE = os.path.dirname(os.path.abspath(__file__))
TIMESTAMP = datetime.now().strftime("%Y-%m-%d_%H%M%S")
OUTPUT_DIR = os.environ.get("OUTPUT_DIR", os.getcwd())
REPORT_PATH = os.path.join(OUTPUT_DIR, f"cleanup_report_{TIMESTAMP}.json")
AUDIT_LOG_PATH = os.path.join(OUTPUT_DIR, f"cleanup_audit_{TIMESTAMP}.log")

# Bootstrap clients — never touch these
SKIP_CLIENT_IDS = {"trusted-sw360-client"}

# ---------------------------------------------------------------------------
# Regex patterns for OAuth client description classification
# ---------------------------------------------------------------------------

# Full Siemens convention (valid):
#   <GROUP>-<user_email>-<creator_email>-<date>[-suffix]
FULL_PATTERN = re.compile(
    r'^([A-Z0-9-]+)-([a-z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-z]{2,})-'
    r'([a-z0-9._%+-]+@[a-z0-9.-]+\.[a-z]{2,})-(\d{4}-?\d{2}-?\d{2})'
    r'(?:-.*)?$'
)

# Missing creator: <GROUP>-<user_email>-<date>[-suffix]
MISSING_CREATOR_PATTERN = re.compile(
    r'^([A-Z0-9-]+)-([a-z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-z]{2,})-'
    r'(\d{4}-?\d{2}-?\d{2})(?:-.*)?$'
)

# Email-like pattern (loose) to detect if description contains any email at all
EMAIL_LOOSE = re.compile(r'[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}')

# Date pattern for insertion point detection
DATE_SEGMENT = re.compile(r'-(\d{4}-?\d{2}-?\d{2})')

# "tobedeleted" marker (case insensitive)
TOBEDELETED = re.compile(r'to.?be.?del', re.IGNORECASE)


# ---------------------------------------------------------------------------
# Helpers
# ---------------------------------------------------------------------------


def make_client():
    """Construct CloudantV1 client from env vars."""
    if COUCHDB_USER and COUCHDB_PASSWORD:
        authenticator = BasicAuthenticator(COUCHDB_USER, COUCHDB_PASSWORD)
    else:
        authenticator = NoAuthAuthenticator()
    client = CloudantV1(authenticator=authenticator)
    client.set_service_url(COUCHSERVER)
    if os.environ.get("COUCHDB_DISABLE_SSL_VERIFICATION", "").lower() in ("1", "true", "yes"):
        client.set_disable_ssl_verification(True)
    return client


def fetch_all_users(client):
    """Yield every user doc from sw360users."""
    skip = 0
    page = 2000
    while True:
        resp = client.post_all_docs(
            db=USERS_DBNAME, include_docs=True, limit=page, skip=skip
        ).get_result()
        rows = resp.get("rows", [])
        if not rows:
            break
        for row in rows:
            doc = row.get("doc")
            if not doc:
                continue
            if doc.get("_id", "").startswith("_design/"):
                continue
            if doc.get("type") != "user":
                continue
            yield doc
        if len(rows) < page:
            break
        skip += page


def fetch_all_oauth_clients(client):
    """Return all non-design docs from sw360oauthclients."""
    resp = client.post_all_docs(
        db=CLIENTS_DBNAME, include_docs=True
    ).get_result()
    docs = []
    for row in resp.get("rows", []):
        doc = row.get("doc")
        if not doc:
            continue
        if doc.get("_id", "").startswith("_design/"):
            continue
        docs.append(doc)
    return docs


def find_user_by_email(client, email):
    """Return user doc if exactly one match, else None."""
    selector = {"email": email, "type": "user"}
    response = client.post_find(
        db=USERS_DBNAME, selector=selector, limit=2
    ).get_result()
    docs = response.get("docs") or []
    if len(docs) != 1:
        return None
    return docs[0]


def is_valid_date(date_str):
    """Check if date string represents a valid calendar date."""
    clean = date_str.replace("-", "")
    if len(clean) != 8:
        return False
    try:
        year = int(clean[0:4])
        month = int(clean[4:6])
        day = int(clean[6:8])
        if month < 1 or month > 12:
            return False
        if day < 1 or day > 31:
            return False
        return 1990 <= year <= 2030
    except ValueError:
        return False


def is_interactive_only_client(doc):
    """Return True if client supports authorization_code (interactive)."""
    grants = doc.get("authorized_grant_types") or []
    if isinstance(grants, str):
        grants = [grants]
    return "authorization_code" in grants


def log_action(msg, log_lines):
    """Append a line to the in-memory audit log and print to console."""
    ts = datetime.now().isoformat()
    line = f"[{ts}] {msg}"
    log_lines.append(line)
    print(f"  {msg}")


# ---------------------------------------------------------------------------
# Part 1a: Identify duplicate users
# ---------------------------------------------------------------------------


def identify_duplicates(client):
    """Scan sw360users, group by case-insensitive email, classify winners."""
    groups = defaultdict(list)
    total = 0

    for doc in fetch_all_users(client):
        total += 1
        email = (doc.get("email") or "").strip().lower()
        if not email:
            continue
        groups[email].append(doc)

    print(f"  Scanned {total} user docs")
    duplicate_groups = {k: v for k, v in groups.items() if len(v) > 1}
    print(f"  Found {len(duplicate_groups)} duplicate groups")

    report = []
    for email, docs in sorted(duplicate_groups.items()):
        group_entry = {
            "email_normalized": email,
            "duplicates": [],
        }

        winner, reason = _pick_winner(docs, email)
        winner_id = winner.get("_id")
        group_entry["winner_id"] = winner_id
        group_entry["winner_reason"] = reason

        for doc in docs:
            is_winner = doc.get("_id") == winner_id
            group_entry["duplicates"].append({
                "user_id": doc.get("_id"),
                "email": doc.get("email"),
                "external_id": doc.get("externalid") or None,
                "department": doc.get("department"),
                "userGroup": doc.get("userGroup"),
                "deactivated": doc.get("deactivated"),
                "to_delete": not is_winner,
            })

        report.append(group_entry)

    return report


def _pick_winner(docs, normalized_email):
    """Return (winner_doc, reason) from a list of duplicate docs."""
    # Rule 1: exact lowercase email match
    lowercase_docs = [d for d in docs if d.get("email", "") == normalized_email]
    candidates = lowercase_docs if lowercase_docs else docs
    reason_prefix = "lowercase email" if lowercase_docs else "fallback"

    # Rule 2: has externalid
    with_ext = [d for d in candidates if d.get("externalid")]
    if len(with_ext) == 1:
        return with_ext[0], f"{reason_prefix} + has externalid"
    if len(with_ext) > 1:
        candidates = with_ext
        reason_prefix += " + externalid"

    # Rule 3: oldest _id
    winner = sorted(candidates, key=lambda d: d.get("_id", ""))[0]
    return winner, f"{reason_prefix} + oldest _id"


# ---------------------------------------------------------------------------
# Part 1b: Classify OAuth client failures
# ---------------------------------------------------------------------------

# Classification categories
CAT_OK = "OK"
CAT_ALREADY_SET = "ALREADY_SET"
CAT_BOOTSTRAP = "BOOTSTRAP"
CAT_FREE_FORM = "FREE_FORM"
CAT_TOBEDELETED = "TOBEDELETED"
CAT_MISSING_CREATOR = "MISSING_CREATOR"
CAT_INVALID_DATE = "INVALID_DATE"
CAT_BROKEN_DOMAIN = "BROKEN_DOMAIN"
CAT_USER_NOT_FOUND = "USER_NOT_FOUND"
CAT_EDGE_CASE = "EDGE_CASE"

# Actions per category
ACTION_DELETE = "DELETE"
ACTION_FIX_CREATOR = "FIX_CREATOR"
ACTION_SKIP = "SKIP"
ACTION_NONE = "NONE"

CATEGORY_ACTIONS = {
    CAT_OK: ACTION_NONE,
    CAT_ALREADY_SET: ACTION_NONE,
    CAT_BOOTSTRAP: ACTION_SKIP,
    CAT_FREE_FORM: ACTION_DELETE,
    CAT_TOBEDELETED: ACTION_DELETE,
    CAT_MISSING_CREATOR: ACTION_FIX_CREATOR,
    CAT_INVALID_DATE: ACTION_DELETE,
    CAT_BROKEN_DOMAIN: ACTION_DELETE,
    CAT_USER_NOT_FOUND: ACTION_DELETE,
    CAT_EDGE_CASE: ACTION_SKIP,
}


def classify_oauth_clients(client):
    """Scan all OAuth clients and classify each into a category."""
    results = []
    all_clients = fetch_all_oauth_clients(client)
    print(f"  Scanned {len(all_clients)} OAuth client docs")

    for doc in all_clients:
        client_id = doc.get("client_id") or doc.get("_id")
        doc_id = doc.get("_id")
        description = doc.get("description", "") or ""

        # Already migrated?
        if doc.get("owner_email"):
            results.append(_entry(doc_id, client_id, description,
                                  CAT_ALREADY_SET, "owner_email already set"))
            continue

        # Bootstrap / interactive?
        if client_id in SKIP_CLIENT_IDS or is_interactive_only_client(doc):
            results.append(_entry(doc_id, client_id, description,
                                  CAT_BOOTSTRAP, "bootstrap/interactive client"))
            continue

        # No description at all?
        if not description.strip():
            results.append(_entry(doc_id, client_id, description,
                                  CAT_FREE_FORM, "empty description"))
            continue

        # Marked for deletion?
        if TOBEDELETED.search(description):
            results.append(_entry(doc_id, client_id, description,
                                  CAT_TOBEDELETED, "contains tobedeleted marker"))
            continue

        # Full valid pattern?
        m = FULL_PATTERN.match(description)
        if m:
            owner_email = m.group(2)
            date_str = m.group(4)
            if not is_valid_date(date_str):
                results.append(_entry(doc_id, client_id, description,
                                      CAT_INVALID_DATE,
                                      f"date '{date_str}' is invalid"))
                continue
            user_doc = find_user_by_email(client, owner_email)
            if user_doc is None:
                results.append(_entry(doc_id, client_id, description,
                                      CAT_USER_NOT_FOUND,
                                      f"owner '{owner_email}' not in sw360users"))
                continue
            results.append(_entry(doc_id, client_id, description,
                                  CAT_OK, f"owner={owner_email}"))
            continue

        # Missing creator pattern? <GROUP>-<email>-<date>[-suffix]
        mc = MISSING_CREATOR_PATTERN.match(description)
        if mc:
            date_str = mc.group(3)
            if not is_valid_date(date_str):
                results.append(_entry(doc_id, client_id, description,
                                      CAT_INVALID_DATE,
                                      f"date '{date_str}' is invalid"))
            else:
                results.append(_entry(doc_id, client_id, description,
                                      CAT_MISSING_CREATOR,
                                      f"missing creator, user={mc.group(2)}"))
            continue

        # Contains an email but doesn't match full pattern?
        if EMAIL_LOOSE.search(description):
            # Check for broken domain (common typo patterns)
            if re.search(r'@[a-z]+-[a-z]+$', description) or \
               re.search(r'@[a-z]+com\b', description):
                results.append(_entry(doc_id, client_id, description,
                                      CAT_BROKEN_DOMAIN,
                                      "email domain typo detected"))
                continue

            # Has a date somewhere?
            if DATE_SEGMENT.search(description):
                results.append(_entry(doc_id, client_id, description,
                                      CAT_EDGE_CASE,
                                      "partial structure, needs manual review"))
            else:
                results.append(_entry(doc_id, client_id, description,
                                      CAT_EDGE_CASE,
                                      "has email but missing date/structure"))
            continue

        # No email, no structure — free-form label
        results.append(_entry(doc_id, client_id, description,
                              CAT_FREE_FORM, "no recognizable structure"))

    return results


def _entry(doc_id, client_id, description, category, detail):
    """Build a classification entry dict."""
    return {
        "_id": doc_id,
        "client_id": client_id,
        "description": description,
        "category": category,
        "detail": detail,
        "action": CATEGORY_ACTIONS[category],
    }


# ---------------------------------------------------------------------------
# Part 2: Execution
# ---------------------------------------------------------------------------


def delete_user_docs(client, report, log_lines):
    """Delete loser user docs. Returns (deleted, failed)."""
    deleted = 0
    failed = 0
    batch = []

    for group in report:
        for dup in group["duplicates"]:
            if not dup["to_delete"]:
                continue
            user_id = dup["user_id"]

            if DRY_RUN:
                log_action(
                    f"DRY_RUN would delete user {user_id} "
                    f"(email={dup['email']}, reason=duplicate-loser)",
                    log_lines,
                )
                deleted += 1
                continue

            try:
                doc = client.get_document(db=USERS_DBNAME, doc_id=user_id).get_result()
                batch.append({"_id": user_id, "_rev": doc["_rev"], "_deleted": True})
            except Exception as e:
                log_action(f"FAILED to fetch user {user_id}: {e}", log_lines)
                failed += 1
                continue

            if len(batch) >= BATCH_SIZE:
                d, f = _flush_bulk(client, USERS_DBNAME, batch, log_lines, "user-delete")
                deleted += d
                failed += f

    if batch and not DRY_RUN:
        d, f = _flush_bulk(client, USERS_DBNAME, batch, log_lines, "user-delete")
        deleted += d
        failed += f

    return deleted, failed


def remediate_oauth_clients(client, classified, creator_email, log_lines):
    """Execute remediation actions on classified OAuth clients."""
    stats = {"deleted": 0, "fixed": 0, "skipped": 0, "failed": 0}
    delete_batch = []
    update_batch = []

    for entry in classified:
        action = entry["action"]
        doc_id = entry["_id"]

        if action == ACTION_NONE:
            continue

        if action == ACTION_SKIP:
            stats["skipped"] += 1
            continue

        if action == ACTION_DELETE:
            if DRY_RUN:
                log_action(
                    f"DRY_RUN would delete client {doc_id} "
                    f"[{entry['category']}] desc={entry['description']!r:.80}",
                    log_lines,
                )
                stats["deleted"] += 1
                continue

            try:
                doc = client.get_document(db=CLIENTS_DBNAME, doc_id=doc_id).get_result()
                delete_batch.append({"_id": doc_id, "_rev": doc["_rev"], "_deleted": True})
            except Exception as e:
                log_action(f"FAILED fetch for delete {doc_id}: {e}", log_lines)
                stats["failed"] += 1
                continue

            if len(delete_batch) >= BATCH_SIZE:
                d, f = _flush_bulk(client, CLIENTS_DBNAME, delete_batch, log_lines, "client-delete")
                stats["deleted"] += d
                stats["failed"] += f

        elif action == ACTION_FIX_CREATOR:
            if DRY_RUN:
                desc = entry["description"]
                m = DATE_SEGMENT.search(desc)
                if m:
                    new_desc = desc[:m.start()] + "-" + creator_email + desc[m.start():]
                else:
                    new_desc = "(cannot compute -- no date found)"
                log_action(
                    f"DRY_RUN would fix client {doc_id} "
                    f"[MISSING_CREATOR]: '{desc}' -> '{new_desc}'",
                    log_lines,
                )
                stats["fixed"] += 1
                continue

            try:
                doc = client.get_document(db=CLIENTS_DBNAME, doc_id=doc_id).get_result()
            except Exception as e:
                log_action(f"FAILED fetch for fix {doc_id}: {e}", log_lines)
                stats["failed"] += 1
                continue

            desc = doc.get("description", "")
            m = DATE_SEGMENT.search(desc)
            if not m:
                log_action(f"SKIP fix {doc_id} -- no date in description", log_lines)
                stats["failed"] += 1
                continue

            doc["description"] = desc[:m.start()] + "-" + creator_email + desc[m.start():]
            update_batch.append(doc)

            if len(update_batch) >= BATCH_SIZE:
                u, f = _flush_bulk(client, CLIENTS_DBNAME, update_batch, log_lines, "client-fix")
                stats["fixed"] += u
                stats["failed"] += f

    # Final flushes
    if delete_batch and not DRY_RUN:
        d, f = _flush_bulk(client, CLIENTS_DBNAME, delete_batch, log_lines, "client-delete")
        stats["deleted"] += d
        stats["failed"] += f
    if update_batch and not DRY_RUN:
        u, f = _flush_bulk(client, CLIENTS_DBNAME, update_batch, log_lines, "client-fix")
        stats["fixed"] += u
        stats["failed"] += f

    return stats


def _flush_bulk(client, db, batch, log_lines, label):
    """Flush a batch via bulk_docs. Returns (success_count, fail_count)."""
    success = 0
    failed = 0
    response = client.post_bulk_docs(db=db, bulk_docs={"docs": batch}).get_result()
    for entry in response:
        if entry.get("error"):
            log_action(
                f"FAILED {label} {entry.get('id')}: "
                f"{entry.get('error')} - {entry.get('reason')}",
                log_lines,
            )
            failed += 1
        else:
            log_action(
                f"OK {label} {entry.get('id')} (rev={entry.get('rev')})",
                log_lines,
            )
            success += 1
    batch.clear()
    return success, failed


# ---------------------------------------------------------------------------
# Edge case suggestions
# ---------------------------------------------------------------------------


def _suggest_fix(entry):
    """Return a human-readable suggestion for how to fix this edge case."""
    desc = entry.get("description", "")
    detail = entry.get("detail", "")

    if "partial structure" in detail:
        # Has email + date but regex fails — likely group/casing issue
        if re.search(r'^[a-z]', desc):
            return (
                "Description starts with lowercase. "
                "Fix: prepend a valid uppercase group token (e.g. 'SI-') "
                "or capitalize existing group. "
                "Then re-run the migration script."
            )
        if re.search(r'[A-Z].*@', desc):
            return (
                "User email local-part contains uppercase letters. "
                "Fix: lowercase the email portion in the description. "
                "Then re-run the migration script."
            )
        return (
            "Description has partial structure but fails the full regex. "
            "Fix: rewrite description to match format "
            "'<GROUP>-<user_email>-<creator_email>-<yyyymmdd>[-suffix]'. "
            "Then re-run the migration script."
        )

    if "has email but missing date" in detail:
        return (
            "Description contains an email but no date segment. "
            "Fix: append '-<yyyymmdd>' (creation date) to the description. "
            "If unknown, use today's date. Then re-run the migration script."
        )

    return (
        "Review and rewrite description to match the Siemens convention: "
        "'<GROUP>-<user_email>-<creator_email>-<yyyymmdd>[-suffix]'. "
        "Then re-run the migration script."
    )


# ---------------------------------------------------------------------------
# Main
# ---------------------------------------------------------------------------


def main():
    global DEFAULT_CREATOR_EMAIL

    print("=" * 72)
    print("SW360 Duplicate User Cleanup & OAuth Client Failure Remediation")
    print("=" * 72)
    print(f"  Timestamp:    {TIMESTAMP}")
    print(f"  CouchDB:      {COUCHSERVER}")
    print(f"  DRY_RUN:      {DRY_RUN}")
    print(f"  BATCH_SIZE:   {BATCH_SIZE}")
    print()

    # Prompt for default creator email
    prompt_creator = input(
        f"  Default creator email for MISSING_CREATOR fixes [{DEFAULT_CREATOR_EMAIL}]: "
    ).strip()
    if prompt_creator:
        DEFAULT_CREATOR_EMAIL = prompt_creator
    print(f"  Using creator email: {DEFAULT_CREATOR_EMAIL}")
    print()

    # Ensure output directory exists
    os.makedirs(OUTPUT_DIR, exist_ok=True)

    try:
        client = make_client()
    except Exception as e:
        print(f"ERROR: Cannot connect to CouchDB: {e}")
        sys.exit(1)

    log_lines = []

    # -----------------------------------------------------------------------
    # PART 1a: Identify duplicate users
    # -----------------------------------------------------------------------
    print("-" * 72)
    print("PART 1a: Identifying duplicate users...")
    print("-" * 72)

    dup_report = identify_duplicates(client)
    total_to_delete_users = sum(
        1 for g in dup_report for d in g["duplicates"] if d["to_delete"]
    )
    print(f"  Duplicate groups: {len(dup_report)}")
    print(f"  Users marked for deletion: {total_to_delete_users}")

    # -----------------------------------------------------------------------
    # PART 1b: Classify OAuth client failures
    # -----------------------------------------------------------------------
    print()
    print("-" * 72)
    print("PART 1b: Classifying OAuth client docs...")
    print("-" * 72)

    classified = classify_oauth_clients(client)

    # Summarize by category
    by_cat = defaultdict(list)
    for entry in classified:
        by_cat[entry["category"]].append(entry)

    print()
    print("  Category breakdown:")
    for cat in [CAT_OK, CAT_ALREADY_SET, CAT_BOOTSTRAP, CAT_FREE_FORM,
                CAT_TOBEDELETED, CAT_MISSING_CREATOR, CAT_INVALID_DATE,
                CAT_BROKEN_DOMAIN, CAT_USER_NOT_FOUND, CAT_EDGE_CASE]:
        entries = by_cat.get(cat, [])
        action = CATEGORY_ACTIONS[cat]
        if entries:
            print(f"    {cat:20s} -> {action:12s} ({len(entries)} docs)")

    # Action summary
    to_delete_clients = [e for e in classified if e["action"] == ACTION_DELETE]
    to_fix_clients = [e for e in classified if e["action"] == ACTION_FIX_CREATOR]
    to_skip_clients = [e for e in classified if e["action"] == ACTION_SKIP]

    print()
    print(f"  Total actionable: {len(to_delete_clients) + len(to_fix_clients)} "
          f"(delete={len(to_delete_clients)}, fix={len(to_fix_clients)})")
    print(f"  Skipped (manual): {len(to_skip_clients)}")

    # -----------------------------------------------------------------------
    # Write JSON report (both parts)
    # -----------------------------------------------------------------------
    full_report = {
        "timestamp": TIMESTAMP,
        "couchdb": COUCHSERVER,
        "dry_run": DRY_RUN,
        "default_creator_email": DEFAULT_CREATOR_EMAIL,
        "duplicate_users": dup_report,
        "oauth_client_classification": classified,
    }
    with open(REPORT_PATH, "w", encoding="utf-8") as fp:
        json.dump(full_report, fp, indent=2, ensure_ascii=False, default=str)
    print(f"\n  Full report: {REPORT_PATH}")

    # -----------------------------------------------------------------------
    # PART 2: Remediation (requires confirmation)
    # -----------------------------------------------------------------------
    print()
    print("-" * 72)
    print("PART 2: Remediation")
    print("-" * 72)

    if DRY_RUN:
        print("\n  *** DRY_RUN=true -- no changes will be written ***\n")
    else:
        print(f"\n  *** LIVE MODE ***")
        print(f"    Users to delete:          {total_to_delete_users}")
        print(f"    OAuth clients to delete:  {len(to_delete_clients)}")
        print(f"    OAuth clients to fix:     {len(to_fix_clients)}")
        print()
        confirm = input("  Type 'yes' to proceed: ").strip().lower()
        if confirm != "yes":
            print("  Aborted by operator.")
            sys.exit(0)
        print()

    # 2a: Delete duplicate user losers
    print("  --- 2a: Deleting duplicate user losers ---")
    users_deleted, users_failed = delete_user_docs(client, dup_report, log_lines)

    # 2b: Remediate OAuth clients
    print("\n  --- 2b: Remediating OAuth client failures ---")
    oauth_stats = remediate_oauth_clients(client, classified, DEFAULT_CREATOR_EMAIL, log_lines)

    # 2c: Log EDGE_CASE docs that require manual fixes
    edge_cases = [e for e in classified if e["category"] == CAT_EDGE_CASE]
    if edge_cases:
        print()
        print("  --- 2c: EDGE_CASE docs requiring manual fixes ---")
        print(f"  {len(edge_cases)} docs need manual correction before they can be migrated.")
        print()
        print(f"  {'_id':<36s} {'issue':<45s} description")
        print(f"  {'-'*36} {'-'*45} {'-'*60}")
        for entry in edge_cases:
            desc = entry["description"]
            if len(desc) > 60:
                desc = desc[:57] + "..."
            print(f"  {entry['_id']:<36s} {entry['detail']:<45s} {desc}")

        # Also write a dedicated file for the executor to act on
        edge_case_path = os.path.join(
            OUTPUT_DIR, f"edge_cases_manual_fix_{TIMESTAMP}.json"
        )
        edge_case_report = []
        for entry in edge_cases:
            edge_case_report.append({
                "_id": entry["_id"],
                "client_id": entry["client_id"],
                "description": entry["description"],
                "issue": entry["detail"],
                "suggested_action": _suggest_fix(entry),
            })
        with open(edge_case_path, "w", encoding="utf-8") as fp:
            json.dump(edge_case_report, fp, indent=2, ensure_ascii=False)
        print(f"\n  Edge case report for manual action: {edge_case_path}")
        log_action(f"EDGE_CASE report written: {edge_case_path} ({len(edge_cases)} docs)", log_lines)

    # -----------------------------------------------------------------------
    # Write audit log
    # -----------------------------------------------------------------------
    with open(AUDIT_LOG_PATH, "w", encoding="utf-8") as fp:
        fp.write(f"# Cleanup audit log -- {TIMESTAMP}\n")
        fp.write(f"# DRY_RUN={DRY_RUN}\n")
        fp.write(f"# CouchDB={COUCHSERVER}\n")
        fp.write(f"# DEFAULT_CREATOR_EMAIL={DEFAULT_CREATOR_EMAIL}\n\n")
        for line in log_lines:
            fp.write(line + "\n")
    print(f"\n  Audit log: {AUDIT_LOG_PATH}")

    # -----------------------------------------------------------------------
    # Summary
    # -----------------------------------------------------------------------
    print()
    print("=" * 72)
    print("[SUMMARY]")
    print(f"  dry_run={DRY_RUN}")
    print(f"  duplicate_user_groups={len(dup_report)}")
    print(f"  users_deleted={users_deleted}")
    print(f"  users_failed={users_failed}")
    print(f"  oauth_clients_deleted={oauth_stats['deleted']}")
    print(f"  oauth_clients_fixed={oauth_stats['fixed']}")
    print(f"  oauth_clients_skipped={oauth_stats['skipped']}")
    print(f"  oauth_clients_failed={oauth_stats['failed']}")
    print(f"  report_path={REPORT_PATH}")
    print(f"  audit_log_path={AUDIT_LOG_PATH}")
    print("=" * 72)

    if users_failed > 0 or oauth_stats["failed"] > 0:
        sys.exit(2)


if __name__ == "__main__":
    main()
