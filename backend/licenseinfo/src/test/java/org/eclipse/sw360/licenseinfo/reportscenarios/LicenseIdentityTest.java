/*
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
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

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseNameWithText;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ParsedLicenses;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.Reports;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioFixtures;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioProjects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("License identity across disclosure formats")
class LicenseIdentityTest {

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "TXT", "XHTML", "DOCX" })
    @DisplayName("Different license names sharing a body keep distinct, correctly named references")
    void shouldKeepBothReferences_whenDifferentNamesShareOneBody(String format) {
        var fixtures = new ScenarioFixtures();
        var first = fixtures.parse("mit-license-copyright-holder-1-year-1.xml", R_A);
        var second = fixtures.parse("mit-license-copyright-holder-1-year-1.xml", R_B);
        String otherName = "Example permission license";
        var original = ParsedLicenses.single(second, "MIT");
        second.getLicenseInfo().setLicenseNamesWithTexts(Set.of(original.deepCopy().setLicenseName(otherName)));
        var releases = List.of(first, second);
        var project = ScenarioProjects.flat();
        String body = original.getLicenseText().trim();
        switch (format) {
            case "TXT" -> {
                var report = Reports.text(project, releases);
                assertThat(report.licenseTextNames()).containsExactlyInAnyOrder("MIT", otherName);
                for (var entry : Map.of(R_A, "MIT", R_B, otherName).entrySet()) {
                    var target = report.licenseEntriesOf(entry.getKey().longName());
                    assertThat(target).singleElement().satisfies(link -> {
                        assertThat(link.name()).isEqualTo(entry.getValue());
                        assertThat(report.licenseTextHeadings()).contains(link);
                        assertThat(report.licenseTextOf(link.refId())).isEqualTo(body);
                    });
                }
            }
            case "XHTML" -> {
                var report = Reports.xhtml(project, releases);
                assertThat(report.licenseTexts()).containsExactly(body, body);
                for (var entry : Map.of(R_A, "MIT", R_B, otherName).entrySet()) {
                    String selector = "//x:li[@title='" + entry.getKey().longName()
                            + "']//x:li[@class='licenseEntry']/x:a";
                    var links = report.nodes(selector);
                    assertThat(links).singleElement().satisfies(link -> {
                        String target = link.valueOf("@href").substring("#licenseTextItem".length());
                        assertThat(link.getStringValue()).isEqualTo(entry.getValue() + " (" + target + ")");
                        assertThat(report.licenseTextHeadings()).contains(target + ": " + entry.getValue());
                        assertThat(report.licenseTextOf(Integer.parseInt(target))).isEqualTo(body);
                    });
                }
            }
            case "DOCX" -> {
                var report = Reports.docx(project, releases);
                assertThat(report.licenseTexts()).hasSize(2);
                for (var entry : Map.of(R_A, "MIT", R_B, otherName).entrySet()) {
                    assertThat(report.licenseLinksOf(entry.getKey().longName())).singleElement().satisfies(link ->
                            assertThat(report.licenseTexts()).filteredOn(t -> t.bookmark().equals(link.target()))
                                    .singleElement().satisfies(t -> {
                                        assertThat(t.name()).isEqualTo(entry.getValue());
                                        assertThat(t.body()).isEqualTo(body);
                                    }));
                }
            }
            default -> throw new IllegalArgumentException(format);
        }
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "source files", "acknowledgements", "license type", "SPDX identifier" })
    @DisplayName("DOCX shares identical license text despite different metadata")
    void shouldShareOneText_whenOnlyMetadataDiffers(String difference) {
        ScenarioFixtures fixtures = new ScenarioFixtures();
        LicenseInfoParsingResult first = fixtures.parse("mit-license-copyright-holder-1-year-1.xml", R_A);
        LicenseInfoParsingResult second = fixtures.parse("mit-license-copyright-holder-1-year-1.xml", R_B);
        LicenseNameWithText license = ParsedLicenses.single(second, "MIT");
        switch (difference) {
            case "source files" -> license.setSourceFiles(Set.of("different-source.c"));
            case "acknowledgements" -> license.setAcknowledgements("A separate notice for the second release");
            case "license type" -> license.setType("other");
            case "SPDX identifier" -> license.setLicenseSpdxId("SPDX identifier unknown");
            default -> throw new IllegalArgumentException(difference);
        }
        var report = Reports.docx(ScenarioProjects.flat(), List.of(first, second));

        assertThat(report.licenseTexts()).hasSize(1);
        assertThat(report.licenseLinksOf(R_A.longName())).singleElement()
                .satisfies(link -> assertThat(link.target()).isEqualTo(report.licenseTexts().getFirst().bookmark()));
        assertThat(report.licenseLinksOf(R_B.longName())).isEqualTo(report.licenseLinksOf(R_A.longName()));
        if (difference.equals("acknowledgements")) {
            assertThat(report.detailsTextOf(R_A.longName())).doesNotContain(license.getAcknowledgements());
            assertThat(report.detailsTextOf(R_B.longName())).contains(license.getAcknowledgements());
        }
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "TXT", "XHTML", "DOCX" })
    @DisplayName("A release lists identical license text once despite different source files")
    void shouldListLicenseOnce_whenTwoRecordsDifferOnlyInSourceFiles(String format) {
        var result = new ScenarioFixtures().parse("mit-license-copyright-holder-1-year-1.xml", R_A);
        LicenseNameWithText duplicate = ParsedLicenses.single(result, "MIT").deepCopy()
                .setSourceFiles(Set.of("second-file.c"));
        result.getLicenseInfo().addToLicenseNamesWithTexts(duplicate);
        var project = ScenarioProjects.flat();
        switch (format) {
            case "TXT" -> {
                var report = Reports.text(project, List.of(result));
                assertThat(report.licenseEntriesOf(R_A.longName())).hasSize(1);
                assertThat(report.licenseTextHeadings()).hasSize(1);
            }
            case "XHTML" -> {
                var report = Reports.xhtml(project, List.of(result));
                assertThat(report.licenseEntriesOf(R_A.longName())).hasSize(1);
                assertThat(report.licenseTexts()).hasSize(1);
            }
            case "DOCX" -> {
                var report = Reports.docx(project, List.of(result));
                assertThat(report.licenseLinksOf(R_A.longName())).hasSize(1);
                assertThat(report.licenseTexts()).hasSize(1);
            }
            default -> throw new IllegalArgumentException(format);
        }
    }

    @ParameterizedTest(name = "{0}: {1} and {2}")
    @CsvSource({ "TXT, H\u00f6lder 1, H\u00f8lder 1",
            "XHTML, H\u00f6lder 1, H\u00f8lder 1",
            "DOCX, H\u00f6lder 1, H\u00f8lder 1",
            "TXT, \u6301\u6709\u4eba\u4e00, \u6301\u6709\u4eba\u4e8c",
            "XHTML, \u6301\u6709\u4eba\u4e00, \u6301\u6709\u4eba\u4e8c",
            "DOCX, \u6301\u6709\u4eba\u4e00, \u6301\u6709\u4eba\u4e8c" })
    @DisplayName("Different non-ASCII holders keep separate MIT texts and release links")
    void shouldPreserveBothHolders_whenOnlyNonAsciiCharactersDiffer(String format, String firstHolder,
            String secondHolder) {
        ScenarioFixtures fixtures = new ScenarioFixtures();
        var first = fixtures.parse("mit-license-copyright-holder-1-year-1.xml", R_A);
        var second = fixtures.parse("mit-license-copyright-holder-1-year-1.xml", R_B);
        var firstLicense = ParsedLicenses.single(first, "MIT");
        var secondLicense = ParsedLicenses.single(second, "MIT");
        String baseText = firstLicense.getLicenseText();
        assertThat(baseText).containsOnlyOnce("Copyright Holder 1");
        firstLicense.setLicenseText(baseText.replace("Copyright Holder 1", firstHolder));
        secondLicense.setLicenseText(baseText.replace("Copyright Holder 1", secondHolder));
        var results = List.of(first, second);
        var project = ScenarioProjects.flat();
        switch (format) {
            case "TXT" -> {
                var report = Reports.text(project, results);
                assertThat(report.licenseTextHeadings()).hasSize(2);
                assertThat(report.licenseTextOf(report.licenseEntriesOf(R_A.longName()).getFirst().refId()))
                        .isEqualTo(firstLicense.getLicenseText());
                assertThat(report.licenseTextOf(report.licenseEntriesOf(R_B.longName()).getFirst().refId()))
                        .isEqualTo(secondLicense.getLicenseText());
            }
            case "XHTML" -> {
                var report = Reports.xhtml(project, results);
                assertThat(report.licenseTexts()).hasSize(2);
                for (var expected : List.of(first, second)) {
                    String title = expected.getVendor() + " " + expected.getName() + " " + expected.getVersion();
                    String entry = report.licenseEntriesOf(title).getFirst();
                    int reference = Integer.parseInt(entry.replaceAll(".*\\((\\d+)\\)$", "$1"));
                    assertThat(report.licenseTextOf(reference))
                            .isEqualTo(ParsedLicenses.single(expected, "MIT").getLicenseText());
                }
            }
            case "DOCX" -> {
                var report = Reports.docx(project, results);
                assertThat(report.licenseTexts()).hasSize(2);
                assertThat(report.licenseTexts()).anySatisfy(text -> {
                    assertThat(text.body()).isEqualTo(firstLicense.getLicenseText());
                    assertThat(report.licenseLinksOf(R_A.longName())).singleElement()
                            .satisfies(link -> assertThat(link.target()).isEqualTo(text.bookmark()));
                }).anySatisfy(text -> {
                    assertThat(text.body()).isEqualTo(secondLicense.getLicenseText());
                    assertThat(report.licenseLinksOf(R_B.longName())).singleElement()
                            .satisfies(link -> assertThat(link.target()).isEqualTo(text.bookmark()));
                });
            }
            default -> throw new IllegalArgumentException(format);
        }
    }
}
