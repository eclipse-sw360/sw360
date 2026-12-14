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
package org.eclipse.sw360.licenseinfo.reportscenarios.support;

import static org.mockito.Mockito.mock;

import java.net.MalformedURLException;
import java.util.List;
import java.util.Set;

import org.eclipse.sw360.datahandler.db.AttachmentDatabaseHandler;
import org.eclipse.sw360.datahandler.db.ComponentDatabaseHandler;
import org.eclipse.sw360.datahandler.db.ProjectDatabaseHandler;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseNameWithText;
import org.eclipse.sw360.licenseinfo.LicenseInfoHandler;

/**
 * Exposes the protected post-processing steps of {@link LicenseInfoHandler} that sit
 * between the parser and the generators: license-level exclusion from the attachment
 * usage ({@code filterLicenses}) and removal of empty license elements
 * ({@code filterEmptyLicenses}). The database handlers are Mockito mocks; the two
 * methods under test do not touch them.
 */
public final class HandlerAccess extends LicenseInfoHandler {

    private HandlerAccess() throws MalformedURLException {
        super(mock(AttachmentDatabaseHandler.class), mock(ComponentDatabaseHandler.class),
                mock(ProjectDatabaseHandler.class));
    }

    public static HandlerAccess create() {
        try {
            return new HandlerAccess();
        } catch (MalformedURLException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Applies the license-level exclusion of one attachment usage, as the handler does per attachment. */
    public LicenseInfoParsingResult exclude(LicenseInfoParsingResult result, Set<LicenseNameWithText> excluded) {
        return filterLicenses(result, excluded);
    }

    /** Removes completely empty license elements in place, as the handler does right after parsing. */
    public List<LicenseInfoParsingResult> dropEmptyLicenses(List<LicenseInfoParsingResult> results) {
        filterEmptyLicenses(results);
        return results;
    }
}
