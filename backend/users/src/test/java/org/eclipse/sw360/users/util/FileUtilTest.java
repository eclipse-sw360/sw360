/*
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.users.util;

import org.eclipse.sw360.datahandler.thrift.SW360Exception;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileUtilTest {

    @TempDir
    Path tempDir;

    @Test
    void resolveLogFilePath_acceptsValidDateFileName() throws SW360Exception {
        Path resolved = FileUtil.resolveLogFilePath(tempDir.toString(), "2026-12-10");
        assertEquals(tempDir.toAbsolutePath().normalize().resolve("2026-12-10.log"), resolved);
    }

    @Test
    void resolveLogFilePath_rejectsTraversalAndInvalidFileNames() {
        String base = tempDir.toString();

        assertThrows(SW360Exception.class, () -> FileUtil.resolveLogFilePath(base, "../secret"));
        assertThrows(SW360Exception.class, () -> FileUtil.resolveLogFilePath(base, "../../etc/passwd"));
        assertThrows(SW360Exception.class, () -> FileUtil.resolveLogFilePath(base, "sub/2026-12-10"));
        assertThrows(SW360Exception.class, () -> FileUtil.resolveLogFilePath(base, "sub\\2026-12-10"));
        assertThrows(SW360Exception.class, () -> FileUtil.resolveLogFilePath(base, "   "));
        assertThrows(SW360Exception.class, () -> FileUtil.resolveLogFilePath(base, null));
        assertThrows(SW360Exception.class, () -> FileUtil.resolveLogFilePath("", "2026-12-10"));
    }

    @Test
    void writeLogToFile_createsDirectoryAndAppendsLinesWithoutTrailingSlash() throws Exception {
        Path logsDir = tempDir.resolve("department-logs");

        FileUtil.writeLogToFile("IMPORT", "FIRST", "SUCCESS", logsDir.toString());
        FileUtil.writeLogToFile("IMPORT", "SECOND", "FAIL", logsDir.toString());

        Path expectedFile = logsDir.resolve(LocalDate.now() + ".log");
        assertTrue(Files.exists(expectedFile));

        List<String> lines = FileUtil.readFileLog(expectedFile.toString());
        assertEquals(2, lines.size());
        assertTrue(lines.get(0).contains("IMPORT FIRST SUCCESS"));
        assertTrue(lines.get(1).contains("IMPORT SECOND FAIL"));
    }

    @Test
    void writeLogToFile_ignoresNullOrBlankFolder() throws Exception {
        FileUtil.writeLogToFile("IMPORT", "MSG", "SUCCESS", null);
        FileUtil.writeLogToFile("IMPORT", "MSG", "SUCCESS", "   ");

        try (var entries = Files.list(tempDir)) {
            assertEquals(List.of(), entries.toList());
        }
    }
}
