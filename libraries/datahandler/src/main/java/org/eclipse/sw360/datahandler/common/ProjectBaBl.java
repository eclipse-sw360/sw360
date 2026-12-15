/*
 * Copyright SW360 Contributors, 2026.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.datahandler.common;

import org.eclipse.sw360.datahandler.thrift.SW360Exception;
import org.eclipse.sw360.datahandler.thrift.projects.Project;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

import static org.eclipse.sw360.datahandler.common.SW360ConfigKeys.UI_PROJECT_BA_BL;
import static org.eclipse.sw360.datahandler.common.SW360ConfigKeys.UI_PROJECT_BA_BL_LEGACY_KEYS;

public final class ProjectBaBl {
    private static final Gson GSON = new GsonBuilder().setStrictness(Strictness.STRICT).create();
    private static final Logger log = LogManager.getLogger(ProjectBaBl.class);
    private ProjectBaBl() {
    }

    public static Set<String> parseOptions(String json) {
        if (json == null) {
            throw new IllegalArgumentException("BA BL configuration is missing");
        }
        try {
            JsonElement array = GSON.fromJson(json, JsonElement.class);
            if (array == null || !array.isJsonArray()) {
                throw new IllegalArgumentException("BA BL lists must be JSON arrays");
            }
            Set<String> values = new LinkedHashSet<>();
            for (JsonElement entry : array.getAsJsonArray()) {
                if (!entry.isJsonPrimitive() || !entry.getAsJsonPrimitive().isString()
                        || entry.getAsString().isBlank() || !values.add(entry.getAsString().strip())) {
                    throw new IllegalArgumentException("BA BL lists must contain unique, nonblank strings");
                }
            }
            return values;
        } catch (JsonParseException e) {
            throw new IllegalArgumentException("BA BL lists must be JSON arrays of strings", e);
        }
    }

    private static Set<String> configuredValues(String key) throws SW360Exception {
        try {
            String value = SW360Utils.getConfigByKey(key);
            if (value == null || value.isBlank()) {
                return Set.of();
            }
            return parseOptions(value);
        } catch (IllegalArgumentException | SW360Exception e) {
            log.error("BA BL configuration lookup failed for {}", key, e);
            throw new SW360Exception("BA BL configuration is unavailable or invalid. Contact an administrator.")
                    .setErrorCode(503);
        }
    }

    /**
     * BA BL is an optional feature. It is switched on by configuring at least one option in
     * {@code ui.project.ba.bl}. Without options the field is neither required nor validated.
     */
    public static boolean isEnabled() throws SW360Exception {
        return !configuredValues(UI_PROJECT_BA_BL).isEmpty();
    }

    public static String validateSelection(String value) throws SW360Exception {
        Set<String> options = configuredValues(UI_PROJECT_BA_BL);
        if (options.isEmpty()) {
            return value == null || value.isBlank() ? null : value.strip();
        }
        if (value == null || value.isBlank()) {
            throw new SW360Exception("BA BL is required. Select a configured BA BL option.").setErrorCode(400);
        }
        String normalized = value.strip();
        if (!options.contains(normalized)) {
            throw new SW360Exception("BA BL must be one of the currently configured options.").setErrorCode(400);
        }
        return normalized;
    }

    public static void validate(Project project, Project original) throws SW360Exception {
        if (original == null || !Objects.equals(CommonUtils.nullToEmptyString(project.getBaBl()),
                CommonUtils.nullToEmptyString(original.getBaBl()))) {
            project.setBaBl(validateSelection(project.getBaBl()));
        }
        if (project.getAdditionalData() == null || project.getAdditionalData().isEmpty()
                || (original != null && Objects.equals(project.getAdditionalData(), original.getAdditionalData()))) {
            return;
        }
        if (!isEnabled()) {
            return;
        }
        for (String key : configuredValues(UI_PROJECT_BA_BL_LEGACY_KEYS)) {
            if (project.getAdditionalData().containsKey(key)
                    && (original == null || original.getAdditionalData() == null
                    || !original.getAdditionalData().containsKey(key)
                    || !Objects.equals(project.getAdditionalData().get(key), original.getAdditionalData().get(key)))) {
                throw new SW360Exception("BA BL must be maintained in the dedicated field, not Additional Data.")
                        .setErrorCode(400);
            }
        }
    }
}
