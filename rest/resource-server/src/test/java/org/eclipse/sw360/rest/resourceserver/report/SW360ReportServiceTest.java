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
import org.eclipse.sw360.datahandler.common.SW360Utils;
import org.eclipse.sw360.datahandler.thrift.MainlineState;
import org.eclipse.sw360.datahandler.thrift.ProjectReleaseRelationship;
import org.eclipse.sw360.datahandler.thrift.ReleaseRelationship;
import org.eclipse.sw360.datahandler.thrift.RequestStatus;
import org.eclipse.sw360.datahandler.thrift.RequestSummary;
import org.eclipse.sw360.datahandler.thrift.SW360Exception;
import org.eclipse.sw360.datahandler.thrift.Source;
import org.eclipse.sw360.datahandler.thrift.attachments.*;
import org.eclipse.sw360.datahandler.thrift.components.ComponentService;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.eclipse.sw360.datahandler.thrift.components.ReleaseLink;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoFile;
import org.eclipse.sw360.datahandler.thrift.projects.*;
import org.eclipse.sw360.datahandler.thrift.projects.SW360ReportBean;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.datahandler.thrift.users.UserGroup;
import org.eclipse.sw360.rest.resourceserver.attachment.Sw360AttachmentService;
import org.eclipse.sw360.rest.resourceserver.component.Sw360ComponentService;
import org.eclipse.sw360.rest.resourceserver.license.Sw360LicenseService;
import org.eclipse.sw360.rest.resourceserver.licenseinfo.Sw360LicenseInfoService;
import org.eclipse.sw360.rest.resourceserver.project.Sw360ProjectService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.MockedStatic;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.ByteBuffer;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.withSettings;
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
    public void should_return_only_selected_attachments_of_subprojects_when_usages_are_saved_under_root() throws TException {
        parentProject.setReleaseIdToUsage(Map.of("relP", new ProjectReleaseRelationship(ReleaseRelationship.CONTAINED, MainlineState.MAINLINE)));
        subProject.setReleaseIdToUsage(Map.of("relS", new ProjectReleaseRelationship(ReleaseRelationship.CONTAINED, MainlineState.MAINLINE)));
        mockSavedSourceUsages(sourceUsage("relP", "P-a"), sourceUsage("relS", "S-a"));
        given(projectService.getReleaseIds("parentId", testUser, true)).willReturn(Set.of("relP", "relS"));

        ComponentService.Iface componentClientMock = mock(ComponentService.Iface.class);
        sw360ReportService.componentclient = componentClientMock;
        lenient().when(componentClientMock.getFullReleasesById(any(), any()))
                .thenReturn(List.of(releaseWithAttachments("relS", sourceAttachment("S-a"), sourceAttachment("S-b"))));
        lenient().when(projectService.getProjectForUserById(eq("subId"), any())).thenReturn(subProject);

        ProjectLink subProjectLink = new ProjectLink();
        subProjectLink.setId("subId");
        try (MockedStatic<SW360Utils> utils = mockStatic(SW360Utils.class, withSettings().lenient())) {
            utils.when(() -> SW360Utils.getLinkedProjectsAsFlatList(any(Project.class), anyBoolean(), any(), any()))
                    .thenReturn(List.of(subProjectLink));

            List<String> result = sw360ReportService.getAttachmentIdFromAttachmentUsages(parentProject, testUser, true);

            assertThat(result).containsExactlyInAnyOrder("P-a", "S-a");
        }
        verify(componentClientMock, never()).getFullReleasesById(any(), any());
    }

    @Test
    public void should_exclude_attachments_of_subprojects_when_not_requested_even_if_saved_under_root() throws TException {
        mockSavedSourceUsages(sourceUsage("relP", "P-a"), sourceUsage("relS", "S-a"));
        given(projectService.getReleaseIds("parentId", testUser, false)).willReturn(Set.of("relP"));
        sw360ReportService.componentclient = mock(ComponentService.Iface.class);

        List<String> result = sw360ReportService.getAttachmentIdFromAttachmentUsages(parentProject, testUser, false);

        assertThat(result).containsExactly("P-a");
    }

    @Test
    public void should_return_empty_list_when_saved_usages_are_outside_the_requested_scope() throws TException {
        mockSavedSourceUsages(sourceUsage("relS", "S-a"));
        given(projectService.getReleaseIds("parentId", testUser, false)).willReturn(Set.of("relP"));
        ComponentService.Iface componentClientMock = mock(ComponentService.Iface.class);
        sw360ReportService.componentclient = componentClientMock;

        List<String> result = sw360ReportService.getAttachmentIdFromAttachmentUsages(parentProject, testUser, false);

        assertThat(result).isEmpty();
        verify(componentClientMock, never()).getFullReleasesById(any(), any());
    }

    @Test
    public void should_fall_back_to_all_source_attachments_when_no_usages_are_saved() throws TException {
        parentProject.setReleaseIdToUsage(Map.of("relP", new ProjectReleaseRelationship(ReleaseRelationship.CONTAINED, MainlineState.MAINLINE)));
        mockSavedSourceUsages();
        Attachment documentAttachment = sourceAttachment("P-doc");
        documentAttachment.setAttachmentType(AttachmentType.DOCUMENT);
        ComponentService.Iface componentClientMock = mock(ComponentService.Iface.class);
        sw360ReportService.componentclient = componentClientMock;
        given(componentClientMock.getFullReleasesById(eq(Set.of("relP")), any()))
                .willReturn(List.of(releaseWithAttachments("relP", sourceAttachment("P-a"), sourceSelfAttachment("P-b"), documentAttachment)));

        List<String> result = sw360ReportService.getAttachmentIdFromAttachmentUsages(parentProject, testUser, false);

        assertThat(result).containsExactlyInAnyOrder("P-a", "P-b");
        verify(projectService, never()).getReleaseIds(any(), any(), anyBoolean());
    }

    // usages exist only under the root project
    private void mockSavedSourceUsages(AttachmentUsage... usages) throws TException {
        AttachmentService.Iface attachmentClientMock = mock(AttachmentService.Iface.class);
        sw360ReportService.attachmentClient = attachmentClientMock;
        given(attachmentClientMock.getUsedAttachments(any(Source.class), any(UsageData.class))).willAnswer(invocation -> {
            Source usedBy = invocation.getArgument(0);
            return "parentId".equals(usedBy.getProjectId()) ? List.of(usages) : List.of();
        });
    }

    private static AttachmentUsage sourceUsage(String releaseId, String attachmentContentId) {
        AttachmentUsage usage = new AttachmentUsage();
        usage.setOwner(Source.releaseId(releaseId));
        usage.setUsedBy(Source.projectId("parentId"));
        usage.setAttachmentContentId(attachmentContentId);
        usage.setUsageData(UsageData.sourcePackage(new SourcePackageUsage()));
        return usage;
    }

    private static Attachment sourceAttachment(String attachmentContentId) {
        Attachment attachment = new Attachment();
        attachment.setAttachmentContentId(attachmentContentId);
        attachment.setAttachmentType(AttachmentType.SOURCE);
        return attachment;
    }

    private static Attachment sourceSelfAttachment(String attachmentContentId) {
        Attachment attachment = sourceAttachment(attachmentContentId);
        attachment.setAttachmentType(AttachmentType.SOURCE_SELF);
        return attachment;
    }

    private static Release releaseWithAttachments(String releaseId, Attachment... attachments) {
        Release release = new Release();
        release.setId(releaseId);
        release.setAttachments(Set.of(attachments));
        return release;
    }
}
