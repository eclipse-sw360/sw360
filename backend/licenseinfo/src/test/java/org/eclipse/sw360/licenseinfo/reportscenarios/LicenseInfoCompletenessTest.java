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
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_C;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_X;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.DocxReport;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.HandlerAccess;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.Reports;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioFixtures;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioProjects;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.TextReport;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.TextReport.LicenseHeading;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.XhtmlReport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("License disclosure completeness")
class LicenseInfoCompletenessTest {

    private ScenarioFixtures fixtures;

    @BeforeEach
    void setUp() {
        fixtures = new ScenarioFixtures();
    }

    private List<LicenseInfoParsingResult> flatProject() {
        return List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A), fixtures.parse("mit-and-gpl-with-shared-mit-text.xml", R_B));
    }

    @Nested
    @DisplayName("Two releases with overlapping licenses")
    class TwoReleases {

        @Test
        @DisplayName("TXT lists every license per release, every text and every acknowledgement")
        void shouldContainAllLicensesTextsAndAcks_whenRenderingText() {
            List<LicenseInfoParsingResult> results = flatProject();
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            assertThat(report.licenseEntriesOf(R_A.longName())).extracting(LicenseHeading::name)
                    .containsExactlyInAnyOrder("Apache-2.0", "MIT");
            assertThat(report.licenseEntriesOf(R_B.longName())).extracting(LicenseHeading::name)
                    .containsExactlyInAnyOrder("GPL-2.0", "MIT");
            assertThat(report.licenseTextNames()).containsExactlyInAnyOrder("Apache-2.0", "GPL-2.0", "MIT");
            assertThat(report.licenseTextSection()).contains("TEXT-APACHE-2.0", "TEXT-GPL-2.0",
                    "Copyright (c) 2020 Copyright Holder 1");
            assertThat(report.acknowledgementsBlockOf(R_A.longName())).contains(
                    "ACK-MIT-A: This product includes software from Copyright Holder 1.",
                    "ACK-APACHE-A: This product includes software developed at The Example Foundation.");
        }

        @Test
        @DisplayName("XHTML lists every license per release, every text and every acknowledgement")
        void shouldContainAllLicensesTextsAndAcks_whenRenderingXhtml() {
            List<LicenseInfoParsingResult> results = flatProject();
            XhtmlReport report = Reports.xhtml(ScenarioProjects.flat(), results);
            assertThat(report.licenseEntriesOf(R_A.longName())).hasSize(2)
                    .anyMatch(e -> e.startsWith("Apache-2.0 (")).anyMatch(e -> e.startsWith("MIT ("));
            assertThat(report.licenseEntriesOf(R_B.longName())).hasSize(2)
                    .anyMatch(e -> e.startsWith("GPL-2.0 (")).anyMatch(e -> e.startsWith("MIT ("));
            assertThat(report.licenseTextHeadings()).hasSize(3);
            assertThat(String.join("\n", report.licenseTexts())).contains("TEXT-APACHE-2.0", "TEXT-GPL-2.0",
                    "Copyright (c) 2020 Copyright Holder 1");
            assertThat(report.acknowledgementsOf(R_A.longName())).contains("ACK-MIT-A", "ACK-APACHE-A");
        }

        @Test
        @DisplayName("DOCX contains every release, license, text and acknowledgement")
        void shouldContainAllLicensesTextsAndAcks_whenRenderingDocx() {
            List<LicenseInfoParsingResult> results = flatProject();
            DocxReport report = Reports.docx(ScenarioProjects.flat(), results);
            assertThat(report.text()).contains(R_A.longName(), R_B.longName(), "Apache-2.0", "GPL-2.0", "MIT",
                    "ACK-MIT-A", "ACK-APACHE-A");
            assertThat(report.licenseTextSection()).contains("TEXT-APACHE-2.0", "TEXT-GPL-2.0",
                    "Copyright (c) 2020 Copyright Holder 1");
        }
    }

    @Nested
    @DisplayName("Release with two selected CLIs")
    class TwoClisOnOneRelease {

        @Test
        @DisplayName("TXT shows the union of both CLIs under one release")
        void shouldShowUnionOfBothClis_whenReleaseHasTwoClis() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A),
                    fixtures.parse("mit-and-lgpl.xml", R_A));
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            assertThat(report.occurrences("Licenses for " + R_A.longName())).isEqualTo(1);
            assertThat(report.licenseEntriesOf(R_A.longName())).extracting(LicenseHeading::name)
                    .contains("Apache-2.0", "LGPL-2.1", "MIT");
            assertThat(report.licenseTextSection()).contains("TEXT-APACHE-2.0", "TEXT-LGPL-2.1");
            assertThat(report.acknowledgementsBlockOf(R_A.longName())).contains("ACK-MIT-A", "ACK-APACHE-A",
                    "ACK-LGPL");
            assertThat(report.copyrightsBlockOf(R_A.longName())).contains("Copyright (c) 2020 Copyright Holder 1",
                    "Copyright (c) 2018 Alt Author");
        }

        @Test
        @DisplayName("XHTML shows the union of both CLIs under one release")
        void shouldShowUnionOfBothClis_whenRenderingXhtml() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A),
                    fixtures.parse("mit-and-lgpl.xml", R_A));
            XhtmlReport report = Reports.xhtml(ScenarioProjects.flat(), results);
            assertThat(report.releaseTitles()).containsExactly(R_A.longName());
            assertThat(report.licenseEntriesOf(R_A.longName())).anyMatch(e -> e.startsWith("LGPL-2.1 ("))
                    .anyMatch(e -> e.startsWith("Apache-2.0 (")).anyMatch(e -> e.startsWith("MIT ("));
            assertThat(report.copyrightsOf(R_A.longName())).contains("Copyright (c) 2020 Copyright Holder 1",
                    "Copyright (c) 2018 Alt Author");
        }
    }

    @Nested
    @DisplayName("License with acknowledgement but no text")
    class AckOnlyLicenses {

        @Test
        @DisplayName("TXT shows acknowledgements and a placeholder when license text is missing")
        void shouldListAckOnlyLicenses_whenLicenseHasNoText() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("acknowledgements-without-license-text.xml", R_A));
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            assertThat(report.licenseEntriesOf(R_A.longName())).extracting(LicenseHeading::name)
                    .containsExactlyInAnyOrder("Apache-2.0", "BSD-3-Clause");
            assertThat(report.acknowledgementsBlockOf(R_A.longName())).contains(
                    "ACK-ONLY-APACHE: notice without license text.", "ACK-ONLY-BSD: notice without license text.");
            assertThat(report.licenseTextSection()).contains("<no license text available>");
        }

        @Test
        @DisplayName("Each license without text keeps a distinct reference and heading")
        void shouldKeepTextlessLicensesApart_whenRenderingText() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("acknowledgements-without-license-text.xml", R_A));
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            assertThat(report.licenseEntriesOf(R_A.longName())).extracting(LicenseHeading::refId)
                    .doesNotHaveDuplicates();
            assertThat(report.licenseTextNames()).containsExactlyInAnyOrder("Apache-2.0", "BSD-3-Clause");
        }

        @Test
        @DisplayName("XHTML gives each textless license its own heading and link")
        void shouldKeepTextlessLicensesApart_whenRenderingXhtml() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("acknowledgements-without-license-text.xml", R_A));
            XhtmlReport report = Reports.xhtml(ScenarioProjects.flat(), results);
            assertThat(report.licenseTextHeadings()).hasSize(2)
                    .anyMatch(heading -> heading.endsWith("Apache-2.0"))
                    .anyMatch(heading -> heading.endsWith("BSD-3-Clause"));
            assertThat(report.licenseEntryLinks()).hasSize(2).doesNotHaveDuplicates();
        }
    }

    @Nested
    @DisplayName("Completely empty license element")
    class EmptyLicenseElement {

        @Test
        @Disabled("The parser names <License/> 'License name unknown'. Whether to omit that entry is undecided.")
        @DisplayName("TXT omits the empty license element after handler filtering")
        void shouldNotRenderEmptyLicense_whenHandlerFiltersEmptyLicenses() {
            List<LicenseInfoParsingResult> results = HandlerAccess.create()
                    .dropEmptyLicenses(new ArrayList<>(List.of(fixtures.parse("mit-and-empty-license-element.xml", R_X))));
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            assertThat(report.licenseEntriesOf(R_X.longName())).extracting(LicenseHeading::name).containsExactly("MIT");
            assertThat(report.raw()).doesNotContain("License name unknown");
        }

        @Test
        @DisplayName("The handler's empty-license filter keeps the parsed empty license")
        void shouldKeepEmptyLicense_whenHandlerFiltersEmptyLicenses() {
            List<LicenseInfoParsingResult> results = HandlerAccess.create()
                    .dropEmptyLicenses(new ArrayList<>(List.of(fixtures.parse("mit-and-empty-license-element.xml", R_X))));
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            assertThat(report.licenseEntriesOf(R_X.longName())).extracting(LicenseHeading::name)
                    .containsExactlyInAnyOrder("License name unknown", "MIT");
        }

        @Test
        @DisplayName("Without handler filtering, TXT lists an empty element as 'License name unknown'")
        void shouldRenderUnknownLicense_whenGeneratorReceivesUnfilteredResult() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("mit-and-empty-license-element.xml", R_X));
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            assertThat(report.licenseEntriesOf(R_X.longName())).extracting(LicenseHeading::name)
                    .containsExactlyInAnyOrder("License name unknown", "MIT");
        }
    }

    @Nested
    @DisplayName("Unnamed licenses and copyright-only attachments")
    class MissingLicenseData {

        @Test
        @DisplayName("A license without name is listed as 'License name unknown' with its text")
        void shouldRenderDefaultName_whenLicenseHasNoName() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("license-without-attributes.xml", R_A));
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            assertThat(report.licenseEntriesOf(R_A.longName())).extracting(LicenseHeading::name)
                    .containsExactly("License name unknown");
            assertThat(report.licenseTextSection()).contains("DEFAULTS-TEXT license without name, spdx id and type");
        }

        @Test
        @DisplayName("A CLI with zero licenses shows '<No licenses found>' and keeps the copyright (TXT)")
        void shouldShowNoLicensesFound_whenCliHasNoLicenses() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("copyright-without-licenses.xml", R_C));
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            assertThat(report.licensesBlockOf(R_C.longName())).contains("<No licenses found>");
            assertThat(report.copyrightsBlockOf(R_C.longName())).contains("Copyright (c) 2026 NoLicense Ltd");
            assertThat(report.licenseTextHeadings()).isEmpty();
        }

        @Test
        @DisplayName("A CLI with zero licenses still lists the release and copyright (XHTML, DOCX)")
        void shouldListReleaseAndCopyright_whenCliHasNoLicensesInXhtmlAndDocx() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("copyright-without-licenses.xml", R_C));
            XhtmlReport xhtml = Reports.xhtml(ScenarioProjects.flat(), Reports.copies(results));
            DocxReport docx = Reports.docx(ScenarioProjects.flat(), Reports.copies(results));
            assertThat(xhtml.releaseTitles()).containsExactly(R_C.longName());
            assertThat(xhtml.licenseEntriesOf(R_C.longName())).isEmpty();
            assertThat(xhtml.copyrightsOf(R_C.longName())).isEqualTo("Copyright (c) 2026 NoLicense Ltd");
            assertThat(docx.text()).contains(R_C.longName(), "Copyright (c) 2026 NoLicense Ltd");
        }
    }

    @Nested
    @DisplayName("Deterministic release ordering")
    class ReleaseOrdering {

        @Test
        @DisplayName("Releases are ordered by long name regardless of input order (TXT, XHTML)")
        void shouldOrderReleasesByName_whenInputOrderIsReversed() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("copyright-without-licenses.xml", R_C),
                    fixtures.parse("mit-and-gpl-with-shared-mit-text.xml", R_B), fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A));
            TextReport text = Reports.text(ScenarioProjects.flat(), Reports.copies(results));
            XhtmlReport xhtml = Reports.xhtml(ScenarioProjects.flat(), Reports.copies(results));
            String raw = text.detailsSection();
            assertThat(raw.indexOf("* " + R_A.longName())).isLessThan(raw.indexOf("* " + R_B.longName()));
            assertThat(raw.indexOf("* " + R_B.longName())).isLessThan(raw.indexOf("* " + R_C.longName()));
            assertThat(xhtml.releaseTitles()).containsExactly(R_A.longName(), R_B.longName(), R_C.longName());
        }
    }
}
