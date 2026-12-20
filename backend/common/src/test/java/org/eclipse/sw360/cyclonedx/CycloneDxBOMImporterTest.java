/*
 * Copyright Manthan Sharma, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.cyclonedx;

import org.eclipse.sw360.datahandler.common.SW360Utils;
import org.eclipse.sw360.datahandler.couchdb.AttachmentConnector;
import org.eclipse.sw360.datahandler.db.ComponentDatabaseHandler;
import org.eclipse.sw360.datahandler.db.PackageDatabaseHandler;
import org.eclipse.sw360.datahandler.db.ProjectDatabaseHandler;
import org.eclipse.sw360.datahandler.thrift.RequestStatus;
import org.eclipse.sw360.datahandler.thrift.RequestSummary;
import org.eclipse.sw360.datahandler.thrift.SW360Exception;
import org.eclipse.sw360.datahandler.thrift.attachments.AttachmentContent;
import org.eclipse.sw360.datahandler.thrift.projects.Project;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.datahandler.thrift.users.UserGroup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link CycloneDxBOMImporter} covering null attachment/metadata guards
 * and {@link RequestStatus#FAILURE} propagation on post-import errors.
 */
class CycloneDxBOMImporterTest {

    private static final String PROJECT_ID = "proj-001";
    private static final String BOM_WITHOUT_METADATA = """
            {
              "bomFormat": "CycloneDX",
              "specVersion": "1.4",
              "version": 1,
              "components": []
            }
            """;
    private static final String BOM_WITH_METADATA = """
            {
              "bomFormat": "CycloneDX",
              "specVersion": "1.4",
              "version": 1,
              "metadata": {
                "component": {
                  "type": "application",
                  "name": "My Product",
                  "version": "1.0"
                }
              },
              "components": []
            }
            """;

    private ProjectDatabaseHandler projectDatabaseHandler;
    private ComponentDatabaseHandler componentDatabaseHandler;
    private PackageDatabaseHandler packageDatabaseHandler;
    private AttachmentConnector attachmentConnector;
    private User user;
    private CycloneDxBOMImporter importer;

    @BeforeEach
    void setUp() {
        projectDatabaseHandler = mock(ProjectDatabaseHandler.class);
        componentDatabaseHandler = mock(ComponentDatabaseHandler.class);
        packageDatabaseHandler = mock(PackageDatabaseHandler.class);
        attachmentConnector = mock(AttachmentConnector.class);
        user = new User()
                .setEmail("test@sw360.org")
                .setDepartment("DEPARTMENT")
                .setUserGroup(UserGroup.ADMIN);

        importer = new CycloneDxBOMImporter(
                projectDatabaseHandler,
                componentDatabaseHandler,
                packageDatabaseHandler,
                attachmentConnector,
                user);
    }

    private MockedStatic<SW360Utils> allowImport(boolean authorized) {
        MockedStatic<SW360Utils> sw360UtilsMock = mockStatic(SW360Utils.class);
        sw360UtilsMock.when(() -> SW360Utils.readConfig(anyString(), any(UserGroup.class)))
                .thenReturn(UserGroup.USER);
        sw360UtilsMock.when(() -> SW360Utils.isUserAtleastDesiredRoleInPrimaryOrSecondaryGroup(any(), any()))
                .thenReturn(authorized);
        sw360UtilsMock.when(() -> SW360Utils.readConfig(anyString(), anyBoolean()))
                .thenReturn(true);
        sw360UtilsMock.when(SW360Utils::getCreatedOn).thenReturn("2026-12-20");
        sw360UtilsMock.when(SW360Utils::getCreatedOnTime).thenReturn("2026-12-20T00:00:00");
        return sw360UtilsMock;
    }

    private static InputStream toStream(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }

    private static Project existingProject() {
        return new Project()
                .setId(PROJECT_ID)
                .setName("My Product")
                .setVersion("1.0");
    }

