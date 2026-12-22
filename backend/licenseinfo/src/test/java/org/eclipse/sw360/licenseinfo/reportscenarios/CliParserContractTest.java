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
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ParsedLicenses.names;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ParsedLicenses.of;
import static org.eclipse.sw360.licenseinfo.reportscenarios.support.ParsedLicenses.single;

import java.util.List;

import org.eclipse.sw360.datahandler.thrift.attachments.Attachment;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoRequestStatus;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseNameWithText;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.ObligationAtProject;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.ObligationInfoRequestStatus;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.ObligationParsingResult;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("CLI parser contract")
class CliParserContractTest {

    private ScenarioFixtures fixtures;

    @BeforeEach
    void setUp() {
        fixtures = new ScenarioFixtures();
    }

    @Nested
    @DisplayName("License fields and attachment metadata")
    class FullMapping {

        @Test
        @DisplayName("MIT and Apache retain their license fields and acknowledgements")
        void shouldMapAllLicenseFields_whenParsingCompleteCli() {
            Attachment attachment = fixtures.attachment("mit-and-apache-with-acknowledgements.xml");
            LicenseInfoParsingResult result = fixtures.parseRaw(attachment);
            assertThat(result.getStatus()).isEqualTo(LicenseInfoRequestStatus.SUCCESS);
            assertThat(names(result)).containsExactlyInAnyOrder("MIT", "Apache-2.0");

            LicenseNameWithText mit = single(result, "MIT");
            assertThat(mit.getLicenseSpdxId()).isEqualTo("MIT");
            assertThat(mit.getType()).isEqualTo("global");
            assertThat(mit.getLicenseText()).startsWith("MIT License").contains("Copyright (c) 2020 Copyright Holder 1");
            assertThat(mit.getAcknowledgements()).isEqualTo("ACK-MIT-A: This product includes software from Copyright Holder 1.");

            LicenseNameWithText apache = single(result, "Apache-2.0");
            assertThat(apache.getType()).isEqualTo("other");
            assertThat(apache.getLicenseText()).contains("TEXT-APACHE-2.0");
            assertThat(apache.getAcknowledgements()).startsWith("ACK-APACHE-A");
        }

        @Test
        @DisplayName("Copyrights, SHA-1, file name and attachment id are mapped")
        void shouldMapCliMetadata_whenParsingCompleteCli() {
            Attachment attachment = fixtures.attachment("mit-and-apache-with-acknowledgements.xml");
            LicenseInfoParsingResult result = fixtures.parseRaw(attachment);
            assertThat(copyrights(result)).containsExactly("Copyright (c) 2020 Copyright Holder 1");
            assertThat(result.getLicenseInfo().getSha1Hash()).isEqualTo("a".repeat(40));
            assertThat(result.getLicenseInfo().getFilenames()).containsExactly("mit-and-apache-with-acknowledgements.xml");
            assertThat(result.getAttachmentContentId()).isEqualTo(attachment.getAttachmentContentId());
        }

        @Test
        @DisplayName("Assessment summary is mapped from the CLI")
        void shouldMapAssessmentSummary_whenCliHasOne() {
            LicenseInfoParsingResult result = fixtures.parseRaw("mit-and-apache-with-acknowledgements.xml");
            assertThat(result.getLicenseInfo().getAssessmentSummary())
                    .containsEntry("GeneralAssessment", "GENERAL-ASSESSMENT-Comp-A")
                    .containsEntry("CriticalFilesFound", "None");
        }

        @Test
        @DisplayName("Whitespace adds a '#text' key to the assessment summary")
        void shouldContainTextNodeKey_whenMappingAssessmentSummary() {
            LicenseInfoParsingResult result = fixtures.parseRaw("mit-and-apache-with-acknowledgements.xml");
            assertThat(result.getLicenseInfo().getAssessmentSummary()).containsKey("#text");
        }

