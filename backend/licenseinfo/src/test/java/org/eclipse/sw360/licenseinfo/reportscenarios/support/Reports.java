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

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.eclipse.sw360.datahandler.thrift.SW360Exception;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.OutputFormatVariant;
import org.eclipse.sw360.datahandler.thrift.projects.Project;
import org.eclipse.sw360.licenseinfo.outputGenerators.DocxGenerator;
import org.eclipse.sw360.licenseinfo.outputGenerators.TextGenerator;
import org.eclipse.sw360.licenseinfo.outputGenerators.XhtmlGenerator;

/**
 * Renders README OSS (DISCLOSURE variant) in the three formats discussed in the meeting
 * (TXT, HTML, Word) directly through the production generators.
 */
public final class Reports {

    private Reports() {
    }

    public static TextReport text(Project project, Collection<LicenseInfoParsingResult> results) {
        return text(project, results, Map.of(), false);
    }

    public static TextReport text(Project project, Collection<LicenseInfoParsingResult> results,
                                  Map<String, String> externalIds, boolean excludeReleaseVersion) {
        try {
            Object out = new TextGenerator(OutputFormatVariant.DISCLOSURE, "License information as TEXT")
                    .generateOutputFile(new ArrayList<>(results), project, List.of(), ScenarioFixtures.USER,
                            externalIds, Map.of(), "", excludeReleaseVersion);
            return new TextReport((String) out);
        } catch (SW360Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public static XhtmlReport xhtml(Project project, Collection<LicenseInfoParsingResult> results) {
        return xhtml(project, results, Map.of(), false);
    }

    public static XhtmlReport xhtml(Project project, Collection<LicenseInfoParsingResult> results,
                                    Map<String, String> externalIds, boolean excludeReleaseVersion) {
        try {
            Object out = new XhtmlGenerator(OutputFormatVariant.DISCLOSURE, "License information as XHTML")
                    .generateOutputFile(new ArrayList<>(results), project, List.of(), ScenarioFixtures.USER,
                            externalIds, Map.of(), "", excludeReleaseVersion);
            return new XhtmlReport((String) out);
        } catch (SW360Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public static DocxReport docx(Project project, Collection<LicenseInfoParsingResult> results) {
        try {
            Object out = new DocxGenerator(OutputFormatVariant.DISCLOSURE, "License information as DOCX")
                    .generateOutputFile(new ArrayList<>(results), project, List.of(), ScenarioFixtures.USER,
                            Map.of(), Map.of(), "", false);
            return new DocxReport((byte[]) out);
        } catch (SW360Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** Deep copies so the three generators never see objects mutated by a previous render. */
    public static List<LicenseInfoParsingResult> copies(Collection<LicenseInfoParsingResult> results) {
        return results.stream().map(LicenseInfoParsingResult::new).toList();
    }
}
