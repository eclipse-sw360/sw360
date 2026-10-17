# Copyright Siemens AG, 2026.
# Part of the SW360 Portal Project.
# SPDX-License-Identifier: EPL-2.0

"""Offline regression checks for the internal image's artifact selection."""

import os
from pathlib import Path
import subprocess
import tempfile
import unittest
import xml.etree.ElementTree as ET


ROOT = Path(__file__).resolve().parents[2]
NS = {"m": "http://maven.apache.org/POM/4.0.0"}


class InternalImagePackagingTest(unittest.TestCase):
    def test_authorization_is_not_in_rest_reactor(self):
        pom = ET.parse(ROOT / "rest/pom.xml")
        modules = [module.text for module in pom.findall("m:modules/m:module", NS)]
        self.assertEqual(modules, ["rest-common", "resource-server"])

    def test_packaging_only_selects_active_rest_modules(self):
        with tempfile.TemporaryDirectory() as directory:
            project = Path(directory)
            (project / "rest").mkdir()
            (project / "rest/pom.xml").write_text((ROOT / "rest/pom.xml").read_text())
            for module in (
                "backend/components",
                "rest/rest-common",
                "rest/resource-server",
                "rest/authorization-server",
                "rest/another-inactive-server",
            ):
                path = project / module
                path.mkdir(parents=True, exist_ok=True)
                packaging = "jar" if module.endswith("rest-common") else "war"
                (path / "pom.xml").write_text(f"<packaging>{packaging}</packaging>")

            binary = project / "bin"
            binary.mkdir()
            mvn = binary / "mvn"
            mvn.write_text(
                "#!/usr/bin/env python3\n"
                "import pathlib, sys, xml.etree.ElementTree as ET\n"
                "args = sys.argv[1:]\n"
                "pom = pathlib.Path(args[args.index('-f') + 1])\n"
                "if '-Dexpression=project.modules' in args:\n"
                "    modules = ET.parse(pom).findall("
                "'{http://maven.apache.org/POM/4.0.0}modules/"
                "{http://maven.apache.org/POM/4.0.0}module')\n"
                "    print('<strings>')\n"
                "    for module in modules: print('<string>' + module.text + '</string>')\n"
                "    print('</strings>')\n"
                "elif '-Dexpression=maven-dependency-plugin.version' in args:\n"
                "    print('3.11.0')\n"
                "else:\n"
                "    print('org.eclipse.sw360:' + pom.parent.name + ':20.1.0:war '"
                "+ pom.parent.name)\n"
            )
            mvn.chmod(0o755)
            env = dict(os.environ, PATH=f"{binary}:{os.environ['PATH']}")
            result = subprocess.run(
                ["bash", str(ROOT / "utils/internal/create.sh"),
                 str(project), str(project / "wars"), str(project / "contexts"),
                 "/app/sw360/wars"],
                env=env, check=True, capture_output=True, text=True,
            )
            commands = [line for line in result.stdout.splitlines()
                        if line.startswith("download_and_generate_context ")]
            self.assertEqual(len(commands), 2)
            self.assertTrue(any(":components:" in line for line in commands))
            self.assertTrue(any(":resource-server:" in line for line in commands))
            self.assertNotIn(":authorization-server:", result.stdout)
            self.assertNotIn(":another-inactive-server:", result.stdout)
            self.assertTrue(all(line.endswith(" || exit 1") for line in commands))
            self.assertIn(
                'DEPENDENCY_PLUGIN="org.apache.maven.plugins:maven-dependency-plugin:3.11.0"',
                result.stdout,
            )
            self.assertIn("-Daether.remoteRepositoryFilter.groupId=true", result.stdout)
            self.assertNotIn("groupId.record", result.stdout)
            self.assertIn("_remote.repositories", result.stdout)
            self.assertIn('"$DEPENDENCY_PLUGIN:get"', result.stdout)
            self.assertNotIn(" dependency:get", result.stdout)
            syntax = subprocess.run(["bash", "-n"], input=result.stdout, text=True,
                                    capture_output=True)
            self.assertEqual(syntax.returncode, 0, syntax.stderr)

            for output in ("exit 1", "printf '<strings></strings>\\n'"):
                mvn.write_text(
                    "#!/bin/sh\n"
                    'case "$*" in *maven-dependency-plugin.version*) echo 3.11.0; exit 0;; esac\n'
                    f"{output}\n"
                )
                failed = subprocess.run(
                    ["bash", str(ROOT / "utils/internal/create.sh"),
                     str(project), str(project / "wars"), str(project / "contexts"),
                     "/app/sw360/wars"],
                    env=env, capture_output=True, text=True,
                )
                self.assertNotEqual(failed.returncode, 0)
                self.assertFalse(any(
                    line.startswith("download_and_generate_context ")
                    for line in failed.stdout.splitlines()
                ))


if __name__ == "__main__":
    unittest.main()
