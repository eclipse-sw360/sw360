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
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_X;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioReleases.R_Y;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.Reports;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ParsedLicenses;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioFixtures;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioProjects;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.XhtmlReport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("HTML safety and special characters")
class HtmlSafetyTest {

    private static final String XSS_TEXT = "XSS-LICENSE <script>alert('license')</script> end";
    private static final String XSS_ACK = "XSS-ACK <img src=x onerror=alert('ack')> end";
    private static final String XSS_COPYRIGHT = "XSS-COPYRIGHT <script>alert('copyright')</script> (c) 2026 Copyright Holder 7";

    private ScenarioFixtures fixtures;

    @BeforeEach
    void setUp() {
        fixtures = new ScenarioFixtures();
    }

    private List<LicenseInfoParsingResult> release(String fixture) {
        return List.of(fixtures.parse(fixture, R_X));
    }

    @Test
    @DisplayName("XHTML escapes markup in license text, acknowledgements and copyrights")
    void shouldEscapeMarkup_whenCliContainsScript() {
        XhtmlReport report = Reports.xhtml(ScenarioProjects.flat(), release("markup-in-license-and-notices.xml"));
        assertThat(report.raw()).doesNotContain("<script>alert", "<img src=x");
        assertThat(report.elementCount("script")).isZero();
        assertThat(report.elementCount("img")).isZero();
        assertThat(String.join("\n", report.licenseTexts())).contains(XSS_TEXT);
        assertThat(report.acknowledgementsOf(R_X.longName())).contains(XSS_ACK);
        assertThat(report.copyrightsOf(R_X.longName())).isEqualTo(XSS_COPYRIGHT);
    }

    @Test
    @DisplayName("TXT and DOCX print the markup literally")
    void shouldPrintMarkupLiterally_whenRenderingTextAndDocx() {
        String text = Reports.text(ScenarioProjects.flat(), release("markup-in-license-and-notices.xml")).raw();
        String docx = Reports.docx(ScenarioProjects.flat(), release("markup-in-license-and-notices.xml")).text();
        assertThat(List.of(text, docx)).allSatisfy(r -> assertThat(r).contains(XSS_TEXT, XSS_ACK, XSS_COPYRIGHT));
    }

    @Test
    @DisplayName("Escaped characters and © survive in TXT, XHTML and DOCX")
    void shouldKeepEscapedCharacters_whenCliContainsEntities() {
        String text = Reports.text(ScenarioProjects.flat(), release("escaped-html-entities.xml")).raw();
        XhtmlReport xhtml = Reports.xhtml(ScenarioProjects.flat(), release("escaped-html-entities.xml"));
        String docx = Reports.docx(ScenarioProjects.flat(), release("escaped-html-entities.xml")).text();
        assertThat(List.of(text, String.join("\n", xhtml.licenseTexts()), docx))
                .allSatisfy(r -> assertThat(r).contains("ESC-TEXT <b>bold</b> & © done"));
        assertThat(xhtml.copyrightsOf(R_X.longName())).isEqualTo("Copyright © 2026 Esc & Co");
    }

