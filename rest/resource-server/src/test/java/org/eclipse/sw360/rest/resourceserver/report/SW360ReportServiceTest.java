/*
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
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
import org.eclipse.sw360.datahandler.thrift.MainlineState;
import org.eclipse.sw360.datahandler.thrift.ProjectReleaseRelationship;
import org.eclipse.sw360.datahandler.thrift.ReleaseRelationship;
import org.eclipse.sw360.datahandler.thrift.ReportFormat;
import org.eclipse.sw360.datahandler.thrift.RequestStatus;
import org.eclipse.sw360.datahandler.thrift.RequestSummary;
import org.eclipse.sw360.datahandler.thrift.SW360Exception;
import org.eclipse.sw360.datahandler.thrift.Source;
import org.eclipse.sw360.datahandler.thrift.attachments.*;
import org.eclipse.sw360.datahandler.thrift.components.ComponentService;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.eclipse.sw360.datahandler.thrift.components.ReleaseLink;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoFile;
import org.eclipse.sw360.datahandler.thrift.licenses.LicenseService;
import org.eclipse.sw360.datahandler.thrift.projects.*;
import org.eclipse.sw360.datahandler.thrift.projects.SW360ReportBean;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.datahandler.thrift.users.UserGroup;
import org.eclipse.sw360.rest.resourceserver.attachment.Sw360AttachmentService;
import org.eclipse.sw360.rest.resourceserver.component.Sw360ComponentService;
import org.eclipse.sw360.rest.resourceserver.core.BadRequestClientException;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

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
    public void should_generate_document_names_for_supported_modules_and_formats() throws TException {
        ProjectService.Iface projectClientMock = mock(ProjectService.Iface.class);
        sw360ReportService.projectclient = projectClientMock;
        parentProject.setVersion("2.0");
        given(projectClientMock.getProjectById("parentId", testUser)).willReturn(parentProject);

        String projectCsv = sw360ReportService.getDocumentName(
                testUser, "parentId", SW360Constants.PROJECTS, ReportFormat.CSV);
        assertTrue(projectCsv.startsWith("project-Parent Project-2.0-"));
        assertTrue(projectCsv.endsWith(".csv"));

        String allProjectsXlsx = sw360ReportService.getDocumentName(testUser, null, SW360Constants.PROJECTS);
        assertTrue(allProjectsXlsx.startsWith("projects-"));
        assertTrue(allProjectsXlsx.endsWith(".xlsx"));

        String componentsJson = sw360ReportService.getDocumentName(
                testUser, null, SW360Constants.COMPONENTS, ReportFormat.JSON);
        assertTrue(componentsJson.startsWith("components-"));
        assertTrue(componentsJson.endsWith(".json"));

        String licensesXml = sw360ReportService.getDocumentName(
                testUser, null, SW360Constants.LICENSES, ReportFormat.XML);
        assertTrue(licensesXml.startsWith("licenses-"));
        assertTrue(licensesXml.endsWith(".xml"));

        String eccName = sw360ReportService.getDocumentName(
                testUser, "parentId", SW360Constants.PROJECT_RELEASE_SPREADSHEET_WITH_ECCINFO, ReportFormat.EXCEL);
        assertTrue(eccName.startsWith("releases-Parent Project-2.0-"));
        assertTrue(eccName.endsWith(".xlsx"));
    }

    @Test
    public void should_generate_sbom_obligations_and_source_bundle_filenames() throws TException {
        ProjectService.Iface projectClientMock = mock(ProjectService.Iface.class);
        sw360ReportService.projectclient = projectClientMock;
        parentProject.setVersion("1.5");
        given(projectClientMock.getProjectById("parentId", testUser)).willReturn(parentProject);

        String sbomJson = sw360ReportService.getSBOMFileName(testUser, "parentId", SW360Constants.SBOM, "json");
        assertTrue(sbomJson.startsWith("project_Parent Project(1.5)_"));
        assertTrue(sbomJson.endsWith("_SBOM.json"));

        String sbomXml = sw360ReportService.getSBOMFileName(testUser, "parentId", SW360Constants.SBOM, "xml");
        assertTrue(sbomXml.endsWith("_SBOM.xml"));

        assertEquals("", sw360ReportService.getSBOMFileName(testUser, null, SW360Constants.SBOM, "json"));

        String oblProjectName = sw360ReportService.getObligationsFileName(testUser, "parentId", ReportFormat.EXCEL);
        assertTrue(oblProjectName.startsWith("obligations-Parent Project-1.5-"));
        assertTrue(oblProjectName.endsWith(".xlsx"));

        String oblDefaultName = sw360ReportService.getObligationsFileName(testUser, null, ReportFormat.CSV);
        assertTrue(oblDefaultName.startsWith("obligations-"));
        assertTrue(oblDefaultName.endsWith(".csv"));

        String bundleName = sw360ReportService.getSourceCodeBundleName("parentId", testUser);
        assertTrue(bundleName.startsWith("SourceCodeBundle-Parent Project-"));
        assertTrue(bundleName.endsWith(".zip"));
    }

    @Test
    public void should_reject_invalid_obligations_report_requests() throws TException {
        ProjectService.Iface projectClientMock = mock(ProjectService.Iface.class);
        sw360ReportService.projectclient = projectClientMock;
        given(projectClientMock.getProjectById("missingId", testUser)).willReturn(null);

        SW360Exception blankIdEx = assertThrows(SW360Exception.class,
                () -> sw360ReportService.getObligationsReportBuffer(testUser, " ", ReportFormat.EXCEL));
        assertNotNull(blankIdEx.getWhy());
        assertTrue(blankIdEx.getWhy().contains("Project Id cannot be empty"));

        SW360Exception badFormatEx = assertThrows(SW360Exception.class,
                () -> sw360ReportService.getObligationsReportBuffer(testUser, "parentId", ReportFormat.CSV));
        assertNotNull(badFormatEx.getWhy());
        assertTrue(badFormatEx.getWhy().contains("Only xlsx format is supported"));

        SW360Exception missingProjEx = assertThrows(SW360Exception.class,
                () -> sw360ReportService.getObligationsReportBuffer(testUser, "missingId", ReportFormat.EXCEL));
        assertNotNull(missingProjEx.getWhy());
        assertTrue(missingProjEx.getWhy().contains("No project record found"));
    }

    @Test
    public void should_delegate_buffer_and_download_stream_calls_to_thrift_clients() throws TException {
        ProjectService.Iface projectClientMock = mock(ProjectService.Iface.class);
        ComponentService.Iface componentClientMock = mock(ComponentService.Iface.class);
        LicenseService.Iface licenseClientMock = mock(LicenseService.Iface.class);
        sw360ReportService.projectclient = projectClientMock;
        sw360ReportService.componentclient = componentClientMock;
        sw360ReportService.licenseClient = licenseClientMock;

        ByteBuffer expected = ByteBuffer.wrap(new byte[] {1, 2, 3});
        SW360ReportBean bean = new SW360ReportBean();

        given(projectClientMock.getProjectReportBuffer(testUser, "parentId", bean)).willReturn(expected);
        given(projectClientMock.downloadExcel(testUser, true, "tokP")).willReturn(expected);
        given(componentClientMock.getComponentReportBuffer(testUser, false, ReportFormat.JSON)).willReturn(expected);
        given(componentClientMock.downloadExcel(testUser, false, "tokC")).willReturn(expected);
        given(licenseClientMock.getLicenseReportDataStream()).willReturn(expected);
        given(licenseClientMock.downloadExcel("tokL")).willReturn(expected);

        assertEquals(expected, sw360ReportService.getProjectReportBuffer(testUser, "parentId", bean));
        assertEquals(expected, sw360ReportService.getReportStreamFromURl(testUser, true, "tokP"));
        assertEquals(expected, sw360ReportService.getComponentBuffer(testUser, false, ReportFormat.JSON));
        assertEquals(expected, sw360ReportService.getComponentReportStreamFromURl(testUser, false, "tokC"));
        assertEquals(expected, sw360ReportService.getLicenseBuffer());
        assertEquals(expected, sw360ReportService.getLicenseReportStreamFromURl("tokL"));
    }
}
