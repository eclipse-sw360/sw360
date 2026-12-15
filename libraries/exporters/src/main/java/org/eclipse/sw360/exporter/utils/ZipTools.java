/*
 * Copyright Siemens AG, 2014-2015.
 * Copyright Bosch Software Innovations GmbH, 2016,2018.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.exporter.utils;

import java.io.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * @author johannes.najjar@tngtech.com
 */
public class ZipTools {
    public static final int DEFAULT_MAX_ENTRIES = 100;
    public static final long DEFAULT_MAX_ENTRY_SIZE_BYTES = 50L * 1024 * 1024;
    public static final long DEFAULT_MAX_TOTAL_SIZE_BYTES = 100L * 1024 * 1024;
    private static final int BUFFER_SIZE = 2048;

    public static void addToZip(ZipOutputStream zipOutputStream, String filename, InputStream bit) throws IOException {
        zipOutputStream.putNextEntry(new ZipEntry(filename));
        byte[] buffer = new byte[1024];
        int length;
        while ((length = bit.read(buffer)) > 0) {
            zipOutputStream.write(buffer, 0, length);
        }
        zipOutputStream.closeEntry();
    }

    /**
     * Extracts all file entries from a ZIP stream into {@code inputMap} using default entry-count
     * and uncompressed-size safeguards.
     */
    public static void extractZipToInputStreamMap(InputStream in, HashMap<String, InputStream> inputMap) throws IOException {
        extractZipToInputStreamMap(
                in,
                (Map<String, InputStream>) inputMap,
                DEFAULT_MAX_ENTRIES,
                DEFAULT_MAX_ENTRY_SIZE_BYTES,
                DEFAULT_MAX_TOTAL_SIZE_BYTES);
    }

    /**
     * Extracts all file entries from a ZIP stream into {@code inputMap} while enforcing bounds on
     * entry count, per-entry uncompressed bytes, and total uncompressed bytes.
     */
    public static void extractZipToInputStreamMap(
            InputStream in,
            Map<String, InputStream> inputMap,
            int maxEntries,
            long maxEntrySizeBytes,
            long maxTotalSizeBytes) throws IOException {
        Objects.requireNonNull(in, "Input stream must not be null");
        Objects.requireNonNull(inputMap, "Target map must not be null");
        if (maxEntries <= 0 || maxEntrySizeBytes <= 0 || maxTotalSizeBytes <= 0) {
            throw new IllegalArgumentException("Zip extraction limits must be positive");
        }

        byte[] data = new byte[BUFFER_SIZE];
        int entryCount = 0;
        long totalBytesRead = 0;

        try (ZipInputStream zis = new ZipInputStream(new BufferedInputStream(in))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                try {
                    if (entry.isDirectory()) {
                        continue;
                    }
                    entryCount++;
                    if (entryCount > maxEntries) {
                        throw new IOException("Zip archive exceeds maximum allowed entry count of " + maxEntries);
                    }
                    byte[] entryBytes = readBoundedEntry(
                            zis, entry.getName(), data, maxEntrySizeBytes, maxTotalSizeBytes, totalBytesRead);
                    totalBytesRead += entryBytes.length;
                    inputMap.put(entry.getName(), new ByteArrayInputStream(entryBytes));
                } finally {
                    zis.closeEntry();
                }
            }
        }
    }

    private static byte[] readBoundedEntry(
            ZipInputStream zis,
            String entryName,
            byte[] buffer,
            long maxEntrySizeBytes,
            long maxTotalSizeBytes,
            long totalBytesBeforeEntry) throws IOException {
        ByteArrayOutputStream bufferStream = new ByteArrayOutputStream();
        long entryBytesRead = 0;
        int count;
        while ((count = zis.read(buffer, 0, buffer.length)) != -1) {
            entryBytesRead += count;
            if (entryBytesRead > maxEntrySizeBytes) {
                throw new IOException(
                        "Zip entry '" + entryName + "' exceeds maximum allowed uncompressed size of "
                                + maxEntrySizeBytes + " bytes");
            }
            if (totalBytesBeforeEntry + entryBytesRead > maxTotalSizeBytes) {
                throw new IOException(
                        "Zip archive exceeds maximum allowed total uncompressed size of "
                                + maxTotalSizeBytes + " bytes");
            }
            bufferStream.write(buffer, 0, count);
        }
        return bufferStream.toByteArray();
    }
}
