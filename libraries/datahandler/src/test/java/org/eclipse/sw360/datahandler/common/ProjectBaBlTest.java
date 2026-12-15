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
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.Map;
import java.util.Set;

import static org.eclipse.sw360.datahandler.common.SW360ConfigKeys.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mockStatic;

class ProjectBaBlTest {
    @Test
    void parsesAndTrimsOptionsWithoutSplittingSpacesOrCommas() {
        assertEquals(Set.of("SHS DI DnA", "Area, Line"), ProjectBaBl.parseOptions("[\" SHS DI DnA \",\"Area, Line\"]"));
    }

    @Test
    void rejectsInvalidConfiguration() {
        for (String json : new String[] {null, "", "{}", "[1]", "[null]", "[\"\"]", "[\" \"]", "[\"A\",\" A \"]", "[A]", "['A']"}) {
            assertThrows(IllegalArgumentException.class, () -> ProjectBaBl.parseOptions(json));
        }
    }

    @Test
    void requiresSelectionOnCreationAndRejectsUnknownOptions() throws Exception {
        try (MockedStatic<SW360Utils> config = configuration("[\"SHS DI DnA\"]")) {
            for (String value : new String[] {null, "", " ", "Unknown"}) {
                SW360Exception error = assertThrows(SW360Exception.class,
                        () -> ProjectBaBl.validate(new Project().setBaBl(value), null));
                assertEquals(400, error.getErrorCode());
            }
            Project project = new Project().setBaBl(" SHS DI DnA ");
            ProjectBaBl.validate(project, null);
            assertEquals("SHS DI DnA", project.getBaBl());
        }
    }

    @Test
    void distinguishesConfigurationFailureFromInvalidSelection() throws Exception {
        try (MockedStatic<SW360Utils> config = configuration("[1]")) {
            assertEquals(503, assertThrows(SW360Exception.class,
                    () -> ProjectBaBl.validateSelection("A")).getErrorCode());
        }
    }

    @Test
    void neitherRequiresNorValidatesWhenNoOptionsAreConfigured() throws Exception {
        for (String options : new String[] {"[]", "", null}) {
            try (MockedStatic<SW360Utils> config = configuration(options)) {
                assertFalse(ProjectBaBl.isEnabled());
                Project withoutValue = new Project().setBaBl(" ");
                ProjectBaBl.validate(withoutValue, null);
                assertNull(withoutValue.getBaBl());
                Project withValue = new Project().setBaBl(" Any ").setAdditionalData(Map.of("BA BL", "Any"));
                ProjectBaBl.validate(withValue, null);
                assertEquals("Any", withValue.getBaBl());
            }
        }
    }

    @Test
    void preservesMissingAndRetiredHistoricalValuesWithoutConfigurationAccess() throws Exception {
        try (MockedStatic<SW360Utils> config = mockStatic(SW360Utils.class)) {
            Project missing = new Project();
            ProjectBaBl.validate(missing.deepCopy().setBaBl(""), missing);
            Project retired = new Project().setBaBl("Retired");
            ProjectBaBl.validate(retired.deepCopy().setDescription("Changed"), retired);
            config.verifyNoInteractions();
        }
    }

    @Test
    void validatesChangesAndPreventsClearingAnAssignedValue() throws Exception {
        try (MockedStatic<SW360Utils> config = configuration("[\"Current\"]")) {
            Project original = new Project().setBaBl("Retired");
            ProjectBaBl.validate(original.deepCopy().setBaBl("Current"), original);
            assertThrows(SW360Exception.class, () -> ProjectBaBl.validate(original.deepCopy().setBaBl(""), original));
            assertThrows(SW360Exception.class, () -> ProjectBaBl.validate(original.deepCopy(), null));
        }
    }

    @Test
    void reservesConfiguredLegacyKeysButPreservesUnrelatedDataAndHistoricalEntries() throws Exception {
        try (MockedStatic<SW360Utils> config = configuration("[\"Current\"]")) {
            Project project = new Project().setBaBl("Current").setAdditionalData(Map.of("BA BL", "Current"));
            assertThrows(SW360Exception.class, () -> ProjectBaBl.validate(project, null));
            ProjectBaBl.validate(project.deepCopy().setDescription("Changed"), project);
            ProjectBaBl.validate(project.deepCopy().setAdditionalData(Map.of("Other", "Value")), project);
        }
    }

    private MockedStatic<SW360Utils> configuration(String options) throws SW360Exception {
        MockedStatic<SW360Utils> config = mockStatic(SW360Utils.class);
        config.when(() -> SW360Utils.getConfigByKey(UI_PROJECT_BA_BL)).thenReturn(options);
        config.when(() -> SW360Utils.getConfigByKey(UI_PROJECT_BA_BL_LEGACY_KEYS)).thenReturn("[\"BA BL\"]");
        return config;
    }
}
