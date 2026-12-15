#!/usr/bin/env python3
# Copyright SW360 Contributors, 2026.
# Part of the SW360 Portal Project.
# SPDX-License-Identifier: EPL-2.0

"""Move explicitly mapped Additional Data values to Project.baBl; dry-run by default."""

import argparse
import base64
import copy
import json
import os
from pathlib import Path
import re
import sys
from urllib.error import HTTPError, URLError
from urllib.parse import quote, urlsplit
from urllib.request import Request, build_opener, HTTPRedirectHandler


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        raise RuntimeError("Database redirects are not allowed")


class Database:
    def __init__(self, properties):
        props = {}
        for line in Path(properties).read_text().splitlines():
            if line.strip() and not line.lstrip().startswith(("#", "!")):
                parts = re.split(r"\s*[=:]\s*", line.strip(), maxsplit=1)
                if len(parts) == 2:
                    props[parts[0]] = parts[1]
        self.url = os.environ.get("COUCHDB_URL", props.get("couchdb.url", "")).rstrip("/")
        parsed = urlsplit(self.url)
        if parsed.scheme not in ("http", "https") or not parsed.hostname or parsed.username:
            raise ValueError("Provide a valid CouchDB URL without embedded credentials")
        user = os.environ.get("COUCHDB_USER", props.get("couchdb.user", ""))
        password = os.environ.get("COUCHDB_PASSWORD", props.get("couchdb.password", ""))
        self.authorization = "Basic " + base64.b64encode(f"{user}:{password}".encode()).decode()
        self.projects = props.get("couchdb.database", "sw360db")
        self.config = props.get("couchdb.config", "sw360config")
        self.opener = build_opener(NoRedirect)

    def request(self, database, endpoint, payload=None):
        request = Request(
            f"{self.url}/{quote(database, safe='')}/{endpoint}",
            data=None if payload is None else json.dumps(payload).encode(),
            headers={"Authorization": self.authorization, "Content-Type": "application/json"},
        )
        try:
            with self.opener.open(request, timeout=60) as response:
                return json.load(response)
        except HTTPError as error:
            raise RuntimeError(f"Database request failed: HTTP {error.code}") from None
        except URLError:
            raise RuntimeError("Database connection failed") from None

    def documents(self, database, selector):
        bookmark = None
        while True:
            query = {"selector": selector, "limit": 250}
            if bookmark:
                query["bookmark"] = bookmark
            response = self.request(database, "_find", query)
            docs = response["docs"]
            yield from docs
            next_bookmark = response.get("bookmark")
            if not docs or not next_bookmark or next_bookmark == bookmark:
                break
            bookmark = next_bookmark


def plan_project(document, keys, mapping, options, pending):
    original = document.get("additionalData") or {}
    entries = {key: original[key] for key in keys if key in original}
    if not entries:
        return None, "no_legacy_value"
    if document["_id"] in pending:
        return None, "pending_moderation"
    targets = set()
    for value in entries.values():
        if not isinstance(value, str) or not value.strip():
            return None, "blank_legacy_value"
        if value not in mapping or mapping[value] not in options:
            return None, "unmapped_value"
        targets.add(mapping[value])
    if len(targets) != 1:
        return None, "conflicting_legacy_values"
    target = targets.pop()
    if document.get("baBl") not in (None, "", target):
        return None, "dedicated_field_conflict"
    updated = copy.deepcopy(document)
    updated["baBl"] = target
    updated["additionalData"] = {key: value for key, value in original.items() if key not in entries}
    return updated, "ready"


def load_mapping(path):
    spec = json.loads(Path(path).read_text())
    keys, values = spec.get("legacyKeys"), spec.get("values")
    if (not isinstance(keys, list) or not keys
            or any(not isinstance(key, str) or not key.strip() for key in keys)
            or len(set(keys)) != len(keys)):
        raise ValueError("legacyKeys must be a nonempty array of unique, nonblank exact keys")
    if not isinstance(values, dict) or any(
            not isinstance(value, str) or not value.strip() or value != value.strip()
            for value in values.values()):
        raise ValueError("values must map exact historical strings to canonical BA BL strings")
    return keys, values


def private_output(path):
    return open(os.open(path, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600), "w")


def run(args):
    keys, mapping = load_mapping(args.mapping)
    database = Database(args.properties)
    containers = list(database.documents(database.config, {"configFor": "UI_CONFIGURATION"}))
    if len(containers) != 1:
        raise ValueError("Expected exactly one UI_CONFIGURATION document")
    config = containers[0].get("configKeyToValues", {})

    def values_for(key):
        stored = config.get(key, [])
        if len(stored) != 1:
            raise ValueError(f"Configure {key} before running the migration")
        values = json.loads(stored[0])
        if not isinstance(values, list) or any(not isinstance(value, str) for value in values):
            raise ValueError(f"Invalid configuration: {key}")
        return set(values)

    options = values_for("ui.project.ba.bl")
    reserved = values_for("ui.project.ba.bl.legacy.keys")
    if not options or not set(keys).issubset(reserved):
        raise ValueError("Configure BA BL options and reserve all migration keys before cutover")
    pending = set()
    for request in database.documents(database.projects, {
            "type": "moderation", "documentType": "PROJECT",
            "moderationState": {"$in": ["PENDING", "INPROGRESS"]}}):
        if any(key in ((request.get(field) or {}).get("additionalData") or {})
               for field in ("projectAdditions", "projectDeletions") for key in keys):
            pending.add(request["documentId"])

    backup = private_output(args.backup) if args.apply else None
    failures = 0
    try:
        with private_output(args.report) as report:
            batch = []

            def flush_batch():
                for original, updated in batch:
                    backup.write(json.dumps(original) + "\n")
                backup.flush()
                os.fsync(backup.fileno())
                results = database.request(database.projects, "_bulk_docs",
                                           {"docs": [updated for _, updated in batch]})
                if len(results) != len(batch):
                    raise RuntimeError("Incomplete bulk response; reconcile database with backup before retrying")
                failed = 0
                for result in results:
                    entry = {"id": result["id"]}
                    if result.get("error"):
                        entry.update(status="write_failed", error=result["error"])
                        failed += 1
                    else:
                        entry.update(status="migrated", revision=result["rev"])
                    report.write(json.dumps(entry) + "\n")
                report.flush()
                batch.clear()
                return failed

            for document in database.documents(database.projects, {"type": "project"}):
                updated, status = plan_project(document, keys, mapping, options, pending)
                entry = {"id": document["_id"], "status": status}
                if updated is not None and args.apply:
                    batch.append((document, updated))
                    if len(batch) == 100:
                        failures += flush_batch()
                    continue
                elif status not in ("ready", "no_legacy_value"):
                    failures += 1
                entry["legacyValues"] = {key: value for key, value in (document.get("additionalData") or {}).items()
                                         if key in keys}
                report.write(json.dumps(entry) + "\n")
                report.flush()
            if batch:
                failures += flush_batch()
    finally:
        if backup is not None:
            backup.close()
    return 1 if failures else 0


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--properties", required=True, help="Authorized couchdb.properties path")
    parser.add_argument("--mapping", required=True, help="JSON with legacyKeys and values mappings")
    parser.add_argument("--report", required=True, help="New private JSONL report file")
    parser.add_argument("--apply", action="store_true", help="Write changes; requires a maintenance window")
    parser.add_argument("--backup", help="New private JSONL backup file, required with --apply")
    args = parser.parse_args()
    if args.apply and not args.backup:
        parser.error("--apply requires --backup")
    try:
        return run(args)
    except (ValueError, RuntimeError, OSError) as error:
        print(f"Migration failed: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
