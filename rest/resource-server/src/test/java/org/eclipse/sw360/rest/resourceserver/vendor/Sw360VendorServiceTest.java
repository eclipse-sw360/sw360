/*
 * Copyright Kavya Popat, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.rest.resourceserver.vendor;

import org.apache.thrift.TException;
import org.eclipse.sw360.datahandler.thrift.RequestStatus;
import org.eclipse.sw360.datahandler.thrift.components.ClearingInformation;
import org.eclipse.sw360.datahandler.thrift.components.ComponentService;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.datahandler.thrift.users.UserGroup;
import org.eclipse.sw360.datahandler.thrift.vendors.Vendor;
import org.eclipse.sw360.datahandler.thrift.vendors.VendorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.rest.webmvc.ResourceNotFoundException;
import org.springframework.security.access.AccessDeniedException;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class Sw360VendorServiceTest {

    @Mock
    private VendorService.Iface vendorClient;

    @Mock
    private ComponentService.Iface componentClient;

    private Sw360VendorService vendorService;

    @BeforeEach
    public void setUp() throws TException {
        vendorService = spy(new Sw360VendorService());
        lenient().doReturn(vendorClient).when(vendorService).getThriftVendorClient();
        lenient().doReturn(componentClient).when(vendorService).getThriftComponentClient();
    }

    @Test
    public void vendorUpdate_throwsResourceNotFoundException_whenVendorDoesNotExist() throws TException {
        when(vendorClient.getByID("nonexistent-id")).thenReturn(null);

        Vendor patch = new Vendor();
        patch.setFullname("New Name");

        assertThatThrownBy(() -> vendorService.vendorUpdate(patch, new User(), "nonexistent-id"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("nonexistent-id");
    }

    @Test
    public void vendorUpdate_onlyPatchesNonNullFields_whenVendorExists() throws TException {
        Vendor existing = new Vendor();
        existing.setId("existing-id");
        existing.setFullname("Old Fullname");
        existing.setShortname("OldShort");
        existing.setUrl("http://old.example.com");

        when(vendorClient.getByID("existing-id")).thenReturn(existing);
        when(vendorClient.updateVendor(any(), any())).thenReturn(RequestStatus.SUCCESS);

        Vendor patch = new Vendor();
        patch.setFullname("New Fullname");
        // shortname and url intentionally left null - should NOT be overwritten

        RequestStatus result = vendorService.vendorUpdate(patch, new User(), "existing-id");

        assertThat(result).isEqualTo(RequestStatus.SUCCESS);
        assertThat(existing.getFullname()).isEqualTo("New Fullname");
        assertThat(existing.getShortname()).isEqualTo("OldShort");
        assertThat(existing.getUrl()).isEqualTo("http://old.example.com");
    }

    @Test
    public void vendorUpdate_wrapsThriftException_asRuntimeException() throws TException {
        when(vendorClient.getByID("id")).thenThrow(new TException("thrift connection failed"));

        assertThatThrownBy(() -> vendorService.vendorUpdate(new Vendor(), new User(), "id"))
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    public void deleteVendorByid_fetchesFullReleasesUnsetsVendorAndPreservesNonSummaryFields() throws TException {
        User admin = new User().setEmail("admin@sw360.org").setUserGroup(UserGroup.ADMIN);
        Vendor vendor = new Vendor().setId("vendor-1").setFullname("Acme Corp");
        ClearingInformation clearingInfo = new ClearingInformation().setComment("verified clearing");

        Release fullRelease = new Release()
                .setId("rel-1")
                .setName("lib-acme")
                .setVersion("1.0.0")
                .setVendorId("vendor-1")
                .setVendor(vendor)
                .setClearingInformation(clearingInfo)
                .setModerators(Set.of("mod@sw360.org"))
                .setExternalIds(Map.of("purl", "pkg:maven/com.acme/lib@1.0.0"));

        when(componentClient.getReleasesByVendorId("vendor-1")).thenReturn(Set.of(fullRelease));
        when(componentClient.updateRelease(any(Release.class), eq(admin))).thenReturn(RequestStatus.SUCCESS);
        when(vendorClient.deleteVendor("vendor-1", admin)).thenReturn(RequestStatus.SUCCESS);

        RequestStatus result = vendorService.deleteVendorByid("vendor-1", admin);

        assertThat(result).isEqualTo(RequestStatus.SUCCESS);
        verify(componentClient).getReleasesByVendorId("vendor-1");
        verify(componentClient, never()).getReleasesFromVendorId(any(), any());

        ArgumentCaptor<Release> releaseCaptor = ArgumentCaptor.forClass(Release.class);
        verify(componentClient).updateRelease(releaseCaptor.capture(), eq(admin));
        Release updated = releaseCaptor.getValue();
        assertThat(updated.isSetVendorId()).isFalse();
        assertThat(updated.isSetVendor()).isFalse();
        assertThat(updated.getClearingInformation()).isEqualTo(clearingInfo);
        assertThat(updated.getModerators()).containsExactly("mod@sw360.org");
        assertThat(updated.getExternalIds()).containsEntry("purl", "pkg:maven/com.acme/lib@1.0.0");

        verify(vendorClient).deleteVendor("vendor-1", admin);
    }

    @Test
    public void deleteVendorByid_throwsAccessDeniedException_whenUserLacksWritePermissionOnLinkedRelease() throws TException {
        User regularUser = new User().setEmail("viewer@sw360.org").setUserGroup(UserGroup.USER);
        Release release = new Release()
                .setId("rel-1")
                .setVendorId("vendor-1")
                .setCreatedBy("owner@sw360.org");

        when(componentClient.getReleasesByVendorId("vendor-1")).thenReturn(Set.of(release));

        assertThatThrownBy(() -> vendorService.deleteVendorByid("vendor-1", regularUser))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("vendor-1");

        verify(componentClient, never()).updateRelease(any(), any());
        verify(vendorClient, never()).deleteVendor(any(), any());
    }

    @Test
    public void deleteVendorByid_returnsFailureStatusWithoutDeletingVendor_whenReleaseUpdateFails() throws TException {
        User admin = new User().setEmail("admin@sw360.org").setUserGroup(UserGroup.ADMIN);
        Release release = new Release()
                .setId("rel-1")
                .setVendorId("vendor-1");

        when(componentClient.getReleasesByVendorId("vendor-1")).thenReturn(Set.of(release));
        when(componentClient.updateRelease(any(Release.class), eq(admin))).thenReturn(RequestStatus.SENT_TO_MODERATOR);

        RequestStatus result = vendorService.deleteVendorByid("vendor-1", admin);

        assertThat(result).isEqualTo(RequestStatus.SENT_TO_MODERATOR);
        verify(vendorClient, never()).deleteVendor(any(), any());
    }

    @Test
    public void deleteVendorByid_deletesVendor_whenNoReleasesAreLinked() throws TException {
        User admin = new User().setEmail("admin@sw360.org").setUserGroup(UserGroup.ADMIN);
        when(componentClient.getReleasesByVendorId("vendor-empty")).thenReturn(null);
        when(vendorClient.deleteVendor("vendor-empty", admin)).thenReturn(RequestStatus.SUCCESS);

        RequestStatus result = vendorService.deleteVendorByid("vendor-empty", admin);

        assertThat(result).isEqualTo(RequestStatus.SUCCESS);
        verify(componentClient, never()).updateRelease(any(), any());
        verify(vendorClient).deleteVendor("vendor-empty", admin);
    }
}
