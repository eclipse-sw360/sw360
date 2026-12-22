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
import org.apache.thrift.transport.TTransportException;
import org.eclipse.sw360.datahandler.common.CommonUtils;
import org.eclipse.sw360.datahandler.permissions.PermissionUtils;
import org.eclipse.sw360.datahandler.thrift.ConfigContainer;
import org.eclipse.sw360.datahandler.thrift.RequestStatus;
import org.eclipse.sw360.datahandler.thrift.SW360Exception;
import org.eclipse.sw360.datahandler.thrift.ThriftClients;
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
            throw new AccessDeniedException("Unable to save the details. User is not admin");
        }
        if (CommonUtils.isNullEmptyOrWhitespace(url)
                || CommonUtils.isNullEmptyOrWhitespace(folderId)
                || CommonUtils.isNullEmptyOrWhitespace(token)) {
            throw new BadRequestClientException(
                    "Missing required FOSSology configuration parameters: url, folderId, and token are required.");
        }

        Map<String, Set<String>> configKeyToValues = new HashMap<>();
        setConfigValues(configKeyToValues, "url", url);
        setConfigValues(configKeyToValues, "folderId", folderId);
        setConfigValues(configKeyToValues, "token", token);
        if (!CommonUtils.isNullEmptyOrWhitespace(downloadTimeout)) {
            setConfigValues(configKeyToValues, "fossology.downloadTimeout", downloadTimeout);
            if (CommonUtils.isNullEmptyOrWhitespace(downloadTimeoutUnit)) {
                throw new BadRequestClientException("downloadTimeoutUnit required if downloadTimeout is set.");
            }
            setConfigValues(configKeyToValues, "fossology.downloadTimeoutUnit", downloadTimeoutUnit);
        }

        FossologyService.Iface client = getThriftFossologyClient();
        ConfigContainer fossologyConfig = client.getFossologyConfig();
        if (fossologyConfig == null) {
            throw new BadRequestClientException("fossologyConfig value is null.");
        }

        fossologyConfig.setConfigKeyToValues(configKeyToValues);
        RequestStatus status = client.setFossologyConfig(fossologyConfig);
        if (status == RequestStatus.FAILURE) {
            throw new SW360Exception("Failed to save FOSSology configuration.");
        }
    }

    public FossologyService.Iface getThriftFossologyClient() throws TTransportException {
        return ThriftClients.makeFossologyClient();
    }

    private static void setConfigValues(Map<String, Set<String>> configKeyToValues, String key, String value) {
        configKeyToValues.computeIfAbsent(key, k -> new HashSet<>()).add(value);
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
        Map<String, Object> filteredMap = new HashMap<>();
        if (fossologyConfig == null || fossologyConfig.getConfigKeyToValues() == null) {
            filteredMap.put("isTokenSet", false);
            return filteredMap;
        }
        Map<String, Set<String>> configKeyToValues = fossologyConfig.getConfigKeyToValues();

        Set<String> urlValues = configKeyToValues.get("url");
        if (CommonUtils.isNotEmpty(urlValues)) {
            filteredMap.put("url", urlValues.iterator().next());
        }

        Set<String> folderIdValues = configKeyToValues.get("folderId");
        if (CommonUtils.isNotEmpty(folderIdValues)) {
            filteredMap.put("folderId", folderIdValues.iterator().next());
        }

        // Handle token presence without exposing value
        Set<String> tokenValues = configKeyToValues.get("token");
        boolean isTokenSet = CommonUtils.isNotEmpty(tokenValues)
                && !CommonUtils.isNullEmptyOrWhitespace(tokenValues.iterator().next());

        filteredMap.put("isTokenSet", isTokenSet);
        return filteredMap;
    }
}
