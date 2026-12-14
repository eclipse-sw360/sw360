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

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.eclipse.sw360.rest.resourceserver.report.ReportProjectTree.CHILD;
import static org.eclipse.sw360.rest.resourceserver.report.ReportProjectTree.DEEP;
import static org.eclipse.sw360.rest.resourceserver.report.ReportProjectTree.ROOT;
import static org.eclipse.sw360.rest.resourceserver.report.ReportProjectTree.SHARED;

import java.io.ByteArrayInputStream;
import java.util.List;

import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.eclipse.sw360.datahandler.thrift.ObligationStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ProjectHierarchyReportTest {
    private static final List<String> LINKED_OBLIGATIONS_HEADER =
            List.of("Obligation", "License", "Release", "Status", "Type", "Comment");
    private static final List<String> OVERVIEW_HEADER =
            List.of("Component Name", "Release", "Sha1 Hash sw360", "Source Code Artifact", "Type", "Main License");

    @ParameterizedTest(name = "{0}, include subprojects: {1}")
    @CsvSource({ "TextGenerator,false", "TextGenerator,true", "XhtmlGenerator,false", "XhtmlGenerator,true",
            "DocxGenerator,false", "DocxGenerator,true" })
    @DisplayName("README OSS reflects root and child selection changes without repeating the shared release")
    void shouldRenderOnlyInScopeLicensesAndNotices_whenUsagesChange(String generator, boolean recursive) throws Exception {
        var tree = new ReportProjectTree();
        String initial = disclosure(tree, generator, recursive);
        assertDisclosure(initial, ROOT, true, true);
        assertDisclosure(initial, CHILD, recursive, recursive);
        assertDisclosure(initial, DEEP, recursive, recursive);
        assertDisclosure(initial, SHARED, true, true);

        tree.excludeLicense("root", ROOT);
        tree.deselectCli("child", CHILD);
        String filtered = disclosure(tree, generator, recursive);
        assertDisclosure(filtered, ROOT, false, true);
        assertDisclosure(filtered, CHILD, false, false);
        assertDisclosure(filtered, DEEP, recursive, recursive);
        assertDisclosure(filtered, SHARED, true, true);

        tree = new ReportProjectTree();
        tree.deselectCli("root", ROOT);
        tree.excludeLicense("child", CHILD);
        filtered = disclosure(tree, generator, recursive);
        assertDisclosure(filtered, ROOT, false, false);
        assertDisclosure(filtered, CHILD, false, recursive);
        assertDisclosure(filtered, DEEP, recursive, recursive);
        assertDisclosure(filtered, SHARED, true, true);
    }

    @ParameterizedTest(name = "{0}, {1}")
    @CsvSource({ "TextGenerator,deselected in root", "TextGenerator,MIT excluded in root",
            "TextGenerator,MIT excluded everywhere", "XhtmlGenerator,deselected in root",
            "XhtmlGenerator,MIT excluded in root", "XhtmlGenerator,MIT excluded everywhere",
            "DocxGenerator,deselected in root", "DocxGenerator,MIT excluded in root",
            "DocxGenerator,MIT excluded everywhere" })
    @DisplayName("README OSS keeps a shared release license while any in-scope project still uses it")
    void shouldKeepSharedLicense_whenAnyInScopeProjectStillUsesIt(String generator, String setup) throws Exception {
        var tree = new ReportProjectTree();
        switch (setup) {
            case "deselected in root" -> tree.deselectCli("root", SHARED);
            case "MIT excluded in root" -> tree.excludeLicense("root", SHARED);
            default -> List.of("root", "child", "grandchild").forEach(project -> tree.excludeLicense(project, SHARED));
        }
        boolean usedByRoot = !setup.equals("deselected in root");
        boolean mitKeptBySubproject = !setup.equals("MIT excluded everywhere");
        boolean mitKeptByRoot = setup.equals("deselected in root");

        String rootOnly = disclosure(tree, generator, false);
        assertDisclosure(rootOnly, SHARED, usedByRoot && mitKeptByRoot, usedByRoot);
        assertDisclosure(rootOnly, ROOT, true, true);

        String recursive = disclosure(tree, generator, true);
        assertDisclosure(recursive, SHARED, mitKeptBySubproject, true);
        assertDisclosure(recursive, ROOT, true, true);
        assertDisclosure(recursive, CHILD, true, true);
        assertDisclosure(recursive, DEEP, true, true);
    }

    @ParameterizedTest(name = "include subprojects: {0}, subprojects defer to parent: {1}")
    @CsvSource({ "false,false", "false,true", "true,false", "true,true" })
    @DisplayName("Product Clearing lists subproject releases only with subprojects and shows only root project decisions")
    void shouldExportOnlyRootProjectDecisions_whenReportScopeChanges(boolean recursive, boolean deferred)
            throws Exception {
        var tree = new ReportProjectTree();
        if (deferred) {
            tree.decide("child", "permission", CHILD, ObligationStatus.DEFERRED_TO_PARENT_PROJECT);
            tree.decide("child", "permission", SHARED, ObligationStatus.DEFERRED_TO_PARENT_PROJECT);
            tree.decide("grandchild", "attribution", DEEP, ObligationStatus.FULFILLED_AND_PARENT_MUST_ALSO_FULFILL);
        }
        try (var document = clearing(tree, recursive)) {
            assertThat(rows(document, OVERVIEW_HEADER).stream().map(List::getFirst).toList())
                    .as("3rd party component overview").containsExactlyInAnyOrderElementsOf(
                            recursive ? List.of(ROOT, SHARED, CHILD, DEEP) : List.of(ROOT, SHARED));
            assertDecisions(document, ROOT, true, true);
            assertDecisions(document, SHARED, true, true);
            assertDecisions(document, CHILD, false, false);
            assertDecisions(document, DEEP, false, false);
        }
    }

    @ParameterizedTest(name = "include subprojects: {0}, deselect root CLI: {1}")
    @CsvSource({ "false,false", "false,true", "true,false", "true,true" })
    @DisplayName("Product Clearing removes excluded obligations and retains decisions on unaffected releases")
    void shouldExportOnlyApplicableObligations_whenRootAndChildUsagesChange(boolean recursive, boolean deselectRoot)
            throws Exception {
        var tree = new ReportProjectTree();
        if (deselectRoot) {
            tree.deselectCli("root", ROOT);
            tree.excludeLicense("child", CHILD);
        } else {
            tree.excludeLicense("root", ROOT);
            tree.deselectCli("child", CHILD);
        }
        try (var document = clearing(tree, recursive)) {
            assertDecisions(document, ROOT, false, !deselectRoot);
            assertDecisions(document, SHARED, true, true);
            assertDecisions(document, CHILD, false, false);
            assertDecisions(document, DEEP, false, false);
        }
    }

    private static void assertDisclosure(String text, String release, boolean permission, boolean attribution) {
        for (String kind : List.of("Permission", "Attribution")) {
            for (String field : List.of("text", "notice")) {
                String marker = kind + " " + field + " for " + release + ".";
                if (kind.equals("Permission") ? permission : attribution) {
                    assertThat(text).as(marker).containsOnlyOnce(marker);
                } else {
                    assertThat(text).as(marker).doesNotContain(marker);
                }
            }
        }
    }

    private static void assertDecisions(XWPFDocument document, String release, boolean permission, boolean attribution) {
        var rows = rows(document, LINKED_OBLIGATIONS_HEADER);
        for (String kind : List.of("permission", "attribution")) {
            boolean main = kind.equals("permission");
            String topic = "Provide " + kind + " for " + release;
            String comment = "Reviewed " + kind + " for " + release;
            if (main ? permission : attribution) {
                assertThat(rows).filteredOn(row -> topic.equals(row.getFirst())).as(topic).singleElement().satisfies(row -> {
                    assertThat(row.get(1)).isEqualTo(main ? "MIT" : "Zlib");
                    assertThat(row.get(2)).isEqualTo(release + " (1.0)");
                    assertThat(row.get(3)).isEqualTo(main ? "Acknowledged or Fulfilled" : "Open");
                    assertThat(row.get(5)).isEqualTo(comment);
                });
            } else {
                assertThat(rows).as(topic).noneMatch(row -> topic.equals(row.getFirst()));
            }
        }
    }

    /** Filled rows of the tables headed by {@code header}; merged obligation text rows are left out. */
    private static List<List<String>> rows(XWPFDocument document, List<String> header) {
        return document.getTables().stream()
                .filter(table -> table.getRows().stream().findFirst().map(row -> cells(row).equals(header)).orElse(false))
                .flatMap(table -> table.getRows().stream().skip(1)).map(ProjectHierarchyReportTest::cells)
                .filter(row -> row.size() == header.size() && row.stream().anyMatch(cell -> !cell.isBlank())).toList();
    }

    private static List<String> cells(XWPFTableRow row) {
        return row.getTableCells().stream().map(XWPFTableCell::getText).map(String::trim).toList();
    }

    private static String disclosure(ReportProjectTree tree, String generator, boolean recursive) throws Exception {
        byte[] bytes = tree.download(generator, "DISCLOSURE", recursive);
        if (generator.equals("DocxGenerator")) {
            try (var doc = new XWPFDocument(new ByteArrayInputStream(bytes)); var extractor = new XWPFWordExtractor(doc)) {
                return extractor.getText();
            }
        }
        return new String(bytes, UTF_8);
    }

    private static XWPFDocument clearing(ReportProjectTree tree, boolean recursive) throws Exception {
        return new XWPFDocument(new ByteArrayInputStream(tree.download("DocxGenerator", "REPORT", recursive)));
    }
}
