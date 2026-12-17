/*
 * Copyright Eclipse SW360 contributors, 2026.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.rest.resourceserver.core;

import com.fasterxml.jackson.databind.module.SimpleModule;
import org.eclipse.sw360.datahandler.thrift.ClearingRequestState;
import org.eclipse.sw360.datahandler.thrift.Comment;
import org.eclipse.sw360.datahandler.thrift.packages.Package;
import org.eclipse.sw360.datahandler.thrift.projects.ClearingRequest;
import org.eclipse.sw360.rest.resourceserver.license.Sw360LicenseService;
import org.eclipse.sw360.rest.resourceserver.obligation.Sw360ObligationService;
import org.eclipse.sw360.rest.resourceserver.user.Sw360UserService;
import org.eclipse.sw360.rest.resourceserver.vendor.Sw360VendorService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(MockitoExtension.class)
public class RestControllerHelperUpdateGuardsTest {

    @Mock
    private Sw360UserService userService;

    @Mock
    private Sw360VendorService vendorService;

    @Mock
    private Sw360LicenseService licenseService;

    @Mock
    private Sw360ObligationService obligationService;

    private RestControllerHelper<Object> createHelper() {
        return new RestControllerHelper<>(
                userService,
                vendorService,
                licenseService,
                obligationService,
                new SimpleModule()
        );
    }

    @Test
    public void updatePackageSkipsImmutableFieldsAndAppliesMutableOnes() {
        RestControllerHelper<Object> helper = createHelper();

        Package existing = new Package()
                .setId("pkg-1")
                .setRevision("1-abc")
                .setType("package")
                .setName("demo")
                .setVersion("1.0.0")
                .setCreatedOn("2025-01-01")
                .setCreatedBy("owner@sw360.org")
                .setModifiedOn("2025-01-02")
                .setModifiedBy("owner@sw360.org")
                .setDescription("original");

        Package patch = new Package()
                .setId("pkg-other")
                .setRevision("99-forged")
                .setType("project")
                .setCreatedOn("1999-01-01")
                .setCreatedBy("attacker@sw360.org")
                .setModifiedOn("1999-01-01")
                .setModifiedBy("attacker@sw360.org")
                .setDescription("updated");

        Package merged = helper.updatePackage(existing, patch);

        assertEquals("pkg-1", merged.getId());
        assertEquals("1-abc", merged.getRevision());
        assertEquals("package", merged.getType());
        assertEquals("2025-01-01", merged.getCreatedOn());
        assertEquals("owner@sw360.org", merged.getCreatedBy());
        assertEquals("2025-01-02", merged.getModifiedOn());
        assertEquals("owner@sw360.org", merged.getModifiedBy());
        assertEquals("updated", merged.getDescription());
    }

    @Test
    public void updateClearingRequestSkipsImmutableFieldsAndAppliesMutableOnes() {
        RestControllerHelper<Object> helper = createHelper();

        Comment existingComment = new Comment().setText("init").setCommentedBy("owner@sw360.org").setCommentedOn(10L);
        ClearingRequest existing = new ClearingRequest()
                .setId("CR-1")
                .setRevision("1-cr")
                .setType("clearingRequest")
                .setProjectId("P-1")
                .setProjectBU("BU-1")
                .setTimestamp(100L)
                .setTimestampOfDecision(200L)
                .setComments(List.of(existingComment))
                .setReOpenOn(List.of(300L))
                .setModifiedOn(400L)
                .setClearingState(ClearingRequestState.NEW);

        Comment forgedComment = new Comment().setText("forged").setCommentedBy("attacker@sw360.org").setCommentedOn(99L);
        ClearingRequest patch = new ClearingRequest()
                .setId("CR-999")
                .setRevision("99-forged")
                .setType("moderation")
                .setProjectId("P-999")
                .setProjectBU("BU-999")
                .setTimestamp(999L)
                .setTimestampOfDecision(888L)
                .setComments(List.of(forgedComment))
                .setReOpenOn(List.of(777L))
                .setModifiedOn(666L)
                .setClearingState(ClearingRequestState.IN_PROGRESS);

        ClearingRequest merged = helper.updateClearingRequest(existing, patch);

        assertEquals("CR-1", merged.getId());
        assertEquals("1-cr", merged.getRevision());
        assertEquals("clearingRequest", merged.getType());
        assertEquals("P-1", merged.getProjectId());
        assertEquals("BU-1", merged.getProjectBU());
        assertEquals(100L, merged.getTimestamp());
        assertEquals(200L, merged.getTimestampOfDecision());
        assertEquals(List.of(existingComment), merged.getComments());
        assertEquals(List.of(300L), merged.getReOpenOn());
        assertEquals(400L, merged.getModifiedOn());
        assertEquals(ClearingRequestState.IN_PROGRESS, merged.getClearingState());
    }
}
