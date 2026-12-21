/*
 * Copyright SW360 Contributors, 2026.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.rest.resourceserver.release;

import org.apache.thrift.TException;
import org.eclipse.sw360.datahandler.thrift.RequestStatus;
import org.eclipse.sw360.datahandler.thrift.ThriftClients;
import org.eclipse.sw360.datahandler.thrift.components.ComponentService;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.rest.resourceserver.core.RestControllerHelper;
import org.eclipse.sw360.rest.resourceserver.project.Sw360ProjectService;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class Sw360ReleaseServiceTest {

    private final Sw360ReleaseService releaseService =
            new Sw360ReleaseService(mock(RestControllerHelper.class), mock(Sw360ProjectService.class));

    @Test
    void updateReleaseReportsDuplicateAttachmentAsConflict() throws TException {
        Release release = new Release().setId("release-id");
        User user = new User().setEmail("admin@sw360.org");
        ComponentService.Iface componentClient = mock(ComponentService.Iface.class);
        when(componentClient.updateRelease(release, user)).thenReturn(RequestStatus.DUPLICATE_ATTACHMENT);

        try (MockedStatic<ThriftClients> thriftClients = mockStatic(ThriftClients.class)) {
            thriftClients.when(ThriftClients::makeComponentClient).thenReturn(componentClient);

            HttpClientErrorException exception = assertThrows(HttpClientErrorException.class,
                    () -> releaseService.updateRelease(release, user));

            assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        }
    }
}
