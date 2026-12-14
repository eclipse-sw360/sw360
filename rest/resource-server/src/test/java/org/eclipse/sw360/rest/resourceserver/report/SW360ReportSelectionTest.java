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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.thrift.TException;
import org.eclipse.sw360.datahandler.common.SW360Utils;
import org.eclipse.sw360.datahandler.thrift.ReleaseRelationship;
import org.eclipse.sw360.datahandler.thrift.Source;
import org.eclipse.sw360.datahandler.thrift.ThriftClients;
import org.eclipse.sw360.datahandler.thrift.attachments.Attachment;
import org.eclipse.sw360.datahandler.thrift.attachments.AttachmentType;
import org.eclipse.sw360.datahandler.thrift.attachments.AttachmentUsage;
import org.eclipse.sw360.datahandler.thrift.attachments.LicenseInfoUsage;
import org.eclipse.sw360.datahandler.thrift.attachments.UsageData;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.eclipse.sw360.datahandler.thrift.components.ReleaseLink;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfo;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoFile;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoRequestStatus;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseNameWithText;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.OutputFormatInfo;
import org.eclipse.sw360.datahandler.thrift.projects.Project;
import org.eclipse.sw360.datahandler.thrift.projects.ProjectLink;
import org.eclipse.sw360.datahandler.thrift.projects.ProjectRelationship;
import org.eclipse.sw360.datahandler.thrift.projects.SW360ReportBean;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.rest.resourceserver.attachment.Sw360AttachmentService;
import org.eclipse.sw360.rest.resourceserver.component.Sw360ComponentService;
import org.eclipse.sw360.rest.resourceserver.licenseinfo.Sw360LicenseInfoService;
import org.eclipse.sw360.rest.resourceserver.project.Sw360ProjectService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("README OSS attachment selection in the report service")
class SW360ReportSelectionTest {

    private static final User USER = new User().setEmail("report-tester@example.org");
    private static final Project PROJECT = new Project().setId("root").setName("Report project");

    @Mock private Sw360ProjectService projects;
    @Mock private Sw360ComponentService components;
    @Mock private Sw360AttachmentService attachments;
    @Mock private Sw360LicenseInfoService licenseInfo;
    @Captor private ArgumentCaptor<Map<String, Map<String, Boolean>>> selections;
    @Captor private ArgumentCaptor<Map<String, Set<LicenseNameWithText>>> exclusions;

    private SW360ReportService service;

    @BeforeEach
    void setUp() {
        try (var clients = mockStatic(ThriftClients.class)) {
            service = new SW360ReportService(projects, components, attachments, licenseInfo);
        }
    }

    @ParameterizedTest(name = "reverse usage order: {0}")
    @ValueSource(booleans = { false, true })
    @DisplayName("Each release keeps the exclusions of its own CLI regardless of usage order")
    void shouldKeepExclusionsPerRelease_whenTwoReleasesExcludeDifferentLicenses(boolean reversed) throws Exception {
        var first = release("release-1", "mit-and-apache");
        var second = release("release-2", "mit-and-lgpl");
        var apache = license("Apache-2.0");
        var lgpl = license("LGPL-2.1");
        var usages = new ArrayList<>(List.of(usage(first, "mit-and-apache", Set.of("Apache-2.0"), false),
                usage(second, "mit-and-lgpl", Set.of("LGPL-2.1"), true)));
        if (reversed) {
            Collections.reverse(usages);
        }
        parsed(first, "mit-and-apache", false, license("MIT"), apache);
        parsed(second, "mit-and-lgpl", true, license("MIT"), lgpl);
        prepare(List.of(project("root", first, second)), usages, false);

        generate(new SW360ReportBean().setWithSubProject(false));

        assertThat(selections.getValue()).containsExactlyInAnyOrderEntriesOf(Map.of(
                "release-1", Map.of("mit-and-apache", false), "release-2", Map.of("mit-and-lgpl", true)));
        assertThat(exclusions.getValue()).containsExactlyInAnyOrderEntriesOf(
                Map.of("mit-and-apache", Set.of(apache), "mit-and-lgpl", Set.of(lgpl)));
    }

    @ParameterizedTest(name = "child excludes MIT: {0}, swap root and child settings: {1}")
    @CsvSource({ "false,false", "false,true", "true,false", "true,true" })
    @DisplayName("A shared CLI license is excluded only when every in-scope project excludes it")
    void shouldExcludeSharedLicense_onlyWhenEveryUsageExcludesIt(boolean childExcludes, boolean reversed)
            throws Exception {
        var shared = release("shared", "shared-cli");
        var mit = license("MIT");
        var zlib = license("Zlib");
        parsed(shared, "shared-cli", false, mit, zlib);
        var child = project("child", shared);
        var root = project("root", shared).setSubprojects(List.of(child));
        var rootUsage = usage(shared, "shared-cli", Set.of("MIT", "Zlib"), false);
        var childUsage = usage(shared, "shared-cli", childExcludes ? Set.of("MIT") : Set.of(), false);
        prepare(List.of(root, child), List.of(reversed ? childUsage : rootUsage), true);
        when(attachments.getAttachmentUsages("child")).thenReturn(List.of(reversed ? rootUsage : childUsage));

        generate(new SW360ReportBean().setWithSubProject(true));

        assertThat(selections.getValue()).containsExactlyEntriesOf(Map.of("shared", Map.of("shared-cli", false)));
        assertThat(exclusions.getValue())
                .containsExactlyEntriesOf(Map.of("shared-cli", childExcludes ? Set.of(mit) : Set.of()));
    }