        @Test
        @Disabled("Pending a decision on omitting the '#text' entry that XML whitespace adds to the assessment summary.")
        @DisplayName("The assessment summary excludes the '#text' key")
        void shouldNotContainTextNodeKey_whenMappingAssessmentSummary() {
            LicenseInfoParsingResult result = fixtures.parseRaw("mit-and-apache-with-acknowledgements.xml");
            assertThat(result.getLicenseInfo().getAssessmentSummary()).doesNotContainKey("#text");
        }
    }

    @Nested
    @DisplayName("Files and file hashes")
    class FilesAndHashes {

        @Test
        @DisplayName("Identical files keep their names and both distinct checksums")
        void shouldRetainAllFilesAndDistinctChecksums_whenTwoSourceFilesAreIdentical() {
            var result = fixtures.parseRawWithFileHash("three-source-files-with-shared-checksum.xml");
            var license = single(result, "MIT");
            assertThat(license.getSourceFiles().stream().flatMap(String::lines).toList())
                    .containsExactly("src/start.c", "src/copy.c", "src/end.c");
            assertThat(license.getSourceFilesHash()).containsExactlyInAnyOrder("a".repeat(40), "b".repeat(40));
        }

        @Test
        @Disabled("The Thrift set sourceFilesHash cannot preserve duplicate checksums in file order.")
        @DisplayName("Files in different positions with identical contents each retain their checksum")
        void shouldPreserveChecksumPerFile_whenTwoSourceFilesAreIdentical() {
            var result = fixtures.parseRawWithFileHash("three-source-files-with-shared-checksum.xml");
            var license = single(result, "MIT");
            assertThat(license.getSourceFiles().stream().flatMap(String::lines).toList())
                    .containsExactly("src/start.c", "src/copy.c", "src/end.c");
            assertThat(license.getSourceFilesHash())
                    .containsExactly("a".repeat(40), "a".repeat(40), "b".repeat(40));
        }

        @Test
        @DisplayName("Each source-file list becomes one newline-separated entry")
        void shouldJoinFilesIntoOneEntry_whenFilesAreCommaSeparated() {
            LicenseInfoParsingResult result = fixtures.parseRaw("comma-and-newline-separated-source-files.xml");
            assertThat(single(result, "MIT").getSourceFiles()).containsExactly("a.c\nb.c\nc.c");
            assertThat(single(result, "BSD-3-Clause").getSourceFiles()).containsExactly("dir/one.c\ndir/two.c");
        }

        @Test
        @Disabled("Pending a decision on splitting each newline-separated sourceFiles entry into individual paths.")
        @DisplayName("Every file is an individual, trimmed source-file entry")
        void shouldSplitFilesIntoEntries_whenFilesAreCommaOrNewlineSeparated() {
            LicenseInfoParsingResult result = fixtures.parseRaw("comma-and-newline-separated-source-files.xml");
            assertThat(single(result, "MIT").getSourceFiles()).containsExactlyInAnyOrder("a.c", "b.c", "c.c");
            assertThat(single(result, "BSD-3-Clause").getSourceFiles()).containsExactlyInAnyOrder("dir/one.c", "dir/two.c");
        }

        @Test
        @DisplayName("Enabling file hashes preserves license and copyright file hashes")
        void shouldMapFileHashes_whenIncludeFileHashIsTrue() {
            LicenseInfoParsingResult result = fixtures.parseRawWithFileHash("mit-and-apache-with-acknowledgements.xml");
            assertThat(single(result, "MIT").getSourceFilesHash()).containsExactlyInAnyOrder("h-a.c", "h-b.c");
            assertThat(single(result, "Apache-2.0").getSourceFilesHash()).isEmpty();
            assertThat(result.getLicenseInfo().getCopyrightsWithFilesHash())
                    .containsOnlyKeys("Copyright (c) 2020 Copyright Holder 1");
            assertThat(result.getLicenseInfo().getCopyrightsWithFilesHash().get("Copyright (c) 2020 Copyright Holder 1"))
                    .containsExactly("h-a.c");
        }
    }

