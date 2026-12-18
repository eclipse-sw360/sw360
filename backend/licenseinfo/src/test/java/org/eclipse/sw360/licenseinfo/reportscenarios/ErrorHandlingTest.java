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
import org.eclipse.sw360.licenseinfo.reportscenarios.support.XhtmlReport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Error handling")
class ErrorHandlingTest {

    private ScenarioFixtures fixtures;

    @BeforeEach
    void setUp() {
        fixtures = new ScenarioFixtures();
    }

    @Test
    @DisplayName("An empty selection prints the 'no releases' hint in TXT")
    void shouldPrintNoReleasesHint_whenSelectionIsEmpty() {
        TextReport report = Reports.text(ScenarioProjects.flat(), List.of());
        assertThat(report.raw()).contains("Either there is no releases based on your selection or the selected "
                + "project does not contain any release");
        assertThat(report.licenseTextHeadings()).isEmpty();
    }

    @Test
    @DisplayName("An empty selection produces XHTML without license texts and a titled DOCX")
    void shouldRenderEmptyReport_whenSelectionIsEmpty() {
        XhtmlReport xhtml = Reports.xhtml(ScenarioProjects.flat(), List.of());
        String docx = Reports.docx(ScenarioProjects.flat(), List.of()).text();
        assertThat(xhtml.licenseTexts()).isEmpty();
        assertThat(docx).contains("P-FLAT");
    }

    @Test
    @DisplayName("A broken CLI next to a valid one shows the error inline and keeps the valid licenses")
    void shouldShowErrorInline_whenReleaseHasBrokenAndValidCli() {
        List<LicenseInfoParsingResult> results = List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A),
                fixtures.parse("unclosed-license-content.xml", R_A));
        TextReport text = Reports.text(ScenarioProjects.flat(), Reports.copies(results));
        XhtmlReport xhtml = Reports.xhtml(ScenarioProjects.flat(), Reports.copies(results));
        assertThat(text.raw())
                .contains("* " + R_A.longName() + " (ERROR when reading license information from file unclosed-license-content.xml:");
        assertThat(text.licenseEntriesOf(R_A.longName())).extracting(LicenseHeading::name)
                .containsExactlyInAnyOrder("Apache-2.0", "MIT");
        assertThat(xhtml.errors()).singleElement().asString().contains("unclosed-license-content.xml");
        assertThat(xhtml.licenseEntriesOf(R_A.longName())).hasSize(2);
    }
}
