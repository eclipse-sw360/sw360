/*
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
 * Copyright Harsh Kumar, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.rest.resourceserver.admin.fossology;

import org.apache.thrift.TException;
import org.eclipse.sw360.datahandler.thrift.ConfigContainer;
import org.eclipse.sw360.datahandler.thrift.ConfigFor;
import org.eclipse.sw360.datahandler.thrift.RequestStatus;
import org.eclipse.sw360.datahandler.thrift.SW360Exception;
import org.eclipse.sw360.datahandler.thrift.ThriftClients;
import org.eclipse.sw360.datahandler.thrift.fossology.FossologyService;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.datahandler.thrift.users.UserGroup;
import org.eclipse.sw360.rest.resourceserver.core.BadRequestClientException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class Sw360FossologyAdminServicesTest {

    @Mock
    private FossologyService.Iface fossologyClient;

    private Sw360FossologyAdminServices service;
    private User adminUser;
    private User normalUser;

    @BeforeEach
    void setUp() {
        service = spy(new Sw360FossologyAdminServices());
        adminUser = new User().setEmail("admin@sw360.org").setUserGroup(UserGroup.ADMIN);
        normalUser = new User().setEmail("user@sw360.org").setUserGroup(UserGroup.USER);
    }

    @Test
    void shouldSaveConfigWithoutNullKey_whenValidAdminInput() throws TException {
        ConfigContainer container = new ConfigContainer(ConfigFor.FOSSOLOGY_REST, new HashMap<>());
        doReturn(fossologyClient).when(service).getThriftFossologyClient();
        when(fossologyClient.getFossologyConfig()).thenReturn(container);
        when(fossologyClient.setFossologyConfig(any())).thenReturn(RequestStatus.SUCCESS);

        service.saveConfig(adminUser, "https://fossology.example/repo/api/v2/", "2", "secret-token", "5", "MINUTES");

        ArgumentCaptor<ConfigContainer> captor = ArgumentCaptor.forClass(ConfigContainer.class);
        verify(fossologyClient).setFossologyConfig(captor.capture());
        Map<String, Set<String>> saved = captor.getValue().getConfigKeyToValues();
        assertThat(saved).doesNotContainKey(null);
        assertThat(saved).containsEntry("url", Set.of("https://fossology.example/repo/api/v2/"));
        assertThat(saved).containsEntry("folderId", Set.of("2"));
        assertThat(saved).containsEntry("token", Set.of("secret-token"));
        assertThat(saved).containsEntry("fossology.downloadTimeout", Set.of("5"));
        assertThat(saved).containsEntry("fossology.downloadTimeoutUnit", Set.of("MINUTES"));
    }

    @Test
    void shouldThrowAccessDenied_whenNonAdminSavesConfig() throws TException {
        assertThatThrownBy(() -> service.saveConfig(
                normalUser, "https://fossology.example/repo/api/v2/", "2", "secret-token", null, null))
                .isInstanceOf(AccessDeniedException.class);
        verify(fossologyClient, never()).setFossologyConfig(any());
    }

    @Test
    void shouldThrowBadRequest_whenRequiredFieldsMissing() throws TException {
        assertThatThrownBy(() -> service.saveConfig(adminUser, null, "2", "secret-token", null, null))
                .isInstanceOf(BadRequestClientException.class);
        assertThatThrownBy(() -> service.saveConfig(adminUser, "https://fossology.example/repo/api/v2/", " ", "secret-token", null, null))
                .isInstanceOf(BadRequestClientException.class);
        assertThatThrownBy(() -> service.saveConfig(adminUser, "https://fossology.example/repo/api/v2/", "2", "", null, null))
                .isInstanceOf(BadRequestClientException.class);
    }

    @Test
    void shouldThrowBadRequest_whenFossologyConfigContainerIsNull() throws TException {
        doReturn(fossologyClient).when(service).getThriftFossologyClient();
        when(fossologyClient.getFossologyConfig()).thenReturn(null);

        assertThatThrownBy(() -> service.saveConfig(
                adminUser, "https://fossology.example/repo/api/v2/", "2", "secret-token", null, null))
                .isInstanceOf(BadRequestClientException.class);
    }

    @Test
    void shouldThrowBadRequest_whenDownloadTimeoutSetWithoutUnit() {
        assertThatThrownBy(() -> service.saveConfig(
                adminUser, "https://fossology.example/repo/api/v2/", "2", "secret-token", "5", null))
                .isInstanceOf(BadRequestClientException.class);
    }

    @Test
    void shouldThrowSw360Exception_whenBackendReturnsFailure() throws TException {
        ConfigContainer container = new ConfigContainer(ConfigFor.FOSSOLOGY_REST, new HashMap<>());
        doReturn(fossologyClient).when(service).getThriftFossologyClient();
        when(fossologyClient.getFossologyConfig()).thenReturn(container);
        when(fossologyClient.setFossologyConfig(any())).thenReturn(RequestStatus.FAILURE);

        assertThatThrownBy(() -> service.saveConfig(
                adminUser, "https://fossology.example/repo/api/v2/", "2", "secret-token", null, null))
                .isInstanceOf(SW360Exception.class);
    }

    @Test
    void shouldReturnMaskedConfigData_whenAdminRequestsConfig() throws TException {
        Map<String, Set<String>> values = Map.of(
                "url", Set.of("https://fossology.example/repo/api/v2/"),
                "folderId", Set.of("42"),
                "token", Set.of("secret-token")
        );
        ConfigContainer container = new ConfigContainer(ConfigFor.FOSSOLOGY_REST, values);
        doReturn(fossologyClient).when(service).getThriftFossologyClient();
        when(fossologyClient.getFossologyConfig()).thenReturn(container);

        Map<String, Object> result = service.getConfig(adminUser);

        assertThat(result).containsEntry("url", "https://fossology.example/repo/api/v2/");
        assertThat(result).containsEntry("folderId", "42");
        assertThat(result).containsEntry("isTokenSet", true);
        assertThat(result).doesNotContainKey("token");
    }

    @Test
    void shouldHandleEmptyConfigMapGracefully_whenGettingConfig() throws TException {
        ConfigContainer container = new ConfigContainer(ConfigFor.FOSSOLOGY_REST, Map.of("url", Set.of()));
        doReturn(fossologyClient).when(service).getThriftFossologyClient();
        when(fossologyClient.getFossologyConfig()).thenReturn(container);

        Map<String, Object> result = service.getConfig(adminUser);

        assertThat(result).containsEntry("isTokenSet", false);
        assertThat(result).doesNotContainKey("url");
    }

    @Test
    void shouldHandleNullConfigContainerGracefully_whenGettingConfig() throws TException {
        doReturn(fossologyClient).when(service).getThriftFossologyClient();
        when(fossologyClient.getFossologyConfig()).thenReturn(null);

        Map<String, Object> result = service.getConfig(adminUser);

        assertThat(result).containsEntry("isTokenSet", false);
    }

    @Test
    void shouldHandleNullConfigKeyToValuesGracefully_whenGettingConfig() throws TException {
        ConfigContainer container = new ConfigContainer(ConfigFor.FOSSOLOGY_REST, null);
        doReturn(fossologyClient).when(service).getThriftFossologyClient();
        when(fossologyClient.getFossologyConfig()).thenReturn(container);

        Map<String, Object> result = service.getConfig(adminUser);

        assertThat(result).containsEntry("isTokenSet", false);
    }

    @Test
    void shouldCreateFreshThriftClientPerCall() throws TException {
        FossologyService.Iface client1 = org.mockito.Mockito.mock(FossologyService.Iface.class);
        FossologyService.Iface client2 = org.mockito.Mockito.mock(FossologyService.Iface.class);
        try (MockedStatic<ThriftClients> mocked = mockStatic(ThriftClients.class)) {
            mocked.when(ThriftClients::makeFossologyClient).thenReturn(client1, client2);

            assertThat(service.getThriftFossologyClient()).isSameAs(client1);
            assertThat(service.getThriftFossologyClient()).isSameAs(client2);
        }
    }

    @Test
    void shouldThrowAccessDenied_whenNonAdminChecksConnection() {
        assertThatThrownBy(() -> service.serverConnection(normalUser))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void shouldThrowSw360Exception_whenConnectionCheckFails() throws TException {
        doReturn(fossologyClient).when(service).getThriftFossologyClient();
        when(fossologyClient.checkConnection()).thenReturn(RequestStatus.FAILURE);

        assertThatThrownBy(() -> service.serverConnection(adminUser))
                .isInstanceOf(SW360Exception.class);
    }

    @Test
    void shouldThrowSw360Exception_whenConnectionCheckThrowsTException() throws TException {
        doReturn(fossologyClient).when(service).getThriftFossologyClient();
        when(fossologyClient.checkConnection()).thenThrow(new TException("Transport error"));

        assertThatThrownBy(() -> service.serverConnection(adminUser))
                .isInstanceOf(SW360Exception.class);
    }
}
