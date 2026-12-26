/*
 * Copyright Siemens AG, 2021. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.licenseinfo.outputGenerators;

import static org.eclipse.sw360.datahandler.common.CommonUtils.nullToEmptyList;
import static org.eclipse.sw360.datahandler.common.CommonUtils.nullToEmptyMap;
import static org.eclipse.sw360.datahandler.common.CommonUtils.nullToEmptySet;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import org.eclipse.sw360.datahandler.thrift.SW360Exception;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfo;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoRequestStatus;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseNameWithText;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.ObligationAtProject;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.ObligationInfoRequestStatus;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.ObligationParsingResult;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.OutputFormatVariant;
import org.eclipse.sw360.datahandler.thrift.projects.ObligationStatusInfo;
import org.eclipse.sw360.datahandler.thrift.projects.Project;
import org.eclipse.sw360.datahandler.thrift.users.User;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

public class JsonGenerator extends OutputGenerator<String> {

    private static final String JSON_MIME_TYPE = "application/json";
    private static final String JSON_OUTPUT_TYPE = "json";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    public JsonGenerator(OutputFormatVariant outputFormatVariant, String description) {
        super(JSON_OUTPUT_TYPE, description, false, JSON_MIME_TYPE, outputFormatVariant);
    }

    @Override
    public String generateOutputFile(Collection<LicenseInfoParsingResult> projectLicenseInfoResults, Project project,
            Collection<ObligationParsingResult> obligationResults, User user, Map<String, String> externalIds,
            Map<String, ObligationStatusInfo> obligationsStatus, String fileName, boolean excludeReleaseVersion) throws SW360Exception {

        if (getOutputVariant() != OutputFormatVariant.REPORT) {
            throw new IllegalArgumentException(
                    "Unknown generator variant type: " + getOutputVariant());
        }

        Objects.requireNonNull(project, "Project must not be null");

        ObjectNode report = OBJECT_MAPPER.createObjectNode();
        report.put("schemaVersion", "1");
        report.set("project", createProject(project));
        report.set("clearing", createClearing(project));

        ObjectNode identifiers = report.putObject("externalIds");
        new TreeMap<>(nullToEmptyMap(externalIds)).forEach(identifiers::put);

        ArrayNode releases = report.putArray("releases");
        ArrayNode obligations = report.putArray("obligations");
        ArrayNode statuses = report.putArray("obligationStatuses");
        ArrayNode errors = report.putArray("errors");

        // Keep parsing failures visible alongside the successfully generated release data.
        List<LicenseInfoParsingResult> successfulResults = new ArrayList<>();

        if (projectLicenseInfoResults != null) {
            for (LicenseInfoParsingResult result : projectLicenseInfoResults) {
                if (result == null) {
                    continue;
                }
                if (result.getStatus() == LicenseInfoRequestStatus.SUCCESS) {
                    // The grouping helper may merge data. Protect the caller's inputs.
                    successfulResults.add(result.deepCopy());
                } else {
                    errors.add(createError(
                            "licenseInfo",
                            result.getName(),
                            result.getVersion(),
                            result.getStatus(),
                            result.getMessage(),
                            excludeReleaseVersion));
                }
            }
        }

        getSortedLicenseInfos(successfulResults, excludeReleaseVersion)
                .values()
                .forEach(result -> releases.add(
                        createRelease(result, excludeReleaseVersion)));

        if (obligationResults != null) {
            for (ObligationParsingResult result : obligationResults) {
                if (result == null) {
                    continue;
                }

                Release release = result.getRelease();
                String name = release == null ? null : release.getName();
                String version = release == null ? null : release.getVersion();

                if (result.getStatus() != ObligationInfoRequestStatus.SUCCESS) {
                    errors.add(createError(
                            "obligations",
                            name,
                            version,
                            result.getStatus(),
                            result.getMessage(),
                            excludeReleaseVersion));
                    continue;
                }

                ObjectNode group = OBJECT_MAPPER.createObjectNode();
                group.set("release",
                        createReleaseReference(name, version, excludeReleaseVersion));

                ArrayNode items = group.putArray("items");
                for (ObligationAtProject obligation :
                        nullToEmptyList(result.getObligationsAtProject())) {
                    if (obligation != null) {
                        items.add(createObligation(obligation));
                    }
                }
                sortArray(items);
                obligations.add(group);
            }
        }

        new TreeMap<>(nullToEmptyMap(obligationsStatus)).forEach((key, status) -> {
            if (status != null) {
                ObjectNode entry = createObligationStatus(status);
                entry.put("key", key);
                statuses.add(entry);
            }
        });

        sortArray(obligations);
        sortArray(errors);

        try {
            return OBJECT_MAPPER.writerWithDefaultPrettyPrinter()
                    .writeValueAsString(report);
        } catch (JsonProcessingException exception) {
            SW360Exception failure =
                    new SW360Exception("Could not serialize the JSON clearing report");
            failure.initCause(exception);
            throw failure;
        }
    }

    // Copy only report fields rather than serializing the entire Thrift object.
    private ObjectNode createProject(Project project) {
        ObjectNode node = OBJECT_MAPPER.createObjectNode();
        node.put("name", project.getName());
        node.put("version", project.getVersion());
        node.put("businessUnit", project.getBusinessUnit());
        node.put("description", project.getDescription());
        node.put("licenseInfoHeaderText", project.getLicenseInfoHeaderText());
        node.put("obligationsText", project.getObligationsText());
        return node;
    }

    private ObjectNode createClearing(Project project) {
        ObjectNode node = OBJECT_MAPPER.createObjectNode();
        node.put("summary", project.getClearingSummary());
        node.put("specialRisksOSS", project.getSpecialRisksOSS());
        node.put("generalRisks3rdParty", project.getGeneralRisks3rdParty());
        node.put("specialRisks3rdParty", project.getSpecialRisks3rdParty());
        node.put("deliveryChannels", project.getDeliveryChannels());
        node.put("remarksAdditionalRequirements",
                project.getRemarksAdditionalRequirements());
        return node;
    }

    private ObjectNode createRelease(
            LicenseInfoParsingResult result, boolean excludeReleaseVersion) {
        ObjectNode node = createReleaseReference(
                result.getName(), result.getVersion(), excludeReleaseVersion);
        node.put("vendor", result.getVendor());
        node.put("componentType", result.getComponentType());

        ArrayNode filenames = node.putArray("sourceFiles");
        ArrayNode copyrights = node.putArray("copyrights");
        ArrayNode licenses = node.putArray("licenses");

        LicenseInfo info = result.getLicenseInfo();
        if (info != null) {
            addStrings(filenames, info.getFilenames());
            addStrings(copyrights, info.getCopyrights());

            for (LicenseNameWithText license :
                    nullToEmptySet(info.getLicenseNamesWithTexts())) {
                if (license == null) {
                    continue;
                }
                ObjectNode entry = OBJECT_MAPPER.createObjectNode();
                entry.put("name", license.getLicenseName());
                entry.put("spdxId", license.getLicenseSpdxId());
                entry.put("text", license.getLicenseText());
                entry.put("acknowledgements", license.getAcknowledgements());
                addStrings(entry.putArray("sourceFiles"), license.getSourceFiles());
                licenses.add(entry);
            }
        }
        sortArray(licenses);
        return node;
    }

    private ObjectNode createObligation(ObligationAtProject obligation) {
        ObjectNode node = OBJECT_MAPPER.createObjectNode();
        node.put("id", obligation.getId());
        node.put("topic", obligation.getTopic());
        node.put("text", obligation.getText());
        node.put("type", obligation.getType());
        addStrings(node.putArray("licenseIds"), obligation.getLicenseIDs());

        if (obligation.getObligationStatusInfo() == null) {
            node.putNull("statusInfo");
        } else {
            node.set("statusInfo",
                    createObligationStatus(obligation.getObligationStatusInfo()));
        }
        return node;
    }

    private ObjectNode createObligationStatus(ObligationStatusInfo status) {
        ObjectNode node = OBJECT_MAPPER.createObjectNode();
        node.put("text", status.getText());
        node.put("status", enumName(status.getStatus()));
        node.put("action", status.getAction());
        node.put("comment", status.getComment());
        node.put("level", enumName(status.getObligationLevel()));
        node.put("type", enumName(status.getObligationType()));
        addStrings(node.putArray("licenseIds"), status.getLicenseIds());
        return node;
    }

    private ObjectNode createReleaseReference(
            String name, String version, boolean excludeReleaseVersion) {
        ObjectNode node = OBJECT_MAPPER.createObjectNode();
        node.put("name", name);
        if (!excludeReleaseVersion) {
            node.put("version", version);
        }
        return node;
    }

    private ObjectNode createError(
            String source,
            String name,
            String version,
            Enum<?> status,
            String message,
            boolean excludeReleaseVersion) {
        ObjectNode node = OBJECT_MAPPER.createObjectNode();
        node.put("source", source);
        node.set("release",
                createReleaseReference(name, version, excludeReleaseVersion));
        node.put("status", enumName(status));
        node.put("message", message);
        return node;

    }

    private String enumName(Enum<?> value) {
        return value == null ? null : value.name();
    }

    private void addStrings(ArrayNode array, Collection<String> values) {
        if (values != null) {
            values.stream()
                    .filter(Objects::nonNull)
                    .distinct()
                    .sorted()
                    .forEach(array::add);
        }
    }

    private void sortArray(ArrayNode array) {
        List<JsonNode> entries = new ArrayList<>();
        array.forEach(entries::add);
        entries.sort(Comparator.comparing(JsonNode::toString));
        array.removeAll();
        entries.forEach(array::add);
    }

}