    @Nested
    @DisplayName("Missing fields, duplicate licenses and missing licenses")
    class Defaults {

        @Test
        @DisplayName("A license without attributes gets the documented defaults and keeps its text")
        void shouldApplyDefaults_whenLicenseHasNoAttributes() {
            LicenseInfoParsingResult result = fixtures.parseRaw("license-without-attributes.xml");
            LicenseNameWithText license = single(result, "License name unknown");
            assertThat(license.getLicenseSpdxId()).isEqualTo("SPDX identifier unknown");
            assertThat(license.getType()).isEqualTo("Type unknown");
            assertThat(license.getSourceFiles()).isEmpty();
            assertThat(license.getLicenseText()).isEqualTo("DEFAULTS-TEXT license without name, spdx id and type");
        }

        @Test
        @DisplayName("The parser keeps an empty <License/> under the default name")
        void shouldKeepEmptyLicenseElement_whenParsing() {
            LicenseInfoParsingResult result = fixtures.parseRaw("mit-and-empty-license-element.xml");
            assertThat(names(result)).containsExactlyInAnyOrder("License name unknown", "MIT");
            assertThat(single(result, "License name unknown").getLicenseText()).isNull();
        }

        @Test
        @DisplayName("License names are kept raw (case and trailing whitespace)")
        void shouldKeepRawLicenseNames_whenNamesDifferInCaseOrWhitespace() {
            LicenseInfoParsingResult result = fixtures.parseRaw("mit-name-case-and-trailing-space.xml");
            assertThat(names(result)).containsExactlyInAnyOrder("mit", "MIT ");
        }

        @Test
        @DisplayName("The identical license listed twice in one CLI is parsed once")
        void shouldCollapseIdenticalLicenses_whenListedTwiceInOneCli() {
            LicenseInfoParsingResult result = fixtures.parseRaw("duplicate-mit-license.xml");
            assertThat(of(result)).hasSize(1);
        }

        @Test
        @DisplayName("A CLI without licenses parses successfully and keeps its copyright")
        void shouldParseNoLicenses_whenCliHasOnlyCopyright() {
            LicenseInfoParsingResult result = fixtures.parseRaw("copyright-without-licenses.xml");
            assertThat(result.getStatus()).isEqualTo(LicenseInfoRequestStatus.SUCCESS);
            assertThat(of(result)).isEmpty();
            assertThat(copyrights(result)).containsExactly("Copyright (c) 2026 NoLicense Ltd");
        }
    }

    @Nested
    @DisplayName("Text encoding")
    class TextEncoding {

        @Test
        @DisplayName("Escaped CLI content is HTML-unescaped a second time")
        void shouldUnescapeTwice_whenContentIsEscapedInsideXml() {
            LicenseInfoParsingResult result = fixtures.parseRaw("escaped-html-entities.xml");
            assertThat(single(result, "MIT").getLicenseText()).isEqualTo("ESC-TEXT <b>bold</b> & \u00A9 done");
            assertThat(copyrights(result)).containsExactly("Copyright \u00A9 2026 Esc & Co");
        }

        @Test
        @DisplayName("Non-ASCII and CJK characters are preserved")
        void shouldPreserveUnicode_whenCliContainsNonAsciiText() {
            LicenseInfoParsingResult result = fixtures.parseRaw("multilingual-license-content.xml");
            assertThat(single(result, "MIT").getLicenseText()).startsWith("MIT-Lizenz \u2013 Urheberrecht \u00A9 2024 Rechtstr\u00E4ger 1");
            assertThat(single(result, "MIT").getAcknowledgements()).contains("\u00DCn\u00EFc\u00F6d\u00E9");
            assertThat(single(result, "LicenseRef-CJK").getLicenseText()).isEqualTo("\u8BB8\u53EF\u8BC1\u6587\u672C\u3002\u7248\u6743\u6240\u6709\u3002");
            assertThat(copyrights(result)).containsExactly("\u00A9 2024 Rechtstr\u00E4ger 1");
        }
    }