    @ParameterizedTest(name = "selected CLI: {0}")
    @ValueSource(strings = { "mit-and-apache", "mit-and-lgpl" })
    @DisplayName("Only an existing, selected attachment reaches the backend")
    void shouldIgnoreDeselectedAndStaleAttachments_whenUsagesAreRead(String selected) throws Exception {
        var link = release("component", "mit-and-apache", "mit-and-lgpl");
        parsed(link, selected, false, license("MIT"));
        prepare(List.of(project("root", link)), List.of(usage(link, selected, Set.of(), false),
                usage(link, "removed-attachment", Set.of("Apache-2.0"), false)), false);

        generate(new SW360ReportBean());

        assertThat(selections.getValue().get("component")).containsExactlyEntriesOf(Map.of(selected, false));
        assertThat(exclusions.getValue()).containsExactlyEntriesOf(Map.of(selected, Set.of()));
        verify(licenseInfo, never()).getLicenseInfoForAttachment(any(), any(), eq("removed-attachment"), anyBoolean());
    }

    @Test
    @DisplayName("A release-relationship filter omits otherwise selected referred releases")
    void shouldOmitReferredRelease_whenOnlyContainedRelationshipsAreSelected() throws Exception {
        var contained = release("contained", "contained-cli");
        var referred = release("referred", "referred-cli").setReleaseRelationship(ReleaseRelationship.REFERRED);
        parsed(contained, "contained-cli", false, license("MIT"));
        prepare(List.of(project("root", contained, referred)),
                List.of(usage(contained, "contained-cli", Set.of(), false),
                        usage(referred, "referred-cli", Set.of(), false)), false);

        generate(new SW360ReportBean().setSelectedRelRelationship(List.of(ReleaseRelationship.CONTAINED)));

        assertThat(selections.getValue()).containsOnlyKeys("contained");
        verify(components, never()).getReleaseById(eq("referred"), any());
    }

    @Test
    @DisplayName("An unknown excluded license name does not remove a different license")
    void shouldIgnoreUnknownExclusion_whenCliDoesNotContainThatLicense() throws Exception {
        var link = release("component", "mit-cli");
        parsed(link, "mit-cli", false, license("MIT"));
        prepare(List.of(project("root", link)), List.of(usage(link, "mit-cli", Set.of("Zlib"), false)), false);

        generate(new SW360ReportBean());

        assertThat(exclusions.getValue().get("mit-cli")).isEmpty();
        assertThat(selections.getValue().get("component")).containsKey("mit-cli");
    }

    @Test
    @DisplayName("Six flattened project levels retain their releases and deduplicate a shared release")
    void shouldSelectAllLevelsOnce_whenProjectLinksContainSharedReleases() throws Exception {
        var shared = release("shared", "shared-cli");
        parsed(shared, "shared-cli", false, license("MIT"));
        var root = project("root", shared);
        var parent = root;
        for (int level = 1; level <= 5; level++) {
            var unique = release("release-" + level, "cli-" + level);
            parsed(unique, "cli-" + level, false, license("License-" + level));
            var child = project("level-" + level, shared, unique);
            parent.setSubprojects(List.of(child));
            parent = child;
            when(attachments.getAttachmentUsages(child.getId()))
                    .thenReturn(List.of(usage(shared, "shared-cli", Set.of(), false),
                            usage(unique, "cli-" + level, Set.of(), false)));
        }
        prepare(new ArrayList<>(SW360Utils.flattenProjectLinkTree(List.of(root))),
                List.of(usage(shared, "shared-cli", Set.of(), false)), true);

        generate(new SW360ReportBean().setWithSubProject(true));

        assertThat(selections.getValue()).hasSize(6).containsKeys("shared", "release-1", "release-2",
                "release-3", "release-4", "release-5");
        assertThat(selections.getValue().get("shared")).containsExactlyEntriesOf(Map.of("shared-cli", false));
        assertThat(exclusions.getValue()).hasSize(6);
    }

