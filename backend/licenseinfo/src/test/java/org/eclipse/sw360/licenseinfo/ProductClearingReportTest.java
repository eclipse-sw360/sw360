/*
 * Copyright Siemens AG, 2026.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.licenseinfo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioFixtures.USER;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.eclipse.sw360.datahandler.db.AttachmentDatabaseHandler;
import org.eclipse.sw360.datahandler.db.ComponentDatabaseHandler;
import org.eclipse.sw360.datahandler.db.ProjectDatabaseHandler;
import org.eclipse.sw360.datahandler.thrift.ObligationStatus;
import org.eclipse.sw360.datahandler.thrift.ProjectReleaseRelationship;
import org.eclipse.sw360.datahandler.thrift.ThriftClients;
import org.eclipse.sw360.datahandler.thrift.attachments.Attachment;
import org.eclipse.sw360.datahandler.thrift.components.ComponentService;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseNameWithText;
import org.eclipse.sw360.datahandler.thrift.licenses.LicenseService;
import org.eclipse.sw360.datahandler.thrift.projects.ObligationList;
import org.eclipse.sw360.datahandler.thrift.projects.ObligationStatusInfo;
import org.eclipse.sw360.datahandler.thrift.projects.Project;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.DocxReport;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ParsedLicenses;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ProductClearingReportTest {
    private static final List<String> LINKED_OBLIGATIONS_HEADER =
            List.of("Obligation", "License", "Release", "Status", "Type", "Comment");

    private final ScenarioFixtures fixtures = new ScenarioFixtures();
    private final Attachment cli = fixtures.attachment("obligations-shared-across-licenses.xml");
    private final Release release = new Release().setId("library").setName("Library").setVersion("1.0")
            .setLanguages(Set.of("Java")).setAttachments(Set.of(cli));
    private final Project project = new Project().setId("product").setName("Product").setVersion("2.0")
            .setLinkedObligationId("decisions").setReleaseIdToUsage(Map.of("library", new ProjectReleaseRelationship()));
    private LicenseInfoHandler handler;

    @BeforeEach
    void setUp() throws Exception {
        var attachments = mock(AttachmentDatabaseHandler.class);
        var components = mock(ComponentDatabaseHandler.class);
        var projects = mock(ProjectDatabaseHandler.class);
        when(attachments.getAttachmentConnector()).thenReturn(fixtures.connector());
        when(attachments.getAttachmentContent(cli.getAttachmentContentId())).thenReturn(fixtures.content(cli));
        when(components.getRelease(release.getId(), USER)).thenAnswer(i -> release.deepCopy());
        var decisions = new ObligationList().setProjectId(project.getId()).setLinkedObligationStatus(new HashMap<>(Map.of(
                "Provide a copy of the license", decision(ObligationStatus.OPEN, "Review planned"),
                "Retain notices", decision(ObligationStatus.ACKNOWLEDGED_OR_FULFILLED, "Notices reviewed"),
                "State changes", decision(ObligationStatus.NOT_APPLICABLE, "No changes made"))));
        when(projects.getLinkedObligations("decisions", USER)).thenAnswer(i -> decisions.deepCopy());
        handler = new LicenseInfoHandler(attachments, components, projects);
    }

    @Test
    @DisplayName("Every linked obligation retains its licenses, release, status and comment in Word")
    void shouldExportDecisionsWithTheirAssociations_whenLicensesShareObligations() throws Exception {
        byte[] reportBytes = generate(Set.of());
        try (var doc = new XWPFDocument(new ByteArrayInputStream(reportBytes))) {
            var rows = obligationRows(doc);
            assertThat(rows).extracting(List::getFirst).containsExactlyInAnyOrder(
                    "Provide a copy of the license", "Retain notices", "State changes");
            assertDecision(rows, "Provide a copy of the license", Set.of("Apache-2.0", "MPL-1.1", "MPL-2.0"),
                    "Open", "Review planned");
            assertDecision(rows, "Retain notices", Set.of("Apache-2.0"), "Acknowledged or Fulfilled", "Notices reviewed");
            assertDecision(rows, "State changes", Set.of("Apache-2.0"), "Not Applicable", "No changes made");
        }
        assertThat(new DocxReport(reportBytes).text())
                .contains("OBLIGATION-TEXT-O1", "OBLIGATION-TEXT-O2", "OBLIGATION-TEXT-O3");
    }

    @ParameterizedTest(name = "previous unfiltered download: {0}")
    @ValueSource(booleans = { false, true })
    @DisplayName("Excluding Apache removes its exclusive obligations but keeps the obligation required by MPL")
    void shouldRemoveOnlyInapplicableObligations_whenLicenseIsExcluded(boolean previousDownload) throws Exception {
        if (previousDownload) {
            assertThat(new DocxReport(generate(Set.of())).text()).contains("OBLIGATION-TEXT-O2", "OBLIGATION-TEXT-O3");
        }

        var apache = ParsedLicenses.single(fixtures.parseRaw(cli), "Apache-2.0");
        byte[] reportBytes = generate(Set.of(apache));
        var text = new DocxReport(reportBytes).text();
        assertThat(text).contains("OBLIGATION-TEXT-O1", "MPL-1.1", "MPL-2.0");
        try (var doc = new XWPFDocument(new ByteArrayInputStream(reportBytes))) {
            var rows = obligationRows(doc);
            assertThat(rows).extracting(List::getFirst).containsExactly("Provide a copy of the license");
            assertDecision(rows, "Provide a copy of the license", Set.of("MPL-1.1", "MPL-2.0"),
                    "Open", "Review planned");
        }
    }

    @Test
    void shouldRestoreDecisions_whenLicenseIsIncludedAgain() throws Exception {
        var apache = ParsedLicenses.single(fixtures.parseRaw(cli), "Apache-2.0");
        generate(Set.of(apache));
        try (var doc = new XWPFDocument(new ByteArrayInputStream(generate(Set.of())))) {
            var rows = obligationRows(doc);
            assertDecision(rows, "Provide a copy of the license", Set.of("Apache-2.0", "MPL-1.1", "MPL-2.0"),
                    "Open", "Review planned");
            assertDecision(rows, "Retain notices", Set.of("Apache-2.0"), "Acknowledged or Fulfilled", "Notices reviewed");
            assertDecision(rows, "State changes", Set.of("Apache-2.0"), "Not Applicable", "No changes made");
        }
    }

    private ObligationStatusInfo decision(ObligationStatus status, String comment) {
        return new ObligationStatusInfo().setStatus(status).setComment(comment)
                .setReleaseIdToAcceptedCLI(Map.of(release.getId(), cli.getAttachmentContentId()));
    }

    private static void assertDecision(List<List<String>> rows, String topic, Set<String> licenses,
            String status, String comment) {
        assertThat(rows).filteredOn(row -> row.getFirst().equals(topic)).as(topic).singleElement().satisfies(row -> {
            assertThat(Arrays.stream(row.get(1).split(",")).map(String::trim).toList())
                    .containsExactlyInAnyOrderElementsOf(licenses);
            assertThat(row.get(2)).isEqualTo("Library (1.0)");
            assertThat(row.get(3)).isEqualTo(status);
            assertThat(row.get(5)).isEqualTo(comment);
        });
    }

    private static List<List<String>> obligationRows(XWPFDocument document) {
        return document.getTables().stream()
                .filter(table -> table.getRows().stream().findFirst()
                        .map(row -> row.getTableCells().stream().map(XWPFTableCell::getText)
                                .map(String::trim).toList().equals(LINKED_OBLIGATIONS_HEADER))
                        .orElse(false))
                .flatMap(table -> table.getRows().stream().skip(1))
                .map(row -> row.getTableCells().stream().map(XWPFTableCell::getText).map(String::trim).toList())
                .filter(cells -> cells.size() == LINKED_OBLIGATIONS_HEADER.size() && !cells.get(3).isBlank())
                .toList();
    }

    private byte[] generate(Set<LicenseNameWithText> excluded) throws Exception {
        try (var clients = mockStatic(ThriftClients.class)) {
            var components = mock(ComponentService.Iface.class);
            var licenses = mock(LicenseService.Iface.class);
            clients.when(ThriftClients::makeComponentClient).thenReturn(components);
            clients.when(ThriftClients::makeLicenseClient).thenReturn(licenses);
            return handler.getLicenseInfoFile(project.deepCopy(), USER, "DocxGenerator::REPORT",
                    Map.of(release.getId(), Map.of(cli.getAttachmentContentId(), false)),
                    Map.of(cli.getAttachmentContentId(), excluded), "", "").getGeneratedOutput();
        }
    }
}
