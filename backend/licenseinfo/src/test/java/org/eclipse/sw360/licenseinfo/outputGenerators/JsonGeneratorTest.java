/*
 * Copyright Bavith Babu, 2026.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.licenseinfo.outputGenerators;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.sw360.datahandler.thrift.ObligationStatus;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfo;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoRequestStatus;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseNameWithText;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.ObligationAtProject;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.ObligationInfoRequestStatus;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.ObligationParsingResult;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.OutputFormatInfo;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.OutputFormatVariant;
import org.eclipse.sw360.datahandler.thrift.projects.ObligationStatusInfo;
import org.eclipse.sw360.datahandler.thrift.projects.Project;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

class JsonGeneratorTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final JsonGenerator generator =
            new JsonGenerator(OutputFormatVariant.REPORT, "Project Clearing Report as JSON");

    @Test
    void shouldExposeJsonTextMetadata_whenConstructedForReport() {
        // given / when
        OutputFormatInfo result = generator.getOutputFormatInfo();

        // then
        assertThat(result.getFileExtension()).isEqualTo("json");
        assertThat(result.getMimeType()).isEqualTo("application/json");
        assertThat(result.isIsOutputBinary()).isFalse();
        assertThat(result.getVariant()).isEqualTo(OutputFormatVariant.REPORT);
        assertThat(result.getGeneratorClassName()).isEqualTo("JsonGenerator");
        assertThat(result.getDescription()).isEqualTo("Project Clearing Report as JSON");
    }

    @Test
    void shouldRejectDisclosure_whenVariantIsUnsupported() {
        // given
        JsonGenerator disclosure =
                new JsonGenerator(OutputFormatVariant.DISCLOSURE, "Unsupported");

        // when / then
        assertThatThrownBy(() -> disclosure.generateOutputFile(
                List.of(), project(), List.of(), null,
                Map.of(), Map.of(), "", false))
                .isExactlyInstanceOf(IllegalArgumentException.class)
                .hasMessage("Unknown generator variant type: DISCLOSURE");
    }

    @Test
    void shouldRejectNullProject_whenGeneratingReport() {
        // given / when / then
        assertThatThrownBy(() -> generator.generateOutputFile(
                List.of(), null, List.of(), null,
                Map.of(), Map.of(), "", false))
                .isExactlyInstanceOf(NullPointerException.class)
                .hasMessage("Project must not be null");
    }

    @Test
    void shouldRenderProjectAndClearingDetails_whenProvided() throws Exception {
        // given
        Project project = project()
                .setBusinessUnit("Engineering")
                .setDescription("Project description")
                .setLicenseInfoHeaderText("License header")
                .setObligationsText("Project obligations")
                .setClearingSummary("Review completed")
                .setSpecialRisksOSS("OSS risk")
                .setGeneralRisks3rdParty("General third-party risk")
                .setSpecialRisks3rdParty("Special third-party risk")
                .setDeliveryChannels("Download")
                .setRemarksAdditionalRequirements("Keep notices");

        // when
        JsonNode report = OBJECT_MAPPER.readTree(generator.generateOutputFile(
                List.of(), project, List.of(), null,
                Map.of("productCode", "P-001"), Map.of(), "", false));

        // then
        assertThat(report.path("schemaVersion").asText()).isEqualTo("1");
        assertThat(report.path("project")).isEqualTo(OBJECT_MAPPER.readTree("""
                {
                  "name": "Example project",
                  "version": "1.0",
                  "businessUnit": "Engineering",
                  "description": "Project description",
                  "licenseInfoHeaderText": "License header",
                  "obligationsText": "Project obligations"
                }
                """));
        assertThat(report.path("clearing")).isEqualTo(OBJECT_MAPPER.readTree("""
                {
                  "summary": "Review completed",
                  "specialRisksOSS": "OSS risk",
                  "generalRisks3rdParty": "General third-party risk",
                  "specialRisks3rdParty": "Special third-party risk",
                  "deliveryChannels": "Download",
                  "remarksAdditionalRequirements": "Keep notices"
                }
                """));
        assertThat(report.path("externalIds")).isEqualTo(
                OBJECT_MAPPER.readTree("""
                        {"productCode": "P-001"}
                        """));
    }

// Verifies that quotes, newlines, backslashes and Japanese text stay unchanged in the JSON report.
    @Test
    void shouldPreserveSpecialCharacters_whenRenderingJson() throws Exception {
        // given
        String text = "Quoted \"text\"\nPath: C:\\reports\\日本語";
        Project project = project().setDescription(text);
        LicenseInfoParsingResult result = release("2.0", "Copyright Example");
        result.getLicenseInfo().getLicenseNamesWithTexts()
                .iterator().next().setLicenseText(text);

        // when
        JsonNode report = OBJECT_MAPPER.readTree(generator.generateOutputFile(
                List.of(result), project, List.of(), null,
                Map.of(), Map.of(), "", false));

        // then
        assertThat(report.path("project").path("description").asText()).isEqualTo(text);
        assertThat(report.at("/releases/0/licenses/0/text").asText()).isEqualTo(text);
    }

// Verifies that null optional inputs produce empty arrays and objects in the report instead of errors.
    @Test
    void shouldRenderEmptyContainers_whenOptionalCollectionsAreNull() throws Exception {
        // given / when
        JsonNode report = OBJECT_MAPPER.readTree(generator.generateOutputFile(
                null, project(), null, null, null, null, "", false));

        // then
        for (String field : List.of(
                "releases", "obligations", "obligationStatuses", "errors")) {
            assertThat(report.path(field).isArray()).as(field).isTrue();
            assertThat(report.path(field).size()).as(field).isZero();
        }
        assertThat(report.path("externalIds").isObject()).isTrue();
        assertThat(report.path("externalIds").size()).isZero();
        assertThat(report.path("project").path("description").isNull()).isTrue();
    }


// Verifies that a successfully parsed release is reported with all its license details and no errors.
    @Test
    void shouldRenderLicenseDetails_whenParsingSucceeds() throws Exception {
        // given
        LicenseInfoParsingResult result = release("2.0", "Copyright Example");

        // when
        JsonNode report = OBJECT_MAPPER.readTree(generator.generateOutputFile(
                List.of(result), project(), List.of(), null,
                Map.of(), Map.of(), "", false));

        // then
        assertThat(report.path("releases").size()).isEqualTo(1);
        assertThat(report.path("releases").get(0)).isEqualTo(
                OBJECT_MAPPER.readTree("""
                        {
                          "name": "Example library",
                          "version": "2.0",
                          "vendor": "Example vendor",
                          "componentType": "OSS",
                          "sourceFiles": ["license-info.xml"],
                          "copyrights": ["Copyright Example"],
                          "licenses": [
                            {
                              "name": "Example License",
                              "spdxId": "LicenseRef-Example",
                              "text": "Example license text",
                              "acknowledgements": "Thanks to contributors",
                              "sourceFiles": ["src/example.java"]
                            }
                          ]
                        }
                        """));
        assertThat(report.path("errors").size()).isZero();
    }
// Verifies that different versions of a release stay separate and keep their own copyrights.
    @Test
    void shouldKeepVersionsSeparate_whenReleaseVersionIsIncluded() throws Exception {
        // given
        LicenseInfoParsingResult first = release("1.0", "Copyright First");
        LicenseInfoParsingResult second = release("2.0", "Copyright Second");

        // when
        JsonNode report = OBJECT_MAPPER.readTree(generator.generateOutputFile(
                List.of(first, second), project(), List.of(), null,
                Map.of(), Map.of(), "", false));

        // then
        assertThat(report.path("releases").size()).isEqualTo(2);
        assertThat(report.at("/releases/0/version").asText()).isEqualTo("1.0");
        assertThat(report.at("/releases/1/version").asText()).isEqualTo("2.0");
        assertThat(report.at("/releases/0/copyrights"))
                .isEqualTo(OBJECT_MAPPER.readTree("[\"Copyright First\"]"));
        assertThat(report.at("/releases/1/copyrights"))
                .isEqualTo(OBJECT_MAPPER.readTree("[\"Copyright Second\"]"));
    }

    @Test
    void shouldMergeWithoutMutatingInputs_whenReleaseVersionIsExcluded() throws Exception {
        // given
        LicenseInfoParsingResult first = release("1.0", "Copyright First");
        LicenseInfoParsingResult second = release("2.0", "Copyright Second");
        LicenseInfoParsingResult originalFirst = first.deepCopy();
        LicenseInfoParsingResult originalSecond = second.deepCopy();

        // when
        JsonNode report = OBJECT_MAPPER.readTree(generator.generateOutputFile(
                List.of(first, second), project(), List.of(), null,
                Map.of(), Map.of(), "", true));

        // then
        assertThat(report.path("releases").size()).isEqualTo(1);
        JsonNode merged = report.path("releases").get(0);
        assertThat(merged.has("version")).isFalse();
        assertThat(merged.path("copyrights")).isEqualTo(
                OBJECT_MAPPER.readTree("""
                        ["Copyright First", "Copyright Second"]
                        """));
        assertThat(merged.path("licenses").size()).isEqualTo(1);
        assertThat(first).isEqualTo(originalFirst);
        assertThat(second).isEqualTo(originalSecond);
    }

    @Test
    void shouldPreserveParsingErrors_whenLicenseAndObligationParsingFail() throws Exception {
        // given
        LicenseInfoParsingResult licenseFailure =
                new LicenseInfoParsingResult(LicenseInfoRequestStatus.FAILURE)
                        .setName("Broken library")
                        .setVersion("3.0")
                        .setMessage("Cannot parse license information");

        ObligationParsingResult obligationFailure =
                new ObligationParsingResult(ObligationInfoRequestStatus.NO_APPLICABLE_SOURCE)
                        .setRelease(new Release().setName("Other library").setVersion("4.0"))
                        .setMessage("No obligation source");

        // when
        JsonNode report = OBJECT_MAPPER.readTree(generator.generateOutputFile(
                List.of(licenseFailure), project(), List.of(obligationFailure), null,
                Map.of(), Map.of(), "", false));

        // then
        assertThat(report.path("releases").size()).isZero();
        assertThat(report.path("obligations").size()).isZero();
        assertThat(report.path("errors")).isEqualTo(OBJECT_MAPPER.readTree("""
                [
                  {
                    "source": "licenseInfo",
                    "release": {"name": "Broken library", "version": "3.0"},
                    "status": "FAILURE",
                    "message": "Cannot parse license information"
                  },
                  {
                    "source": "obligations",
                    "release": {"name": "Other library", "version": "4.0"},
                    "status": "NO_APPLICABLE_SOURCE",
                    "message": "No obligation source"
                  }
                ]
                """));
    }
// Verifies that a successful obligation is reported with its release, details and status.
    @Test
    void shouldRenderObligationContentAndStatus_whenProvided() throws Exception {
        // given
        ObligationStatusInfo status = new ObligationStatusInfo()
                .setText("Retain the notice")
                .setStatus(ObligationStatus.OPEN)
                .setAction("Include in distribution")
                .setComment("Pending review")
                .setLicenseIds(Set.of("LicenseRef-Example"));

        ObligationAtProject obligation = new ObligationAtProject()
                .setId("notice")
                .setTopic("Preserve notices")
                .setText("Retain the copyright notice")
                .setType("OBLIGATION")
                .setLicenseIDs(List.of("LicenseRef-Example"))
                .setObligationStatusInfo(status);

        ObligationParsingResult result =
                new ObligationParsingResult(ObligationInfoRequestStatus.SUCCESS)
                        .setRelease(new Release().setName("Example library").setVersion("2.0"))
                        .setObligationsAtProject(List.of(obligation));

        // when
        JsonNode report = OBJECT_MAPPER.readTree(generator.generateOutputFile(
                List.of(), project(), List.of(result), null,
                Map.of(), Map.of(), "", false));

        // then
        assertThat(report.path("obligations").size()).isEqualTo(1);
        assertThat(report.at("/obligations/0/release")).isEqualTo(
                OBJECT_MAPPER.readTree("""
                        {"name": "Example library", "version": "2.0"}
                        """));

        JsonNode item = report.at("/obligations/0/items/0");
        assertThat(item.path("id").asText()).isEqualTo("notice");
        assertThat(item.path("topic").asText()).isEqualTo("Preserve notices");
        assertThat(item.path("text").asText()).isEqualTo("Retain the copyright notice");
        assertThat(item.path("type").asText()).isEqualTo("OBLIGATION");
        assertThat(item.path("licenseIds")).isEqualTo(
                OBJECT_MAPPER.readTree("[\"LicenseRef-Example\"]"));

        JsonNode statusInfo = item.path("statusInfo");
        assertThat(statusInfo.path("text").asText()).isEqualTo("Retain the notice");
        assertThat(statusInfo.path("status").asText()).isEqualTo("OPEN");
        assertThat(statusInfo.path("action").asText()).isEqualTo("Include in distribution");
        assertThat(statusInfo.path("comment").asText()).isEqualTo("Pending review");
        assertThat(statusInfo.path("licenseIds")).isEqualTo(
                OBJECT_MAPPER.readTree("[\"LicenseRef-Example\"]"));
    }

    @Test
    void shouldRenderProjectStatuses_whenObligationResultsAreNull() throws Exception {
        // given
        ObligationStatusInfo status = new ObligationStatusInfo()
                .setText("Keep notices")
                .setStatus(ObligationStatus.ACKNOWLEDGED_OR_FULFILLED);

        // when
        JsonNode report = OBJECT_MAPPER.readTree(generator.generateOutputFile(
                List.of(), project(), null, null,
                Map.of(), Map.of("notice", status), "", false));

        // then
        assertThat(report.path("obligationStatuses").size()).isEqualTo(1);
        assertThat(report.at("/obligationStatuses/0/key").asText()).isEqualTo("notice");
        assertThat(report.at("/obligationStatuses/0/text").asText()).isEqualTo("Keep notices");
        assertThat(report.at("/obligationStatuses/0/status").asText())
                .isEqualTo("ACKNOWLEDGED_OR_FULFILLED");
    }

    private static Project project() {
        return new Project()
                .setName("Example project")
                .setVersion("1.0");
    }

    private static LicenseInfoParsingResult release(String version, String copyright) {
        LicenseNameWithText license = new LicenseNameWithText()
                .setLicenseName("Example License")
                .setLicenseSpdxId("LicenseRef-Example")
                .setLicenseText("Example license text")
                .setAcknowledgements("Thanks to contributors")
                .setSourceFiles(Set.of("src/example.java"));

        return new LicenseInfoParsingResult(LicenseInfoRequestStatus.SUCCESS)
                .setName("Example library")
                .setVersion(version)
                .setVendor("Example vendor")
                .setComponentType("OSS")
                .setLicenseInfo(new LicenseInfo()
                        .setFilenames(List.of("license-info.xml"))
                        .setCopyrights(Set.of(copyright))
                        .setLicenseNamesWithTexts(Set.of(license)));
    }
}
