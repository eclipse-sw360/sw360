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

    private static FossologyService.Iface fossologyClient;
    public static Sw360FossologyAdminServices instance;

    public void saveConfig(
            User sw360User, String url, String folderId, String token,
            String downloadTimeout, String downloadTimeoutUnit
    ) throws TException {
        Map<String, String> request = new HashMap<>();
        request.put("url", url);
        request.put("folderId", folderId);
        request.put("token", token);
        request.put("downloadTimeout", downloadTimeout);
        request.put("downloadTimeoutUnit", downloadTimeoutUnit);
        saveConfig(sw360User, request);
    }

    public void saveConfig(User sw360User, Map<String, String> request) throws TException {
        if (!PermissionUtils.isUserAtLeast(UserGroup.ADMIN, sw360User)) {
            throw new BadRequestClientException("Unable to save the details. User is not admin");
        }
        FossologyService.Iface client = getThriftFossologyClient();
        ConfigContainer fossologyConfig = client.getFossologyConfig();
        if (fossologyConfig != null) {
            Map<String, Set<String>> configKeyToValues = new HashMap<>();
            for (String key : Set.of("url", "folderId", "token", "tokenUrl", "clientId", "clientSecret", "scope")) {
                String value = request.get(key);
                if (value != null && !value.isBlank()) {
                    setConfigValues(configKeyToValues, key, value);
                } else if (request.containsKey(key) && Set.of("tokenUrl", "clientId", "clientSecret", "scope").contains(key)) {
                    setConfigValues(configKeyToValues, key, "");
                }
            }
            String downloadTimeout = request.get("downloadTimeout");
            String downloadTimeoutUnit = request.get("downloadTimeoutUnit");
            if (downloadTimeout != null && !downloadTimeout.isEmpty()) {
                setConfigValues(configKeyToValues, "fossology.downloadTimeout", downloadTimeout);
                if (downloadTimeoutUnit == null || downloadTimeoutUnit.isEmpty()) {
                    throw new BadRequestClientException("downloadTimeoutUnit required if downloadTimeout is set.");
                }
                setConfigValues(configKeyToValues, "fossology.downloadTimeoutUnit", downloadTimeoutUnit);
            }
            fossologyConfig.setConfigKeyToValues(configKeyToValues);
            if (client.setFossologyConfig(fossologyConfig) != RequestStatus.SUCCESS) {
                throw new BadRequestClientException("Unable to save FOSSology configuration. Check the configuration values.");
            }
        } else {
            throw new BadRequestClientException("fossologyConfig value is null.");
        }
    }

    public FossologyService.Iface getThriftFossologyClient() throws TTransportException {
        if (fossologyClient == null) {
            fossologyClient = ThriftClients.makeFossologyClient();
        }

        return fossologyClient;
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
        Map<String, Set<String>> configKeyToValues = fossologyConfig.getConfigKeyToValues();
        Map<String, Object> filteredMap = new HashMap<>();

        // Add url and id if present
        if (configKeyToValues.containsKey("url")) {
            filteredMap.put("url", configKeyToValues.get("url").iterator().next());
        }

        if (configKeyToValues.containsKey("folderId")) {
            filteredMap.put("folderId", configKeyToValues.get("folderId").iterator().next());
        }

        // Handle token presence without exposing value
        Set<String> tokenValues = configKeyToValues.get("token");
        boolean isTokenSet = tokenValues != null && !tokenValues.isEmpty() &&
                tokenValues.iterator().next() != null &&
                !tokenValues.iterator().next().isBlank();

        filteredMap.put("isTokenSet", isTokenSet);
        for (String key : Set.of("tokenUrl", "clientId", "scope")) {
            Set<String> values = configKeyToValues.get(key);
            if (values != null && !values.isEmpty()) {
                filteredMap.put(key, values.iterator().next());
            }
        }
        Set<String> secretValues = configKeyToValues.get("clientSecret");
        filteredMap.put("isClientSecretSet", secretValues != null &&
                secretValues.stream().anyMatch(value -> value != null && !value.isBlank()));
        return filteredMap;
    }
}