    @Nested
    @DisplayName("Copyright mapping")
    class Copyrights {

        @Test
        @DisplayName("Blank copyrights are dropped")
        void shouldDropBlankCopyright_whenCopyrightContentIsWhitespace() {
            LicenseInfoParsingResult result = fixtures.parseRaw("blank-and-padded-copyrights.xml");
            assertThat(copyrights(result)).containsExactly("Copyright (c) 2026 Real Holder");
        }
    }

    @Nested
    @DisplayName("Main license type")
    class MainLicenseType {

        @Test
        @DisplayName("The type attribute distinguishes the main (global) license from others")
        void shouldMapType_whenCliHasMainAndOtherLicenses() {
            LicenseInfoParsingResult result = fixtures.parseRaw("epl-main-with-secondary-licenses.xml");
            assertThat(single(result, "EPL-2.0").getType()).isEqualTo("global");
            assertThat(single(result, "MIT").getType()).isEqualTo("other");
            assertThat(single(result, "BSD-3-Clause").getType()).isEqualTo("other");
        }

        @Test
        @DisplayName("Two or zero global licenses are parsed as given")
        void shouldMapType_whenCliHasTwoOrNoGlobalLicenses() {
            LicenseInfoParsingResult twoGlobal = fixtures.parseRaw("two-main-licenses.xml");
            LicenseInfoParsingResult noGlobal = fixtures.parseRaw("no-main-license.xml");
            assertThat(of(twoGlobal)).extracting(LicenseNameWithText::getType).containsOnly("global");
            assertThat(of(noGlobal)).extracting(LicenseNameWithText::getType).containsOnly("other");
        }
    }

    @Nested
    @DisplayName("Applicability and failures")
    class ApplicabilityAndFailures {

        @Test
        @DisplayName("Well-formed XML with a foreign root element is not applicable")
        void shouldNotBeApplicable_whenRootIsNotCli() {
            assertThat(fixtures.isApplicable(fixtures.attachment("xml-with-non-cli-root.xml"))).isFalse();
        }

        @Test
        @DisplayName("A CLI with .xml extension is applicable")
        void shouldBeApplicable_whenCliHasLowerCaseExtension() {
            assertThat(fixtures.isApplicable(fixtures.attachment("mit-and-apache-with-acknowledgements.xml"))).isTrue();
        }

        @Test
        @DisplayName("A CLI announced as .XML is not applicable (case-sensitive extension)")
        void shouldNotBeApplicable_whenExtensionIsUpperCase() {
            assertThat(fixtures.isApplicable(fixtures.attachment("mit-and-apache-with-acknowledgements.xml", "mit-and-apache-with-acknowledgements.XML"))).isFalse();
        }

        @Test
        @Disabled("The CLI parser requires lowercase .xml. Support for .XML is undecided.")
        @DisplayName("A CLI announced as .XML is applicable")
        void shouldBeApplicable_whenExtensionIsUpperCase() {
            assertThat(fixtures.isApplicable(fixtures.attachment("mit-and-apache-with-acknowledgements.xml", "mit-and-apache-with-acknowledgements.XML"))).isTrue();
        }

        @Test
        @DisplayName("A CLI with a DOCTYPE is rejected (XXE protection)")
        void shouldFail_whenCliContainsDoctype() {
            LicenseInfoParsingResult result = fixtures.parseRaw("cli-with-doctype.xml");
            assertThat(result.getStatus()).isEqualTo(LicenseInfoRequestStatus.FAILURE);
            assertThat(result.getMessage()).startsWith("Error while parsing CLI file: org.xml.sax.SAXParseException")
                    .contains("DOCTYPE is disallowed");
            assertThat(of(result)).isEmpty();
        }

