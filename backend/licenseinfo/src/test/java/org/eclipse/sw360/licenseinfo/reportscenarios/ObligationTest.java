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
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_OBL;

import java.util.List;

import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.Reports;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioFixtures;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioProjects;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Obligation content in README OSS disclosures")
class ObligationTest {

    private ScenarioFixtures fixtures;

    @BeforeEach
    void setUp() {
        fixtures = new ScenarioFixtures();
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "obligations-shared-across-licenses.xml", "obligations-with-whitespace-and-missing-fields.xml" })
    @DisplayName("Rendering only parsed licenses omits the CLI's obligation topics and texts")
    void shouldOmitObligationContent_whenRenderingOnlyParsedLicenses(String fixture) {
        List<LicenseInfoParsingResult> results = List.of(fixtures.parse(fixture, R_OBL));
        String text = Reports.text(ScenarioProjects.flat(), Reports.copies(results)).raw();
        String xhtml = Reports.xhtml(ScenarioProjects.flat(), Reports.copies(results)).raw();
        String docx = Reports.docx(ScenarioProjects.flat(), Reports.copies(results)).text();
        for (String report : List.of(text, xhtml, docx)) {
            assertThat(report).doesNotContain("OBLIGATION-TEXT", "Provide a copy of the license", "Retain notices");
        }
    }
}
