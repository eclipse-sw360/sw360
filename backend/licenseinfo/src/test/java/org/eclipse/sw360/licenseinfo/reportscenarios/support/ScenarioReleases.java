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

import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.datahandler.thrift.vendors.Vendor;

/**
 * Release identities used to check attribution, version merging and duplicate records.
 */
public final class ScenarioReleases {

    public static final ReleaseCoordinates R_A = new ReleaseCoordinates("r-a", "Acme", "Comp-A", "1.0");
    public static final ReleaseCoordinates R_A2 = new ReleaseCoordinates("r-a2", "Acme", "Comp-A", "2.0");
    public static final ReleaseCoordinates R_B = new ReleaseCoordinates("r-b", "Acme", "Comp-B", "1.0");
    public static final ReleaseCoordinates R_C = new ReleaseCoordinates("r-c", null, "Comp-C", "1.0");
    public static final ReleaseCoordinates R_DUP = new ReleaseCoordinates("r-dup", "Acme", "Comp-B", "1.0");
    public static final ReleaseCoordinates R_OBL = new ReleaseCoordinates("r-obl", "Acme", "Comp-Obl", "1.0");
    public static final ReleaseCoordinates R_X = new ReleaseCoordinates("r-x", "Acme", "Comp-X", "1.0");
    public static final ReleaseCoordinates R_Y = new ReleaseCoordinates("r-y", "Acme", "Comp-Y", "1.0");

    private ScenarioReleases() {
    }

    /** Distinct releases for the holder-specific MIT texts. */
    public static ReleaseCoordinates mit(int index) {
        return new ReleaseCoordinates("r-m" + index, "Acme", "Mit-" + index, "1.0");
    }

    public record ReleaseCoordinates(String id, String vendor, String name, String version) {

        /** Long name as rendered by {@code OutputGenerator.getComponentLongName}. */
        public String longName() {
            StringBuilder sb = new StringBuilder();
            if (vendor != null && !vendor.isEmpty()) {
                sb.append(vendor).append(' ');
            }
            sb.append(name);
            if (version != null && !version.isEmpty()) {
                sb.append(' ').append(version);
            }
            return sb.toString();
        }

        public LicenseInfoParsingResult assignTo(LicenseInfoParsingResult result) {
            result.setVendor(vendor == null ? "" : vendor).setName(name).setVersion(version).setRelease(toRelease());
            return result;
        }

        public Release toRelease() {
            Release release = new Release().setId(id).setName(name).setVersion(version).setComponentId("component-" + name);
            if (vendor != null) {
                release.setVendor(new Vendor().setShortname(vendor).setFullname(vendor + " Inc.").setUrl("https://example.org"));
            }
            return release;
        }
    }
}
