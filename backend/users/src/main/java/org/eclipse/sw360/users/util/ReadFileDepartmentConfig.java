/*
 * Copyright TOSHIBA CORPORATION, 2022. Part of the SW360 Portal Project.
 * Copyright Toshiba Software Development (Vietnam) Co., Ltd., 2022. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.users.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.eclipse.sw360.datahandler.thrift.users.DepartmentConfigDTO;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

public class ReadFileDepartmentConfig {

    private static final Logger log = LogManager.getLogger(ReadFileDepartmentConfig.class);
    private static final String FOLDER_LOG = "/logs/";
    private static final String CONFIG_FILE_NAME = "department-config.json";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final Path customConfigPath;

    public ReadFileDepartmentConfig() {
        this.customConfigPath = null;
    }

    ReadFileDepartmentConfig(Path customConfigPath) {
        this.customConfigPath = customConfigPath;
    }

    protected String getPathConfig() throws IOException {
        if (customConfigPath != null) {
            return customConfigPath.toString();
        }
        return resolveDefaultConfigPath(Paths.get(System.getProperty("java.io.tmpdir"))).toString();
    }

    static Path resolveDefaultConfigPath(Path tempDir) {
        Path normalized = tempDir.toAbsolutePath().normalize();
        for (int i = 0; i < normalized.getNameCount(); i++) {
            if (normalized.getName(i).toString().contains("tomcat")) {
                Path prefix = normalized.subpath(0, i + 1);
                Path root = normalized.getRoot();
                Path base = root != null ? root.resolve(prefix) : prefix;
                return base.resolve(CONFIG_FILE_NAME);
            }
        }
        return normalized.resolve(CONFIG_FILE_NAME);
    }

    public DepartmentConfigDTO readFileJson() {
        try {
            Path configPath = Paths.get(getPathConfig());
            if (!Files.exists(configPath)) {
                return null;
            }
            try (Reader reader = Files.newBufferedReader(configPath)) {
                JsonNode jsonNode = OBJECT_MAPPER.readTree(reader);
                JsonNode config = jsonNode.path("configDepartment");
                String pathFolder = config.path("pathFolder").asText("");
                String lastRunningTime = config.path("lastRunningTime").asText("");
                int showFileLogFrom = config.path("showFileLogFrom").asInt(0);
                String pathFolderLog = pathFolder.isEmpty() ? "" : pathFolder + FOLDER_LOG;

                DepartmentConfigDTO departmentConfigDTO = new DepartmentConfigDTO();
                departmentConfigDTO.setPathFolder(pathFolder);
                departmentConfigDTO.setPathFolderLog(pathFolderLog);
                departmentConfigDTO.setLastRunningTime(lastRunningTime);
                departmentConfigDTO.setShowFileLogFrom(showFileLogFrom);
                return departmentConfigDTO;
            }
        } catch (IOException e) {
            log.error("Unread file error: {}", e.getMessage());
            return null;
        }
    }

    public void writePathFolderConfig(String pathFolder) {
        DepartmentConfigDTO existing = readFileJson();
        String lastRunningTime = existing != null && existing.getLastRunningTime() != null
                ? existing.getLastRunningTime()
                : "";
        int showFileLogFrom = existing != null ? existing.getShowFileLogFrom() : 0;
        writeConfig(pathFolder != null ? pathFolder : "", lastRunningTime, showFileLogFrom);
    }

    public void writeLastRunningTimeConfig(String lastRunningTime) {
        DepartmentConfigDTO existing = readFileJson();
        String pathFolder = existing != null && existing.getPathFolder() != null
                ? existing.getPathFolder()
                : "";
        int showFileLogFrom = existing != null ? existing.getShowFileLogFrom() : 0;
        writeConfig(pathFolder, lastRunningTime != null ? lastRunningTime : "", showFileLogFrom);
    }

    private void writeConfig(String pathFolder, String lastRunningTime, int showFileLogFrom) {
        try {
            Path configPath = Paths.get(getPathConfig());
            Path parent = configPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Map<String, Object> map = new HashMap<>();
            map.put("pathFolder", pathFolder);
            map.put("lastRunningTime", lastRunningTime);
            map.put("showFileLogFrom", showFileLogFrom);
            Map<String, Object> config = Map.of("configDepartment", map);
            try (BufferedWriter writer = Files.newBufferedWriter(configPath)) {
                writer.write(OBJECT_MAPPER.writeValueAsString(config));
            }
        } catch (IOException e) {
            log.error("Unread file error: {}", e.getMessage());
        }
    }
}
