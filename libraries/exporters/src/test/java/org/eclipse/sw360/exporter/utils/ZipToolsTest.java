/*
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.exporter.utils;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ZipToolsTest {

    @Test
    void extractZipToInputStreamMap_readsEntriesAndSkipsDirectoriesAndClosesStream() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            zos.putNextEntry(new ZipEntry("nested/"));
            zos.closeEntry();
            ZipTools.addToZip(zos, "dbo.License.csv",
                    new ByteArrayInputStream("id,name\n1,MIT".getBytes(StandardCharsets.UTF_8)));
            ZipTools.addToZip(zos, "dbo.Obligations.csv",
                    new ByteArrayInputStream("id,title\n1,Notice".getBytes(StandardCharsets.UTF_8)));
        }

        AtomicBoolean closed = new AtomicBoolean(false);
        ByteArrayInputStream delegate = new ByteArrayInputStream(baos.toByteArray()) {
            @Override
            public void close() throws IOException {
                closed.set(true);
                super.close();
            }
        };

        HashMap<String, InputStream> extracted = new HashMap<>();
        ZipTools.extractZipToInputStreamMap(delegate, extracted);

        assertTrue(closed.get(), "InputStream should be closed after extraction");
        assertEquals(2, extracted.size());
        assertFalse(extracted.containsKey("nested/"));
        assertArrayEquals("id,name\n1,MIT".getBytes(StandardCharsets.UTF_8),
                extracted.get("dbo.License.csv").readAllBytes());
        assertArrayEquals("id,title\n1,Notice".getBytes(StandardCharsets.UTF_8),
                extracted.get("dbo.Obligations.csv").readAllBytes());
    }

    @Test
    void extractZipToInputStreamMap_rejectsExcessEntryCount() throws IOException {
        byte[] zipBytes = buildZip(Map.of(
                "a.txt", "1".getBytes(StandardCharsets.UTF_8),
                "b.txt", "2".getBytes(StandardCharsets.UTF_8),
                "c.txt", "3".getBytes(StandardCharsets.UTF_8)));

        Map<String, InputStream> extracted = new HashMap<>();
        IOException ex = assertThrows(IOException.class, () ->
                ZipTools.extractZipToInputStreamMap(
                        new ByteArrayInputStream(zipBytes), extracted, 2, 1024, 4096));
        assertTrue(ex.getMessage().contains("entry count"));
    }

    @Test
    void extractZipToInputStreamMap_rejectsOversizedSingleEntry() throws IOException {
        byte[] zipBytes = buildZip(Map.of("large.txt", new byte[256]));

        Map<String, InputStream> extracted = new HashMap<>();
        IOException ex = assertThrows(IOException.class, () ->
                ZipTools.extractZipToInputStreamMap(
                        new ByteArrayInputStream(zipBytes), extracted, 10, 128, 4096));
        assertTrue(ex.getMessage().contains("large.txt"));
    }

    @Test
    void extractZipToInputStreamMap_rejectsOversizedTotalArchive() throws IOException {
        byte[] zipBytes = buildZip(Map.of(
                "first.txt", new byte[80],
                "second.txt", new byte[80]));

        Map<String, InputStream> extracted = new HashMap<>();
        IOException ex = assertThrows(IOException.class, () ->
                ZipTools.extractZipToInputStreamMap(
                        new ByteArrayInputStream(zipBytes), extracted, 10, 100, 120));
        assertTrue(ex.getMessage().contains("total uncompressed size"));
    }

    @Test
    void extractZipToInputStreamMap_rejectsNonPositiveLimits() {
        ByteArrayInputStream empty = new ByteArrayInputStream(new byte[0]);
        Map<String, InputStream> extracted = new HashMap<>();

        assertThrows(IllegalArgumentException.class, () ->
                ZipTools.extractZipToInputStreamMap(empty, extracted, 0, 100, 100));
        assertThrows(IllegalArgumentException.class, () ->
                ZipTools.extractZipToInputStreamMap(empty, extracted, 10, 0, 100));
        assertThrows(IllegalArgumentException.class, () ->
                ZipTools.extractZipToInputStreamMap(empty, extracted, 10, 100, -1));
    }

    private static byte[] buildZip(Map<String, byte[]> entries) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
                ZipTools.addToZip(zos, entry.getKey(), new ByteArrayInputStream(entry.getValue()));
            }
        }
        return baos.toByteArray();
    }
}