        @Test
        @DisplayName("A malformed CLI yields FAILURE with the parser message and the file name")
        void shouldFail_whenCliIsMalformed() {
            LicenseInfoParsingResult result = fixtures.parseRaw("unclosed-license-content.xml");
            assertThat(result.getStatus()).isEqualTo(LicenseInfoRequestStatus.FAILURE);
            assertThat(result.getMessage()).startsWith("Error while parsing CLI file: org.xml.sax.SAXParseException")
                    .contains("\"Content\" must be terminated");
            assertThat(result.getLicenseInfo().getFilenames()).containsExactly("unclosed-license-content.xml");
            assertThat(result.isSetAttachmentContentId()).isFalse();
            assertThat(of(result)).isEmpty();
            assertThat(copyrights(result)).isEmpty();
        }
    }

    @Nested
    @DisplayName("Obligation fields and license links")
    class Obligations {

        @Test
        @DisplayName("A license can have several obligations and an obligation can cover several licenses")
        void shouldMapObligationsToLicenses_whenCliHasObligations() {
            ObligationParsingResult result = fixtures.obligations("obligations-shared-across-licenses.xml");
            assertThat(result.getStatus()).isEqualTo(ObligationInfoRequestStatus.SUCCESS);
            assertThat(result.getSha1Hash()).isEqualTo("9".repeat(40));
            assertThat(result.getObligationsAtProject()).extracting(ObligationAtProject::getTopic)
                    .containsExactlyInAnyOrder("Provide a copy of the license", "Retain notices", "State changes");
            ObligationAtProject copyOfLicense = obligationByTopic(result, "Provide a copy of the license");
            assertThat(copyOfLicense.getLicenseIDs()).containsExactly("Apache-2.0", "MPL-1.1", "MPL-2.0");
            assertThat(obligationByTopic(result, "Retain notices").getLicenseIDs()).containsExactly("Apache-2.0");
            assertThat(obligationByTopic(result, "State changes").getLicenseIDs()).containsExactly("Apache-2.0");
            assertThat(copyOfLicense.getText()).startsWith("OBLIGATION-TEXT-O1");
        }

        @Test
        @DisplayName("Topic whitespace is normalised, text kept verbatim, empty license ids skipped")
        void shouldNormaliseTopicAndKeepText_whenObligationHasWhitespace() {
            ObligationParsingResult result = fixtures.obligations("obligations-with-whitespace-and-missing-fields.xml");
            ObligationAtProject ow1 = obligation(result, "OW1");
            assertThat(ow1.getTopic()).isEqualTo("Retain notices");
            assertThat(ow1.getText()).isEqualTo("\n   OBLIGATION-TEXT-OW1 kept verbatim   \n");
            assertThat(ow1.getLicenseIDs()).containsExactly("Apache-2.0");
            assertThat(ow1.getType()).isEqualTo("obligation");
        }

        @Test
        @DisplayName("An obligation without topic, id and licenses gets defaults")
        void shouldApplyDefaults_whenObligationHasNoTopic() {
            ObligationParsingResult result = fixtures.obligations("obligations-with-whitespace-and-missing-fields.xml");
            ObligationAtProject noTopic = obligation(result, "");
            assertThat(noTopic.getTopic()).isEqualTo("Obligation topic unknown");
            assertThat(noTopic.getLicenseIDs()).isEmpty();
            assertThat(noTopic.getType()).isEmpty();
        }

        private ObligationAtProject obligationByTopic(ObligationParsingResult result, String topic) {
            List<ObligationAtProject> matches = result.getObligationsAtProject().stream()
                    .filter(o -> topic.equals(o.getTopic())).toList();
            assertThat(matches).as("obligations with topic '%s'", topic).hasSize(1);
            return matches.get(0);
        }

        private ObligationAtProject obligation(ObligationParsingResult result, String id) {
            List<ObligationAtProject> matches = result.getObligationsAtProject().stream()
                    .filter(o -> id.equals(o.getId())).toList();
            assertThat(matches).as("obligations with id '%s'", id).hasSize(1);
            return matches.get(0);
        }
    }
}
