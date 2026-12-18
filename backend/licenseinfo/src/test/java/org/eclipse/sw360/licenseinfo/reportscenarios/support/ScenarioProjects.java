/*
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.licenseinfo.reportscenarios.support;

import org.eclipse.sw360.datahandler.thrift.projects.Project;

/**
 * Project inputs for rendering disclosures with and without a version.
 */
public final class ScenarioProjects {

    public static final String HEADER_TEXT = "SCENARIO-HEADER: dummy license info header for report-scenario tests.";
    public static final String OBLIGATIONS_TEXT = "SCENARIO-OBLIGATIONS: dummy obligations text.";

    private ScenarioProjects() {
    }

    /**
     * P-FLAT 1.0 - flat project with explicit header and obligations text, i.e. the state
     * {@code LicenseInfoHandler.fillDefaults} guarantees before any generator is called.
     */
    public static Project flat() {
        return new Project().setId("p-flat").setName("P-FLAT").setVersion("1.0")
                .setLicenseInfoHeaderText(HEADER_TEXT).setObligationsText(OBLIGATIONS_TEXT);
    }

    /** P-NOVER - project without a version. */
    public static Project withoutVersion() {
        return new Project().setId("p-nover").setName("P-NOVER")
                .setLicenseInfoHeaderText(HEADER_TEXT).setObligationsText(OBLIGATIONS_TEXT);
    }
}
