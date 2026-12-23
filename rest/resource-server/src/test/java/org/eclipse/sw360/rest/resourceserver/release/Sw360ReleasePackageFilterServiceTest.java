/*
 * Copyright Soham Jadhav, 2026.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.rest.resourceserver.release;

import org.eclipse.sw360.datahandler.thrift.packages.Package;
import org.eclipse.sw360.datahandler.thrift.packages.PackageManager;
import org.eclipse.sw360.datahandler.thrift.vendors.Vendor;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class Sw360ReleasePackageFilterServiceTest {

    private final Sw360ReleasePackageFilterService service = new Sw360ReleasePackageFilterService();
    private final Package core = new Package().setName("Spring-Core")
            .setVendor(new Vendor().setShortname("Spring"))
            .setPackageManager(PackageManager.MAVEN)
            .setLicenseIds(Set.of("Apache-2.0"));
    private final Package web = new Package().setName("web-core")
            .setVendor(new Vendor().setShortname("Example"))
            .setPackageManager(PackageManager.NPM)
            .setLicenseIds(Set.of("MIT", "BSD-3-Clause"));
    private final List<Package> packages = List.of(core, new Package(), web);

    @Test
    void shouldPreserveOrderAndMissingFields_whenFiltersAreAbsentOrEmpty() {
        assertThat(service.filterPackages(packages, null, null, null, null)).containsExactlyElementsOf(packages);
        assertThat(service.filterPackages(packages, "", "", "", "")).containsExactlyElementsOf(packages);
    }

    @Test
    void shouldMatchVendorShortnameBySubstringIgnoringCase_whenVendorIsProvided() {
        Package unnamedVendor = new Package().setVendor(new Vendor());
        assertThat(service.filterPackages(List.of(core, unnamedVendor, new Package()), "pRi", null, null, null))
                .containsExactly(core);
    }

    @Test
    void shouldMatchPackageNameBySubstringIgnoringCase_whenNameIsProvided() {
        assertThat(service.filterPackages(packages, null, "CoRe", null, null)).containsExactly(core, web);
    }

    @Test
    void shouldRequireExactMatch_whenPackageManagerIsProvided() {
        assertThat(service.filterPackages(packages, null, null, "MAVEN", null)).containsExactly(core);
        assertThat(service.filterPackages(packages, null, null, "maven", null)).isEmpty();
    }

    @Test
    void shouldMatchAnyTrimmedLicenseId_whenMultipleIdsAreProvided() {
        assertThat(service.filterPackages(packages, null, null, null, "GPL-3.0, MIT ,MIT")).containsExactly(web);
        assertThat(service.filterPackages(packages, null, null, null, "mit")).isEmpty();
    }

    @Test
    void shouldRequireAllFiltersToMatchTheSamePackage_whenFiltersAreCombined() {
        assertThat(service.filterPackages(packages, "Spring", "core", "MAVEN", "MIT")).isEmpty();
        assertThat(service.filterPackages(packages, "Spring", "core", "MAVEN", "Apache-2.0")).containsExactly(core);
    }
}
