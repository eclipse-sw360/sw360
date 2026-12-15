/*
 * Copyright Parth Salunke, 2026.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.datahandler.db;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseHandlerUtilTempFileTest {

    @Test
    void saveAsTempFile_writesStreamContentAndCanBeDeletedDeterministically() throws IOException {
        String prefix = "sw360-temp-ok-" + UUID.randomUUID() + "-";
        byte[] content = "spdx-test-content".getBytes(StandardCharsets.UTF_8);

        File tempFile = DatabaseHandlerUtil.saveAsTempFile(new ByteArrayInputStream(content), prefix, ".spdx");
        try {
            assertTrue(tempFile.exists());
            assertEquals("spdx-test-content", Files.readString(tempFile.toPath(), StandardCharsets.UTF_8));
        } finally {
            DatabaseHandlerUtil.deleteTempFile(tempFile);
        }

        assertFalse(tempFile.exists());
    }

    @Test
    void saveAsTempFile_whenStreamFailsMidCopy_deletesTempFileBeforeRethrowing() throws IOException {
        String prefix = "sw360-temp-err-" + UUID.randomUUID() + "-";
        InputStream failingStream = new InputStream() {
            private int count;

            @Override
            public int read() throws IOException {
                if (count++ < 4) {
                    return 'a';
                }
                throw new IOException("Simulated stream failure");
            }
        };

        assertThrows(IOException.class, () -> DatabaseHandlerUtil.saveAsTempFile(failingStream, prefix, ".rdf"));

        Path tmpDir = Path.of(System.getProperty("java.io.tmpdir"));
        try (Stream<Path> entries = Files.list(tmpDir)) {
            List<Path> leaked = entries.filter(p -> p.getFileName().toString().startsWith(prefix)).toList();
            assertTrue(leaked.isEmpty(), "Expected failed temp file to be deleted immediately: " + leaked);
        }
    }

    @Test
    void deleteTempFile_nullOrMissingFile_doesNotThrow(@TempDir Path tempDir) {
        assertDoesNotThrow(() -> DatabaseHandlerUtil.deleteTempFile(null));
        assertDoesNotThrow(() -> DatabaseHandlerUtil.deleteTempFile(tempDir.resolve("missing.spdx").toFile()));
    }
}
