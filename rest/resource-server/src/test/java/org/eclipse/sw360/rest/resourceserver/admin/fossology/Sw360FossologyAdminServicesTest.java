/*
 * Copyright Siemens AG, 2026.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.rest.resourceserver.admin.fossology;

import org.eclipse.sw360.datahandler.thrift.ConfigContainer;
import org.eclipse.sw360.datahandler.thrift.ConfigFor;
import org.eclipse.sw360.datahandler.thrift.RequestStatus;
import org.eclipse.sw360.datahandler.thrift.fossology.FossologyService;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.datahandler.thrift.users.UserGroup;
import org.eclipse.sw360.rest.resourceserver.core.BadRequestClientException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class Sw360FossologyAdminServicesTest {
    private Sw360FossologyAdminServices service;
    private FossologyService.Iface client;
    private ConfigContainer config;
    private User admin;

    @BeforeEach
    void setUp() throws Exception {
        service = spy(new Sw360FossologyAdminServices());
        client = mock(FossologyService.Iface.class);
        doReturn(client).when(service).getThriftFossologyClient();
        config = new ConfigContainer(ConfigFor.FOSSOLOGY_REST, new HashMap<>());
        when(client.getFossologyConfig()).thenReturn(config);
        when(client.setFossologyConfig(any())).thenReturn(RequestStatus.SUCCESS);
        admin = new User().setUserGroup(UserGroup.ADMIN);
    }

    private Map<String, String> oauthRequest() {
        return Map.of("url", "https://fossology.example/repo/api/v2/", "folderId", "1",
                "tokenUrl", "https://identity.example/token", "clientId", "application",
                "clientSecret", "test-secret", "scope", "api://application/.default");
    }

    @Test
    void shouldPersistOAuthFields_withoutStaticTokenOrNullKeys() throws Exception {
        service.saveConfig(admin, oauthRequest());
        verify(client).setFossologyConfig(config);
        assertThat(config.getConfigKeyToValues()).containsOnlyKeys(
                "url", "folderId", "tokenUrl", "clientId", "clientSecret", "scope");
        assertThat(config.getConfigKeyToValues().get("clientSecret")).containsExactly("test-secret");
    }

    @Test
    void shouldHideCredentials_whenReadingConfiguration() throws Exception {
        service.saveConfig(admin, oauthRequest());
        config.getConfigKeyToValues().put("token", Set.of("legacy"));
        Map<String, Object> result = service.getConfig(admin);
        assertThat(result).containsEntry("isTokenSet", true).containsEntry("isClientSecretSet", true)
                .containsEntry("clientId", "application").containsEntry("scope", "api://application/.default")
                .doesNotContainKeys("token", "clientSecret");
        assertThat(result.values()).doesNotContain("test-secret", "legacy");
    }

    @Test
    void shouldKeepLegacySaveSignature() throws Exception {
        service.saveConfig(admin, "https://fossology.example/repo/api/v2/", "1", "legacy", null, null);
        assertThat(config.getConfigKeyToValues()).containsOnlyKeys("url", "folderId", "token");
    }

    @Test
    void shouldForwardBlankOAuthFields_forBackendValidation() throws Exception {
        Map<String, String> request = new HashMap<>(oauthRequest());
        request.put("clientSecret", "");
        service.saveConfig(admin, request);
        assertThat(config.getConfigKeyToValues().get("clientSecret")).containsExactly("");
    }

    @Test
    void shouldReportFailure_whenBackendRejectsConfiguration() throws Exception {
        when(client.setFossologyConfig(any())).thenReturn(RequestStatus.FAILURE);
        assertThatThrownBy(() -> service.saveConfig(admin, oauthRequest()))
                .isInstanceOf(BadRequestClientException.class);
    }

    @Test
    void shouldRejectTimeout_withoutUnit() {
        Map<String, String> request = new HashMap<>(oauthRequest());
        request.put("downloadTimeout", "5");
        assertThatThrownBy(() -> service.saveConfig(admin, request))
                .isInstanceOf(BadRequestClientException.class);
    }

    @Test
    void shouldDenyNonAdmins_beforeAccessingConfiguration() throws Exception {
        User user = new User().setUserGroup(UserGroup.USER);
        assertThatThrownBy(() -> service.saveConfig(user, oauthRequest()))
                .isInstanceOf(BadRequestClientException.class);
        assertThatThrownBy(() -> service.getConfig(user)).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(client);
    }
}
