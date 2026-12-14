/*
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
 * Copyright Musaddiq Ahmed, 2026.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.rest.resourceserver.report;

import org.apache.thrift.TException;
import org.eclipse.sw360.datahandler.common.SW360Constants;
import org.eclipse.sw360.datahandler.thrift.ReportFormat;
import org.eclipse.sw360.datahandler.thrift.MainlineState;
import org.eclipse.sw360.datahandler.thrift.ProjectReleaseRelationship;
import org.eclipse.sw360.datahandler.thrift.ReleaseRelationship;
import org.eclipse.sw360.datahandler.thrift.RequestStatus;
import org.eclipse.sw360.datahandler.thrift.RequestSummary;
import org.eclipse.sw360.datahandler.thrift.SW360Exception;
import org.eclipse.sw360.datahandler.thrift.Source;
import org.eclipse.sw360.datahandler.thrift.attachments.*;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.eclipse.sw360.datahandler.thrift.components.ReleaseLink;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoFile;
import org.eclipse.sw360.datahandler.thrift.projects.*;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.datahandler.thrift.users.UserGroup;
import org.springframework.security.access.AccessDeniedException;

import org.eclipse.sw360.rest.resourceserver.attachment.Sw360AttachmentService;
import org.eclipse.sw360.rest.resourceserver.component.Sw360ComponentService;
import org.eclipse.sw360.rest.resourceserver.license.Sw360LicenseService;
import org.eclipse.sw360.rest.resourceserver.licenseinfo.Sw360LicenseInfoService;
import org.eclipse.sw360.rest.resourceserver.project.Sw360ProjectService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.ByteBuffer;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import org.eclipse.sw360.rest.resourceserver.core.BadRequestClientException;

@ExtendWith(MockitoExtension.class)
public class SW360ReportServiceTest {

    @Mock
    private Sw360ProjectService projectService;

    @Mock
    private Sw360LicenseService licenseService;

    @Mock
    private Sw360ComponentService componentService;

    @Mock
    private Sw360AttachmentService attachmentService;

    @Mock
    private Sw360LicenseInfoService licenseInfoService;

    @InjectMocks
    private SW360ReportService sw360ReportService;

    private User testUser;
    private Project parentProject;
    private Project subProject;

    @BeforeEach
    public void setUp() {
        testUser = new User();
        testUser.setEmail("test@example.com");
        testUser.setUserGroup(UserGroup.USER);

        parentProject = new Project();
        parentProject.setId("parentId");
        parentProject.setName("Parent Project");
        parentProject.setProjectType(ProjectType.CUSTOMER);

        subProject = new Project();
        subProject.setId("subId");
        subProject.setName("Sub Project");
        Map<String, ProjectReleaseRelationship> subReleases = new HashMap<>();
        subReleases.put("release1", new ProjectReleaseRelationship(ReleaseRelationship.CONTAINED, MainlineState.MAINLINE));
        subProject.setReleaseIdToUsage(subReleases);

        Map<String, ProjectProjectRelationship> linkedProjects = new HashMap<>();
        linkedProjects.put("subId", new ProjectProjectRelationship(ProjectRelationship.CONTAINED));
        parentProject.setLinkedProjects(linkedProjects);
    }

    @Test
    public void should_fetch_attachment_usages_from_subprojects_when_withSubProject_is_true() throws TException {
        // Given: parent project with no direct releases, sub-project has release with CLI attachment
        given(projectService.getProjectForUserById(eq("parentId"), any())).willReturn(parentProject);

        // Mock sub-project attachment usage (has a CLI attached to release1)
        AttachmentUsage subUsage = new AttachmentUsage();
        subUsage.setOwner(Source.releaseId("release1"));
        subUsage.setAttachmentContentId("attachContent1");
        LicenseInfoUsage licInfoUsage = new LicenseInfoUsage();
        licInfoUsage.setExcludedLicenseIds(Collections.emptySet());
        licInfoUsage.setIncludeConcludedLicense(false);
        subUsage.setUsageData(UsageData.licenseInfo(licInfoUsage));

        // Parent has no attachment usages, sub-project has one
        given(attachmentService.getAttachmentUsages("parentId")).willReturn(Collections.emptyList());
        given(attachmentService.getAttachmentUsages("subId")).willReturn(List.of(subUsage));

        // Mock createLinkedProjects to return project links with sub-project's releases
        Attachment cliAttachment = new Attachment();
        cliAttachment.setAttachmentContentId("attachContent1");
        cliAttachment.setAttachmentType(AttachmentType.COMPONENT_LICENSE_INFO_XML);
        cliAttachment.setFilename("test-cli.xml");

        ReleaseLink releaseLink = new ReleaseLink();
        releaseLink.setId("release1");
        releaseLink.setAttachments(List.of(cliAttachment));
        releaseLink.setReleaseRelationship(ReleaseRelationship.CONTAINED);

        ProjectLink subProjectLink = new ProjectLink();
        subProjectLink.setId("subId");
        subProjectLink.setLinkedReleases(List.of(releaseLink));

        ProjectLink parentProjectLink = new ProjectLink();
        parentProjectLink.setId("parentId");
        parentProjectLink.setLinkedReleases(Collections.emptyList());

        given(projectService.createLinkedProjects(any(), any(), anyBoolean(), eq(true), any()))
                .willReturn(List.of(parentProjectLink, subProjectLink));

        // Mock component service for release lookup
        Release release = new Release();
        release.setId("release1");
        release.setName("TestRelease");
        release.setVersion("1.0");
        given(componentService.getReleaseById(eq("release1"), any())).willReturn(release);

        // Mock license info parsing
        given(licenseInfoService.getLicenseInfoForAttachment(any(), any(), eq("attachContent1"), anyBoolean()))
                .willReturn(Collections.emptyList());

        // Mock final license info file generation
        LicenseInfoFile licenseInfoFile = new LicenseInfoFile();
        licenseInfoFile.setGeneratedOutput(ByteBuffer.wrap("test content".getBytes()));
        given(licenseInfoService.getLicenseInfoFile(any(), any(), any(), any(), any(), any(), any(), anyBoolean()))
                .willReturn(licenseInfoFile);

        // When
        SW360ReportBean reportBean = new SW360ReportBean();
        reportBean.setWithSubProject(true);
        reportBean.setGeneratorClassName("DocxGenerator");
        reportBean.setVariant("DISCLOSURE");

        ByteBuffer result = sw360ReportService.getLicenseInfoBuffer(testUser, "parentId", reportBean);

        // Then
        assertNotNull(result, "Report buffer should not be null");
        assertTrue(result.remaining() > 0, "Report buffer should have content");

        // Verify that attachment usages were fetched for BOTH parent and sub-project
        verify(attachmentService, times(1)).getAttachmentUsages("parentId");
        verify(attachmentService, times(1)).getAttachmentUsages("subId");
    }

    @Test
    public void should_throw_BadRequestClientException_when_sbom_export_fails_sanity_check() throws TException {
        ProjectService.Iface projectClientMock = mock(ProjectService.Iface.class);
        sw360ReportService.projectclient = projectClientMock;

        RequestSummary summary = new RequestSummary();
        summary.setRequestStatus(RequestStatus.FAILED_SANITY_CHECK);
        summary.setMessage("Cannot export SBOM: The project does not contain any linked releases or packages.");
        given(projectClientMock.exportCycloneDxSbom(eq("parentId"), eq("JSON"), eq(true), any()))
                .willReturn(summary);

        BadRequestClientException exception = assertThrows(
                BadRequestClientException.class,
                () -> sw360ReportService.getProjectSBOMBuffer(testUser, "parentId", "JSON", true)
        );

        assertTrue(exception.getMessage().contains("Cannot export SBOM: The project does not contain any linked releases or packages."));
    }

    @Test
    public void should_throw_Sw360Exception_when_sbom_export_fails() throws TException {
        ProjectService.Iface projectClientMock = mock(ProjectService.Iface.class);
        sw360ReportService.projectclient = projectClientMock;

        RequestSummary summary = new RequestSummary();
        summary.setRequestStatus(RequestStatus.FAILURE);
        summary.setMessage("An error occurred while exporting xml SBOM for project: parentId");
        given(projectClientMock.exportCycloneDxSbom(eq("parentId"), eq("JSON"), eq(true), any()))
                .willReturn(summary);

        SW360Exception exception = assertThrows(
                SW360Exception.class,
                () -> sw360ReportService.getProjectSBOMBuffer(testUser, "parentId", "JSON", true)
        );

        assertNotNull(exception.getWhy());
        assertTrue(exception.getWhy().contains("An error occurred while exporting xml SBOM for project: parentId"));
    }
        @Test
        public void should_return_project_specific_document_name_when_projectId_provided() throws TException {
        ProjectService.Iface projectClientMock = mock(ProjectService.Iface.class);
        sw360ReportService.projectclient = projectClientMock;

        parentProject.setVersion("1.0.0");
        given(projectClientMock.getProjectById("parentId", testUser)).willReturn(parentProject);

        String excelName = sw360ReportService.getDocumentName(testUser, "parentId", SW360Constants.PROJECTS);
        String eccCsvName = sw360ReportService.getDocumentName(
                testUser, "parentId", SW360Constants.PROJECT_RELEASE_SPREADSHEET_WITH_ECCINFO, ReportFormat.CSV);

        assertTrue(excelName.startsWith("project-Parent Project-1.0.0-"));
        assertTrue(excelName.endsWith(".xlsx"));
        assertTrue(eccCsvName.startsWith("releases-Parent Project-1.0.0-"));
        assertTrue(eccCsvName.endsWith(".csv"));
    }

    @Test
    public void should_return_module_document_names_for_components_and_licenses() throws TException {
        String componentsJson = sw360ReportService.getDocumentName(
                testUser, null, SW360Constants.COMPONENTS, ReportFormat.JSON);
        String licensesXml = sw360ReportService.getDocumentName(
                testUser, null, SW360Constants.LICENSES, ReportFormat.XML);

        assertTrue(componentsJson.startsWith("components-"));
        assertTrue(componentsJson.endsWith(".json"));
        assertTrue(licensesXml.startsWith("licenses-"));
        assertTrue(licensesXml.endsWith(".xml"));
    }

    @Test
    public void should_return_sbom_file_name_with_expected_extension() throws TException {
        ProjectService.Iface projectClientMock = mock(ProjectService.Iface.class);
        sw360ReportService.projectclient = projectClientMock;

        parentProject.setVersion("2.0");
        given(projectClientMock.getProjectById("parentId", testUser)).willReturn(parentProject);

        String xmlFileName = sw360ReportService.getSBOMFileName(testUser, "parentId", SW360Constants.PROJECTS, "xml");
        String jsonFileName = sw360ReportService.getSBOMFileName(testUser, "parentId", SW360Constants.PROJECTS, "json");

        assertTrue(xmlFileName.startsWith("project_Parent Project(2.0)_"));
        assertTrue(xmlFileName.endsWith("_SBOM.xml"));
        assertTrue(jsonFileName.startsWith("project_Parent Project(2.0)_"));
        assertTrue(jsonFileName.endsWith("_SBOM.json"));
    }

    @Test
    public void should_handle_sbom_export_validation_and_access_denied_and_success() throws TException {
        ProjectService.Iface projectClientMock = mock(ProjectService.Iface.class);
        sw360ReportService.projectclient = projectClientMock;

        // 1. Empty projectId -> SW360Exception
        assertThrows(SW360Exception.class,
                () -> sw360ReportService.getProjectSBOMBuffer(testUser, "", "XML", false));

        // 2. Empty bomType -> SW360Exception
        assertThrows(SW360Exception.class,
                () -> sw360ReportService.getProjectSBOMBuffer(testUser, "parentId", "", false));

        // 3. ACCESS_DENIED -> AccessDeniedException
        RequestSummary deniedSummary = new RequestSummary();
        deniedSummary.setRequestStatus(RequestStatus.ACCESS_DENIED);
        given(projectClientMock.exportCycloneDxSbom(eq("parentId"), eq("XML"), eq(false), any()))
                .willReturn(deniedSummary);

        assertThrows(AccessDeniedException.class,
                () -> sw360ReportService.getProjectSBOMBuffer(testUser, "parentId", "XML", false));

        // 4. SUCCESS -> returns SBOM content string
        RequestSummary successSummary = new RequestSummary();
        successSummary.setRequestStatus(RequestStatus.SUCCESS);
        successSummary.setMessage("<bom>valid-cyclonedx</bom>");
        given(projectClientMock.exportCycloneDxSbom(eq("parentId"), eq("XML"), eq(false), any()))
                .willReturn(successSummary);

        String bomOutput = sw360ReportService.getProjectSBOMBuffer(testUser, "parentId", "XML", false);
        assertEquals("<bom>valid-cyclonedx</bom>", bomOutput);
    }

    @Test
    public void should_return_obligations_file_name_with_and_without_project() throws TException {
        ProjectService.Iface projectClientMock = mock(ProjectService.Iface.class);
        sw360ReportService.projectclient = projectClientMock;

        parentProject.setVersion("3.1");
        given(projectClientMock.getProjectById("parentId", testUser)).willReturn(parentProject);

        String withProject = sw360ReportService.getObligationsFileName(testUser, "parentId", ReportFormat.EXCEL);
        String withoutProject = sw360ReportService.getObligationsFileName(testUser, null, ReportFormat.EXCEL);

        assertTrue(withProject.startsWith("obligations-Parent Project-3.1-"));
        assertTrue(withProject.endsWith(".xlsx"));
        assertTrue(withoutProject.startsWith("obligations-"));
        assertTrue(withoutProject.endsWith(".xlsx"));
    }

    @Test
    public void should_validate_and_generate_obligations_report_buffer() throws TException {
        ProjectService.Iface projectClientMock = mock(ProjectService.Iface.class);
        sw360ReportService.projectclient = projectClientMock;

        // 1. Blank projectId -> SW360Exception
        assertThrows(SW360Exception.class,
                () -> sw360ReportService.getObligationsReportBuffer(testUser, "  ", ReportFormat.EXCEL));

        // 2. Non-EXCEL format -> SW360Exception
        assertThrows(SW360Exception.class,
                () -> sw360ReportService.getObligationsReportBuffer(testUser, "parentId", ReportFormat.CSV));

        // 3. Project not found -> SW360Exception
        given(projectClientMock.getProjectById("missingId", testUser)).willReturn(null);
        assertThrows(SW360Exception.class,
                () -> sw360ReportService.getObligationsReportBuffer(testUser, "missingId", ReportFormat.EXCEL));

        // 4. Valid project with empty obligations -> generates non-empty Excel buffer
        given(projectClientMock.getProjectById("parentId", testUser)).willReturn(parentProject);
        given(projectService.getProjectForUserById("parentId", testUser)).willReturn(parentProject);
        given(projectService.setObligationsFromAdminSection(any(), any(), eq(parentProject), any()))
                .willReturn(Collections.emptyMap());
        given(projectService.setLicenseInfoWithObligations(any(), any(), any(), any(), eq("parentId"), any()))
                .willReturn(Collections.emptyMap());

        ByteBuffer reportBuffer = sw360ReportService.getObligationsReportBuffer(
                testUser, "parentId", ReportFormat.EXCEL);

        assertNotNull(reportBuffer);
        assertTrue(reportBuffer.remaining() > 0);
    }

}