    @Test
    @DisplayName("A root-only report does not request subproject usages")
    void shouldUseOnlyRootUsages_whenSubprojectsAreDisabled() throws Exception {
        var link = release("root-release", "root-cli");
        parsed(link, "root-cli", false, license("MIT"));
        prepare(List.of(project("root", link)), List.of(usage(link, "root-cli", Set.of(), false)), false);

        generate(new SW360ReportBean().setWithSubProject(false));

        assertThat(selections.getValue()).containsOnlyKeys("root-release");
        verify(attachments).getAttachmentUsages("root");
        verify(projects).createLinkedProjects(eq(PROJECT), any(), eq(true), eq(false), eq(USER));
    }

    @ParameterizedTest(name = "{0}.{2}, version: {3}")
    @CsvSource({ "TextGenerator, DISCLOSURE, txt, 1.0",
            "XhtmlGenerator, DISCLOSURE, html, ''", "DocxGenerator, DISCLOSURE, docx, ''",
            "DocxGenerator, REPORT, docx, 2.0" })
    @DisplayName("Download names use the requested format and omit blank project versions")
    void shouldCreateMatchingFilename_whenFormatAndVersionVary(String generator, String variant,
            String extension, String version) throws Exception {
        var project = PROJECT.deepCopy().setVersion(version);
        when(projects.getProjectForUserById("root", USER)).thenReturn(project);
        when(licenseInfo.getOutputFormatInfoForGeneratorClass(generator))
                .thenReturn(new OutputFormatInfo().setFileExtension(extension));

        String filename = service.getGenericLicInfoFileName(USER, "root", generator, variant);

        String prefix = variant.equals("DISCLOSURE") ? "LicenseInfo-" : "ProjectClearingReport-";
        String expectedStart = prefix + project.getName() + (version.isBlank() ? "" : "-" + version) + "-";
        assertThat(filename).startsWith(expectedStart).endsWith("." + extension).doesNotContain("null", "--");
        assertThat(filename.substring(expectedStart.length())).doesNotContain(" ", ":");
    }

    private void prepare(List<ProjectLink> links, List<AttachmentUsage> usages, boolean subprojects) throws TException {
        when(projects.getProjectForUserById("root", USER)).thenReturn(PROJECT.deepCopy());
        when(projects.createLinkedProjects(any(), any(), eq(true), eq(subprojects), eq(USER))).thenReturn(links);
        when(attachments.getAttachmentUsages("root")).thenReturn(usages);
    }

    private void generate(SW360ReportBean options) throws TException {
        options.setGeneratorClassName("TextGenerator").setVariant("DISCLOSURE").setExternalIds("");
        // Capture the service-to-backend contract; generated bytes are tested in backend-licenseinfo.
        when(licenseInfo.getLicenseInfoFile(any(), eq(USER), eq("TextGenerator::DISCLOSURE"),
                any(), any(), eq(""), eq(""), anyBoolean()))
                .thenReturn(new LicenseInfoFile().setGeneratedOutput(ByteBuffer.wrap(new byte[] { 1 })));
        service.getLicenseInfoBuffer(USER, "root", options);
        verify(licenseInfo).getLicenseInfoFile(any(), eq(USER), eq("TextGenerator::DISCLOSURE"),
                selections.capture(), exclusions.capture(), eq(""), eq(""), eq(options.isExcludeReleaseVersion()));
    }

    private void parsed(ReleaseLink link, String attachment, boolean concluded, LicenseNameWithText... licenses)
            throws TException {
        var release = new Release().setId(link.getId()).setName(link.getId()).setVersion("1.0");
        when(components.getReleaseById(link.getId(), USER)).thenReturn(release);
        when(licenseInfo.getLicenseInfoForAttachment(release, USER, attachment, concluded)).thenReturn(
                List.of(new LicenseInfoParsingResult().setStatus(LicenseInfoRequestStatus.SUCCESS)
                        .setLicenseInfo(new LicenseInfo().setLicenseNamesWithTexts(Set.of(licenses)))));
    }

    private static LicenseNameWithText license(String name) {
        return new LicenseNameWithText().setLicenseName(name).setLicenseText("Full test text for " + name);
    }

    private static ReleaseLink release(String id, String... attachmentIds) {
        return new ReleaseLink().setId(id).setReleaseRelationship(ReleaseRelationship.CONTAINED)
                .setAttachments(List.of(attachmentIds).stream()
                        .map(attachment -> new Attachment(attachment, attachment + ".xml")
                                .setAttachmentType(AttachmentType.COMPONENT_LICENSE_INFO_XML)).toList());
    }

    private static ProjectLink project(String id, ReleaseLink... releases) {
        return new ProjectLink().setId(id).setRelation(ProjectRelationship.CONTAINED)
                .setLinkedReleases(List.of(releases));
    }

    private static AttachmentUsage usage(ReleaseLink release, String attachment, Set<String> excluded,
            boolean concluded) {
        return new AttachmentUsage().setOwner(Source.releaseId(release.getId())).setAttachmentContentId(attachment)
                .setUsageData(UsageData.licenseInfo(new LicenseInfoUsage().setExcludedLicenseIds(excluded)
                        .setIncludeConcludedLicense(concluded)));
    }
}
