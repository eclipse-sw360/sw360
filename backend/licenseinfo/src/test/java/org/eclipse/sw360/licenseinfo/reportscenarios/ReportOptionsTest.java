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

import java.util.List;
import java.util.Map;

import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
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

@DisplayName("Report options")
class ReportOptionsTest {

    private ScenarioFixtures fixtures;

    @BeforeEach
    void setUp() {
        fixtures = new ScenarioFixtures();
    }

    private List<LicenseInfoParsingResult> releaseA() {
        return List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A));
    }

    @Nested
    @DisplayName("Hidden release versions")
    class ExcludeReleaseVersion {

        @Test
        @DisplayName("TXT and XHTML list each license once under the merged release")
        void shouldListEachLicenseOnce_whenReleaseVersionIsExcluded() {
            List<LicenseInfoParsingResult> results = List.of(fixtures.parse("mit-and-apache-with-acknowledgements.xml", R_A),
                    fixtures.parse("mit-and-lgpl.xml", R_A2));
            XhtmlReport xhtml = Reports.xhtml(ScenarioProjects.flat(), Reports.copies(results), Map.of(), true);
            TextReport text = Reports.text(ScenarioProjects.flat(), Reports.copies(results), Map.of(), true);
            assertThat(xhtml.licenseEntriesOf("Acme Comp-A")).doesNotHaveDuplicates().hasSize(3);
            assertThat(text.licenseEntriesOf("Acme Comp-A")).doesNotHaveDuplicates().hasSize(3);
        }
    }

    @Nested
    @DisplayName("External IDs and header")
    class ExternalIdsAndHeader {

        @Test
        @DisplayName("External IDs are listed in TXT and XHTML")
        void shouldListExternalIds_whenExternalIdsAreGiven() {
            Map<String, String> externalIds = Map.of("ext-1", "v1");
            TextReport text = Reports.text(ScenarioProjects.flat(), releaseA(), externalIds, false);
            XhtmlReport xhtml = Reports.xhtml(ScenarioProjects.flat(), releaseA(), externalIds, false);
            assertThat(text.raw()).contains("External Identifiers for this Product:", "* ext-1  - v1");
            assertThat(xhtml.raw()).contains("ext-1", "v1");
        }

        @Test
        @DisplayName("The license info header text is printed in TXT, XHTML and DOCX")
        void shouldPrintHeaderText_whenProjectHasHeaderText() {
            String text = Reports.text(ScenarioProjects.flat(), releaseA()).raw();
            String xhtml = Reports.xhtml(ScenarioProjects.flat(), releaseA()).raw();
            String docx = Reports.docx(ScenarioProjects.flat(), releaseA()).text();
            assertThat(List.of(text, xhtml, docx)).allSatisfy(r -> assertThat(r).contains(ScenarioProjects.HEADER_TEXT));
        }
    }

    @Nested
    @DisplayName("Project without version")
    class ProjectWithoutVersion {

        @Test
        @DisplayName("A versionless TXT title contains only the project name")
        void shouldOmitVersion_whenProjectHasNoVersion() {
            TextReport report = Reports.text(ScenarioProjects.withoutVersion(), releaseA());
            assertThat(report.raw().lines().findFirst().orElseThrow().trim()).isEqualTo("P-NOVER");
        }
    }
}
