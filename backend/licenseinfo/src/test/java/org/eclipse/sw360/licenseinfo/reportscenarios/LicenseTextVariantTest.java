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
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_X;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_Y;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.mit;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ParsedLicenses;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.Reports;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioFixtures;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioProjects;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.ReleaseCoordinates;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.TextReport;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.TextReport.LicenseHeading;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.XhtmlReport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("License text variants")
class LicenseTextVariantTest {

    private record MitVariant(ReleaseCoordinates release, String fixture, String copyright) {}

    private static final List<MitVariant> MIT_VARIANTS = List.of(
            new MitVariant(mit(1), "mit-license-copyright-holder-1-year-1.xml", "Copyright (c) 2020 Copyright Holder 1"),
            new MitVariant(mit(2), "mit-license-copyright-holder-2-year-2.xml", "Copyright (c) 2021 Copyright Holder 2"),
            new MitVariant(mit(3), "mit-license-copyright-holder-3-year-3.xml", "Copyright (c) 2022 Copyright Holder 3"),
            new MitVariant(mit(4), "mit-license-copyright-holder-4-year-4.xml", "Copyright (c) 2023 Copyright Holder 4"),
            new MitVariant(mit(5), "mit-license-copyright-holder-5-year-5.xml", "Copyright (c) 2024 Copyright Holder 5"));

    private ScenarioFixtures fixtures;

    @BeforeEach
    void setUp() {
        fixtures = new ScenarioFixtures();
    }

    private List<LicenseInfoParsingResult> fiveMitVariants() {
        return MIT_VARIANTS.stream().map(variant -> fixtures.parse(variant.fixture(), variant.release())).toList();
    }

    @Nested
    @DisplayName("Five MIT variants in five releases")
    class FiveVariants {

        @Test
        @DisplayName("TXT links each release to its holder's MIT text")
        void shouldLinkEachReleaseToItsOwnText_whenRenderingText() {
            List<LicenseInfoParsingResult> results = fiveMitVariants();
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            assertThat(report.licenseTextNames()).hasSize(5).containsOnly("MIT");
            for (MitVariant variant : MIT_VARIANTS) {
                List<LicenseHeading> entries = report.licenseEntriesOf(variant.release().longName());
                assertThat(entries).hasSize(1);
                assertThat(report.licenseTextOf(entries.get(0).refId())).contains(variant.copyright());
            }
        }

        @Test
        @DisplayName("XHTML links each release to its holder's MIT text")
        void shouldLinkEachReleaseToItsOwnText_whenRenderingXhtml() {
            List<LicenseInfoParsingResult> results = fiveMitVariants();
            XhtmlReport report = Reports.xhtml(ScenarioProjects.flat(), results);
            assertThat(report.licenseTexts()).hasSize(5);
            for (MitVariant variant : MIT_VARIANTS) {
                List<String> entries = report.licenseEntriesOf(variant.release().longName());
                assertThat(entries).hasSize(1);
                String refId = entries.get(0).replaceAll("\\D", "");
                assertThat(report.licenseTextOf(Integer.parseInt(refId))).contains(variant.copyright());
            }
        }

        @Test
        @DisplayName("DOCX links all five releases to their complete, distinct MIT texts")
        void shouldLinkEachReleaseToItsOwnText_whenRenderingDocx() {
            List<LicenseInfoParsingResult> results = fiveMitVariants();
            var report = Reports.docx(ScenarioProjects.flat(), results);
            assertThat(report.licenseTexts()).hasSize(5);
            for (int i = 0; i < MIT_VARIANTS.size(); i++) {
                var variant = MIT_VARIANTS.get(i);
                String expectedBody = ParsedLicenses.single(results.get(i), "MIT").getLicenseText();
                assertThat(report.licenseTexts()).anySatisfy(text -> {
                    assertThat(text.name()).isEqualTo("MIT");
                    assertThat(text.body()).isEqualTo(expectedBody);
                    assertThat(report.licenseLinksOf(variant.release().longName())).singleElement()
                            .satisfies(link -> assertThat(link.target()).isEqualTo(text.bookmark()));
                });
            }
        }
    }

