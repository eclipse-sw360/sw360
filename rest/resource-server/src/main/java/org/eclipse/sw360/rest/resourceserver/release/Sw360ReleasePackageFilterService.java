/*
 * Copyright Sandip Mandal, 2026.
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

import org.apache.commons.lang3.StringUtils;
import org.eclipse.sw360.datahandler.thrift.packages.Package;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class Sw360ReleasePackageFilterService {

    List<Package> filterPackages(List<Package> packages, String vendor, String packageName,
                                 String packageManager, String licenseIds) {
        Set<String> licenses = StringUtils.isEmpty(licenseIds) ? Set.of() : Arrays.stream(licenseIds.split(","))
                .map(String::trim)
                .collect(Collectors.toSet());

        // Pagination sorts the results in place, so return a mutable copy.
        return packages.stream()
                .filter(pkg -> StringUtils.isEmpty(vendor) || (pkg.getVendor() != null
                        && containsIgnoreCase(pkg.getVendor().getShortname(), vendor)))
                .filter(pkg -> StringUtils.isEmpty(packageName) || containsIgnoreCase(pkg.getName(), packageName))
                .filter(pkg -> StringUtils.isEmpty(packageManager) || (pkg.getPackageManager() != null
                        && pkg.getPackageManager().toString().equals(packageManager)))
                .filter(pkg -> StringUtils.isEmpty(licenseIds) || (pkg.getLicenseIds() != null
                        && !Collections.disjoint(pkg.getLicenseIds(), licenses)))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private boolean containsIgnoreCase(String value, String filter) {
        return value != null && value.toLowerCase().contains(filter.toLowerCase());
    }
}
