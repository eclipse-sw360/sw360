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

package org.eclipse.sw360.users.db;

import org.eclipse.sw360.datahandler.thrift.RequestStatus;
import org.eclipse.sw360.datahandler.thrift.RequestSummary;
import org.eclipse.sw360.users.util.ReadFileDepartmentConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class UserDatabaseHandlerTest {

    private ReadFileDepartmentConfig readFileDepartmentConfig;

    @BeforeEach
    void setUp() {
        readFileDepartmentConfig = mock(ReadFileDepartmentConfig.class);
    }

    @AfterEach
    void resetImportStatus() throws Exception {
        getImportStatus().set(false);
    }

    @Test
    void importFileToDB_returnsProcessingWithoutClearingValidationListsOrReadingConfig_whenImportAlreadyRunning()
            throws Exception {
        UserDatabaseHandler handler = createHandlerWithoutConstructor();
        List<String> duplicates = new ArrayList<>(List.of("DEP-A"));
        List<String> missingEmails = new ArrayList<>(List.of("missing@example.com"));
        setField(handler, "departmentDuplicate", duplicates);
        setField(handler, "emailDoNotExist", missingEmails);
        getImportStatus().set(true);

        RequestSummary summary = handler.importFileToDB("/tmp/non-existent");

        assertThat(summary.getRequestStatus()).isEqualTo(RequestStatus.PROCESSING);
        assertThat(getField(handler, "departmentDuplicate")).isSameAs(duplicates);
        assertThat(duplicates).containsExactly("DEP-A");
        assertThat(getField(handler, "emailDoNotExist")).isSameAs(missingEmails);
        assertThat(missingEmails).containsExactly("missing@example.com");
        verifyNoInteractions(readFileDepartmentConfig);
    }

    @Test
    void importFileToDB_releasesImportStatus_whenReadingConfigThrowsException() throws Exception {
        UserDatabaseHandler handler = createHandlerWithoutConstructor();
        when(readFileDepartmentConfig.readFileJson()).thenThrow(new RuntimeException("config read failed"));

        RequestSummary summary = handler.importFileToDB("/tmp/non-existent");

        assertThat(summary.getRequestStatus()).isEqualTo(RequestStatus.FAILURE);
        assertThat(getImportStatus().get()).isFalse();
        verify(readFileDepartmentConfig).readFileJson();
    }

    private UserDatabaseHandler createHandlerWithoutConstructor() throws Exception {
        UserDatabaseHandler handler = mock(UserDatabaseHandler.class);
        when(handler.importFileToDB(anyString())).thenCallRealMethod();
        setField(handler, "readFileDepartmentConfig", readFileDepartmentConfig);
        return handler;
    }

    private static AtomicBoolean getImportStatus() throws Exception {
        Field field = UserDatabaseHandler.class.getDeclaredField("IMPORT_DEPARTMENT_STATUS");
        field.setAccessible(true);
        return (AtomicBoolean) field.get(null);
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = UserDatabaseHandler.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static Object getField(Object target, String name) throws Exception {
        Field field = UserDatabaseHandler.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }
}