    @Nested
    @DisplayName("Mixed variants")
    class MixedVariants {

        @Test
        @DisplayName("Five releases produce four MIT texts when two use the same body")
        void shouldShareIdenticalVariant_whenTwoReleasesUseSameText() {
            List<LicenseInfoParsingResult> results = List.of(
                    fixtures.parse("mit-license-copyright-holder-1-year-1.xml", mit(1)),
                    fixtures.parse("shared-acknowledgement-first-release.xml", R_A),
                    fixtures.parse("mit-license-copyright-holder-2-year-2.xml", mit(2)),
                    fixtures.parse("mit-license-copyright-holder-3-year-3.xml", mit(3)),
                    fixtures.parse("mit-license-copyright-holder-4-year-4.xml", mit(4)));
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            assertThat(report.licenseTextNames()).containsExactly("MIT", "MIT", "MIT", "MIT");
            assertThat(report.licenseEntriesOf(mit(1).longName()).get(0).refId())
                    .isEqualTo(report.licenseEntriesOf(R_A.longName()).get(0).refId());
            assertThat(report.licenseEntriesOf(mit(2).longName()).get(0).refId())
                    .isNotEqualTo(report.licenseEntriesOf(mit(1).longName()).get(0).refId());
        }

        @Test
        @DisplayName("Two MIT texts in one CLI keep distinct references")
        void shouldKeepBothTexts_whenOneCliHasTwoVariants() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("mit-license-two-copyright-variants.xml", R_X));
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            List<LicenseHeading> entries = report.licenseEntriesOf(R_X.longName());
            assertThat(entries).extracting(LicenseHeading::name).containsExactly("MIT", "MIT");
            Set<String> texts = entries.stream().map(e -> report.licenseTextOf(e.refId())).collect(Collectors.toSet());
            assertThat(texts).hasSize(2).anySatisfy(t -> assertThat(t).contains("2020 Copyright Holder 1"))
                    .anySatisfy(t -> assertThat(t).contains("2021 Copyright Holder 2"));
        }
    }

    @Nested
    @DisplayName("License without a name")
    class NullName {

        private List<LicenseInfoParsingResult> withNullName() {
            LicenseInfoParsingResult result = fixtures.parse("mit-license-copyright-holder-1-year-1.xml", R_Y);
            ParsedLicenses.single(result, "MIT").setLicenseName(null);
            return new ArrayList<>(List.of(result));
        }

        @Test
        @DisplayName("TXT lists an unnamed license under a fallback name")
        void shouldListLicenseUnderFallbackName_whenLicenseNameIsNull() {
            List<LicenseInfoParsingResult> results = withNullName();
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            assertThat(report.licensesBlockOf(R_Y.longName())).isNotNull();
            assertThat(report.licenseEntriesOf(R_Y.longName())).singleElement().satisfies(entry ->
                    assertThat(entry.name()).isNotBlank().isNotEqualTo("null"));
            assertThat(report.licenseTextOf(report.licenseEntriesOf(R_Y.longName()).getFirst().refId()))
                    .isEqualTo(results.getFirst().getLicenseInfo().getLicenseNamesWithTexts().iterator().next()
                            .getLicenseText());
        }
    }

    @Nested
    @DisplayName("Formats agree on variants")
    class FormatsAgree {

        @Test
        @DisplayName("TXT and XHTML print the same number of MIT texts for five variants")
        void shouldAgreeOnVariantCount_whenRenderingTextAndXhtml() {
            List<LicenseInfoParsingResult> results = fiveMitVariants();
            TextReport text = Reports.text(ScenarioProjects.flat(), Reports.copies(results));
            XhtmlReport xhtml = Reports.xhtml(ScenarioProjects.flat(), Reports.copies(results));
            assertThat(xhtml.licenseTextHeadings()).hasSameSizeAs(text.licenseTextHeadings());
        }
    }
}
