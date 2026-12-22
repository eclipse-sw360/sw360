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
package org.eclipse.sw360.licenseinfo.reportscenarios;

import static org.assertj.core.api.Assertions.assertThat;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_A;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_A2;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_B;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_DUP;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_X;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_Y;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.mit;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.DocxReport;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.Reports;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioFixtures;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioProjects;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.TextReport;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.TextReport.LicenseHeading;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.XhtmlReport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Duplicate releases and duplicate licenses")
class CrossReleaseDeduplicationTest {

    private ScenarioFixtures fixtures;

    @BeforeEach
    void setUp() {
        fixtures = new ScenarioFixtures();
    }

    private List<LicenseInfoParsingResult> flatProject() {
        return List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A), fixtures.parse("mit-and-gpl-with-shared-mit-text.xml", R_B));
    }

    @Nested
    @DisplayName("Same release several times")
    class SameReleaseSeveralTimes {

        @Test
        @DisplayName("TXT lists licenses, texts and acknowledgements once for a repeated release")
        void shouldPrintLicensesOnce_whenSameReleaseOccursThreeTimes() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A),
                    fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A), fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A));
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            assertThat(report.occurrences("Licenses for " + R_A.longName())).isEqualTo(1);
            assertThat(report.licenseEntriesOf(R_A.longName())).extracting(LicenseHeading::name)
                    .containsExactlyInAnyOrder("Apache-2.0", "MIT");
            assertThat(report.licenseTextNames()).containsExactlyInAnyOrder("Apache-2.0", "MIT");
            assertThat(report.occurrences("ACK-MIT-A")).isEqualTo(1);
            assertThat(report.occurrences("ACK-APACHE-A")).isEqualTo(1);
        }

        @Test
        @DisplayName("XHTML lists a repeated release once without duplicating texts or notices")
        void shouldPrintLicensesOnce_whenSameReleaseOccursThreeTimesInXhtml() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A),
                    fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A), fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A));
            XhtmlReport report = Reports.xhtml(ScenarioProjects.flat(), results);
            assertThat(report.releaseTitles()).containsExactly(R_A.longName());
            assertThat(report.licenseTextHeadings()).hasSize(2);
            assertThat(report.licenseEntriesOf(R_A.longName())).hasSize(2);
            assertThat(String.join("\n", report.acknowledgements())).containsOnlyOnce("ACK-MIT-A");
        }

        @Test
        @DisplayName("DOCX prints notices once when the same release occurs three times")
        void shouldPrintNoticesOnce_whenSameReleaseOccursThreeTimesInDocx() {
            var results = IntStream.range(0, 3)
                    .mapToObj(i -> fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A)).toList();
            var report = Reports.docx(ScenarioProjects.flat(), results);
            assertThat(report.licenseTexts()).hasSize(2);
            assertThat(report.text()).containsOnlyOnce("ACK-MIT-A").containsOnlyOnce("ACK-APACHE-A");
        }

        @Test
        void shouldKeepNoticesFromBothClis_whenOneReleaseOccursTwiceInDocx() {
            var results = List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A),
                    fixtures.parse("mit-and-lgpl.xml", R_A));
            var report = Reports.docx(ScenarioProjects.flat(), results);
            assertThat(report.detailsTextOf(R_A.longName())).containsOnlyOnce("ACK-MIT-A")
                    .containsOnlyOnce("ACK-APACHE-A").containsOnlyOnce("ACK-LGPL");
        }
    }

    @Nested
    @DisplayName("Same component, different versions")
    class SameComponentDifferentVersions {

        @Test
        @DisplayName("With versions both releases are listed separately")
        void shouldListBothVersions_whenVersionIsIncluded() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A),
                    fixtures.parse("mit-and-lgpl.xml", R_A2));
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            assertThat(report.licenseEntriesOf(R_A.longName())).extracting(LicenseHeading::name)
                    .containsExactlyInAnyOrder("Apache-2.0", "MIT");
            assertThat(report.licenseEntriesOf(R_A2.longName())).extracting(LicenseHeading::name)
                    .containsExactlyInAnyOrder("LGPL-2.1", "MIT");
        }

        @Test
        @DisplayName("Hiding versions groups both releases under one component")
        void shouldMergeVersions_whenReleaseVersionIsExcluded() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A),
                    fixtures.parse("mit-and-lgpl.xml", R_A2));
            TextReport report = Reports.text(ScenarioProjects.flat(), results, Map.of(), true);
            assertThat(report.raw()).doesNotContain(R_A.longName(), R_A2.longName());
            assertThat(report.occurrences("Licenses for Acme Comp-A\n")).isEqualTo(1);
            assertThat(report.licenseEntriesOf("Acme Comp-A")).extracting(LicenseHeading::name)
                    .contains("Apache-2.0", "LGPL-2.1", "MIT");
            assertThat(report.copyrightsBlockOf("Acme Comp-A")).contains("Copyright (c) 2020 Copyright Holder 1",
                    "Copyright (c) 2018 Alt Author");
        }
    }

    @Nested
    @DisplayName("Same license in different releases")
    class SameLicenseDifferentReleases {

        @Test
        @DisplayName("TXT has exactly 3 license texts and both releases reference the same MIT id")
        void shouldPrintSharedLicenseOnce_whenTwoReleasesShareText() {
            List<LicenseInfoParsingResult> results = flatProject();
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            assertThat(report.licenseTextNames()).containsExactlyInAnyOrder("MIT", "Apache-2.0", "GPL-2.0");
            assertThat(refIdOf(report.licenseEntriesOf(R_A.longName()), "MIT"))
                    .isEqualTo(refIdOf(report.licenseEntriesOf(R_B.longName()), "MIT"));
        }

        @Test
        @DisplayName("XHTML has exactly 3 license texts and both releases link to the same MIT item")
        void shouldLinkSharedLicenseOnce_whenRenderingXhtml() {
            List<LicenseInfoParsingResult> results = flatProject();
            XhtmlReport report = Reports.xhtml(ScenarioProjects.flat(), results);
            assertThat(report.licenseTextHeadings()).hasSize(3);
            String mitA = report.licenseEntriesOf(R_A.longName()).stream().filter(e -> e.startsWith("MIT")).findFirst()
                    .orElseThrow();
            assertThat(report.licenseEntriesOf(R_B.longName())).contains(mitA);
        }

        @Test
        @DisplayName("DOCX prints the shared MIT text once")
        void shouldPrintSharedTextOnce_whenRenderingDocx() {
            List<LicenseInfoParsingResult> results = flatProject();
            DocxReport report = Reports.docx(ScenarioProjects.flat(), results);
            assertThat(occurrences(report.licenseTextSection(), "Copyright (c) 2020 Copyright Holder 1")).isEqualTo(1);
            assertThat(report.licenseTexts()).extracting(DocxReport.LicenseText::name)
                    .containsExactlyInAnyOrder("MIT", "Apache-2.0", "GPL-2.0");
            var mit = report.licenseTexts().stream().filter(text -> "MIT".equals(text.name())).findFirst().orElseThrow();
            var mitLink = new DocxReport.Link(mit.bookmark(), "MIT(" + mit.reference() + ")");
            assertThat(report.licenseLinksOf(R_A.longName())).containsOnlyOnce(mitLink);
            assertThat(report.licenseLinksOf(R_B.longName())).containsOnlyOnce(mitLink);
        }
    }

    @Nested
    @DisplayName("Duplicates within and across CLIs")
    class NameAndCaseDuplicates {

        @Test
        @DisplayName("The identical license listed twice in one CLI is shown once")
        void shouldShowOnce_whenSameLicenseIsListedTwiceInOneCli() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("duplicate-mit-license.xml", R_A));
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            assertThat(report.licenseEntriesOf(R_A.longName())).hasSize(1);
            assertThat(report.licenseTextHeadings()).hasSize(1);
            assertThat(report.occurrences("ACK-TWICE")).isEqualTo(1);
        }

        @Test
        @DisplayName("'MIT', 'MIT ' and 'mit' with identical text yield 3 text entries")
        void shouldKeepNameVariantsApart_whenNamesDifferInCaseOrWhitespace() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A),
                    fixtures.parse("mit-name-case-and-trailing-space.xml", R_Y));
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            assertThat(occurrences(report.licenseTextSection(), "Copyright (c) 2020 Copyright Holder 1")).isEqualTo(3);
            assertThat(report.licenseEntriesOf(R_Y.longName())).extracting(LicenseHeading::refId)
                    .doesNotContain(refIdOf(report.licenseEntriesOf(R_A.longName()), "MIT"));
        }
    }

    @Nested
    @DisplayName("Reference-ID integrity")
    class ReferenceIdIntegrity {

        private List<LicenseInfoParsingResult> mixedProject() {
            return List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A), fixtures.parse("mit-and-gpl-with-shared-mit-text.xml", R_B),
                    fixtures.parse("mit-license-copyright-holder-2-year-2.xml", mit(2)), fixtures.parse("mit-license-copyright-holder-3-year-3.xml", mit(3)),
                    fixtures.parse("mit-license-two-copyright-variants.xml", R_X));
        }

        @Test
        @DisplayName("DOCX license links resolve to unique bookmarks with matching names")
        void shouldResolveEveryLicenseLink_whenRenderingDocx() {
            var report = Reports.docx(ScenarioProjects.flat(), mixedProject());
            var texts = report.licenseTexts();
            assertThat(texts).isNotEmpty();
            assertThat(texts).extracting(text -> text.reference())
                    .containsExactlyElementsOf(IntStream.rangeClosed(1, texts.size()).boxed().toList());
            assertThat(texts).extracting(text -> text.bookmark()).doesNotHaveDuplicates();
            var links = report.releaseTitles().stream().flatMap(title -> report.licenseLinksOf(title).stream()).toList();
            assertThat(links).isNotEmpty().allSatisfy(link ->
                    assertThat(texts).filteredOn(text -> text.bookmark().equals(link.target())).singleElement()
                            .satisfies(text -> assertThat(link.text()).isEqualTo(text.name() + "(" + text.reference() + ")")));
            assertThat(links.stream().map(link -> link.target()).collect(Collectors.toSet()))
                    .containsExactlyInAnyOrderElementsOf(texts.stream().map(text -> text.bookmark()).toList());
        }

        @Test
        @DisplayName("TXT entries resolve to matching, consecutively numbered text headings")
        void shouldHaveConsistentReferenceIds_whenRenderingText() {
            List<LicenseInfoParsingResult> results = mixedProject();
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            List<LicenseHeading> headings = report.licenseTextHeadings();
            assertThat(headings).extracting(LicenseHeading::refId)
                    .containsExactlyElementsOf(IntStream.rangeClosed(1, headings.size()).boxed().toList());
            Map<Integer, String> nameById = headings.stream()
                    .collect(Collectors.toMap(LicenseHeading::refId, LicenseHeading::name));
            List<LicenseHeading> entries = results.stream()
                    .map(r -> r.getVendor() + " " + r.getName() + " " + r.getVersion())
                    .distinct()
                    .flatMap(longName -> report.licenseEntriesOf(longName).stream())
                    .toList();
            assertThat(entries).isNotEmpty().allSatisfy(e -> assertThat(nameById).containsEntry(e.refId(), e.name()));
            Set<Integer> referenced = entries.stream().map(LicenseHeading::refId).collect(Collectors.toSet());
            assertThat(referenced).isEqualTo(nameById.keySet());
        }

        @Test
        @DisplayName("XHTML reference targets match the set of license texts")
        void shouldHaveConsistentAnchors_whenRenderingXhtml() {
            List<LicenseInfoParsingResult> results = mixedProject();
            XhtmlReport report = Reports.xhtml(ScenarioProjects.flat(), results);
            Set<String> targets = report.licenseEntryLinks().stream().map(h -> h.substring(1))
                    .collect(Collectors.toSet());
            assertThat(targets).isEqualTo(Set.copyOf(report.licenseTextItemIds()));
        }
    }

    @Nested
    @DisplayName("Duplicate release records")
    class DuplicateReleaseRecords {

        @Test
        @DisplayName("Two release records with the same long name merge into one entry")
        void shouldMergeRecords_whenTwoReleasesShareLongName() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("mit-and-gpl-with-shared-mit-text.xml", R_B),
                    fixtures.parse("mit-and-lgpl.xml", R_DUP));
            TextReport text = Reports.text(ScenarioProjects.flat(), Reports.copies(results));
            XhtmlReport xhtml = Reports.xhtml(ScenarioProjects.flat(), Reports.copies(results));
            assertThat(text.occurrences("Licenses for " + R_B.longName())).isEqualTo(1);
            assertThat(text.licenseEntriesOf(R_B.longName())).extracting(LicenseHeading::name)
                    .contains("GPL-2.0", "LGPL-2.1");
            assertThat(xhtml.releaseTitles()).containsExactly(R_B.longName());
        }
    }

    private static int refIdOf(List<LicenseHeading> entries, String name) {
        return entries.stream().filter(e -> e.name().equals(name)).findFirst().orElseThrow().refId();
    }

    static int occurrences(String haystack, String needle) {
        int count = 0;
        for (int i = haystack.indexOf(needle); i >= 0; i = haystack.indexOf(needle, i + needle.length())) {
            count++;
        }
        return count;
    }
}
