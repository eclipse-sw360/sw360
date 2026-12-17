/*
 * Copyright Sourav Chandhok, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.rest.resourceserver.core;

import org.eclipse.sw360.datahandler.thrift.Quadratic;
import org.eclipse.sw360.datahandler.thrift.licenses.License;
import org.eclipse.sw360.rest.resourceserver.license.Sw360LicenseService;
import org.eclipse.sw360.rest.resourceserver.obligation.Sw360ObligationService;
import org.eclipse.sw360.rest.resourceserver.user.Sw360UserService;
import org.eclipse.sw360.rest.resourceserver.vendor.Sw360VendorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
public class RestControllerHelperLicensePatchTest {

    @Mock
    private Sw360UserService userService;

    @Mock
    private Sw360VendorService vendorService;

    @Mock
    private Sw360LicenseService licenseService;

    @Mock
    private Sw360ObligationService obligationService;

    private RestControllerHelper<License> helper;

    @BeforeEach
    public void setUp() {
        helper = new RestControllerHelper<>(
                userService,
                vendorService,
                licenseService,
                obligationService,
                new JacksonCustomizations().sw360Module()
        );
    }

    @Test
    public void partialPatchPreservesOsiApprovedAndFsfLibreWhenOmitted() {
        License existing = new License()
                .setId("MIT")
                .setShortname("MIT")
                .setFullname("The MIT License")
                .setNote("Original note")
                .setOSIApproved(Quadratic.YES)
                .setFSFLibre(Quadratic.YES)
                .setChecked(false);

        Map<String, Object> reqBodyMap = new HashMap<>();
        reqBodyMap.put("note", "Updated note");

        License parsed = helper.convertLicenseFromRequest(reqBodyMap, existing);
        License updated = helper.mapLicenseRequestToLicense(parsed, existing);

        assertThat(updated.getNote()).isEqualTo("Updated note");
        assertThat(updated.getOSIApproved()).isEqualTo(Quadratic.YES);
        assertThat(updated.getFSFLibre()).isEqualTo(Quadratic.YES);
        assertThat(updated.isChecked()).isFalse();
    }

    @Test
    public void partialPatchUpdatesOneQuadraticFieldWithoutResettingTheOther() {
        License existing = new License()
                .setId("Apache-2.0")
                .setShortname("Apache-2.0")
                .setFullname("Apache License 2.0")
                .setOSIApproved(Quadratic.YES)
                .setFSFLibre(Quadratic.YES);

        Map<String, Object> reqBodyMap = new HashMap<>();
        reqBodyMap.put("OSIApproved", "NA");

        License parsed = helper.convertLicenseFromRequest(reqBodyMap, existing);
        License updated = helper.mapLicenseRequestToLicense(parsed, existing);

        assertThat(updated.getOSIApproved()).isEqualTo(Quadratic.NA);
        assertThat(updated.getFSFLibre()).isEqualTo(Quadratic.YES);
    }

    @Test
    public void explicitNaValuesStillUpdateOsiApprovedAndFsfLibre() {
        License existing = new License()
                .setId("GPL-3.0")
                .setShortname("GPL-3.0")
                .setFullname("GNU General Public License v3.0")
                .setOSIApproved(Quadratic.YES)
                .setFSFLibre(Quadratic.YES);

        Map<String, Object> reqBodyMap = new HashMap<>();
        reqBodyMap.put("OSIApproved", "NA");
        reqBodyMap.put("FSFLibre", "NA");

        License parsed = helper.convertLicenseFromRequest(reqBodyMap, existing);
        License updated = helper.mapLicenseRequestToLicense(parsed, existing);

        assertThat(updated.getOSIApproved()).isEqualTo(Quadratic.NA);
        assertThat(updated.getFSFLibre()).isEqualTo(Quadratic.NA);
    }

    @Test
    public void nullValuesInPatchPreserveExistingOsiApprovedAndFsfLibre() {
        License existing = new License()
                .setId("BSD-3-Clause")
                .setShortname("BSD-3-Clause")
                .setFullname("BSD 3-Clause License")
                .setOSIApproved(Quadratic.YES)
                .setFSFLibre(Quadratic.YES);

        Map<String, Object> reqBodyMap = new HashMap<>();
        reqBodyMap.put("OSIApproved", null);
        reqBodyMap.put("FSFLibre", null);
        reqBodyMap.put("note", "Keep existing flags");

        License parsed = helper.convertLicenseFromRequest(reqBodyMap, existing);
        License updated = helper.mapLicenseRequestToLicense(parsed, existing);

        assertThat(updated.getNote()).isEqualTo("Keep existing flags");
        assertThat(updated.getOSIApproved()).isEqualTo(Quadratic.YES);
        assertThat(updated.getFSFLibre()).isEqualTo(Quadratic.YES);
    }
}
