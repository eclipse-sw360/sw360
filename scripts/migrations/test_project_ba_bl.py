# Copyright SW360 Contributors, 2026.
# Part of the SW360 Portal Project.
# SPDX-License-Identifier: EPL-2.0

import importlib.util
import json
from pathlib import Path
from tempfile import TemporaryDirectory
from types import SimpleNamespace
import unittest
from unittest.mock import Mock, patch

spec = importlib.util.spec_from_file_location(
    "migration", Path(__file__).with_name("065_migrate_project_ba_bl.py"))
migration = importlib.util.module_from_spec(spec)
spec.loader.exec_module(migration)


class ProjectBaBlMigrationTest(unittest.TestCase):
    def plan(self, document, pending=None):
        return migration.plan_project(document, ["BA BL", "BA/BL"],
                                      {"old": "Current", "other": "Other"},
                                      {"Current", "Other"}, pending or set())

    def test_moves_only_legacy_entries_and_reruns_safely(self):
        source = {"_id": "p", "_rev": "1-r", "additionalData": {"BA BL": "old", "keep": "value"}}
        migrated, status = self.plan(source)
        self.assertEqual(status, "ready")
        self.assertEqual(migrated["baBl"], "Current")
        self.assertEqual(migrated["additionalData"], {"keep": "value"})
        self.assertEqual(migrated["_rev"], "1-r")
        self.assertIn("BA BL", source["additionalData"])
        self.assertEqual(self.plan(migrated), (None, "no_legacy_value"))

    def test_does_not_guess_or_overwrite(self):
        for value, status in [("", "blank_legacy_value"), (None, "blank_legacy_value"),
                              ("unknown", "unmapped_value")]:
            self.assertEqual(self.plan({"_id": "p", "additionalData": {"BA BL": value}}), (None, status))
        self.assertEqual(self.plan({"_id": "p", "baBl": "Other", "additionalData": {"BA BL": "old"}}),
                         (None, "dedicated_field_conflict"))
        self.assertEqual(self.plan({"_id": "p", "additionalData": {"BA BL": "old", "BA/BL": "other"}}),
                         (None, "conflicting_legacy_values"))

    def test_blocks_pending_moderation(self):
        self.assertEqual(self.plan({"_id": "p", "additionalData": {"BA BL": "old"}}, {"p"}),
                         (None, "pending_moderation"))

    def run_migration(self, apply, conflict=False):
        directory = TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        root = Path(directory.name)
        mapping = root / "mapping.json"
        mapping.write_text(json.dumps({"legacyKeys": ["BA BL"], "values": {"old": "Current"}}))
        args = SimpleNamespace(mapping=mapping, properties="unused", apply=apply,
                               report=root / "report.jsonl", backup=root / "backup.jsonl")
        source = {"_id": "p", "_rev": "1-r", "type": "project",
                  "additionalData": {"BA BL": "old", "keep": "value"}}
        database = Mock(projects="projects", config="config")
        database.documents.side_effect = [
            [{"configKeyToValues": {"ui.project.ba.bl": ['["Current"]'],
                                   "ui.project.ba.bl.legacy.keys": ['["BA BL"]']}}],
            [], [source],
        ]

        def write_batch(name, endpoint, payload):
            self.assertEqual(json.loads(args.backup.read_text()), source)
            self.assertEqual(name, "projects")
            self.assertEqual(endpoint, "_bulk_docs")
            self.assertEqual(payload["docs"][0]["_rev"], "1-r")
            self.assertEqual(payload["docs"][0]["baBl"], "Current")
            self.assertEqual(payload["docs"][0]["additionalData"], {"keep": "value"})
            return [{"id": "p", "error": "conflict"}] if conflict else [{"id": "p", "rev": "2-r"}]

        database.request.side_effect = write_batch
        with patch.object(migration, "Database", return_value=database):
            result = migration.run(args)
        self.assertEqual(args.report.stat().st_mode & 0o777, 0o600)
        return result, args, database

    def test_dry_run_never_writes_database_or_backup(self):
        result, args, database = self.run_migration(False)
        self.assertEqual(result, 0)
        database.request.assert_not_called()
        self.assertFalse(args.backup.exists())
        self.assertEqual(json.loads(args.report.read_text())["status"], "ready")

    def test_apply_backs_up_before_writing_and_reports_conflicts(self):
        for conflict in (False, True):
            with self.subTest(conflict=conflict):
                result, args, database = self.run_migration(True, conflict)
                database.request.assert_called_once()
                self.assertEqual(result, int(conflict))
                self.assertEqual(args.backup.stat().st_mode & 0o777, 0o600)
                self.assertEqual(json.loads(args.report.read_text())["status"],
                                 "write_failed" if conflict else "migrated")


if __name__ == "__main__":
    unittest.main()
