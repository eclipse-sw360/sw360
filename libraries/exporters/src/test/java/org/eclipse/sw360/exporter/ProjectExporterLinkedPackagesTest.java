/*
 * Copyright Triet Nguyen, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.exporter;

import org.eclipse.sw360.datahandler.common.SW360Utils;
import org.eclipse.sw360.datahandler.thrift.ProjectPackageRelationship;
import org.eclipse.sw360.datahandler.thrift.components.ComponentService;
import org.eclipse.sw360.datahandler.thrift.packages.Package;
import org.eclipse.sw360.datahandler.thrift.packages.PackageService;
import org.eclipse.sw360.datahandler.thrift.projects.Project;
import org.eclipse.sw360.datahandler.thrift.projects.ProjectService;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.eclipse.sw360.datahandler.common.SW360ConfigKeys.IS_PACKAGE_PORTLET_ENABLED;
import static org.eclipse.sw360.exporter.ProjectExporter.LINKED_PACKAGES_HEADER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProjectExporterLinkedPackagesTest {

    private final PackageService.Iface packageClient = mock(PackageService.Iface.class);
    private MockedStatic<SW360Utils> sw360Utils;

    @BeforeEach
    void setUp() {
        sw360Utils = mockStatic(SW360Utils.class, Answers.CALLS_REAL_METHODS);
        setPackagePortletEnabled(true);
    }

    @AfterEach
    void tearDown() {
        sw360Utils.close();
    }

    @Test
    void exportsNameAndVersionOfLinkedPackages() throws Exception {
        when(packageClient.getPackageWithReleaseByPackageIds(Set.of("p1", "p2")))
                .thenReturn(List.of(createPackage("p1", "spring-core", "6.2.0"), createPackage("p2", "lodash", "4.17.21")));

        Map<String, String> row = export(createProject("p1", "p2"));

        assertEquals("lodash (4.17.21), spring-core (6.2.0)", row.get(LINKED_PACKAGES_HEADER));
        verify(packageClient, times(1)).getPackageWithReleaseByPackageIds(Set.of("p1", "p2"));
    }

    @Test
    void omitsLinkedPackagesWhenPackagePortletIsDisabled() throws Exception {
        setPackagePortletEnabled(false);
        Project project = createProject("p1");
        project.setEnableSvm(true);

        Map<String, String> row = export(project);

        assertFalse(row.containsKey(LINKED_PACKAGES_HEADER));
        assertEquals("true", row.get("enable svm"));
    }

    @Test
    void exportsPackageIdWhenPackageIsMissing() throws Exception {
        when(packageClient.getPackageWithReleaseByPackageIds(Set.of("p1", "missing")))
                .thenReturn(List.of(createPackage("p1", "spring-core", "6.2.0")));

        Map<String, String> row = export(createProject("p1", "missing"));

        assertEquals("missing, spring-core (6.2.0)", row.get(LINKED_PACKAGES_HEADER));
    }

    private Map<String, String> export(Project project) throws Exception {
        ProjectExporter exporter = new ProjectExporter(mock(ComponentService.Iface.class),
                mock(ProjectService.Iface.class), packageClient, new User(), List.of(project), false);
        return exporter.makeRecords(List.of(project)).get(0);
    }

    private void setPackagePortletEnabled(boolean enabled) {
        sw360Utils.when(() -> SW360Utils.readConfig(IS_PACKAGE_PORTLET_ENABLED, true)).thenReturn(enabled);
    }

    private static Project createProject(String... packageIds) {
        Project project = new Project();
        project.setName("app");
        for (String id : packageIds) {
            project.putToPackageIds(id, new ProjectPackageRelationship());
        }
        return project;
    }

    private static Package createPackage(String id, String name, String version) {
        Package pkg = new Package();
        pkg.setId(id);
        pkg.setName(name);
        pkg.setVersion(version);
        return pkg;
    }
}
