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

import java.util.List;

import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.Reports;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioFixtures;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioProjects;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.TextReport;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.TextReport.LicenseHeading;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Main license type")
class MainLicenseTypeTest {

    private ScenarioFixtures fixtures;

    @BeforeEach
    void setUp() {
        fixtures = new ScenarioFixtures();
    }

    @Test
    @DisplayName("TXT lists main and secondary licenses alphabetically without a global label")
    void shouldListAllLicensesAlphabetically_whenOneIsMain() {
        List<LicenseInfoParsingResult> results = List.of(fixtures.parse("epl-main-with-secondary-licenses.xml", R_A));
        TextReport report = Reports.text(ScenarioProjects.flat(), results);
        assertThat(report.licenseEntriesOf(R_A.longName())).extracting(LicenseHeading::name)
                .containsExactly("BSD-3-Clause", "EPL-2.0", "MIT");
        assertThat(report.raw()).doesNotContainIgnoringCase("global");
    }

    @Test
    @DisplayName("XHTML and DOCX list main and other licenses")
    void shouldListAllLicenses_whenRenderingXhtmlAndDocx() {
        List<LicenseInfoParsingResult> results = List.of(fixtures.parse("epl-main-with-secondary-licenses.xml", R_A));
        List<String> xhtml = Reports.xhtml(ScenarioProjects.flat(), Reports.copies(results))
                .licenseEntriesOf(R_A.longName());
        String docx = Reports.docx(ScenarioProjects.flat(), Reports.copies(results)).text();
        assertThat(xhtml).hasSize(3);
        assertThat(docx).contains("BSD-3-Clause", "EPL-2.0", "MIT", "TEXT-EPL-2.0");
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "two-main-licenses.xml", "no-main-license.xml" })
    @DisplayName("TXT lists both licenses whether both or neither are marked main")
    void shouldListBothLicenses_whenBothOrNeitherAreMain(String fixture) {
        List<LicenseInfoParsingResult> results = List.of(fixtures.parse(fixture, R_A));
        TextReport report = Reports.text(ScenarioProjects.flat(), results);
        assertThat(report.licenseEntriesOf(R_A.longName())).extracting(LicenseHeading::name)
                .containsExactlyInAnyOrder("Apache-2.0", "MIT");
    }
}
