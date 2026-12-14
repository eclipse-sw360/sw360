/*
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.licenseinfo.parsers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.eclipse.sw360.datahandler.db.ComponentDatabaseHandler;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseNameWithText;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.datahandler.thrift.vendors.Vendor;
import org.eclipse.sw360.licenseinfo.reportscenarios.support.ScenarioFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.common.collect.ImmutableMap;

class CombinedCliScenarioTest {

    @Test
    @DisplayName("Combined CLI keeps licenses and copyrights separate for matched and unmatched components")
    void shouldMapCombinedCliLicensesAndCopyrightsToTheirReferencedReleases() throws Exception {
        ScenarioFixtures fixtures = new ScenarioFixtures();
        var attachment = fixtures.attachment("combined-known-and-unmatched-components.xml");
        attachment.setAttachmentType(org.eclipse.sw360.datahandler.thrift.attachments.AttachmentType.COMPONENT_LICENSE_INFO_COMBINED);

        ComponentDatabaseHandler componentDatabaseHandler = org.mockito.Mockito.mock(ComponentDatabaseHandler.class);
        CombinedCLIParser parser = spy(new CombinedCLIParser(fixtures.connector(), fixtures::content, componentDatabaseHandler));
        doReturn("external-correlation-id").when(parser).getCorrelationKey();

        Release releaseA = new Release().setId("release-a").setName("Component A").setVersion("1.0")
                .setVendor(new Vendor().setShortname("Vendor A"))
                .setExternalIds(ImmutableMap.of("external-correlation-id", "ext-A"));
        when(componentDatabaseHandler.getAllReleasesIdMap()).thenReturn(ImmutableMap.of(releaseA.getId(), releaseA));

        List<LicenseInfoParsingResult> results = parser.getLicenseInfos(attachment, new User(), null);
        Map<String, LicenseInfoParsingResult> byName = results.stream()
                .collect(Collectors.toMap(LicenseInfoParsingResult::getName, Function.identity()));

        assertThat(results).hasSize(2);
        assertThat(byName).containsKeys("Component A", "No info found for external component ID ext-X");
        assertThat(byName.get("Component A").getVendor()).isEqualTo("Vendor A");
        assertThat(byName.get("Component A").getLicenseInfo().getLicenseNamesWithTexts())
                .extracting(LicenseNameWithText::getLicenseName)
                .containsExactly("MIT");
        assertThat(byName.get("Component A").getLicenseInfo().getCopyrights())
                .containsExactlyInAnyOrder("Copyright (c) 2020 Copyright Holder 1");
        assertThat(byName.get("No info found for external component ID ext-X").getLicenseInfo().getLicenseNamesWithTexts())
                .extracting(LicenseNameWithText::getLicenseName)
                .containsExactly("Apache-2.0");
        assertThat(byName.get("No info found for external component ID ext-X").getLicenseInfo().getCopyrights())
                .containsExactlyInAnyOrder("Copyright (c) 2021 Copyright Holder 6");
    }
}
