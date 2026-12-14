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
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ParsedLicenses.copyrights;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ParsedLicenses.exclusionOf;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ParsedLicenses.named;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ParsedLicenses.names;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ParsedLicenses.single;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_A;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_B;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseNameWithText;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.DocxReport;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.HandlerAccess;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("License exclusions per attachment")
class LicenseExclusionTest {

    private ScenarioFixtures fixtures;
    private HandlerAccess handler;

    @BeforeEach
    void setUp() {
        fixtures = new ScenarioFixtures();
        handler = HandlerAccess.create();
    }

    /** Mirrors the REST layer: every parsed license with one of the given names is excluded. */
    private LicenseInfoParsingResult excludeByName(LicenseInfoParsingResult result, String... licenseNames) {
        Set<LicenseNameWithText> excluded = Arrays.stream(licenseNames)
                .flatMap(name -> named(result, name).stream())
                .map(l -> exclusionOf(l))
                .collect(Collectors.toSet());
        return handler.exclude(result, excluded);
    }

    @Nested
    @DisplayName("License-level exclusion")
    class LicenseLevelExclusion {

        @Test
        @DisplayName("TXT omits the excluded license, its text and its acknowledgement")
        void shouldRemoveLicenseTextAndAck_whenLicenseIsExcluded() {
            LicenseInfoParsingResult filtered = excludeByName(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A), "Apache-2.0");
            TextReport report = Reports.text(ScenarioProjects.flat(), List.of(filtered));
            assertThat(report.licenseEntriesOf(R_A.longName())).extracting(LicenseHeading::name).containsExactly("MIT");
            assertThat(report.raw()).doesNotContain("Apache-2.0", "TEXT-APACHE-2.0", "ACK-APACHE-A");
            assertThat(report.acknowledgementsBlockOf(R_A.longName())).contains("ACK-MIT-A");
        }

