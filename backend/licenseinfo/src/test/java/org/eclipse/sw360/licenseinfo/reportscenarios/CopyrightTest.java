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
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_C;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_X;

import java.util.List;

import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.Reports;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioFixtures;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioProjects;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.TextReport;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.XhtmlReport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Copyrights")
class CopyrightTest {

    private ScenarioFixtures fixtures;

    @BeforeEach
    void setUp() {
        fixtures = new ScenarioFixtures();
    }

    @Nested
    @DisplayName("Release copyrights")
    class ReleaseCopyrights {

        @Test
        @DisplayName("The copyright is printed for its release in TXT, XHTML and DOCX")
        void shouldPrintCopyright_whenCliHasCopyright() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A));
            TextReport text = Reports.text(ScenarioProjects.flat(), Reports.copies(results));
            XhtmlReport xhtml = Reports.xhtml(ScenarioProjects.flat(), Reports.copies(results));
            String docx = Reports.docx(ScenarioProjects.flat(), Reports.copies(results)).text();
            assertThat(text.copyrightsBlockOf(R_A.longName())).contains("Copyright (c) 2020 Copyright Holder 1");
            assertThat(xhtml.copyrightsOf(R_A.longName())).isEqualTo("Copyright (c) 2020 Copyright Holder 1");
            assertThat(docx).contains("Copyright (c) 2020 Copyright Holder 1");
        }

        @Test
        @DisplayName("A CLI with only a copyright prints it with '<No licenses found>'")
        void shouldPrintCopyright_whenCliHasNoLicense() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("copyright-without-licenses.xml", R_C));
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            assertThat(report.licensesBlockOf(R_C.longName())).contains("<No licenses found>");
            assertThat(report.copyrightsBlockOf(R_C.longName())).contains("Copyright (c) 2026 NoLicense Ltd");
        }
    }

    @Nested
    @DisplayName("Duplicate and blank copyrights")
    class DuplicateAndBlank {

        @Test
        @DisplayName("The same copyright from two CLIs of one release is printed once")
        void shouldPrintOnce_whenTwoClisOfOneReleaseShareCopyright() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A),
                    fixtures.parse("mit-license-copyright-holder-1-year-1.xml", R_A));
            TextReport report = Reports.text(ScenarioProjects.flat(), results);
            assertThat(report.copyrightsBlockOf(R_A.longName()).lines()
                    .filter(l -> l.trim().equals("Copyright (c) 2020 Copyright Holder 1")).count()).isEqualTo(1);
        }

        @Test
        @DisplayName("A blank copyright is not printed")
        void shouldSkipBlankCopyright_whenCopyrightIsBlank() {
            String blank = copyrightBlock("blank-and-padded-copyrights.xml");
            String single = copyrightBlock("copyright-without-licenses.xml");
            assertThat(blankLines(blank)).isEqualTo(blankLines(single));
        }

        private String copyrightBlock(String fixture) {
            TextReport report = Reports.text(ScenarioProjects.flat(), List.of(fixtures.parse(fixture, R_X)));
            return report.copyrightsBlockOf(R_X.longName());
        }

        private static long blankLines(String block) {
            return block.lines().filter(String::isBlank).count();
        }
    }
}
