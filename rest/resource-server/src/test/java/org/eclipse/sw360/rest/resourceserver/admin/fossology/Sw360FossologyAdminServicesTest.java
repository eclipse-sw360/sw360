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

import org.apache.thrift.TException;
import org.eclipse.sw360.datahandler.thrift.ConfigContainer;
import org.eclipse.sw360.datahandler.thrift.RequestStatus;
import org.eclipse.sw360.datahandler.thrift.ThriftClients;
import org.eclipse.sw360.datahandler.thrift.fossology.FossologyService;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.datahandler.thrift.users.UserGroup;
import org.eclipse.sw360.rest.resourceserver.core.BadRequestClientException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.security.access.AccessDeniedException;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class Sw360FossologyAdminServicesTest {

    private Sw360FossologyAdminServices services;
    private User admin;

    @BeforeEach
    void setUp() {
        services = new Sw360FossologyAdminServices();
        admin = new User().setUserGroup(UserGroup.ADMIN);
    }

    @Test
    void shouldRejectSaveBeforeCreatingClient_whenUserIsNotAdmin() {
        try (MockedStatic<ThriftClients> clients = mockStatic(ThriftClients.class)) {
            assertThatThrownBy(() -> services.saveConfig(
                    new User().setUserGroup(UserGroup.USER), "url", "1", "token", null, null))
                    .isInstanceOf(AccessDeniedException.class);

            clients.verify(ThriftClients::makeFossologyClient, never());
        }
    }

    @Test
    void shouldRejectBlankRequiredValuesBeforeCreatingClient() {
        try (MockedStatic<ThriftClients> clients = mockStatic(ThriftClients.class)) {
            assertThatThrownBy(() -> services.saveConfig(admin, " ", "1", "token", null, null))
                    .isInstanceOf(BadRequestClientException.class);

            clients.verify(ThriftClients::makeFossologyClient, never());
        }
    }

    @Test
    void shouldSaveConfigurationWithoutNullKeys() throws TException {
        FossologyService.Iface client = mock(FossologyService.Iface.class);
        when(client.getFossologyConfig()).thenReturn(new ConfigContainer());
        when(client.setFossologyConfig(any())).thenReturn(RequestStatus.SUCCESS);

        try (MockedStatic<ThriftClients> clients = mockStatic(ThriftClients.class)) {
            clients.when(ThriftClients::makeFossologyClient).thenReturn(client);

            services.saveConfig(admin, "https://fossology.test", "1", "secret", "5", "MINUTES");

            org.mockito.ArgumentCaptor<ConfigContainer> config =
                    org.mockito.ArgumentCaptor.forClass(ConfigContainer.class);
            verify(client).setFossologyConfig(config.capture());
            assertThat(config.getValue().getConfigKeyToValues()).containsOnlyKeys(
                    "url", "folderId", "token", "fossology.downloadTimeout", "fossology.downloadTimeoutUnit");
            assertThat(config.getValue().getConfigKeyToValues().get("url"))
                    .containsExactly("https://fossology.test");
            assertThat(config.getValue().getConfigKeyToValues()).doesNotContainKey(null);
        }
    }

    @Test
    void shouldFailSave_whenClientReturnsFailure() throws TException {
        FossologyService.Iface client = mock(FossologyService.Iface.class);
        when(client.getFossologyConfig()).thenReturn(new ConfigContainer());
        when(client.setFossologyConfig(any())).thenReturn(RequestStatus.FAILURE);

        try (MockedStatic<ThriftClients> clients = mockStatic(ThriftClients.class)) {
            clients.when(ThriftClients::makeFossologyClient).thenReturn(client);

            assertThatThrownBy(() -> services.saveConfig(admin, "url", "1", "token", null, null))
                    .isInstanceOf(BadRequestClientException.class)
                    .hasMessageContaining(RequestStatus.FAILURE.toString());
        }
    }

    @Test
    void shouldReturnUnsetToken_whenConfigurationOrValuesAreMissing() throws TException {
        FossologyService.Iface client = mock(FossologyService.Iface.class);
        when(client.getFossologyConfig()).thenReturn(new ConfigContainer().setConfigKeyToValues(Map.of(
                "url", Set.of(),
                "folderId", Set.of())));

        try (MockedStatic<ThriftClients> clients = mockStatic(ThriftClients.class)) {
            clients.when(ThriftClients::makeFossologyClient).thenReturn(client);

            Map<String, Object> result = services.getConfig(admin);

            assertThat(result).containsEntry("isTokenSet", false).doesNotContainKeys("url", "folderId");
        }
    }

    @Test
    void shouldReturnUnsetToken_whenConfigurationContainerIsNull() throws TException {
        FossologyService.Iface client = mock(FossologyService.Iface.class);
        when(client.getFossologyConfig()).thenReturn(null);

        try (MockedStatic<ThriftClients> clients = mockStatic(ThriftClients.class)) {
            clients.when(ThriftClients::makeFossologyClient).thenReturn(client);

            assertThat(services.getConfig(admin)).containsEntry("isTokenSet", false);
        }
    }

    @Test
    void shouldReturnUnsetToken_whenConfigurationMapIsNull() throws TException {
        FossologyService.Iface client = mock(FossologyService.Iface.class);
        when(client.getFossologyConfig()).thenReturn(new ConfigContainer().setConfigKeyToValues(null));

        try (MockedStatic<ThriftClients> clients = mockStatic(ThriftClients.class)) {
            clients.when(ThriftClients::makeFossologyClient).thenReturn(client);

            assertThat(services.getConfig(admin)).containsEntry("isTokenSet", false);
        }
    }
}