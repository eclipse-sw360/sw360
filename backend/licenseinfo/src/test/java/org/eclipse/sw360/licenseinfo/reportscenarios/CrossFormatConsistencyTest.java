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
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_C;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_X;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.mit;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.Reports;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioFixtures;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioProjects;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.TextReport;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.XhtmlReport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Cross-format consistency")
class CrossFormatConsistencyTest {

    private static final Pattern TXT_RELEASE = Pattern.compile("(?m)^Licenses for (.+)$");

    private ScenarioFixtures fixtures;

    @BeforeEach
    void setUp() {
        fixtures = new ScenarioFixtures();
    }

    private List<LicenseInfoParsingResult> mixedProject() {
        return List.of(fixtures.parse("mit-and-gpl-with-shared-mit-text.xml", R_B), fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A),
                fixtures.parse("mit-license-copyright-holder-2-year-2.xml", mit(2)), fixtures.parse("copyright-without-licenses.xml", R_C),
                fixtures.parse("mit-license-two-copyright-variants.xml", R_X));
    }

    private static List<String> textReleaseOrder(TextReport report) {
        Matcher matcher = TXT_RELEASE.matcher(report.raw());
        return matcher.results().map(m -> m.group(1).trim()).toList();
    }

    private record LicenseContent(String name, String body) {}

    @Test
    @DisplayName("Every format links each release to its complete license bodies")
    void shouldPreserveReleaseToTextMapping_whenRenderingEveryFormat() {
        var results = mixedProject();
        var project = ScenarioProjects.flat();
        var text = Reports.text(project, Reports.copies(results));
        var xhtml = Reports.xhtml(project, Reports.copies(results));
        var docx = Reports.docx(project, Reports.copies(results));
        assertThat(docx.releaseTitles()).containsExactlyElementsOf(textReleaseOrder(text));
        for (var result : results) {
            String title = Stream.of(result.getVendor(), result.getName(), result.getVersion())
                    .filter(Objects::nonNull).filter(part -> !part.isBlank()).collect(java.util.stream.Collectors.joining(" "));
            var expected = result.getLicenseInfo().getLicenseNamesWithTexts().stream()
                    .map(license -> new LicenseContent(license.getLicenseName(), license.getLicenseText().trim())).toList();
            assertThat(text.licenseEntriesOf(title).stream()
                    .map(entry -> new LicenseContent(entry.name(), text.licenseTextOf(entry.refId()))).toList())
                    .containsExactlyInAnyOrderElementsOf(expected);
            assertThat(xhtml.licenseEntriesOf(title).stream().map(entry -> {
                int startReference = entry.lastIndexOf(" (");
                int reference = Integer.parseInt(entry.substring(startReference + 2, entry.length() - 1));
                return new LicenseContent(entry.substring(0, startReference), xhtml.licenseTextOf(reference));
            }).toList()).containsExactlyInAnyOrderElementsOf(expected);
            assertThat(docx.licenseLinksOf(title).stream().map(link -> {
                var target = docx.licenseTexts().stream().filter(body -> body.bookmark().equals(link.target()))
                        .findFirst().orElseThrow();
                return new LicenseContent(target.name(), target.body());
            }).toList()).containsExactlyInAnyOrderElementsOf(expected);
        }
    }

    @Nested
    @DisplayName("TXT and XHTML")
    class TextAndXhtml {

        @Test
        @DisplayName("TXT and XHTML have the same license-text headings")
        void shouldHaveSameLicenseTexts_whenRenderingTextAndXhtml() {
            List<LicenseInfoParsingResult> results = mixedProject();
            TextReport text = Reports.text(ScenarioProjects.flat(), Reports.copies(results));
            XhtmlReport xhtml = Reports.xhtml(ScenarioProjects.flat(), Reports.copies(results));
            assertThat(xhtml.licenseTextHeadings()).containsExactlyElementsOf(text.licenseTextHeadings().stream()
                    .map(h -> h.refId() + ": " + h.name()).toList());
        }

        @Test
        @DisplayName("TXT and XHTML list the same releases in the same order")
        void shouldListSameReleasesInSameOrder_whenRenderingTextAndXhtml() {
            List<LicenseInfoParsingResult> results = mixedProject();
            TextReport text = Reports.text(ScenarioProjects.flat(), Reports.copies(results));
            XhtmlReport xhtml = Reports.xhtml(ScenarioProjects.flat(), Reports.copies(results));
            assertThat(xhtml.releaseTitles()).hasSize(5).containsExactlyElementsOf(textReleaseOrder(text));
        }

        @Test
        @DisplayName("TXT and XHTML list the same components when versions are hidden")
        void shouldListSameReleases_whenReleaseVersionIsExcluded() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A),
                    fixtures.parse("mit-and-lgpl.xml", R_A2), fixtures.parse("mit-and-gpl-with-shared-mit-text.xml", R_B));
            TextReport text = Reports.text(ScenarioProjects.flat(), Reports.copies(results), Map.of(), true);
            XhtmlReport xhtml = Reports.xhtml(ScenarioProjects.flat(), Reports.copies(results), Map.of(), true);
            assertThat(textReleaseOrder(text)).containsExactly("Acme Comp-A", "Acme Comp-B");
            assertThat(xhtml.releaseTitles()).containsExactlyElementsOf(textReleaseOrder(text));
        }
    }

    @Nested
    @DisplayName("Failed CLIs")
    class FailedClis {

        private List<LicenseInfoParsingResult> failedOnly() {
            return List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A), fixtures.parse("unclosed-license-content.xml", R_X));
        }

        @Test
        @DisplayName("A release with only a failed CLI is missing in TXT/XHTML but shown in DOCX")
        void shouldListReleaseOnlyInDocx_whenItsOnlyCliFails() {
            List<LicenseInfoParsingResult> results = failedOnly();
            TextReport text = Reports.text(ScenarioProjects.flat(), Reports.copies(results));
            XhtmlReport xhtml = Reports.xhtml(ScenarioProjects.flat(), Reports.copies(results));
            String docx = Reports.docx(ScenarioProjects.flat(), Reports.copies(results)).text();
            assertThat(text.raw()).doesNotContain("Comp-X");
            assertThat(xhtml.releaseTitles()).doesNotContain(R_X.longName());
            assertThat(docx).contains("Comp-X");
        }

        @Test
        @Disabled("Only DOCX lists a release when its only CLI fails to parse. The rule across formats is undecided.")
        @DisplayName("Every format reports the release whose only CLI failed")
        void shouldReportFailedReleaseInEveryFormat_whenOnlyCliFailed() {
            List<LicenseInfoParsingResult> results = failedOnly();
            TextReport text = Reports.text(ScenarioProjects.flat(), Reports.copies(results));
            XhtmlReport xhtml = Reports.xhtml(ScenarioProjects.flat(), Reports.copies(results));
            String docx = Reports.docx(ScenarioProjects.flat(), Reports.copies(results)).text();
            assertThat(text.raw()).contains("Comp-X");
            assertThat(xhtml.raw()).contains("Comp-X");
            assertThat(docx).contains("Comp-X");
        }
    }

    @Nested
    @DisplayName("Title")
    class Title {

        @Test
        @DisplayName("TXT separates project name and version with a space; DOCX uses a hyphen")
        void shouldUseFormatSpecificTitle_whenRenderingTextAndDocx() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A));
            TextReport text = Reports.text(ScenarioProjects.flat(), Reports.copies(results));
            XhtmlReport xhtml = Reports.xhtml(ScenarioProjects.flat(), Reports.copies(results));
            String docx = Reports.docx(ScenarioProjects.flat(), Reports.copies(results)).text();
            assertThat(text.raw()).startsWith("P-FLAT 1.0");
            assertThat(xhtml.raw()).contains("P-FLAT");
            assertThat(docx).contains("\u201cP-FLAT - 1.0\u201d");
        }
    }
}