    @Test
    void importFromBOM_returnsAccessDenied_whenUserIsUnauthorizedAndAttachmentIsNull() {
        try (MockedStatic<SW360Utils> ignored = allowImport(false)) {
            RequestSummary summary = importer.importFromBOM(toStream(BOM_WITH_METADATA), null, PROJECT_ID, user, false);

            assertEquals(RequestStatus.ACCESS_DENIED, summary.getRequestStatus());
        }
    }

    @Test
    void importFromBOM_returnsFailure_whenAttachmentContentIsNull() {
        try (MockedStatic<SW360Utils> ignored = allowImport(true)) {
            RequestSummary summary = importer.importFromBOM(toStream(BOM_WITH_METADATA), null, PROJECT_ID, user, false);

            assertEquals(RequestStatus.FAILURE, summary.getRequestStatus());
            assertNotNull(summary.getMessage());
            assertTrue(summary.getMessage().contains("filename"));
        }
    }

    @Test
    void importFromBOM_returnsFailure_whenAttachmentFilenameIsBlank() {
        AttachmentContent attachmentContent = new AttachmentContent().setId("att-1").setFilename("   ");

        try (MockedStatic<SW360Utils> ignored = allowImport(true)) {
            RequestSummary summary = importer.importFromBOM(
                    toStream(BOM_WITH_METADATA), attachmentContent, PROJECT_ID, user, false);

            assertEquals(RequestStatus.FAILURE, summary.getRequestStatus());
            assertNotNull(summary.getMessage());
            assertTrue(summary.getMessage().contains("filename"));
        }
    }

    @Test
    void importFromBOM_returnsFailureWithoutNpe_whenBomMetadataIsMissing() {
        AttachmentContent attachmentContent = new AttachmentContent().setId("att-1").setFilename("bom.json");

        try (MockedStatic<SW360Utils> ignored = allowImport(true)) {
            RequestSummary summary = importer.importFromBOM(
                    toStream(BOM_WITHOUT_METADATA), attachmentContent, null, user, false);

            assertEquals(RequestStatus.FAILURE, summary.getRequestStatus());
            assertNotNull(summary.getMessage());
            assertTrue(summary.getMessage().contains("Unable to create project due to incorrect metadata"));
        }
    }

    @Test
    void importFromBOM_resetsStatusToFailure_whenPostImportUpdateThrowsSW360Exception() throws Exception {
        AttachmentContent attachmentContent = new AttachmentContent().setId("att-1").setFilename("bom.json");
        Project project = existingProject();

        when(projectDatabaseHandler.getProjectById(PROJECT_ID, user)).thenReturn(project);
        when(projectDatabaseHandler.updateProject(project, user, false)).thenReturn(RequestStatus.SUCCESS);
        when(projectDatabaseHandler.updateProject(project, user, true))
                .thenThrow(new SW360Exception("Attachment link update failed"));

        try (MockedStatic<SW360Utils> ignored = allowImport(true)) {
            RequestSummary summary = importer.importFromBOM(
                    toStream(BOM_WITH_METADATA), attachmentContent, PROJECT_ID, user, false);

            assertEquals(RequestStatus.FAILURE, summary.getRequestStatus());
            assertNotNull(summary.getMessage());
            assertTrue(summary.getMessage().contains("re-import SBOM"));
        }
    }

    @Test
    void importFromBOM_resetsStatusToFailure_whenPostImportProjectLookupThrowsException() throws Exception {
        AttachmentContent attachmentContent = new AttachmentContent().setId("att-1").setFilename("bom.json");
        Project project = existingProject();

        when(projectDatabaseHandler.getProjectById(PROJECT_ID, user))
                .thenReturn(project)
                .thenThrow(new RuntimeException("Database unavailable"));
        when(projectDatabaseHandler.updateProject(project, user, false)).thenReturn(RequestStatus.SUCCESS);

        try (MockedStatic<SW360Utils> ignored = allowImport(true)) {
            RequestSummary summary = importer.importFromBOM(
                    toStream(BOM_WITH_METADATA), attachmentContent, PROJECT_ID, user, false);

            assertEquals(RequestStatus.FAILURE, summary.getRequestStatus());
            assertNotNull(summary.getMessage());
            assertTrue(summary.getMessage().contains("Database unavailable"));
        }
    }
}
