/*
 * Copyright Siemens AG, 2023-2024.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.rest.resourceserver.admin.fossology;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.apache.thrift.TException;
import org.eclipse.sw360.datahandler.thrift.ThriftClients;
import org.apache.thrift.transport.TTransportException;
import org.eclipse.sw360.datahandler.permissions.PermissionUtils;
import org.eclipse.sw360.datahandler.thrift.ConfigContainer;
import org.eclipse.sw360.datahandler.thrift.RequestStatus;
import org.eclipse.sw360.datahandler.thrift.fossology.FossologyService;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.datahandler.thrift.users.UserGroup;
import org.eclipse.sw360.rest.resourceserver.core.BadRequestClientException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class Sw360FossologyAdminServices {

    public void saveConfig(
            User sw360User, String url, String folderId, String token,
            String downloadTimeout, String downloadTimeoutUnit
    ) throws TException {
        if (!PermissionUtils.isUserAtLeast(UserGroup.ADMIN, sw360User)) {
            throw new AccessDeniedException("User is not admin");
        }
        if (isBlank(url) || isBlank(folderId) || isBlank(token)) {
            throw new BadRequestClientException("url, folderId, and token are required.");
        }
        if (!isBlank(downloadTimeout) && isBlank(downloadTimeoutUnit)) {
            throw new BadRequestClientException("downloadTimeoutUnit required if downloadTimeout is set.");
        }

        FossologyService.Iface client = getThriftFossologyClient();
        if (client == null) {
            throw new BadRequestClientException("Fossology client is not available.");
        }
        ConfigContainer fossologyConfig = client.getFossologyConfig();
        if (fossologyConfig == null) {
            throw new BadRequestClientException("Fossology configuration is not available.");
        }

        Map<String, Set<String>> configKeyToValues = new HashMap<>();
        setConfigValues(configKeyToValues, "url", url);
        setConfigValues(configKeyToValues, "folderId", folderId);
        setConfigValues(configKeyToValues, "token", token);
        if (!isBlank(downloadTimeout)) {
            setConfigValues(configKeyToValues, "fossology.downloadTimeout", downloadTimeout);
            setConfigValues(configKeyToValues, "fossology.downloadTimeoutUnit", downloadTimeoutUnit);
        }
        fossologyConfig.setConfigKeyToValues(configKeyToValues);
        RequestStatus status = client.setFossologyConfig(fossologyConfig);
        if (status != RequestStatus.SUCCESS) {
            throw new BadRequestClientException("Fossology configuration save failed with status: " + status);
        }
    }

    public FossologyService.Iface getThriftFossologyClient() throws TTransportException {
        return ThriftClients.makeFossologyClient();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static void setConfigValues(Map<String, Set<String>> configKeyToValues, String key, String value) {
        configKeyToValues.putIfAbsent(key, new HashSet<>());
        Set<String> values = configKeyToValues.get(key);
        values.add(value);
    }

    public void serverConnection(User sw360User) {
        if (PermissionUtils.isUserAtLeast(UserGroup.ADMIN, sw360User)) {
            serveCheckConnection();
        } else {
            throw new AccessDeniedException("User is not admin");
        }
    }

    private void serveCheckConnection() {
        RequestStatus checkConnection;
        try {
            FossologyService.Iface sw360FossologyClient = getThriftFossologyClient();
            checkConnection = sw360FossologyClient.checkConnection();
        } catch (TException exp) {
            throw new RuntimeException("Connection to Fossology server Failed.");
        }

        if (checkConnection == RequestStatus.FAILURE) {
            throw new RuntimeException("Connection to Fossology server Failed.");
        }
    }

    public Map<String, Object> getConfig(User sw360User) throws TException {
        if (!PermissionUtils.isUserAtLeast(UserGroup.ADMIN, sw360User)) {
            throw new AccessDeniedException("Don't have permission to perform the action. User is not an admin");
        }
        FossologyService.Iface client = getThriftFossologyClient();
        ConfigContainer fossologyConfig = client.getFossologyConfig();
        Map<String, Set<String>> configKeyToValues = fossologyConfig == null
                ? null
                : fossologyConfig.getConfigKeyToValues();
        Map<String, Object> filteredMap = new HashMap<>();

        if (configKeyToValues == null) {
            configKeyToValues = Map.of();
        }

        Set<String> urls = configKeyToValues.get("url");
        if (urls != null && !urls.isEmpty()) {
            filteredMap.put("url", urls.iterator().next());
        }

        Set<String> folderIds = configKeyToValues.get("folderId");
        if (folderIds != null && !folderIds.isEmpty()) {
            filteredMap.put("folderId", folderIds.iterator().next());
        }

        Set<String> tokenValues = configKeyToValues.get("token");
        boolean isTokenSet = tokenValues != null && tokenValues.stream()
                .filter(Objects::nonNull)
                .anyMatch(value -> !value.isBlank());
        filteredMap.put("isTokenSet", isTokenSet);
        return filteredMap;
    }
}
