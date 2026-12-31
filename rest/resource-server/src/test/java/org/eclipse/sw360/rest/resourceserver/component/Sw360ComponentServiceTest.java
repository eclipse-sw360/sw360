/*
 * Copyright Kandadi Dilip Reddy, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.rest.resourceserver.component;

import org.apache.thrift.TException;
import org.eclipse.sw360.datahandler.thrift.RequestStatus;
import org.eclipse.sw360.datahandler.thrift.SW360Exception;
import org.eclipse.sw360.datahandler.thrift.ThriftClients;
import org.eclipse.sw360.datahandler.thrift.components.Component;
import org.eclipse.sw360.datahandler.thrift.components.ComponentService;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.rest.resourceserver.core.RestControllerHelper;
import org.eclipse.sw360.rest.resourceserver.project.Sw360ProjectService;
import org.eclipse.sw360.rest.resourceserver.vulnerability.Sw360VulnerabilityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.data.rest.webmvc.ResourceNotFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class Sw360ComponentServiceTest {

    private Sw360ComponentService componentService;
    private ComponentService.Client componentClient;
    private Component srcComponent;
    private Component targetComponent;
    private User user;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        RestControllerHelper<Component> rch = mock(RestControllerHelper.class);
        Sw360ProjectService projectService = mock(Sw360ProjectService.class);
        Sw360VulnerabilityService vulnerabilityService = mock(Sw360VulnerabilityService.class);
        componentService = new Sw360ComponentService(rch, projectService, vulnerabilityService);
        componentClient = mock(ComponentService.Client.class);
        srcComponent = new Component().setId("src-1");
        targetComponent = new Component().setId("target-1");
        user = new User().setEmail("test@example.com");
    }

    @Test
    void splitComponentsThrowsNotFoundOn404Sw360Exception() throws TException {
        SW360Exception notFound = new SW360Exception("Component not found").setErrorCode(404);
        when(componentClient.getComponentById("src-1", user)).thenThrow(notFound);

        try (MockedStatic<ThriftClients> clients = mockStatic(ThriftClients.class)) {
            clients.when(ThriftClients::makeComponentClient).thenReturn(componentClient);

            assertThrows(ResourceNotFoundException.class,
                    () -> componentService.splitComponents(srcComponent, targetComponent, user));
            verify(componentClient, never()).splitComponent(any(), any(), any());
        }
    }

    @Test
    void splitComponentsRethrowsNon404Sw360Exception() throws TException {
        SW360Exception serverError = new SW360Exception("Database failure").setErrorCode(500);
        when(componentClient.getComponentById("src-1", user)).thenThrow(serverError);

        try (MockedStatic<ThriftClients> clients = mockStatic(ThriftClients.class)) {
            clients.when(ThriftClients::makeComponentClient).thenReturn(componentClient);

            SW360Exception thrown = assertThrows(SW360Exception.class,
                    () -> componentService.splitComponents(srcComponent, targetComponent, user));
            assertSame(serverError, thrown);
            verify(componentClient, never()).splitComponent(any(), any(), any());
        }
    }

    @Test
    void splitComponentsPropagatesOtherTException() throws TException {
        TException thriftError = new TException("Transport error");
        when(componentClient.getComponentById("src-1", user)).thenThrow(thriftError);

        try (MockedStatic<ThriftClients> clients = mockStatic(ThriftClients.class)) {
            clients.when(ThriftClients::makeComponentClient).thenReturn(componentClient);

            TException thrown = assertThrows(TException.class,
                    () -> componentService.splitComponents(srcComponent, targetComponent, user));
            assertSame(thriftError, thrown);
            verify(componentClient, never()).splitComponent(any(), any(), any());
        }
    }

    @Test
    void splitComponentsThrowsNotFoundWhenTargetComponentIsNull() throws TException {
        when(componentClient.getComponentById("src-1", user)).thenReturn(srcComponent);
        when(componentClient.getComponentById("target-1", user)).thenReturn(null);

        try (MockedStatic<ThriftClients> clients = mockStatic(ThriftClients.class)) {
            clients.when(ThriftClients::makeComponentClient).thenReturn(componentClient);

            assertThrows(ResourceNotFoundException.class,
                    () -> componentService.splitComponents(srcComponent, targetComponent, user));
            verify(componentClient, never()).splitComponent(any(), any(), any());
        }
    }

    @Test
    void splitComponentsSucceedsWhenBothComponentsExist() throws TException {
        when(componentClient.getComponentById("src-1", user)).thenReturn(srcComponent);
        when(componentClient.getComponentById("target-1", user)).thenReturn(targetComponent);
        when(componentClient.splitComponent(srcComponent, targetComponent, user)).thenReturn(RequestStatus.SUCCESS);

        try (MockedStatic<ThriftClients> clients = mockStatic(ThriftClients.class)) {
            clients.when(ThriftClients::makeComponentClient).thenReturn(componentClient);

            RequestStatus status = componentService.splitComponents(srcComponent, targetComponent, user);
            assertEquals(RequestStatus.SUCCESS, status);
            verify(componentClient).splitComponent(srcComponent, targetComponent, user);
        }
    }
}