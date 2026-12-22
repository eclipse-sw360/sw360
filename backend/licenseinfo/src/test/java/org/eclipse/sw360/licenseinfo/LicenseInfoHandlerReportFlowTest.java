/*
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.licenseinfo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.net.MalformedURLException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.thrift.TException;
import org.eclipse.sw360.datahandler.db.AttachmentDatabaseHandler;
import org.eclipse.sw360.datahandler.db.ComponentDatabaseHandler;
import org.eclipse.sw360.datahandler.db.ProjectDatabaseHandler;
import org.eclipse.sw360.datahandler.thrift.ThriftClients;
import org.eclipse.sw360.datahandler.thrift.attachments.Attachment;
import org.eclipse.sw360.datahandler.thrift.components.ComponentService;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfo;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoFile;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoRequestStatus;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseNameWithText;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.OutputFormatVariant;
import org.eclipse.sw360.datahandler.thrift.projects.Project;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.licenseinfo.outputGenerators.TextGenerator;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.DocxReport;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ParsedLicenses;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioFixtures;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioProjects;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.common.cache.CacheBuilder;

class LicenseInfoHandlerReportFlowTest {

    private static final String RELEASE_ID = "release-1";
    private static final String ATTACHMENT_ID = "attachment-1";

    private AttachmentDatabaseHandler attachmentDatabaseHandler;
    private ComponentDatabaseHandler componentDatabaseHandler;
    private LicenseInfoHandler handler;
    private ScenarioFixtures fixtures;

    @BeforeEach
    void setUp() throws MalformedURLException {
        attachmentDatabaseHandler = mock(AttachmentDatabaseHandler.class);
        componentDatabaseHandler = mock(ComponentDatabaseHandler.class);
        fixtures = new ScenarioFixtures();
        when(attachmentDatabaseHandler.getAttachmentConnector()).thenReturn(fixtures.connector());
        handler = new LicenseInfoHandler(attachmentDatabaseHandler, componentDatabaseHandler,
                mock(ProjectDatabaseHandler.class));
    }

    @Test
    @DisplayName("Requesting a cached attachment returns the same parsed results")
    void shouldReturnCachedResults_whenAttachmentWasParsed() throws Exception {
        Release release = releaseWithAttachment();
        LicenseInfoParsingResult cached = parsingResult(release);
        List<LicenseInfoParsingResult> cachedResults = List.of(cached);
        handler.licenseInfoCache.put(ATTACHMENT_ID + ":false", cachedResults);

        List<LicenseInfoParsingResult> result = handler.getLicenseInfoForAttachment(
                release, ATTACHMENT_ID, false, new User());

        assertThat(result).isSameAs(cachedResults);
    }

    @Test
    @DisplayName("Selecting an attachment outside the release reports why it cannot be used")
    void shouldExplainWhenSelectedAttachmentIsNotOnRelease() {
        Release release = new Release().setId(RELEASE_ID).setAttachments(java.util.Set.of());

        assertThatThrownBy(() -> handler.getLicenseInfoForAttachment(release, ATTACHMENT_ID, false, new User()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Attachment selected for license info generation is not found");
    }

    @Test
    @DisplayName("The TXT disclosure includes the selected attachment's cached license")
    void shouldGenerateTextReportFromSelectedAttachmentAndCachedParseResults() throws Exception {
        User user = new User().setEmail("report-test@sw360.org");
        Release release = releaseWithAttachment();
        LicenseInfoParsingResult parsed = parsingResult(release);
        handler.licenseInfoCache.put(ATTACHMENT_ID + ":false", List.of(parsed));
        handler.obligationCache.put(ATTACHMENT_ID, List.of());
        when(componentDatabaseHandler.getRelease(RELEASE_ID, user)).thenReturn(release);

        Project project = new Project().setName("Scenario project");
        Map<String, Map<String, Boolean>> selectedAttachments = Map.of(
                RELEASE_ID, Map.of(ATTACHMENT_ID, false));
        LicenseInfoFile report = handler.getLicenseInfoFile(project, user,
                TextGenerator.class.getSimpleName() + "::" + OutputFormatVariant.DISCLOSURE,
                selectedAttachments, Map.of(), "", "scenario-report");

        String text = new String(report.getGeneratedOutput(), StandardCharsets.UTF_8);
        assertThat(text).contains("MIT", "MIT scenario license text", "Scenario Component 1.0");
        assertThat(report.getOutputFormatInfo().getFileExtension()).isEqualTo("txt");
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({ "TextGenerator, txt, text/plain", "XhtmlGenerator, html, application/xhtml+xml",
            "DocxGenerator, docx, application/vnd.openxmlformats-officedocument.wordprocessingml.document" })
    @DisplayName("An uncached CLI passes through the public handler into a complete disclosure")
    void shouldParseAndRenderSelectedCli_whenCacheIsEmpty(String generator, String extension, String mimeType)
            throws Exception {
        var attachment = fixtures.attachment("mit-and-apache-with-acknowledgements.xml");
        var release = new Release().setId(RELEASE_ID).setComponentId("component").setName("Parsed component")
                .setVersion("1.0").setAttachments(Set.of(attachment));
        when(attachmentDatabaseHandler.getAttachmentContent(attachment.getAttachmentContentId()))
                .thenReturn(fixtures.content(attachment));
        when(componentDatabaseHandler.getRelease(org.mockito.ArgumentMatchers.eq(RELEASE_ID),
                org.mockito.ArgumentMatchers.any(User.class))).thenReturn(release);
        var project = new Project().setName("Default header project").setVersion("1.0");
        try (var clients = mockStatic(ThriftClients.class)) {
            clients.when(ThriftClients::makeComponentClient).thenReturn(mock(ComponentService.Iface.class));
            var output = handler.getLicenseInfoFile(project, new User(), generator + "::DISCLOSURE",
                    Map.of(RELEASE_ID, Map.of(attachment.getAttachmentContentId(), false)), Map.of(), "", "");
            String content = generator.equals("DocxGenerator") ? new DocxReport(output.getGeneratedOutput()).text()
                    : new String(output.getGeneratedOutput(), StandardCharsets.UTF_8);

            assertThat(content).contains("Parsed component", "TEXT-APACHE-2.0", "ACK-MIT-A", "ACK-APACHE-A",
                    "Permission is hereby granted, free of charge");
            assertThat(project.getLicenseInfoHeaderText()).isNotBlank()
                    .isEqualTo(handler.getDefaultLicenseInfoHeaderText(null));
            assertThat(output.getOutputFormatInfo().getFileExtension()).isEqualTo(extension);
            assertThat(output.getOutputFormatInfo().getMimeType()).isEqualTo(mimeType);
            assertThat(handler.licenseInfoCache.getIfPresent(attachment.getAttachmentContentId() + ":false"))
                    .singleElement().satisfies(result ->
                            assertThat(result.getStatus()).isEqualTo(LicenseInfoRequestStatus.SUCCESS));
        }
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "TextGenerator", "XhtmlGenerator", "DocxGenerator" })
    @DisplayName("Selecting either CLI includes only that attachment's licenses and notices")
    void shouldUseOnlySelectedAttachment_whenReleaseHasTwoClis(String generator) throws Exception {
        Release release = new Release().setId(RELEASE_ID).setName("Two attachments").setVersion("1.0");
        String apache = cacheAttachment("mit-and-apache-with-acknowledgements.xml", release);
        String lgpl = cacheAttachment("mit-and-lgpl.xml", release);

        String first = render(generator, Map.of(RELEASE_ID, Map.of(apache, false)), Map.of());
        assertThat(first).contains("TEXT-APACHE-2.0", "ACK-APACHE-A", "ACK-MIT-A")
                .doesNotContain("TEXT-LGPL-2.1", "ACK-LGPL");
        String second = render(generator, Map.of(RELEASE_ID, Map.of(lgpl, false)), Map.of());
        assertThat(second).contains("TEXT-LGPL-2.1", "ACK-LGPL")
                .doesNotContain("TEXT-APACHE-2.0", "ACK-APACHE-A", "ACK-MIT-A");
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "TextGenerator", "XhtmlGenerator", "DocxGenerator" })
    @DisplayName("Two selected CLIs keep their own exclusions without changing cached licenses")
    void shouldKeepExclusionsPerAttachment_whenGeneratingSuccessiveReports(String generator) throws Exception {
        Release release = new Release().setId(RELEASE_ID).setName("Filtered component").setVersion("1.0");
        String apache = cacheAttachment("mit-and-apache-with-acknowledgements.xml", release);
        String lgpl = cacheAttachment("mit-and-lgpl.xml", release);
        var selections = Map.of(RELEASE_ID, Map.of(apache, false, lgpl, false));
        var exclusions = Map.of(
                apache, Set.of(ParsedLicenses.exclusionOf(ParsedLicenses.single(
                        handler.licenseInfoCache.getIfPresent(apache + ":false").getFirst(), "Apache-2.0"))),
                lgpl, Set.of(ParsedLicenses.exclusionOf(ParsedLicenses.single(
                        handler.licenseInfoCache.getIfPresent(lgpl + ":false").getFirst(), "LGPL-2.1"))));

        assertThat(render(generator, selections, exclusions)).contains("MIT", "ACK-MIT-A")
                .doesNotContain("TEXT-APACHE-2.0", "TEXT-LGPL-2.1", "ACK-APACHE-A", "ACK-LGPL");
        assertThat(render(generator, selections, Map.of())).contains("TEXT-APACHE-2.0", "TEXT-LGPL-2.1",
                "ACK-APACHE-A", "ACK-LGPL");
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "TextGenerator", "XhtmlGenerator", "DocxGenerator" })
    @DisplayName("A disclosure omits populated obligations while preserving the licenses")
    void shouldOmitObligations_whenHandlerReceivesParsedObligations(String generator) throws Exception {
        Release release = new Release().setId(RELEASE_ID).setName("Obligation component").setVersion("1.0");
        String id = cacheAttachment("obligations-with-whitespace-and-missing-fields.xml", release);
        var obligations = fixtures.obligations("obligations-with-whitespace-and-missing-fields.xml").setRelease(release);
        assertThat(obligations.getObligationsAtProject()).isNotEmpty();
        handler.obligationCache.put(id, List.of(obligations));

        assertThat(render(generator, Map.of(RELEASE_ID, Map.of(id, false)), Map.of()))
                .contains("TEXT-APACHE-2.0").doesNotContain("OBLIGATION-TEXT", "Retain notices");
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "TextGenerator", "XhtmlGenerator", "DocxGenerator" })
    @DisplayName("No selected CLI produces the no-releases message in every format")
    void shouldExplainEmptySelection_whenNoAttachmentsAreSelected(String generator) throws Exception {
        assertThat(render(generator, Map.of(), Map.of()))
                .contains("Either there is no releases based on your selection or the selected project does not contain any release");
    }

    @Test
    @DisplayName("More than two batches preserve every license in sequential input order")
    void shouldMatchSequentialResults_whenAttachmentsSpanMultipleBatches() throws Exception {
        // Isolate batching from the production cache's 100-entry eviction limit.
        handler.licenseInfoCache = CacheBuilder.newBuilder().build();
        Map<Release, Map<String, Boolean>> selected = new LinkedHashMap<>();
        List<LicenseInfoParsingResult> sequential = new ArrayList<>();
        for (int i = 0; i < 205; i++) {
            String id = "batch-" + i;
            Release release = new Release().setId(id).setName(id).setVersion("1.0");
            var result = parsingResult(release);
            result.setAttachmentContentId(id);
            handler.licenseInfoCache.put(id + ":false", List.of(result));
            Map<String, Boolean> attachment = Map.of(id, false);
            selected.put(release, attachment);
            sequential.addAll(handler.getAllReleaseLicenseInfos(Map.of(release, attachment), new User(), Map.of()));
        }
        var parallel = handler.getAllReleaseLicenseInfos(selected, new User(), Map.of());

        assertThat(parallel).hasSize(205).containsExactlyElementsOf(sequential);
        verifyNoInteractions(componentDatabaseHandler);
    }

    @Test
    @DisplayName("A missing selected attachment aborts the batch rather than returning a partial report")
    void shouldPropagateAttachmentFailure_whenAnotherBatchItemIsValid() {
        Release good = releaseWithAttachment();
        handler.licenseInfoCache.put(ATTACHMENT_ID + ":false", List.of(parsingResult(good)));
        Release missing = new Release().setId("missing").setAttachments(Set.of());
        Map<Release, Map<String, Boolean>> selected = new LinkedHashMap<>();
        selected.put(good, Map.of(ATTACHMENT_ID, false));
        selected.put(missing, Map.of("removed", false));

        assertThatThrownBy(() -> handler.getAllReleaseLicenseInfos(selected, new User(), Map.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Attachment selected for license info generation is not found");
    }

    @Test
    @DisplayName("The concluded-license flag leaves CLI content unchanged")
    void shouldParseSameLicenses_whenConcludedFlagChanges() throws Exception {
        var attachment = fixtures.attachment("mit-and-apache-with-acknowledgements.xml");
        Release release = new Release().setId(RELEASE_ID).setComponentId("component")
                .setName("Parsed component").setVersion("1.0").setAttachments(Set.of(attachment));
        when(attachmentDatabaseHandler.getAttachmentContent(attachment.getAttachmentContentId()))
                .thenReturn(fixtures.content(attachment));
        ComponentService.Iface components = mock(ComponentService.Iface.class);
        try (var clients = mockStatic(ThriftClients.class)) {
            clients.when(ThriftClients::makeComponentClient).thenReturn(components);
            var first = handler.getLicenseInfoForAttachment(release, attachment.getAttachmentContentId(), false, new User());
            var second = handler.getLicenseInfoForAttachment(release, attachment.getAttachmentContentId(), true, new User());
            assertThat(first).isEqualTo(second);
            assertThat(first).singleElement().satisfies(result -> {
                assertThat(result.getStatus()).isEqualTo(LicenseInfoRequestStatus.SUCCESS);
                assertThat(result.getName()).isEqualTo(release.getName());
                assertThat(result.getVersion()).isEqualTo("1.0");
                assertThat(result.getVendor()).isEmpty();
                assertThat(result.getRelease()).isEqualTo(release);
            });
        }
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "TextGenerator", "MissingGenerator::DISCLOSURE", "TextGenerator::REPORT",
            "TextGenerator::INVALID" })
    @DisplayName("An unsupported generator or variant is rejected explicitly")
    void shouldRejectGenerator_whenClassOrVariantIsInvalid(String generator) {
        assertThatThrownBy(() -> handler.getLicenseInfoFile(ScenarioProjects.flat(), new User(), generator,
                Map.of(), Map.of(), "", ""))
                .isInstanceOf(TException.class);
    }

    @Test
    @DisplayName("Requesting external IDs from a project without them still returns a disclosure")
    void shouldRenderReport_whenRequestedExternalIdsAreAbsent() throws Exception {
        var report = handler.getLicenseInfoFile(ScenarioProjects.flat(), new User(), "TextGenerator::DISCLOSURE",
                Map.of(), Map.of(), "tracking-id", "");
        assertThat(new String(report.getGeneratedOutput(), StandardCharsets.UTF_8)).contains("P-FLAT")
                .doesNotContain("Exception");
    }

    @Test
    @DisplayName("Only requested project external IDs reach the report")
    void shouldFilterExternalIds_whenSubsetIsRequested() throws Exception {
        var project = ScenarioProjects.flat().setExternalIds(Map.of("first", "VALUE-ONE", "second", "VALUE-TWO",
                "hidden", "VALUE-HIDDEN"));
        var report = handler.getLicenseInfoFile(project, new User(), "TextGenerator::DISCLOSURE",
                Map.of(), Map.of(), "first,second", "");
        assertThat(new String(report.getGeneratedOutput(), StandardCharsets.UTF_8))
                .contains("VALUE-ONE", "VALUE-TWO").doesNotContain("VALUE-HIDDEN");
    }

    private String cacheAttachment(String fixture, Release release) throws TException {
        var attachment = fixtures.attachment(fixture);
        release.addToAttachments(attachment);
        var result = fixtures.parseRaw(attachment);
        handler.assignReleaseToLicenseInfoParsingResult(result, release);
        handler.licenseInfoCache.put(attachment.getAttachmentContentId() + ":false", List.of(result));
        handler.obligationCache.put(attachment.getAttachmentContentId(), List.of());
        when(componentDatabaseHandler.getRelease(org.mockito.ArgumentMatchers.eq(release.getId()),
                org.mockito.ArgumentMatchers.any(User.class))).thenReturn(release);
        return attachment.getAttachmentContentId();
    }

    private String render(String generator, Map<String, Map<String, Boolean>> selections,
            Map<String, Set<LicenseNameWithText>> exclusions) throws TException {
        var report = handler.getLicenseInfoFile(ScenarioProjects.flat(), new User(), generator + "::DISCLOSURE",
                selections, exclusions, "", "");
        return generator.equals("DocxGenerator") ? new DocxReport(report.getGeneratedOutput()).text()
                : new String(report.getGeneratedOutput(), StandardCharsets.UTF_8);
    }

    private Release releaseWithAttachment() {
        Attachment attachment = new Attachment("file-1", "cached-mit-license.xml").setAttachmentContentId(ATTACHMENT_ID);
        return new Release().setId(RELEASE_ID).setName("Scenario Component").setVersion("1.0")
                .setAttachments(java.util.Set.of(attachment));
    }

    private LicenseInfoParsingResult parsingResult(Release release) {
        LicenseNameWithText license = new LicenseNameWithText()
                .setLicenseName("MIT")
                .setLicenseText("MIT scenario license text");
        return new LicenseInfoParsingResult()
                .setStatus(LicenseInfoRequestStatus.SUCCESS)
                .setRelease(release)
                .setName(release.getName())
                .setVersion(release.getVersion())
                .setLicenseInfo(new LicenseInfo().setLicenseNamesWithTexts(java.util.Set.of(license)));
    }
}
