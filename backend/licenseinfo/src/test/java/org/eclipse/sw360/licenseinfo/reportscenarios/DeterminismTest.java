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
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_B;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_X;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_Y;

import java.util.List;
import java.util.Set;

import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.DocxReport;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.HandlerAccess;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ParsedLicenses;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.Reports;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioFixtures;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioProjects;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.TextReport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Determinism and side effects")
class DeterminismTest {

    private ScenarioFixtures fixtures;

    @BeforeEach
    void setUp() {
        fixtures = new ScenarioFixtures();
    }

    private List<LicenseInfoParsingResult> mixedProject() {
        return List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A), fixtures.parse("mit-and-gpl-with-shared-mit-text.xml", R_B),
                fixtures.parse("mit-license-two-copyright-variants.xml", R_X));
    }

    @Nested
    @DisplayName("Same input, same output")
    class SameOutput {

        @Test
        @DisplayName("TXT and XHTML are identical for two renderings of equal input")
        void shouldRenderIdentically_whenInputIsEqual() {
            String text1 = Reports.text(ScenarioProjects.flat(), mixedProject()).raw();
            String text2 = Reports.text(ScenarioProjects.flat(), mixedProject()).raw();
            String xhtml1 = Reports.xhtml(ScenarioProjects.flat(), mixedProject()).raw();
            String xhtml2 = Reports.xhtml(ScenarioProjects.flat(), mixedProject()).raw();
            assertThat(text2).isEqualTo(text1);
            assertThat(xhtml2).isEqualTo(xhtml1);
        }

        @Test
        @DisplayName("DOCX text is identical for two renderings of equal input")
        void shouldRenderDocxIdentically_whenInputIsEqual() {
            List<String> docx1 = Reports.docx(ScenarioProjects.flat(), mixedProject()).paragraphs();
            List<String> docx2 = Reports.docx(ScenarioProjects.flat(), mixedProject()).paragraphs();
            assertThat(docx2).isEqualTo(docx1);
        }
    }

    @Nested
    @DisplayName("Reuse of parsed results")
    class ReusingParsedResults {

        @Test
        @DisplayName("Excluding a license does not change the original (cached) result")
        void shouldKeepOriginal_whenLicenseIsExcluded() {
            LicenseInfoParsingResult cached = fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A);
            LicenseInfoParsingResult before = cached.deepCopy();
            HandlerAccess.create().exclude(cached,
                    Set.of(ParsedLicenses.exclusionOf(ParsedLicenses.single(cached, "Apache-2.0"))));
            TextReport second = Reports.text(ScenarioProjects.flat(), List.of(cached));
            assertThat(cached).isEqualTo(before);
            assertThat(second.licenseTextNames()).contains("Apache-2.0");
        }

        @Test
        @DisplayName("Rendering the same collection twice gives the same TXT")
        void shouldRenderIdentically_whenSameCollectionIsRenderedTwice() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A),
                    fixtures.parse("mit-and-lgpl.xml", R_A));
            String first = Reports.text(ScenarioProjects.flat(), results).raw();
            String second = Reports.text(ScenarioProjects.flat(), results).raw();
            assertThat(second).isEqualTo(first);
        }

        @Test
        @DisplayName("Rendering two results of one release leaves the input objects unchanged")
        void shouldKeepInputUnchanged_whenReleaseHasTwoResults() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A),
                    fixtures.parse("mit-and-lgpl.xml", R_A));
            List<LicenseInfoParsingResult> before = Reports.copies(results);
            Reports.text(ScenarioProjects.flat(), results);
            assertThat(results).containsExactlyElementsOf(before);
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = { "TXT", "XHTML", "DOCX" })
        @DisplayName("Two unmodified parser results render together without losing license content")
        void shouldMergeRawParserResults_whenReleaseHasTwoClis(String format) {
            var results = List.of(
                    R_A.assignTo(fixtures.parseRaw("mit-and-apache-with-acknowledgements.xml")),
                    R_A.assignTo(fixtures.parseRaw("mit-and-lgpl.xml")));
            String report = switch (format) {
                case "TXT" -> Reports.text(ScenarioProjects.flat(), results).raw();
                case "XHTML" -> Reports.xhtml(ScenarioProjects.flat(), results).raw();
                case "DOCX" -> Reports.docx(ScenarioProjects.flat(), results).text();
                default -> throw new IllegalArgumentException(format);
            };
            assertThat(report).contains("TEXT-APACHE-2.0", "TEXT-LGPL-2.1", "ACK-MIT-A", "ACK-LGPL")
                    .doesNotContain("License information could not be generated");
        }
    }

    @Nested
    @DisplayName("Representative text after a normalised merge")
    class RepresentativeText {

        private List<LicenseInfoParsingResult> originalFirst() {
            return List.of(fixtures.parse("mit-license-copyright-holder-1-year-1.xml", R_X),
                    fixtures.parse("mit-license-copyright-holder-1-year-1-reformatted.xml", R_Y));
        }

        private List<LicenseInfoParsingResult> reformattedFirst() {
            return List.of(fixtures.parse("mit-license-copyright-holder-1-year-1-reformatted.xml", R_Y),
                    fixtures.parse("mit-license-copyright-holder-1-year-1.xml", R_X));
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = { "TXT", "XHTML", "DOCX" })
        @DisplayName("Reversing equivalent MIT variants does not change the printed text")
        void shouldPrintSameVariant_whenEquivalentTextsAreReversed(String format) {
            List<String> a = printedTexts(format, originalFirst());
            List<String> b = printedTexts(format, reformattedFirst());
            assertThat(a).hasSize(1);
            assertThat(b).isEqualTo(a);
        }

        @Test
        @DisplayName("All formats print the same representative variant")
        void shouldPrintSameVariant_inAllFormats() {
            String text = printedTexts("TXT", originalFirst()).getFirst();
            assertThat(printedTexts("XHTML", originalFirst()).getFirst().trim()).isEqualTo(text);
            assertThat(printedTexts("DOCX", originalFirst()).getFirst().trim()).isEqualTo(text);
        }

        private List<String> printedTexts(String format, List<LicenseInfoParsingResult> results) {
            return switch (format) {
                case "TXT" -> {
                    TextReport report = Reports.text(ScenarioProjects.flat(), results);
                    yield report.licenseTextHeadings().stream().map(h -> report.licenseTextOf(h.refId())).toList();
                }
                case "XHTML" -> Reports.xhtml(ScenarioProjects.flat(), results).licenseTexts();
                case "DOCX" -> Reports.docx(ScenarioProjects.flat(), results).licenseTexts().stream()
                        .map(DocxReport.LicenseText::body).toList();
                default -> throw new IllegalArgumentException(format);
            };
        }
    }
}
