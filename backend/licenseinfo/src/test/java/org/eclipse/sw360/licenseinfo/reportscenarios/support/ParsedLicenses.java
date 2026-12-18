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

import java.util.List;
import java.util.Set;

import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseNameWithText;

/**
 * Small accessors for the licenses of a parsed CLI, null-safe for failed results.
 */
public final class ParsedLicenses {

    private ParsedLicenses() {
    }

    public static Set<LicenseNameWithText> of(LicenseInfoParsingResult result) {
        if (result.getLicenseInfo() == null || result.getLicenseInfo().getLicenseNamesWithTexts() == null) {
            return Set.of();
        }
        return result.getLicenseInfo().getLicenseNamesWithTexts();
    }

    public static List<String> names(LicenseInfoParsingResult result) {
        return of(result).stream().map(LicenseNameWithText::getLicenseName).toList();
    }

    public static List<LicenseNameWithText> named(LicenseInfoParsingResult result, String name) {
        return of(result).stream().filter(l -> name.equals(l.getLicenseName())).toList();
    }

    public static LicenseNameWithText single(LicenseInfoParsingResult result, String name) {
        List<LicenseNameWithText> matches = named(result, name);
        if (matches.size() != 1) {
            throw new AssertionError("Expected exactly one license named '" + name + "' but found " + matches.size()
                    + " in " + names(result));
        }
        return matches.get(0);
    }

    /** Exclusion entry as the attachment usage stores it (name, text and acknowledgement). */
    public static LicenseNameWithText exclusionOf(LicenseNameWithText license) {
        return new LicenseNameWithText().setLicenseName(license.getLicenseName())
                .setLicenseText(license.getLicenseText()).setAcknowledgements(license.getAcknowledgements());
    }

    public static Set<String> copyrights(LicenseInfoParsingResult result) {
        if (result.getLicenseInfo() == null || result.getLicenseInfo().getCopyrights() == null) {
            return Set.of();
        }
        return result.getLicenseInfo().getCopyrights();
    }
}