    @Test
    @DisplayName("All formats preserve the accented copyright holder label")
    void shouldKeepUnicode_whenCliContainsNonAsciiCharacters() {
        String text = Reports.text(ScenarioProjects.flat(), release("multilingual-license-content.xml")).raw();
        String xhtml = String.join("\n", Reports.xhtml(ScenarioProjects.flat(), release("multilingual-license-content.xml"))
                .copyrights());
        String docx = Reports.docx(ScenarioProjects.flat(), release("multilingual-license-content.xml")).text();
        assertThat(List.of(text, xhtml, docx)).allSatisfy(r -> assertThat(r).contains("© 2024 Rechtsträger 1"));
        assertThat(List.of(text, docx)).allSatisfy(r -> assertThat(r).contains("LicenseRef-CJK"));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "license text", "acknowledgement", "copyright" })
    @DisplayName("Links in CLI fields cannot introduce event-handler attributes into XHTML")
    void shouldExcludeEventHandlers_whenCliContentContainsAnAnchor(String field) {
        String notice = "NOTICE <a href=\"https://example.org\" onclick=\"return false\">link label</a>";
        var report = Reports.xhtml(ScenarioProjects.flat(), List.of(releaseWith(field, notice)));
        assertThat(report.nodes("//@onclick")).isEmpty();
        assertThat(report.document().getRootElement().getStringValue()).contains("NOTICE", "link label");
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "license text", "acknowledgement", "copyright" })
    @DisplayName("Links in CLI fields cannot become clickable javascript: URLs in XHTML")
    void shouldExcludeJavascriptUrls_whenCliContentContainsAnAnchor(String field) {
        String notice = "NOTICE <a href=\"JavaScript:void(0)\">script label</a>";
        var report = Reports.xhtml(ScenarioProjects.flat(), List.of(releaseWith(field, notice)));
        assertThat(report.nodes("//x:a[contains(translate(@href, 'JAVSCRIPT', 'javscript'), 'javascript:')]"))
                .isEmpty();
        assertThat(report.document().getRootElement().getStringValue()).contains("NOTICE", "script label");
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "license text", "acknowledgement", "copyright" })
    @DisplayName("Ordinary links in CLI fields stay clickable even when the text mentions JavaScript: or on...=")
    void shouldKeepOrdinaryLinksClickable_whenCliContentContainsAnAnchor(String field) {
        String notice = "Uses JavaScript: see the online=yes notes at <a href=\"https://example.org/terms\">terms</a>";
        var report = Reports.xhtml(ScenarioProjects.flat(), List.of(releaseWith(field, notice)));
        assertThat(report.nodes("//x:a[@href='https://example.org/terms']")).hasSize(1);
        assertThat(report.document().getRootElement().getStringValue()).contains("Uses JavaScript:", "online=yes");
    }

    private LicenseInfoParsingResult releaseWith(String field, String content) {
        var result = fixtures.parse("mit-license-copyright-holder-1-year-1.xml", R_X);
        var license = ParsedLicenses.single(result, "MIT");
        switch (field) {
            case "license text" -> license.setLicenseText(content);
            case "acknowledgement" -> license.setAcknowledgements(content);
            case "copyright" -> result.getLicenseInfo().setCopyrights(Set.of(content));
            default -> throw new IllegalArgumentException(field);
        }
        return result;
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "project name", "header", "external ID name", "external ID value" })
    @DisplayName("Project metadata cannot introduce event-handler attributes into XHTML")
    void shouldExcludeEventHandlers_whenMetadataContainsMarkup(String field) {
        String literal = "<a href=\"https://example.org\" onclick=\"return false\">literal metadata</a>";
        var project = ScenarioProjects.flat();
        Map<String, String> externalIds = Map.of();
        switch (field) {
            case "project name" -> project.setName(literal);
            case "header" -> project.setLicenseInfoHeaderText(literal);
            case "external ID name" -> externalIds = Map.of(literal, "identifier");
            case "external ID value" -> externalIds = Map.of("tracking", literal);
            default -> throw new IllegalArgumentException(field);
        }
        var report = Reports.xhtml(project, release("mit-license-copyright-holder-1-year-1.xml"), externalIds, false);
        assertThat(report.nodes("//@onclick")).isEmpty();
        assertThat(report.document().getRootElement().getStringValue()).contains("literal metadata");
    }

    @Test
    @DisplayName("Release names that sanitize alike still have unique, resolvable XHTML anchors")
    void shouldKeepUniqueAnchors_whenReleaseNamesContainPunctuation() {
        var first = fixtures.parse("mit-license-copyright-holder-1-year-1.xml", R_X).setVendor("").setName("1 A+B");
        var second = fixtures.parse("mit-license-copyright-holder-2-year-2.xml", R_Y).setVendor("").setName("1 A/B");
        var report = Reports.xhtml(ScenarioProjects.flat(), List.of(first, second));
        var ids = report.nodes("//x:ul[@id='releases']/x:li/x:div/x:h3/@id")
                .stream().map(node -> node.getStringValue()).toList();
        var targets = report.nodes("//x:ul[@id='releaseOverview']//x:a/@href")
                .stream().map(node -> node.getStringValue().substring(1)).toList();

        assertThat(ids).hasSize(2).doesNotHaveDuplicates().allMatch(id -> id.matches("[A-Za-z][A-Za-z0-9_.-]*"));
        assertThat(targets).containsExactlyElementsOf(ids);
        assertThat(report.releaseTitles()).containsExactlyInAnyOrder("1 A+B 1.0", "1 A/B 1.0");
    }

    @ParameterizedTest(name = "control character: {0}")
    @ValueSource(ints = { 0, 1, 11, 12 })
    @DisplayName("Control characters do not make the generated DOCX unreadable")
    void shouldProduceReadableDocx_whenLicenseTextContainsAControlCharacter(int codePoint) {
        var result = fixtures.parse("mit-license-copyright-holder-1-year-1.xml", R_X);
        var license = ParsedLicenses.single(result, "MIT");
        license.setLicenseText(license.getLicenseText() + "\nBefore control " + Character.toString(codePoint) + " after control");
        var report = Reports.docx(ScenarioProjects.flat(), List.of(result));

        assertThat(report.licenseTexts()).singleElement()
                .satisfies(text -> assertThat(text.body()).contains("Before control", "after control"));
    }
}
