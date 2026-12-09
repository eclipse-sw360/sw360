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

import org.eclipse.sw360.datahandler.thrift.users.DepartmentConfigDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class ReadFileDepartmentConfigTest {

    @TempDir
    Path tempDir;

    @Test
    void resolveDefaultConfigPath_handlesPathsWithAndWithoutTomcat() {
        Path tomcatTemp = Paths.get("/usr/local/tomcat/temp");
        assertEquals(
                Paths.get("/usr/local/tomcat/department-config.json"),
                ReadFileDepartmentConfig.resolveDefaultConfigPath(tomcatTemp));

        Path plainTemp = Paths.get("/tmp/sw360-test");
        assertEquals(
                Paths.get("/tmp/sw360-test/department-config.json"),
                ReadFileDepartmentConfig.resolveDefaultConfigPath(plainTemp));
    }

    @Test
    void getPathConfig_doesNotCreateTempFilesInJavaIoTmpdir() throws IOException {
        Path isolatedTmp = tempDir.resolve("isolated-tmp");
        Files.createDirectories(isolatedTmp);
        String originalTmpDir = System.getProperty("java.io.tmpdir");
        try {
            System.setProperty("java.io.tmpdir", isolatedTmp.toString());
            ReadFileDepartmentConfig config = new ReadFileDepartmentConfig();
            String resolved = config.getPathConfig();

            assertEquals(isolatedTmp.resolve("department-config.json").toString(), resolved);
            try (var entries = Files.list(isolatedTmp)) {
                assertEquals(List.of(), entries.toList());
            }
        } finally {
            System.setProperty("java.io.tmpdir", originalTmpDir);
        }
    }

    @Test
    void readFileJson_returnsNullWhenConfigFileDoesNotExist() {
        ReadFileDepartmentConfig config = new ReadFileDepartmentConfig(tempDir.resolve("department-config.json"));
        assertNull(config.readFileJson());
    }

    @Test
    void writePathFolderConfig_createsFileWithoutNpeAndPreservesFieldsOnSubsequentUpdates() {
        Path configFile = tempDir.resolve("nested/department-config.json");
        ReadFileDepartmentConfig config = new ReadFileDepartmentConfig(configFile);

        config.writePathFolderConfig("/var/sw360/departments");
        DepartmentConfigDTO afterPathWrite = config.readFileJson();
        assertNotNull(afterPathWrite);
        assertEquals("/var/sw360/departments", afterPathWrite.getPathFolder());
        assertEquals("/var/sw360/departments/logs/", afterPathWrite.getPathFolderLog());
        assertEquals("", afterPathWrite.getLastRunningTime());
        assertEquals(0, afterPathWrite.getShowFileLogFrom());

        config.writeLastRunningTimeConfig("2026-12-10 00:00:00");
        DepartmentConfigDTO afterTimeWrite = config.readFileJson();
        assertNotNull(afterTimeWrite);
        assertEquals("/var/sw360/departments", afterTimeWrite.getPathFolder());
        assertEquals("2026-12-10 00:00:00", afterTimeWrite.getLastRunningTime());
    }

    @Test
    void writeLastRunningTimeConfig_createsFileWithoutNpeWhenFileMissing() {
        Path configFile = tempDir.resolve("department-config.json");
        ReadFileDepartmentConfig config = new ReadFileDepartmentConfig(configFile);

        config.writeLastRunningTimeConfig("2026-12-10 01:00:00");
        DepartmentConfigDTO dto = config.readFileJson();
        assertNotNull(dto);
        assertEquals("", dto.getPathFolder());
        assertEquals("", dto.getPathFolderLog());
        assertEquals("2026-12-10 01:00:00", dto.getLastRunningTime());
    }
}
