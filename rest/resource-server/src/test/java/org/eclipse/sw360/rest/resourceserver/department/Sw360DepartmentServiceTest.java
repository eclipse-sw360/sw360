/*
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.rest.resourceserver.department;

import org.apache.thrift.TException;
import org.eclipse.sw360.datahandler.thrift.users.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class Sw360DepartmentServiceTest {

    @Mock
    private UserService.Iface userClient;

    private Sw360DepartmentService departmentService;

    @BeforeEach
    void setUp() {
        departmentService = spy(new Sw360DepartmentService());
        doReturn(userClient).when(departmentService).getUserClient();
    }
    @Test
    public void should_abort_update_without_mutation_when_fetching_current_members_fails() throws TException {
        when(userClient.getMemberEmailsBySecondaryDepartmentName("DEV")).thenThrow(new TException("thrift error"));

        assertThrows(TException.class, () -> departmentService.updateMembersInDepartment("DEV", List.of("test@sw360.org")));
        verify(userClient, never()).getAllUserByEmails(any());
        verify(userClient, never()).deleteSecondaryDepartmentFromListUser(any(), anyString());
        verify(userClient, never()).updateDepartmentToListUser(any(), anyString());
    }

    @Test
    public void should_propagate_texception_when_user_lookup_fails_during_update() throws TException {
        when(userClient.getMemberEmailsBySecondaryDepartmentName("DEV")).thenReturn(Set.of("old@sw360.org"));
        when(userClient.getAllUserByEmails(List.of("old@sw360.org"))).thenThrow(new TException("lookup failure"));

        assertThrows(TException.class, () -> departmentService.updateMembersInDepartment("DEV", List.of("new@sw360.org")));
        verify(userClient, never()).deleteSecondaryDepartmentFromListUser(any(), anyString());
        verify(userClient, never()).updateDepartmentToListUser(any(), anyString());
    }
}