        @Test
        @DisplayName("XHTML and DOCX omit the excluded license and its notice")
        void shouldRemoveLicense_whenRenderingXhtmlAndDocx() {
            LicenseInfoParsingResult filtered = excludeByName(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A), "Apache-2.0");
            XhtmlReport xhtml = Reports.xhtml(ScenarioProjects.flat(), Reports.copies(List.of(filtered)));
            DocxReport docx = Reports.docx(ScenarioProjects.flat(), Reports.copies(List.of(filtered)));
            assertThat(xhtml.raw()).doesNotContain("Apache-2.0", "TEXT-APACHE-2.0", "ACK-APACHE-A");
            assertThat(xhtml.licenseEntriesOf(R_A.longName())).singleElement().asString().startsWith("MIT (");
            assertThat(docx.text()).doesNotContain("Apache-2.0", "TEXT-APACHE-2.0", "ACK-APACHE-A")
                    .contains("ACK-MIT-A");
        }

        @Test
        @DisplayName("Exclusion returns a filtered copy and leaves the parsed result untouched")
        void shouldNotMutateParsedResult_whenExcluding() {
            LicenseInfoParsingResult parsed = fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A);
            LicenseInfoParsingResult filtered = excludeByName(parsed, "Apache-2.0");
            assertThat(names(filtered)).containsExactly("MIT");
            assertThat(names(parsed)).containsExactlyInAnyOrder("MIT", "Apache-2.0");
        }
    }

    @Nested
    @DisplayName("Excluded in one release, present in another")
    class ExcludedInOneReleaseOnly {

        @Test
        @DisplayName("Excluding MIT in one release keeps its text for the other release")
        void shouldKeepLicenseForOtherRelease_whenExcludedInOneRelease() {
            LicenseInfoParsingResult a = excludeByName(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A), "MIT");
            LicenseInfoParsingResult b = fixtures.parse("mit-and-gpl-with-shared-mit-text.xml", R_B);
            TextReport report = Reports.text(ScenarioProjects.flat(), List.of(a, b));
            assertThat(report.licenseEntriesOf(R_A.longName())).extracting(LicenseHeading::name)
                    .containsExactly("Apache-2.0");
            assertThat(report.licenseEntriesOf(R_B.longName())).extracting(LicenseHeading::name).contains("MIT");
            assertThat(report.licenseTextNames()).containsOnlyOnce("MIT");
            assertThat(report.raw()).doesNotContain("ACK-MIT-A");
        }
    }

    @Nested
    @DisplayName("Excluding a name with several text variants in one CLI")
    class NameWithSeveralVariants {

        @Test
        @DisplayName("Excluding by name removes every text variant of that name")
        void shouldRemoveAllVariants_whenNameIsExcluded() {
            LicenseInfoParsingResult parsed = fixtures.parse("mit-license-two-copyright-variants.xml", R_A);
            LicenseInfoParsingResult filtered = excludeByName(parsed, "MIT");
            assertThat(names(parsed)).containsExactly("MIT", "MIT");
            assertThat(names(filtered)).isEmpty();
        }

        @Test
        @DisplayName("Excluding holder 1's MIT text keeps holder 2's MIT text")
        void shouldKeepOtherVariant_whenOnlyOneVariantIsExcluded() {
            LicenseInfoParsingResult parsed = fixtures.parse("mit-license-two-copyright-variants.xml", R_A);
            LicenseNameWithText firstHolderVariant = named(parsed, "MIT").stream()
                    .filter(l -> l.getLicenseText().contains("2020 Copyright Holder 1")).findFirst().orElseThrow();
            LicenseInfoParsingResult filtered = handler.exclude(parsed, Set.of(exclusionOf(firstHolderVariant)));
            assertThat(single(filtered, "MIT").getLicenseText()).contains("Copyright (c) 2021 Copyright Holder 2");
        }
    }

    @Nested
    @DisplayName("All licenses of a CLI excluded")
    class AllLicensesExcluded {

        @Test
        @DisplayName("Excluding all licenses removes acknowledgements but keeps copyrights")
        void shouldKeepCopyrights_whenAllLicensesAreExcluded() {
            LicenseInfoParsingResult filtered = excludeByName(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A), "MIT", "Apache-2.0");
            TextReport report = Reports.text(ScenarioProjects.flat(), List.of(filtered));
            assertThat(report.licensesBlockOf(R_A.longName())).contains("<No licenses found>");
            assertThat(report.acknowledgementsBlockOf(R_A.longName())).isNull();
            assertThat(report.copyrightsBlockOf(R_A.longName())).contains("Copyright (c) 2020 Copyright Holder 1");
            assertThat(copyrights(filtered)).containsExactly("Copyright (c) 2020 Copyright Holder 1");
        }
    }

    @Nested
    @DisplayName("Different exclusions in two releases that share MIT")
    class DifferentExclusionsPerRelease {

        /** Name, body and reference of the single license that a release links to. */
        private record LinkedLicense(String reference, String name, String body) {}

        private record RenderedReport(String raw, int licenseTextCount, LinkedLicense first, LinkedLicense second) {}

        private List<LicenseInfoParsingResult> releases(String difference) {
            LicenseInfoParsingResult first = excludeByName(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A), "Apache-2.0");
            LicenseInfoParsingResult second = excludeByName(fixtures.parse("mit-and-lgpl.xml", R_B), "LGPL-2.1");
            LicenseNameWithText secondMit = single(second, "MIT").deepCopy();
            switch (difference) {
                case "none" -> { }
                case "text" -> secondMit.setLicenseText(secondMit.getLicenseText()
                        .replace("Copyright Holder 1", "Copyright Holder 2"));
                case "name" -> secondMit.setLicenseName("MIT License");
                default -> throw new IllegalArgumentException(difference);
            }
            second.getLicenseInfo().setLicenseNamesWithTexts(Set.of(secondMit));
            return List.of(first, second);
        }

        private RenderedReport render(String format, List<LicenseInfoParsingResult> releases) {
            return switch (format) {
                case "TXT" -> {
                    TextReport report = Reports.text(ScenarioProjects.flat(), releases);
                    yield new RenderedReport(report.raw(), report.licenseTextHeadings().size(),
                            linked(report, R_A.longName()), linked(report, R_B.longName()));
                }
                case "XHTML" -> {
                    XhtmlReport report = Reports.xhtml(ScenarioProjects.flat(), releases);
                    yield new RenderedReport(report.raw(), report.licenseTexts().size(),
                            linked(report, R_A.longName()), linked(report, R_B.longName()));
                }
                case "DOCX" -> {
                    DocxReport report = Reports.docx(ScenarioProjects.flat(), releases);
                    yield new RenderedReport(report.text(), report.licenseTexts().size(),
                            linked(report, R_A.longName()), linked(report, R_B.longName()));
                }
                default -> throw new IllegalArgumentException(format);
            };
        }

        private static <T> T onlyOne(List<T> items) {
            assertThat(items).hasSize(1);
            return items.getFirst();
        }

        private LinkedLicense linked(TextReport report, String release) {
            LicenseHeading entry = onlyOne(report.licenseEntriesOf(release));
            return new LinkedLicense(String.valueOf(entry.refId()), entry.name(), report.licenseTextOf(entry.refId()));
        }

        private LinkedLicense linked(XhtmlReport report, String release) {
            String entry = onlyOne(report.licenseEntriesOf(release));
            String reference = entry.replaceAll(".*\\((\\d+)\\)$", "$1");
            return new LinkedLicense(reference, entry.replaceAll("\\s*\\(\\d+\\)$", ""),
                    report.licenseTextOf(Integer.parseInt(reference)));
        }

        private LinkedLicense linked(DocxReport report, String release) {
            DocxReport.Link link = onlyOne(report.licenseLinksOf(release));
            DocxReport.LicenseText text = report.licenseTexts().stream()
                    .filter(t -> t.bookmark().equals(link.target())).findFirst().orElseThrow();
            return new LinkedLicense(link.target(), text.name(), text.body());
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = { "TXT", "XHTML", "DOCX" })
        @DisplayName("Identical MIT is reported once and linked from both releases; Apache-2.0 and LGPL-2.1 are gone")
        void shouldReportSharedMitOnce_whenEachReleaseExcludesItsOtherLicense(String format) {
            RenderedReport report = render(format, releases("none"));
            assertThat(report.raw()).doesNotContain("Apache-2.0", "TEXT-APACHE-2.0", "ACK-APACHE-A",
                    "LGPL-2.1", "TEXT-LGPL-2.1", "ACK-LGPL");
            assertThat(report.licenseTextCount()).isEqualTo(1);
            assertThat(report.first().name()).isEqualTo("MIT");
            assertThat(report.second()).isEqualTo(report.first());
        }

        @ParameterizedTest(name = "{0}: MIT differs in {1}")
        @CsvSource({ "TXT, text", "XHTML, text", "DOCX, text", "TXT, name", "XHTML, name", "DOCX, name" })
        @DisplayName("MIT that differs in name or text is reported twice, each linked to its own release")
        void shouldReportMitTwice_whenNameOrTextDiffers(String format, String difference) {
            List<LicenseInfoParsingResult> releases = releases(difference);
            LicenseNameWithText secondMit = releases.get(1).getLicenseInfo().getLicenseNamesWithTexts().iterator().next();
            RenderedReport report = render(format, releases);
            assertThat(report.raw()).doesNotContain("TEXT-APACHE-2.0", "ACK-APACHE-A", "TEXT-LGPL-2.1", "ACK-LGPL");
            assertThat(report.licenseTextCount()).isEqualTo(2);
            assertThat(report.first().reference()).isNotEqualTo(report.second().reference());
            assertThat(report.first().name()).isEqualTo("MIT");
            assertThat(report.first().body()).contains("Copyright (c) 2020 Copyright Holder 1");
            assertThat(report.second().name()).isEqualTo(secondMit.getLicenseName());
            assertThat(report.second().body().trim()).isEqualTo(secondMit.getLicenseText().trim());
        }
    }

    @Nested
    @DisplayName("Exclusion matching")
    class ExclusionMatching {

        @Test
        @DisplayName("Excluding a license that is not in the CLI has no effect")
        void shouldKeepAllLicenses_whenExcludedLicenseIsNotInCli() {
            LicenseInfoParsingResult parsed = fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A);
            LicenseNameWithText zlib = new LicenseNameWithText().setLicenseName("Zlib").setLicenseText("zlib text");
            LicenseInfoParsingResult filtered = handler.exclude(parsed, Set.of(zlib));
            assertThat(names(filtered)).containsExactlyInAnyOrder("MIT", "Apache-2.0");
        }

        @Test
        @DisplayName("Exclusion matching trims the name, text and acknowledgement")
        void shouldExclude_whenExclusionIsWhitespacePadded() {
            LicenseInfoParsingResult parsed = fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A);
            LicenseNameWithText apache = single(parsed, "Apache-2.0");
            LicenseNameWithText padded = new LicenseNameWithText().setLicenseName(" Apache-2.0 ")
                    .setLicenseText("\n" + apache.getLicenseText() + "  ")
                    .setAcknowledgements(" " + apache.getAcknowledgements() + " ");
            LicenseInfoParsingResult filtered = handler.exclude(parsed, Set.of(padded));
            assertThat(names(filtered)).containsExactly("MIT");
        }

        @Test
        @DisplayName("A different capitalization of the license name does not match")
        void shouldNotExclude_whenExclusionDiffersInCase() {
            LicenseInfoParsingResult parsed = fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A);
            LicenseNameWithText apache = single(parsed, "Apache-2.0");
            LicenseNameWithText lowerCase = exclusionOf(apache).setLicenseName("apache-2.0");
            LicenseInfoParsingResult filtered = handler.exclude(parsed, Set.of(lowerCase));
            assertThat(names(filtered)).containsExactlyInAnyOrder("MIT", "Apache-2.0");
        }
    }

    @Nested
    @DisplayName("Licenses without text")
    class ExcludedAckOnlyLicense {

        @Test
        @DisplayName("Excluding a textless license removes only its acknowledgement and entry")
        void shouldRemoveAckOnlyLicense_whenExcluded() {
            LicenseInfoParsingResult filtered = excludeByName(fixtures.parse("acknowledgements-without-license-text.xml", R_A), "Apache-2.0");
            TextReport report = Reports.text(ScenarioProjects.flat(), List.of(filtered));
            assertThat(report.licenseEntriesOf(R_A.longName())).extracting(LicenseHeading::name)
                    .containsExactly("BSD-3-Clause");
            assertThat(report.raw()).doesNotContain("ACK-ONLY-APACHE").contains("ACK-ONLY-BSD");
        }
    }
}
