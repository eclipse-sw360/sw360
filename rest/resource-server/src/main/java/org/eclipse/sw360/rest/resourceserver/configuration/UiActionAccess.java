/*
 * Copyright Siemens Healthineers AG, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.rest.resourceserver.configuration;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.apache.thrift.TException;
import org.eclipse.sw360.datahandler.common.SW360ConfigKeys;
import org.eclipse.sw360.datahandler.thrift.ConfigFor;
import org.eclipse.sw360.datahandler.thrift.ProjectPackageRelationship;
import org.eclipse.sw360.datahandler.thrift.ProjectReleaseRelationship;
import org.eclipse.sw360.datahandler.thrift.ThriftClients;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.eclipse.sw360.datahandler.thrift.projects.Project;
import org.eclipse.sw360.datahandler.thrift.projects.ProjectProjectRelationship;
import org.eclipse.sw360.rest.resourceserver.core.BadRequestClientException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class UiActionAccess {
    private static final Set<String> REQUIRED_CREATE_FIELDS =
            Set.of("name", "visibility", "projectType", "state", "businessUnit");
    private static final List<String> PROJECT_FIELDS = List.of(
            "name", "version", "visibility", "projectType", "state", "businessUnit", "tag", "description",
            "domain", "vendorId", "projectResponsible", "projectOwner", "ownerAccountingUnit", "ownerGroup",
            "ownerCountry", "leadArchitect", "moderators", "contributors", "securityResponsibles",
            "enableSvm", "enableVulnerabilitiesDisplay", "externalUrls", "externalIds", "additionalData",
            "roles", "clearingState", "clearingTeam", "preevaluationDeadline", "clearingSummary",
            "specialRisksOSS", "generalRisks3rdParty", "specialRisks3rdParty", "deliveryChannels",
            "remarksAdditionalRequirements", "systemTestStart", "systemTestEnd", "deliveryStart",
            "phaseOutSince", "licenseInfoHeaderText", "linkedProjects", "linkedReleases",
            "dependencyNetwork", "packageIds");
    private final SW360ConfigurationsService configurationsService;
    private final ObjectMapper objectMapper;
    private final UiCustomizationClientExemption clientExemption;

    public void requireEnabled(String... elementIds) throws TException {
        if (clientExemption.isExempt()) return;
        JsonNode elements = getElements();
        for (String id : elementIds) {
            JsonNode element = elements.path(id);
            boolean hidden = isFlagSet(element, "hidden");
            boolean locked = isFlagSet(element, "locked");
            if (hidden || locked) {
                throw new AccessDeniedException("This action is disabled by the administrator");
            }
        }
    }

    public boolean restrictProjectFields(Map<String, Object> request, Project existing) throws TException {
        if (clientExemption.isExempt()) return false;
        JsonNode elements = getElements();
        boolean nameRestricted = isRestricted(elements.path("projects.fields.name"));
        boolean versionRestricted = isRestricted(elements.path("projects.fields.version"));
        for (String field : PROJECT_FIELDS) {
            if (existing == null && REQUIRED_CREATE_FIELDS.contains(field)) {
                continue;
            }
            if (!isProjectFieldRestricted(elements, field)) {
                continue;
            }
            preserveProjectField(request, field, existing, elements);
        }
        restrictProjectLinks(request, existing, elements);
        return nameRestricted && versionRestricted;
    }

    public void requireProjectLinkChanges(Project requested, Project existing) throws TException {
        if (clientExemption.isExempt()) return;
        Map<String, Object> request = new HashMap<>();
        if (requested.isSetLinkedProjects()) request.put("linkedProjects", requested.getLinkedProjects());
        if (requested.isSetReleaseIdToUsage()) request.put("linkedReleases", requested.getReleaseIdToUsage());
        if (requested.isSetPackageIds()) request.put("packageIds", requested.getPackageIds());
        restrictProjectLinks(request, existing, getElements());
    }

    public void restrictProjectNetworkChanges(Project requested, Project existing) throws TException {
        if (clientExemption.isExempt()) return;
        Project baseline = existing;
        if (existing != null && isEmptyValue(existing.getReleaseRelationNetwork()) && existing.isSetReleaseIdToUsage()) {
            baseline = existing.deepCopy();
            var nodes = objectMapper.createArrayNode();
            ObjectNode rows = linkRows(existing.getReleaseIdToUsage());
            for (String id : fieldNames(rows)) {
                ObjectNode node = nodes.addObject().put("releaseId", id);
                node.set("releaseRelationship", rows.path(id).path("releaseRelation"));
                node.set("mainlineState", rows.path(id).path("mainlineState"));
                node.set("comment", rows.path(id).path("comment"));
                node.putArray("releaseLink");
            }
            baseline.setReleaseRelationNetwork(nodes.toString());
        }
        Map<String, Object> request = new HashMap<>();
        request.put("releaseRelationNetwork", requested.getReleaseRelationNetwork());
        restrictProjectLinks(request, baseline, getElements());
        if (request.get("releaseRelationNetwork") instanceof String network) requested.setReleaseRelationNetwork(network);
    }

    private void restrictProjectLinks(Map<String, Object> request, Project existing, JsonNode elements) throws TException {
        Map<String, String> releaseComponents = new HashMap<>();
        for (String field : List.of("linkedProjects", "linkedReleases", "releaseIdToUsage", "packageIds")) {
            if (!request.containsKey(field)) continue;
            String table = switch (field) {
                case "linkedProjects" -> "linked-projects";
                case "packageIds" -> "linked-packages";
                default -> "linked-releases";
            };
            Object previous = existing == null ? null : switch (field) {
                case "linkedProjects" -> existing.getLinkedProjects();
                case "packageIds" -> existing.getPackageIds();
                default -> existing.getReleaseIdToUsage();
            };
            ObjectNode rows = linkRows(request.get(field));
            ObjectNode oldRows = linkRows(previous);
            checkMembership(elements, table, fieldNames(oldRows), fieldNames(rows), releaseComponents);
            for (String id : fieldNames(rows)) {
                JsonNode value = rows.get(id);
                if (value.isTextual()) {
                    ObjectNode relationship = objectMapper.createObjectNode();
                    relationship.put("linked-projects".equals(table) ? "projectRelationship" : "releaseRelation", value.asText());
                    rows.set(id, relationship);
                    value = relationship;
                }
                if (!(value instanceof ObjectNode row)) throw new BadRequestClientException("Invalid linked relationship");
                JsonNode oldRow = oldRows.path(id);
                List<String> properties = switch (table) {
                    case "linked-projects" -> List.of("projectRelationship", "enableSvm");
                    case "linked-packages" -> List.of("comment");
                    default -> List.of("releaseRelation", "mainlineState", "comment");
                };
                for (String property : properties) {
                    preserveLinkValue(elements, table, property, property, row, oldRow);
                }
            }
            request.put(field, objectMapper.convertValue(rows, new TypeReference<Map<String, Object>>() {}));
        }
        for (String field : List.of("dependencyNetwork", "releaseRelationNetwork")) {
            if (!request.containsKey(field)) continue;
            JsonNode proposed = networkTree(request.get(field));
            JsonNode previous = networkTree(existing == null ? null : existing.getReleaseRelationNetwork());
            restrictNetwork(proposed, previous, elements, true, releaseComponents);
            request.put(field, "releaseRelationNetwork".equals(field) ? proposed.toString()
                    : objectMapper.convertValue(proposed, Object.class));
        }
    }

    private ObjectNode linkRows(Object value) {
        if (value == null) return objectMapper.createObjectNode();
        JsonNode node = objectMapper.valueToTree(value);
        if (!(node instanceof ObjectNode rows)) throw new BadRequestClientException("Invalid linked relationships");
        if (value instanceof Map<?, ?> relationships) {
            for (Map.Entry<?, ?> entry : relationships.entrySet()) {
                if (!(rows.get(String.valueOf(entry.getKey())) instanceof ObjectNode row)) continue;
                // Typed updates are complete values; omitted nulls must still be checked for clearing.
                if (entry.getValue() instanceof ProjectReleaseRelationship relationship) {
                    row.set("comment", objectMapper.valueToTree(relationship.getComment()));
                    row.set("releaseRelation", objectMapper.valueToTree(relationship.getReleaseRelation()));
                    row.set("mainlineState", objectMapper.valueToTree(relationship.getMainlineState()));
                } else if (entry.getValue() instanceof ProjectProjectRelationship relationship) {
                    row.set("projectRelationship", objectMapper.valueToTree(relationship.getProjectRelationship()));
                    row.set("enableSvm", objectMapper.valueToTree(relationship.isEnableSvm()));
                } else if (entry.getValue() instanceof ProjectPackageRelationship relationship) {
                    row.set("comment", objectMapper.valueToTree(relationship.getComment()));
                }
            }
        }
        return rows;
    }

    private static Set<String> fieldNames(ObjectNode node) {
        Set<String> names = new HashSet<>();
        node.fieldNames().forEachRemaining(names::add);
        return names;
    }

    private void checkMembership(JsonNode elements, String table, Set<String> previous, Set<String> proposed,
            Map<String, String> releaseComponents) throws TException {
        boolean added = !previous.containsAll(proposed);
        boolean removed = !proposed.containsAll(previous);
        if (added) requireLinkAction(elements, table, "add");
        if (removed) requireLinkAction(elements, table, "delete");
        if (added && removed && "linked-releases".equals(table) && columnRestricted(elements, table, "version")) {
            Set<String> addedIds = new HashSet<>(proposed);
            addedIds.removeAll(previous);
            Set<String> removedIds = new HashSet<>(previous);
            removedIds.removeAll(proposed);
            if (!releaseReplacements(addedIds, removedIds, releaseComponents).isEmpty()) {
                throw restrictedColumn(elements, table, "version");
            }
        }
    }

    private void requireLinkAction(JsonNode elements, String table, String action) {
        JsonNode setting = elements.path("projects." + table + ".actions." + action);
        boolean hidden = isFlagSet(setting, "hidden");
        boolean locked = isFlagSet(setting, "locked");
        boolean restrictedActionColumn = ("delete".equals(action) || "add-child".equals(action))
                && columnRestricted(elements, table, "actions");
        if (hidden || locked) {
            throw new AccessDeniedException("The '" + action + "' action for " + tableName(table)
                    + " is disabled by UI customization");
        }
        if (restrictedActionColumn) throw restrictedColumn(elements, table, "actions");
    }

    private boolean columnRestricted(JsonNode elements, String table, String column) {
        return isRestricted(elements.path("projects." + table + ".columns." + column));
    }

    private void preserveLinkValue(JsonNode elements, String table, String column, String property, ObjectNode row, JsonNode previous) {
        if (!columnRestricted(elements, table, column)) return;
        JsonNode value = previous.get(property);
        if ("linked-packages".equals(table) && "comment".equals(column) && (value == null || value.isNull())) {
            JsonNode proposed = row.get(property);
            if (proposed != null && !proposed.isNull() && !(proposed.isTextual() && proposed.asText().isEmpty())) {
                throw restrictedColumn(elements, table, column);
            }
            if (value == null) row.remove(property);
            else row.set(property, value);
            return;
        }
        if (value == null || value.isNull()) {
            value = switch (column) {
                case "projectRelationship", "releaseRelation" -> objectMapper.valueToTree("CONTAINED");
                case "mainlineState" -> objectMapper.valueToTree("OPEN");
                case "enableSvm" -> objectMapper.valueToTree(true);
                default -> objectMapper.valueToTree("");
            };
        }
        JsonNode proposed = row.get(property);
        boolean sameEnum = proposed != null && proposed.isTextual() && value.isTextual()
                && Set.of("projectRelationship", "releaseRelation", "mainlineState").contains(column)
                && proposed.asText().equalsIgnoreCase(value.asText());
        if (proposed != null && !proposed.equals(value) && !sameEnum
                && !("comment".equals(column) && proposed.isNull() && value.asText().isEmpty())) {
            throw restrictedColumn(elements, table, column);
        }
        row.set(property, value);
    }

    private JsonNode networkTree(Object value) {
        Object normalized = normalizeNetwork(value);
        JsonNode tree = objectMapper.valueToTree(normalized);
        if (!tree.isArray()) throw new BadRequestClientException("Invalid dependency network");
        return tree;
    }

    private Map<String, ObjectNode> networkRows(JsonNode nodes) {
        Map<String, ObjectNode> result = new LinkedHashMap<>();
        if (nodes.isMissingNode() || nodes.isNull()) return result;
        if (!nodes.isArray()) throw new BadRequestClientException("Invalid dependency network children");
        for (JsonNode node : nodes) {
            if (!(node instanceof ObjectNode row) || !row.path("releaseId").isTextual()) {
                throw new BadRequestClientException("Invalid dependency network node");
            }
            if (result.put(row.path("releaseId").asText(), row) != null) {
                throw new BadRequestClientException("Duplicate dependency network node");
            }
        }
        return result;
    }

    private void restrictNetwork(JsonNode proposed, JsonNode previous, JsonNode elements, boolean root,
            Map<String, String> releaseComponents) throws TException {
        Map<String, ObjectNode> rows = networkRows(proposed);
        Map<String, ObjectNode> oldRows = networkRows(previous);
        Set<String> added = new HashSet<>(rows.keySet());
        added.removeAll(oldRows.keySet());
        Set<String> removed = new HashSet<>(oldRows.keySet());
        removed.removeAll(rows.keySet());
        if (!added.isEmpty()) requireLinkAction(elements, "linked-releases", root ? "add" : "add-child");
        if (!removed.isEmpty()) requireLinkAction(elements, "linked-releases", "delete");
        boolean versionRestricted = columnRestricted(elements, "linked-releases", "version");
        boolean restrictedValues = List.of("releaseRelation", "mainlineState", "comment").stream()
                .anyMatch(column -> columnRestricted(elements, "linked-releases", column));
        Map<String, String> replacements = Map.of();
        if (!added.isEmpty() && !removed.isEmpty() && (versionRestricted || restrictedValues)) {
            replacements = releaseReplacements(added, removed, releaseComponents);
            if (versionRestricted && !replacements.isEmpty()) {
                throw restrictedColumn(elements, "linked-releases", "version");
            }
        }
        for (Map.Entry<String, ObjectNode> entry : rows.entrySet()) {
            ObjectNode row = entry.getValue();
            JsonNode oldRow = oldRows.get(entry.getKey());
            if (oldRow == null && replacements.containsKey(entry.getKey())) {
                oldRow = oldRows.get(replacements.get(entry.getKey()));
            }
            if (oldRow == null) oldRow = objectMapper.createObjectNode();
            preserveLinkValue(elements, "linked-releases", "releaseRelation", "releaseRelationship", row, oldRow);
            preserveLinkValue(elements, "linked-releases", "mainlineState", "mainlineState", row, oldRow);
            preserveLinkValue(elements, "linked-releases", "comment", "comment", row, oldRow);
            restrictNetwork(row.path("releaseLink"), oldRow.path("releaseLink"), elements, false, releaseComponents);
        }
    }

    private Map<String, String> releaseReplacements(Set<String> added, Set<String> removed,
            Map<String, String> releaseComponents) throws TException {
        Set<String> missing = new HashSet<>(added);
        missing.addAll(removed);
        missing.removeAll(releaseComponents.keySet());
        if (!missing.isEmpty()) {
            for (Release release : ThriftClients.makeComponentClient().getReleasesByIdsForExport(missing)) {
                if (release != null && release.isSetId() && release.isSetComponentId()
                        && !release.getComponentId().isBlank()) {
                    releaseComponents.put(release.getId(), release.getComponentId());
                }
            }
            if (!releaseComponents.keySet().containsAll(missing)) {
                throw new BadRequestClientException("Unable to identify components for linked releases");
            }
        }
        Map<String, String> replacements = new HashMap<>();
        Set<String> matchedRemoved = new HashSet<>();
        for (String addedId : added) {
            List<String> matches = removed.stream()
                    .filter(id -> releaseComponents.get(id).equals(releaseComponents.get(addedId)))
                    .toList();
            if (matches.size() > 1 || (matches.size() == 1 && !matchedRemoved.add(matches.get(0)))) {
                throw new BadRequestClientException("Cannot match multiple release versions in the same update");
            }
            if (!matches.isEmpty()) replacements.put(addedId, matches.get(0));
        }
        return replacements;
    }

    public void requireProjectFieldEditable(String... fields) throws TException {
        if (clientExemption.isExempt()) return;
        JsonNode elements = getElements();
        for (String field : fields) {
            if (isProjectFieldRestricted(elements, field)) {
                throw restrictedProjectField(elements, field);
            }
        }
    }

    private static Project._Fields projectField(String field) {
        return switch (field) {
            case "visibility" -> Project._Fields.VISBILITY;
            case "linkedReleases" -> Project._Fields.RELEASE_ID_TO_USAGE;
            case "dependencyNetwork" -> Project._Fields.RELEASE_RELATION_NETWORK;
            default -> Objects.requireNonNull(Project._Fields.findByName(field));
        };
    }

    private boolean isProjectFieldRestricted(JsonNode elements, String field) {
        if ("linkedReleases".equals(field) || "dependencyNetwork".equals(field)) {
            boolean releasesRestricted = isRestricted(elements.path("projects.fields.linkedReleases"));
            boolean networkRestricted = isRestricted(elements.path("projects.fields.dependencyNetwork"));
            return releasesRestricted || networkRestricted;
        }
        return isRestricted(elements.path("projects.fields." + field));
    }

    private void preserveProjectField(Map<String, Object> request, String field, Project existing, JsonNode elements) {
        Project._Fields thriftField = projectField(field);
        String rawName = thriftField.getFieldName();
        Set<String> requestKeys = new HashSet<>(List.of(field, rawName));
        if ("projectResponsible".equals(field)) {
            requestKeys.add("projectManager");
        }
        for (String key : requestKeys) {
            if (!request.containsKey(key)) {
                continue;
            }
            Object value = request.get(key);
            Object previous = existing == null ? null : existing.getFieldValue(thriftField);
            Object proposed;
            if ("dependencyNetwork".equals(field)) {
                proposed = normalizeNetwork(value);
                previous = normalizeNetwork(previous);
            } else if ("name".equals(field) || "version".equals(field)) {
                if (value != null && !(value instanceof String)) {
                    throw restrictedProjectField(elements, field, key);
                }
                proposed = value;
            } else {
                Map<String, Object> singleField = new HashMap<>();
                singleField.put(field, value);
                Project candidate = objectMapper.copy()
                        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                        .convertValue(singleField, Project.class);
                proposed = candidate.getFieldValue(thriftField);
            }
            boolean defaultBoolean = existing == null
                    && ("enableSvm".equals(field) || "enableVulnerabilitiesDisplay".equals(field))
                    && Boolean.FALSE.equals(proposed);
            if (!defaultBoolean && !(isEmptyValue(proposed) && isEmptyValue(previous))
                    && !Objects.equals(proposed, previous)) {
                throw restrictedProjectField(elements, field, key);
            }
            request.remove(key);
        }
    }

    private Object normalizeNetwork(Object value) {
        if (isEmptyValue(value)) {
            return objectMapper.valueToTree(List.of());
        }
        if (value instanceof String json) {
            try {
                return objectMapper.readTree(json);
            } catch (IOException exception) {
                throw new IllegalStateException("Invalid stored dependency network", exception);
            }
        }
        return objectMapper.valueToTree(value);
    }

    private static boolean isEmptyValue(Object value) {
        return value == null || "".equals(value)
                || (value instanceof Collection<?> collection && collection.isEmpty())
                || (value instanceof Map<?, ?> map && map.isEmpty());
    }

    private boolean isRestricted(JsonNode element) {
        boolean hidden = isFlagSet(element, "hidden");
        boolean readOnly = isFlagSet(element, "readOnly");
        return hidden || readOnly;
    }

    private AccessDeniedException restrictedProjectField(JsonNode elements, String field) {
        return restrictedProjectField(elements, field, field);
    }

    private AccessDeniedException restrictedProjectField(JsonNode elements, String field, String requestField) {
        JsonNode setting = elements.path("projects.fields." + field);
        if ("linkedReleases".equals(field) || "dependencyNetwork".equals(field)) {
            JsonNode linkedSetting = elements.path("projects.fields."
                    + ("linkedReleases".equals(field) ? "dependencyNetwork" : "linkedReleases"));
            return restrictedField("Project field '" + requestField + "'", setting, linkedSetting);
        }
        return restrictedField("Project field '" + requestField + "'", setting);
    }

    private AccessDeniedException restrictedColumn(JsonNode elements, String table, String column) {
        return restrictedField("The '" + column + "' column in " + tableName(table),
                elements.path("projects." + table + ".columns." + column));
    }

    private AccessDeniedException restrictedField(String description, JsonNode... settings) {
        boolean hidden = false;
        boolean readOnly = false;
        for (JsonNode setting : settings) {
            hidden |= isFlagSet(setting, "hidden");
            readOnly |= isFlagSet(setting, "readOnly");
        }
        String restriction = hidden && readOnly ? "hidden and read-only" : hidden ? "hidden" : "read-only";
        return new AccessDeniedException(description + " is " + restriction);
    }

    private String tableName(String table) {
        return switch (table) {
            case "linked-projects" -> "linked projects";
            case "linked-releases" -> "linked releases";
            case "linked-packages" -> "linked packages";
            default -> throw new IllegalArgumentException("Unknown linked table");
        };
    }

    private boolean isFlagSet(JsonNode element, String flag) {
        if (!element.isMissingNode() && !element.isObject()) {
            throw new IllegalStateException("Invalid UI customization configuration");
        }
        JsonNode value = element.path(flag);
        if (!value.isMissingNode() && !value.isBoolean()) {
            throw new IllegalStateException("Invalid UI customization configuration");
        }
        return value.asBoolean(false);
    }

    private JsonNode getElements() throws TException {
        Map<String, String> config = configurationsService.getSW360ConfigFromDb(ConfigFor.UI_CONFIGURATION);
        if (config == null) {
            throw new IllegalStateException("UI configuration is unavailable");
        }
        String raw = config.get(SW360ConfigKeys.UI_CUSTOMIZATION);
        if (raw == null) {
            throw new IllegalStateException("UI customization configuration is unavailable");
        }
        try {
            JsonNode document = objectMapper.readTree(raw);
            if (document == null || !document.path("version").isIntegralNumber()
                    || document.path("version").asInt() != 1 || !document.path("elements").isObject()) {
                throw new IllegalStateException("Invalid UI customization configuration");
            }
            return document.path("elements");
        } catch (IOException e) {
            throw new IllegalStateException("Invalid UI customization configuration", e);
        }
    }
}
