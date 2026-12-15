/*
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.rest.resourceserver.project;

import org.apache.thrift.TException;
import org.eclipse.sw360.datahandler.common.CommonUtils;
import org.eclipse.sw360.datahandler.common.SW360Constants;
import org.eclipse.sw360.datahandler.common.SW360Utils;
import org.eclipse.sw360.datahandler.thrift.AddDocumentRequestStatus;
import org.eclipse.sw360.datahandler.thrift.AddDocumentRequestSummary;
import org.eclipse.sw360.datahandler.thrift.RequestStatus;
import org.eclipse.sw360.datahandler.thrift.SW360Exception;
import org.eclipse.sw360.datahandler.thrift.Source;
import org.eclipse.sw360.datahandler.thrift.ThriftClients;
import org.eclipse.sw360.datahandler.thrift.attachments.Attachment;
import org.eclipse.sw360.datahandler.thrift.attachments.AttachmentUsage;
import org.eclipse.sw360.datahandler.thrift.attachments.AttachmentService;
import org.eclipse.sw360.datahandler.thrift.attachments.LicenseInfoUsage;
import org.eclipse.sw360.datahandler.thrift.attachments.SourcePackageUsage;
import org.eclipse.sw360.datahandler.thrift.attachments.UsageData;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.eclipse.sw360.datahandler.thrift.projects.Project;
import org.eclipse.sw360.datahandler.thrift.projects.ProjectService;
import org.eclipse.sw360.rest.resourceserver.core.RestControllerHelper;
import org.eclipse.sw360.datahandler.thrift.attachments.AttachmentType;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.mockito.MockedStatic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.eclipse.sw360.datahandler.common.SW360ConfigKeys.IS_FORCE_UPDATE_ENABLED;
import static org.eclipse.sw360.datahandler.common.SW360ConfigKeys.UI_PROJECT_BA_BL;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.doReturn;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

public class Sw360ProjectServiceTest {

    private Sw360ProjectService projectService;

    @BeforeEach
    public void setUp() {
        projectService = spy(new Sw360ProjectService(mock(RestControllerHelper.class)));
    }

    @Test
    void shouldNormalizeBaBlBeforeCreatingProject() throws Exception {
        ProjectService.Iface client = mock(ProjectService.Iface.class);
        doReturn(client).when(projectService).getThriftProjectClient();
        User user = new User().setEmail("test@example.org");
        Project project = new Project("Example").setBaBl(" Current ");
        when(client.addProject(project, user)).thenReturn(new AddDocumentRequestSummary()
                .setRequestStatus(AddDocumentRequestStatus.SUCCESS).setId("project"));

        try (MockedStatic<SW360Utils> config = mockStatic(SW360Utils.class)) {
            config.when(() -> SW360Utils.getConfigByKey(UI_PROJECT_BA_BL)).thenReturn("[\"Current\"]");
            assertThat(projectService.createProject(project, user).getBaBl()).isEqualTo("Current");
            verify(client).addProject(project, user);
        }
    }

    @Test
    void shouldAllowCreationWithoutBaBlWhenDisabled() throws Exception {
        ProjectService.Iface client = mock(ProjectService.Iface.class);
        doReturn(client).when(projectService).getThriftProjectClient();
        User user = new User().setEmail("test@example.org");
        Project project = new Project("Example");
        when(client.addProject(project, user)).thenReturn(new AddDocumentRequestSummary()
                .setRequestStatus(AddDocumentRequestStatus.SUCCESS).setId("project"));

        try (MockedStatic<SW360Utils> config = mockStatic(SW360Utils.class)) {
            config.when(() -> SW360Utils.getConfigByKey(UI_PROJECT_BA_BL)).thenReturn("[]");
            assertThat(projectService.createProject(project, user).getBaBl()).isNull();
            verify(client).addProject(project, user);
        }
    }

    @Test
    void shouldRejectInvalidBaBlBeforeNormalOrForcedUpdate() throws Exception {
        ProjectService.Iface client = mock(ProjectService.Iface.class);
        doReturn(client).when(projectService).getThriftProjectClient();
        User user = new User().setEmail("test@example.org");
        Project original = new Project("Example").setId("project").setBaBl("Current");
        when(client.getProjectById("project", user)).thenAnswer(invocation -> original.deepCopy());

        try (MockedStatic<SW360Utils> config = mockStatic(SW360Utils.class)) {
            config.when(() -> SW360Utils.getConfigByKey(UI_PROJECT_BA_BL)).thenReturn("[\"Current\"]");
            for (boolean force : new boolean[] {false, true}) {
                config.when(() -> SW360Utils.readConfig(IS_FORCE_UPDATE_ENABLED, false)).thenReturn(force);
                for (String value : new String[] {"", " ", "Unknown"}) {
                    assertThatThrownBy(() -> projectService.updateProject(original.deepCopy().setBaBl(value), user))
                            .isInstanceOfSatisfying(SW360Exception.class, error -> {
                                assertThat(error.getErrorCode()).isEqualTo(400);
                                assertThat(error.getWhy()).contains("BA BL");
                            });
                }
            }
            verify(client, never()).updateProject(any(), any());
            verify(client, never()).updateProjectWithForceFlag(any(), any(), anyBoolean());
        }
    }

    @Test
    void shouldValidateBaBlBeforeAttachmentUpdate() throws Exception {
        ProjectService.Iface client = mock(ProjectService.Iface.class);
        doReturn(client).when(projectService).getThriftProjectClient();
        User user = new User().setEmail("test@example.org");
        Project original = new Project("Example").setId("project").setBaBl("Current");
        when(client.getProjectById("project", user)).thenReturn(original);

        try (MockedStatic<SW360Utils> config = mockStatic(SW360Utils.class)) {
            config.when(() -> SW360Utils.getConfigByKey(UI_PROJECT_BA_BL)).thenReturn("[\"Current\"]");
            assertThatThrownBy(() -> projectService.updateProjectForAttachment(
                    original.deepCopy().setBaBl("Unknown"), user, null, null, "project"))
                    .isInstanceOfSatisfying(SW360Exception.class,
                            error -> assertThat(error.getErrorCode()).isEqualTo(400));
            verify(projectService, never()).verifyIfAttachmentsExist(any(), any(), any());
            verify(client, never()).updateProject(any(), any());
            verify(client, never()).updateProjectWithForceFlag(any(), any(), anyBoolean());
        }
    }

    @Test
    void shouldPreserveHistoricalBaBlOnUnrelatedUpdate() throws Exception {
        ProjectService.Iface client = mock(ProjectService.Iface.class);
        doReturn(client).when(projectService).getThriftProjectClient();
        User user = new User().setEmail("test@example.org");
        try (MockedStatic<SW360Utils> config = mockStatic(SW360Utils.class)) {
            config.when(() -> SW360Utils.readConfig(IS_FORCE_UPDATE_ENABLED, false)).thenReturn(false);
            for (String value : new String[] {null, "", "Retired"}) {
                Project original = new Project("Example").setId("project").setBaBl(value);
                when(client.getProjectById("project", user)).thenReturn(original);
                Project updated = original.deepCopy().setDescription("Unrelated edit");
                when(client.updateProject(updated, user)).thenReturn(RequestStatus.SUCCESS);
                assertThat(projectService.updateProject(updated, user)).isEqualTo(RequestStatus.SUCCESS);
                assertThat(updated.getBaBl()).isEqualTo(value);
                verify(client).updateProject(updated, user);
            }
            config.verify(() -> SW360Utils.getConfigByKey(UI_PROJECT_BA_BL), never());
        }
    }

    @Test
    void shouldPreserveClosedProjectRestrictionAfterBaBlPrecheck() throws Exception {
        ProjectService.Iface client = mock(ProjectService.Iface.class);
        doReturn(client).when(projectService).getThriftProjectClient();
        User user = new User().setEmail("test@example.org");
        Project original = new Project("Example").setId("project").setBaBl("Retired");
        when(client.getProjectById("project", user)).thenReturn(original);
        when(client.updateProject(any(), any())).thenReturn(RequestStatus.CLOSED_UPDATE_NOT_ALLOWED);

        try (MockedStatic<SW360Utils> config = mockStatic(SW360Utils.class)) {
            config.when(() -> SW360Utils.readConfig(IS_FORCE_UPDATE_ENABLED, false)).thenReturn(false);
            assertThatThrownBy(() -> projectService.updateProject(original.deepCopy().setDescription("Edit"), user))
                    .isInstanceOf(AccessDeniedException.class)
                    .hasMessage(Sw360ProjectService.CLOSED_PROJECT_UPDATE_NOT_ALLOWED_MESSAGE);
        }
    }

    @Test
    public void should_keep_jvm_wide_executor_available_across_service_instances() throws TException {
        checkLinkedReleaseCliSelection(false);
        projectService = spy(new Sw360ProjectService(mock(RestControllerHelper.class)));
        checkLinkedReleaseCliSelection(false);
    }

    @Test
    public void should_use_usage_selected_non_approved_cli_for_linked_release_license_update() throws TException {
        checkLinkedReleaseCliSelection(false);
    }

    @Test
    public void should_skip_ambiguous_usage_for_linked_release_license_update() throws TException {
        checkLinkedReleaseCliSelection(true);
    }

    private void checkLinkedReleaseCliSelection(boolean ambiguous) throws TException {
        User user = new User().setEmail("clearing@example.org")
                .setUserGroup(org.eclipse.sw360.datahandler.thrift.users.UserGroup.CLEARING_ADMIN);
        Attachment approved = new Attachment().setAttachmentContentId("approved").setFilename("approved.xml")
                .setAttachmentType(AttachmentType.COMPONENT_LICENSE_INFO_XML)
                .setCheckStatus(org.eclipse.sw360.datahandler.thrift.attachments.CheckStatus.ACCEPTED);
        Attachment selected = approved.deepCopy().setAttachmentContentId("selected").setFilename("selected.xml")
                .setCheckStatus(org.eclipse.sw360.datahandler.thrift.attachments.CheckStatus.NOTCHECKED);
        Release release = new Release().setId("r1").setAttachments(Set.of(approved, selected));
        var project = new org.eclipse.sw360.datahandler.thrift.projects.Project().setId("p1")
                .setReleaseIdToUsage(Map.of("r1", new org.eclipse.sw360.datahandler.thrift.ProjectReleaseRelationship()));
        var projectClient = mock(org.eclipse.sw360.datahandler.thrift.projects.ProjectService.Iface.class);
        var componentClient = mock(org.eclipse.sw360.datahandler.thrift.components.ComponentService.Client.class);
        var licenseClient = mock(org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoService.Client.class);
        org.mockito.Mockito.doReturn(projectClient).when(projectService).getThriftProjectClient();
        var selectedUsage = new AttachmentUsage(Source.releaseId("r1"), "selected", Source.projectId("p1"))
                .setUsageData(UsageData.licenseInfo(new LicenseInfoUsage(Set.of())));
        org.mockito.Mockito.doReturn(ambiguous ? Map.of("selected", selectedUsage, "approved",
                        selectedUsage.deepCopy().setAttachmentContentId("approved")) : Map.of("selected", selectedUsage))
                .when(projectService).getLicenseInfoAttachmentUsage("p1");
        if (ambiguous) {
            assertEquals(Set.of("selected", "approved"), org.eclipse.sw360.datahandler.common.SW360Utils
                    .selectCliCandidatesForRelease(release, Map.of("r1", Set.of("selected", "approved")), null)
                    .stream().map(Attachment::getAttachmentContentId).collect(java.util.stream.Collectors.toSet()));
        }
        when(projectClient.getProjectById("p1", user)).thenReturn(project);
        when(componentClient.getReleaseById("r1", user)).thenReturn(release);
        try (MockedStatic<ThriftClients> clients = mockStatic(ThriftClients.class)) {
            clients.when(ThriftClients::makeComponentClient).thenReturn(componentClient);
            clients.when(ThriftClients::makeLicenseInfoClient).thenReturn(licenseClient);
            var result = projectService.addLicenseToLinkedReleases("p1", user);
            if (ambiguous) {
                assertEquals(List.of(release), result.get(Sw360ProjectService.ReleaseCLIInfo.MULTIPLE_ATTACHMENTS));
                org.mockito.Mockito.verifyNoInteractions(licenseClient);
                verify(componentClient, never()).updateRelease(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
            } else {
                verify(licenseClient).getLicenseInfoForAttachment(release, "selected", true, user);
                verify(licenseClient, never()).getLicenseInfoForAttachment(release, "approved", true, user);
            }
        }
    }

    @Test
    public void should_return_zero_and_skip_Thrift_when_release_ids_are_empty()
            throws TException {
        Set<String> emptyReleaseIds = Collections.emptySet();

        int result = projectService.countProjectsByReleaseIds(emptyReleaseIds);

        assertEquals(0, result, "Expected 0 for empty release-id set");
        verify(projectService, never()).getThriftProjectClient();
    }

    @Test
    public void should_return_zero_and_skip_Thrift_when_release_ids_are_null()
            throws TException {
        Set<String> nullReleaseIds = null;

        int result = projectService.countProjectsByReleaseIds(nullReleaseIds);

        assertEquals(0, result, "Expected 0 for null release-id set");
        verify(projectService, never()).getThriftProjectClient();
    }

    @Test
    public void should_verify_CommonUtils_identifies_null_and_empty_collections() {
        assertTrue(CommonUtils.isNullOrEmptyCollection(Collections.emptySet()),
                "Empty set should be identified as empty");

        assertTrue(CommonUtils.isNullOrEmptyCollection(null),
                "Null collection should be identified as empty");

        Set<String> nonEmpty = new HashSet<>();
        nonEmpty.add("item");
        assertFalse(CommonUtils.isNullOrEmptyCollection(nonEmpty),
                "Non-empty set should not be identified as empty");
    }

    @Test
    public void should_not_trigger_guard_for_valid_non_empty_release_ids() {
        Set<String> releaseIds = new HashSet<>();
        releaseIds.add("release1");
        releaseIds.add("release2");

        boolean isEmptyOrNull = CommonUtils.isNullOrEmptyCollection(releaseIds);

        assertFalse(isEmptyOrNull, "Non-empty release IDs should NOT trigger guard");
    }

    @Test
    public void should_attempt_Thrift_call_for_non_empty_release_ids() throws TException {
        Set<String> releaseIds = new HashSet<>();
        releaseIds.add("release1");

        org.eclipse.sw360.datahandler.thrift.projects.ProjectService.Iface projectClient = mock(org.eclipse.sw360.datahandler.thrift.projects.ProjectService.Iface.class);
        org.mockito.Mockito.doReturn(projectClient).when(projectService).getThriftProjectClient();
        org.mockito.Mockito.when(projectClient.getCountByReleaseIds(releaseIds)).thenReturn(2);

        int result = projectService.countProjectsByReleaseIds(releaseIds);

        assertEquals(2, result, "Expected count from Thrift client for non-empty input");
        verify(projectService, times(1)).getThriftProjectClient();
        verify(projectClient, times(1)).getCountByReleaseIds(releaseIds);
    }

    @Test
    public void should_return_zero_for_multiple_release_ids_when_Thrift_fails() throws TException {
        Set<String> releaseIds = new HashSet<>();
        releaseIds.add("release1");
        releaseIds.add("release2");
        releaseIds.add("release3");

        org.eclipse.sw360.datahandler.thrift.projects.ProjectService.Iface projectClient = mock(org.eclipse.sw360.datahandler.thrift.projects.ProjectService.Iface.class);
        org.mockito.Mockito.doReturn(projectClient).when(projectService).getThriftProjectClient();
        org.mockito.Mockito.when(projectClient.getCountByReleaseIds(releaseIds)).thenThrow(new TException("forced failure for test"));

        int result = projectService.countProjectsByReleaseIds(releaseIds);

        assertEquals(0, result, "Expected 0 when Thrift call fails");
        verify(projectService, times(1)).getThriftProjectClient();
        verify(projectClient, times(1)).getCountByReleaseIds(releaseIds);
    }

    @Test
    public void should_delegate_getProjectsByReleaseIds() throws TException {
        Set<String> releaseIds = new HashSet<>();
        releaseIds.add("release1");
        org.eclipse.sw360.datahandler.thrift.users.User user =
                new org.eclipse.sw360.datahandler.thrift.users.User().setEmail("test@sw360.org");
        Set<org.eclipse.sw360.datahandler.thrift.projects.Project> expected = new HashSet<>();
        expected.add(new org.eclipse.sw360.datahandler.thrift.projects.Project().setId("project1"));

        org.eclipse.sw360.datahandler.thrift.projects.ProjectService.Iface projectClient = mock(org.eclipse.sw360.datahandler.thrift.projects.ProjectService.Iface.class);
        org.mockito.Mockito.doReturn(projectClient).when(projectService).getThriftProjectClient();
        org.mockito.Mockito.when(projectClient.searchByReleaseIds(releaseIds, user)).thenReturn(expected);

        Set<org.eclipse.sw360.datahandler.thrift.projects.Project> result =
                projectService.getProjectsByReleaseIds(releaseIds, user);

        assertEquals(1, result.size());
        verify(projectClient, times(1)).searchByReleaseIds(releaseIds, user);
    }

    @Test
    public void should_delegate_getProjectsByRelease() throws TException {
        String releaseId = "release1";
        org.eclipse.sw360.datahandler.thrift.users.User user =
                new org.eclipse.sw360.datahandler.thrift.users.User().setEmail("test@sw360.org");
        Set<org.eclipse.sw360.datahandler.thrift.projects.Project> expected = new HashSet<>();
        expected.add(new org.eclipse.sw360.datahandler.thrift.projects.Project().setId("project1"));

        org.eclipse.sw360.datahandler.thrift.projects.ProjectService.Iface projectClient = mock(org.eclipse.sw360.datahandler.thrift.projects.ProjectService.Iface.class);
        org.mockito.Mockito.doReturn(projectClient).when(projectService).getThriftProjectClient();
        org.mockito.Mockito.when(projectClient.searchByReleaseId(releaseId, user)).thenReturn(expected);

        Set<org.eclipse.sw360.datahandler.thrift.projects.Project> result =
                projectService.getProjectsByRelease(releaseId, user);

        assertEquals(1, result.size());
        verify(projectClient, times(1)).searchByReleaseId(releaseId, user);
    }

    @Test
    public void should_get_groups_sorted_with_empty_token_first() throws TException {
        Set<String> mockGroups = new HashSet<>(Arrays.asList(
                "",
                "group b",
                "Group A",
                "Group B"
        ));

        org.eclipse.sw360.datahandler.thrift.projects.ProjectService.Iface projectClient =
                mock(org.eclipse.sw360.datahandler.thrift.projects.ProjectService.Iface.class);
        org.mockito.Mockito.doReturn(projectClient).when(projectService).getThriftProjectClient();
        org.mockito.Mockito.when(projectClient.getGroups()).thenReturn(mockGroups);

        List<String> result = projectService.getGroups();

        assertEquals(
                Arrays.asList(SW360Constants.PROJECT_SEARCH_EMPTY_TOKEN, "Group A", "Group B", "group b"),
                result
        );
        verify(projectClient, times(1)).getGroups();
    }

    @Test
    public void should_get_groups_when_thrift_returns_null() throws TException {
        org.eclipse.sw360.datahandler.thrift.projects.ProjectService.Iface projectClient =
                mock(org.eclipse.sw360.datahandler.thrift.projects.ProjectService.Iface.class);
        org.mockito.Mockito.doReturn(projectClient).when(projectService).getThriftProjectClient();
        org.mockito.Mockito.when(projectClient.getGroups()).thenReturn(null);

        List<String> result = projectService.getGroups();

        assertEquals(
                Collections.singletonList(SW360Constants.PROJECT_SEARCH_EMPTY_TOKEN),
                result
        );
        verify(projectClient, times(1)).getGroups();
    }

    @Test
    public void should_count_only_loaded_attachments_in_one_request() throws TException {
        Release first = new Release().setId("r1").setAttachments(Set.of(
                new Attachment().setAttachmentContentId("a1"),
                new Attachment().setAttachmentContentId("a2")));
        Release second = new Release().setId("r2").setAttachments(Set.of(
                new Attachment().setAttachmentContentId("a1")));
        UsageData filter = UsageData.licenseInfo(new LicenseInfoUsage(Set.of()));
        Map<Source, Set<String>> keys = Map.of(
                Source.releaseId("r1"), Set.of("a1", "a2"),
                Source.releaseId("r2"), Set.of("a1"));
        AttachmentService.Iface client = mock(AttachmentService.Iface.class);
        try (MockedStatic<ThriftClients> clients = mockStatic(ThriftClients.class)) {
            clients.when(ThriftClients::makeAttachmentClient).thenReturn(client);
            when(client.getAttachmentUsageCount(keys, filter)).thenReturn(Map.of(
                    Map.of(Source.releaseId("r1"), "a1"), 7,
                    Map.of(Source.releaseId("r2"), "a1"), 2));

            assertEquals(Map.of("r1_a1", 7, "r2_a1", 2),
                    projectService.getAttachmentUsageCountsForReleases(List.of(first, second, first), filter));
            verify(client).getAttachmentUsageCount(keys, filter);
            clients.verify(ThriftClients::makeAttachmentClient, times(1));
        }
    }

    @Test
    public void should_skip_attachment_count_request_when_no_attachments_exist() throws TException {
        try (MockedStatic<ThriftClients> clients = mockStatic(ThriftClients.class)) {
            assertTrue(projectService.getAttachmentUsageCountsForReleases(List.of(), null).isEmpty());
            assertTrue(projectService.getAttachmentUsageCountsForReleases(
                    List.of(new Release().setId("r1")), null).isEmpty());
            clients.verifyNoInteractions();
        }
    }

    @Test
    public void should_propagate_attachment_count_failure() throws TException {
        Release release = new Release().setId("r1").setAttachments(
                Set.of(new Attachment().setAttachmentContentId("a1")));
        Map<Source, Set<String>> keys = Map.of(Source.releaseId("r1"), Set.of("a1"));
        AttachmentService.Iface client = mock(AttachmentService.Iface.class);
        try (MockedStatic<ThriftClients> clients = mockStatic(ThriftClients.class)) {
            clients.when(ThriftClients::makeAttachmentClient).thenReturn(client);
            when(client.getAttachmentUsageCount(keys, null)).thenThrow(new TException("count unavailable"));
            assertThrows(TException.class,
                    () -> projectService.getAttachmentUsageCountsForReleases(List.of(release), null));
        }
    }

    @Test
    public void should_remove_invalid_usages_and_keep_valid_entries_during_validation() throws TException {
        Release release = new Release().setId("valid-release").setAttachments(Set.of(
                new Attachment().setAttachmentContentId("valid-attachment").setAttachmentType(AttachmentType.SOURCE),
                new Attachment().setAttachmentContentId("wrong-type-attachment").setAttachmentType(AttachmentType.BINARY)));

        AttachmentUsage validUsage = sourcePackageUsage("valid-release", "valid-attachment");
        AttachmentUsage wrongTypeUsage = sourcePackageUsage("valid-release", "wrong-type-attachment");
        AttachmentUsage unlinkedReleaseUsage = sourcePackageUsage("unlinked-release", "attachment");
        AttachmentUsage lookupFailureUsage = sourcePackageUsage("lookup-fails-release", "attachment");
        List<AttachmentUsage> usages = new java.util.ArrayList<>(Arrays.asList(
                validUsage, wrongTypeUsage, unlinkedReleaseUsage, lookupFailureUsage));

        List<String> warnings = projectService.validateUsages(
                usages, Map.of("valid-release", release));

        assertEquals(List.of(validUsage), usages);
        assertEquals(3, warnings.size());
    }

    private AttachmentUsage sourcePackageUsage(String releaseId, String attachmentContentId) {
        return new AttachmentUsage(Source.releaseId(releaseId), attachmentContentId, Source.projectId("project-id"))
                .setUsageData(UsageData.sourcePackage(new SourcePackageUsage()));
    }

}
