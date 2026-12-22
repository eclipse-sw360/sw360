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
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_X;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.Reports;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ParsedLicenses;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioFixtures;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioProjects;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.TextReport;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.XhtmlReport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Acknowledgements")
class AcknowledgementTest {

    private ScenarioFixtures fixtures;

    @BeforeEach
    void setUp() {
        fixtures = new ScenarioFixtures();
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "TXT", "XHTML", "DOCX" })
    @DisplayName("Whitespace-only notices do not create an acknowledgement section")
    void shouldOmitAcknowledgements_whenNoticesAreBlank(String format) {
        var result = fixtures.parse("mit-license-copyright-holder-1-year-1.xml", R_A);
        ParsedLicenses.single(result, "MIT").setAcknowledgements(" \t\n ");
        switch (format) {
            case "TXT" -> assertThat(Reports.text(ScenarioProjects.flat(), List.of(result))
                    .acknowledgementsBlockOf(R_A.longName())).isNull();
            case "XHTML" -> assertThat(Reports.xhtml(ScenarioProjects.flat(), List.of(result))
                    .acknowledgementsOf(R_A.longName())).isNull();
            case "DOCX" -> assertThat(Reports.docx(ScenarioProjects.flat(), List.of(result))
                    .detailsTextOf(R_A.longName())).doesNotContain("Acknowledgements");
            default -> throw new IllegalArgumentException(format);
        }
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "TXT", "XHTML", "DOCX" })
    @DisplayName("Multiline notices preserve their content and stay with their release")
    void shouldPreserveNotice_whenItContainsLineBreaksAndMarkupCharacters(String format) {
        var first = fixtures.parse("mit-license-copyright-holder-1-year-1.xml", R_A);
        var second = fixtures.parse("mit-license-copyright-holder-2-year-2.xml", R_B);
        String notice = "NOTICE-FIRST: thanks to A & B\nSecond line <notice> \"quoted\"";
        ParsedLicenses.single(first, "MIT").setAcknowledgements(notice);
        ParsedLicenses.single(second, "MIT").setAcknowledgements("NOTICE-SECOND");
        String firstDetails;
        String secondDetails;
        switch (format) {
            case "TXT" -> {
                var report = Reports.text(ScenarioProjects.flat(), List.of(first, second));
                firstDetails = report.acknowledgementsBlockOf(R_A.longName());
                secondDetails = report.acknowledgementsBlockOf(R_B.longName());
            }
            case "XHTML" -> {
                var report = Reports.xhtml(ScenarioProjects.flat(), List.of(first, second));
                firstDetails = report.acknowledgementsOf(R_A.longName());
                secondDetails = report.acknowledgementsOf(R_B.longName());
            }
            case "DOCX" -> {
                var report = Reports.docx(ScenarioProjects.flat(), List.of(first, second));
                firstDetails = report.detailsTextOf(R_A.longName());
                secondDetails = report.detailsTextOf(R_B.longName());
            }
            default -> throw new IllegalArgumentException(format);
        }
        assertThat(firstDetails).contains("NOTICE-FIRST: thanks to A & B", "Second line <notice> \"quoted\"")
                .doesNotContain("NOTICE-SECOND");
        assertThat(firstDetails).containsPattern("A & B\\R\\s*Second line");
        assertThat(secondDetails).contains("NOTICE-SECOND").doesNotContain("NOTICE-FIRST", "Second line");
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "TXT", "XHTML", "DOCX" })
    @DisplayName("The same notice under two licenses retains both license associations")
    void shouldRetainBothLicenseNames_whenTwoLicensesShareANotice(String format) {
        var result = fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A);
        result.getLicenseInfo().getLicenseNamesWithTexts().forEach(license -> license.setAcknowledgements("SHARED-NOTICE"));
        String details = switch (format) {
            case "TXT" -> Reports.text(ScenarioProjects.flat(), List.of(result)).acknowledgementsBlockOf(R_A.longName());
            case "XHTML" -> Reports.xhtml(ScenarioProjects.flat(), List.of(result)).acknowledgementsOf(R_A.longName());
            case "DOCX" -> Reports.docx(ScenarioProjects.flat(), List.of(result)).detailsTextOf(R_A.longName());
            default -> throw new IllegalArgumentException(format);
        };
        assertThat(details).containsPattern("MIT\\s+SHARED-NOTICE")
                .containsPattern("Apache-2\\.0\\s+SHARED-NOTICE");
    }

    @Nested
    @DisplayName("Acknowledgements within a release")
    class ReleaseAcknowledgements {

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = { "TXT", "XHTML", "DOCX" })
        @DisplayName("One license keeps each distinct acknowledgement, even a one-word change")
        void shouldKeepDistinctNoticesOnce_whenOneLicenseHasSeveralNotices(String format) {
            var result = fixtures.parse("mit-license-copyright-holder-1-year-1.xml", R_A);
            var license = ParsedLicenses.single(result, "MIT");
            String first = "This product includes the parser.";
            String second = "This product includes the renderer.";
            String third = "Development was supported by the foundation.";
            result.getLicenseInfo().setLicenseNamesWithTexts(Set.of(
                    license.deepCopy().setAcknowledgements(first),
                    license.deepCopy().setAcknowledgements(first).setSourceFiles(Set.of("another.c")),
                    license.deepCopy().setAcknowledgements(second),
                    license.deepCopy().setAcknowledgements(third)));
            var project = ScenarioProjects.flat();
            var results = List.of(result);
            String notices = switch (format) {
                case "TXT" -> Reports.text(project, results).acknowledgementsBlockOf(R_A.longName());
                case "XHTML" -> Reports.xhtml(project, results).acknowledgementsOf(R_A.longName());
                case "DOCX" -> Reports.docx(project, results).detailsTextOf(R_A.longName());
                default -> throw new IllegalArgumentException(format);
            };
            assertThat(notices).contains("MIT").containsOnlyOnce(first).containsOnlyOnce(second).containsOnlyOnce(third);
        }

        @Test
        @DisplayName("TXT lists each acknowledgement under its license name")
        void shouldListAcksUnderLicenseName_whenRenderingText() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A));
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            assertThat(report.acknowledgementsBlockOf(R_A.longName()))
                    .contains("MIT\n    ACK-MIT-A: This product includes software from Copyright Holder 1.")
                    .contains("Apache-2.0\n    ACK-APACHE-A");
        }

        @Test
        @DisplayName("XHTML and DOCX include both release acknowledgements")
        void shouldContainAcks_whenRenderingXhtmlAndDocx() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A));
            XhtmlReport xhtml = Reports.xhtml(ScenarioProjects.flat(), Reports.copies(results));
            String docx = Reports.docx(ScenarioProjects.flat(), Reports.copies(results)).text();
            assertThat(xhtml.acknowledgementsOf(R_A.longName())).contains("ACK-MIT-A", "ACK-APACHE-A");
            assertThat(docx).contains("ACK-MIT-A", "ACK-APACHE-A");
        }

        @Test
        @DisplayName("TXT omits the acknowledgement section when there are no notices")
        void shouldOmitAckBlock_whenReleaseHasNoAcks() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("mit-and-gpl-with-shared-mit-text.xml", R_B));
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            assertThat(report.acknowledgementsBlockOf(R_B.longName())).isNull();
        }
    }

    @Nested
    @DisplayName("Shared acknowledgements")
    class SharedAck {

        @Test
        @DisplayName("TXT prints a shared acknowledgement once per release")
        void shouldPrintAckPerRelease_whenTwoReleasesShareAck() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("shared-acknowledgement-first-release.xml", R_A),
                    fixtures.parse("shared-acknowledgement-second-release.xml", R_B));
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            assertThat(report.occurrences("ACK-SHARED")).isEqualTo(2);
            assertThat(report.acknowledgementsBlockOf(R_A.longName())).contains("ACK-SHARED");
            assertThat(report.acknowledgementsBlockOf(R_B.longName())).contains("ACK-SHARED");
        }
    }

    @Nested
    @DisplayName("License names, versions and missing text")
    class Grouping {

        @Test
        @DisplayName("TXT uses the same heading spelling for both 'mit' and 'MIT' acknowledgements")
        void shouldRepeatSameHeadingForBothNotices_whenLicenseNamesDifferOnlyInCase() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("acknowledgements-for-mixed-case-mit.xml", R_A));
            String block = Reports.text(ScenarioProjects.flat(), results).acknowledgementsBlockOf(R_A.longName());
            List<String> headings = block.lines().map(String::trim).filter(l -> l.equalsIgnoreCase("mit")).toList();
            assertThat(headings).hasSize(2);
            String heading = headings.getFirst();
            assertThat(block).contains(heading + "\n    ACK-LOWER", heading + "\n    ACK-UPPER");
        }

        @Test
        @DisplayName("Hiding release versions keeps both versions' acknowledgements")
        void shouldKeepAcksOfBothVersions_whenReleaseVersionIsExcluded() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A),
                    fixtures.parse("mit-and-lgpl.xml", R_A2));
            TextReport report = Reports.text(ScenarioProjects.flat(), results, Map.of(), true);
            assertThat(report.acknowledgementsBlockOf("Acme Comp-A")).contains("ACK-MIT-A", "ACK-APACHE-A",
                    "ACK-LGPL");
            assertThat(report.occurrences("ACK-MIT-A")).isEqualTo(1);
        }

        @Test
        @DisplayName("All formats keep acknowledgements for licenses without text")
        void shouldPrintAcks_whenLicensesHaveNoText() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("acknowledgements-without-license-text.xml", R_X));
            TextReport text = Reports.text(ScenarioProjects.flat(), Reports.copies(results));
            XhtmlReport xhtml = Reports.xhtml(ScenarioProjects.flat(), Reports.copies(results));
            String docx = Reports.docx(ScenarioProjects.flat(), Reports.copies(results)).text();
            assertThat(text.acknowledgementsBlockOf(R_X.longName())).contains("ACK-ONLY-APACHE", "ACK-ONLY-BSD");
            assertThat(xhtml.acknowledgementsOf(R_X.longName())).contains("ACK-ONLY-APACHE", "ACK-ONLY-BSD");
            assertThat(docx).contains("ACK-ONLY-APACHE", "ACK-ONLY-BSD");
        }
    }
}
