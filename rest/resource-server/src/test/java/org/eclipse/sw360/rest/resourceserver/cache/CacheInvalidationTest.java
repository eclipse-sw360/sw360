/*
 * Copyright (c) 2026 Dhawaj and others. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License v. 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.rest.resourceserver.cache;

import org.eclipse.sw360.datahandler.thrift.ModerationState;
import org.eclipse.sw360.datahandler.thrift.RequestStatus;
import org.eclipse.sw360.datahandler.thrift.RequestSummary;
import org.eclipse.sw360.datahandler.thrift.components.BulkOperationNode;
import org.eclipse.sw360.datahandler.thrift.components.ComponentDTO;
import org.eclipse.sw360.datahandler.thrift.moderation.DocumentType;
import org.eclipse.sw360.datahandler.thrift.moderation.ModerationRequest;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.rest.resourceserver.attachment.Sw360AttachmentService;
import org.eclipse.sw360.rest.resourceserver.component.ComponentController;
import org.eclipse.sw360.rest.resourceserver.component.ComponentMergeSelector;
import org.eclipse.sw360.rest.resourceserver.component.Sw360ComponentService;
import org.eclipse.sw360.rest.resourceserver.configuration.SW360ConfigurationsService;
import org.eclipse.sw360.rest.resourceserver.core.RestControllerHelper;
import org.eclipse.sw360.rest.resourceserver.importexport.ImportExportController;
import org.eclipse.sw360.rest.resourceserver.importexport.Sw360ImportExportService;
import org.eclipse.sw360.rest.resourceserver.licenseinfo.Sw360LicenseInfoService;
import org.eclipse.sw360.rest.resourceserver.moderationrequest.ModerationPatch;
import org.eclipse.sw360.rest.resourceserver.moderationrequest.ModerationRequestController;
import org.eclipse.sw360.rest.resourceserver.moderationrequest.Sw360ModerationRequestService;
import org.eclipse.sw360.rest.resourceserver.packages.SW360PackageService;
import org.eclipse.sw360.rest.resourceserver.project.Sw360ProjectService;
import org.eclipse.sw360.rest.resourceserver.release.ReleaseController;
import org.eclipse.sw360.rest.resourceserver.release.ReleaseMergeSelector;
import org.eclipse.sw360.rest.resourceserver.release.ReleaseModelAssembler;
import org.eclipse.sw360.rest.resourceserver.release.ReleaseRequestMapper;
import org.eclipse.sw360.rest.resourceserver.release.SW360SPDXDocumentService;
import org.eclipse.sw360.rest.resourceserver.release.Sw360ReleaseService;
import org.eclipse.sw360.rest.resourceserver.vendor.Sw360VendorService;
import org.eclipse.sw360.rest.resourceserver.vulnerability.Sw360VulnerabilityService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;
import java.util.Set;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class CacheInvalidationTest {

    @Mock
    private ApiResponseCacheManager cacheManager;

    @Mock
    private RestControllerHelper restControllerHelper;

    private User testUser;

    @BeforeEach
    void setUpBase() {
        testUser = new User().setEmail("admin@sw360.org");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
    }

    @AfterEach
    void tearDownBase() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Nested
    class ReleaseControllerInvalidationTests {
        @Mock private ReleaseModelAssembler releaseModelAssembler;
        @Mock private ReleaseRequestMapper releaseRequestMapper;
        @Mock private Sw360ReleaseService releaseService;
        @Mock private SW360PackageService packageService;
        @Mock private Sw360VulnerabilityService vulnerabilityService;
        @Mock private Sw360VendorService vendorService;
        @Mock private SW360ConfigurationsService configurationsService;
        @Mock private Sw360AttachmentService attachmentService;
        @Mock private Sw360LicenseInfoService licenseInfoService;
        @Mock private SW360SPDXDocumentService spdxDocumentService;
        @Mock private com.fasterxml.jackson.databind.Module sw360Module;

        private ReleaseController controller;

        @BeforeEach
        void setUp() {
            controller = new ReleaseController(
                    releaseModelAssembler, releaseRequestMapper, releaseService, packageService,
                    vulnerabilityService, vendorService, configurationsService, attachmentService,
                    restControllerHelper, licenseInfoService, spdxDocumentService, sw360Module, cacheManager);
            when(restControllerHelper.getSw360UserFromAuthentication()).thenReturn(testUser);
        }

        @Test
        void deleteReleases_invalidatesOnSuccessOnly() throws Exception {
            when(releaseService.deleteRelease("rel-1", testUser)).thenReturn(RequestStatus.SUCCESS);

            controller.deleteReleases(List.of("rel-1"), null);

            verify(cacheManager).invalidateReleaseCaches("deleteRelease");
            verify(cacheManager).invalidateComponentCaches("deleteRelease");
        }

        @Test
        void deleteReleases_doesNotInvalidateWhenSentToModeratorOrInUse() throws Exception {
            when(releaseService.deleteRelease("rel-1", testUser)).thenReturn(RequestStatus.SENT_TO_MODERATOR);
            when(releaseService.deleteRelease("rel-2", testUser)).thenReturn(RequestStatus.IN_USE);

            controller.deleteReleases(List.of("rel-1", "rel-2"), null);

            verifyNoInteractions(cacheManager);
        }

        @Test
        void bulkDeleteReleases_invalidatesOnlyWhenNotPreview() throws Exception {
            when(releaseService.deleteBulkRelease("rel-1", testUser, true)).thenReturn(new BulkOperationNode());
            controller.bulkDeleteReleases("rel-1", true);
            verifyNoInteractions(cacheManager);

            when(releaseService.deleteBulkRelease("rel-1", testUser, false)).thenReturn(new BulkOperationNode());
            controller.bulkDeleteReleases("rel-1", false);
            verify(cacheManager).invalidateReleaseCaches("bulkDeleteReleases");
            verify(cacheManager).invalidateComponentCaches("bulkDeleteReleases");
        }

        @Test
        void mergeReleases_invalidatesOnSuccess() throws Exception {
            ReleaseMergeSelector selector = new ReleaseMergeSelector();
            when(releaseService.mergeRelease("t1", "s1", selector, testUser)).thenReturn(RequestStatus.SUCCESS);

            controller.mergeReleases("t1", "s1", selector);

            verify(cacheManager).invalidateReleaseCaches("mergeReleases");
        }
    }

    @Nested
    class ComponentControllerInvalidationTests {
        @Mock private Sw360ComponentService componentService;
        @Mock private Sw360ReleaseService releaseService;
        @Mock private Sw360VendorService vendorService;
        @Mock private Sw360AttachmentService attachmentService;
        @Mock private Sw360VulnerabilityService vulnerabilityService;

        private ComponentController controller;

        @BeforeEach
        void setUp() {
            controller = new ComponentController(
                    componentService, releaseService, vendorService, attachmentService,
                    restControllerHelper, vulnerabilityService, cacheManager);
            when(restControllerHelper.getSw360UserFromAuthentication()).thenReturn(testUser);
        }

        @Test
        void deleteComponents_invalidatesOnSuccessOnly() throws Exception {
            when(componentService.deleteComponent("comp-1", testUser)).thenReturn(RequestStatus.SUCCESS);

            controller.deleteComponents(List.of("comp-1"), null);

            verify(cacheManager).invalidateComponentCaches("deleteComponents");
        }

        @Test
        void deleteComponents_doesNotInvalidateWhenSentToModerator() throws Exception {
            when(componentService.deleteComponent("comp-1", testUser)).thenReturn(RequestStatus.SENT_TO_MODERATOR);

            controller.deleteComponents(List.of("comp-1"), null);

            verifyNoInteractions(cacheManager);
        }

        @Test
        void mergeAndSplitComponents_invalidateOnSuccess() throws Exception {
            ComponentMergeSelector mergeSelector = new ComponentMergeSelector();
            when(componentService.mergeComponents("t1", "s1", mergeSelector, testUser))
                    .thenReturn(RequestStatus.SUCCESS);

            controller.mergeComponents("t1", "s1", mergeSelector);

            verify(cacheManager).invalidateComponentCaches("mergeComponents");
            verify(cacheManager).invalidateReleaseCaches("mergeComponents");

            ComponentDTO srcDto = new ComponentDTO();
            ComponentDTO targetDto = new ComponentDTO();
            org.eclipse.sw360.datahandler.thrift.components.Component srcComp =
                    new org.eclipse.sw360.datahandler.thrift.components.Component();
            org.eclipse.sw360.datahandler.thrift.components.Component targetComp =
                    new org.eclipse.sw360.datahandler.thrift.components.Component();
            when(restControllerHelper.convertToComponent(srcDto)).thenReturn(srcComp);
            when(restControllerHelper.convertToComponent(targetDto)).thenReturn(targetComp);
            when(componentService.splitComponents(
                    org.mockito.ArgumentMatchers.any(),
                    org.mockito.ArgumentMatchers.any(),
                    org.mockito.ArgumentMatchers.eq(testUser)))
                    .thenReturn(RequestStatus.SUCCESS);

            controller.splitComponents(java.util.Map.of("srcComponent", srcDto, "targetComponent", targetDto));

            verify(cacheManager).invalidateComponentCaches("splitComponents");
            verify(cacheManager).invalidateReleaseCaches("splitComponents");
        }

        @Test
        void attachmentMutations_invalidateComponentCachesOnSuccessOnly() throws Exception {
            org.eclipse.sw360.datahandler.thrift.components.Component comp =
                    new org.eclipse.sw360.datahandler.thrift.components.Component().setId("comp-1");
            org.eclipse.sw360.datahandler.thrift.attachments.Attachment att =
                    new org.eclipse.sw360.datahandler.thrift.attachments.Attachment()
                            .setAttachmentContentId("att-1")
                            .setFilename("a.txt");
            comp.setAttachments(new java.util.HashSet<>(Set.of(att)));
            MockMultipartFile file = new MockMultipartFile("file", "a.txt", "text/plain", "hi".getBytes());

            when(componentService.getComponentForUserById("comp-1", testUser)).thenReturn(comp);
            when(restControllerHelper.isWriteActionAllowed(comp, testUser)).thenReturn(true);
            when(attachmentService.uploadAttachment(file, att, testUser)).thenReturn(att);
            when(componentService.updateComponent(comp, testUser)).thenReturn(RequestStatus.SUCCESS);

            controller.addAttachmentToComponent("comp-1", file, att, null);
            verify(cacheManager).invalidateComponentCaches("addAttachmentToComponent");

            when(attachmentService.filterAttachmentsToRemove(
                    org.mockito.ArgumentMatchers.any(),
                    org.mockito.ArgumentMatchers.any(),
                    org.mockito.ArgumentMatchers.any()))
                    .thenReturn(Set.of(att));
            controller.deleteAttachmentsFromComponent("comp-1", List.of("att-1"), null);
            verify(cacheManager).invalidateComponentCaches("deleteAttachmentsFromComponent");
        }
    }

    @Nested
    class ModerationRequestControllerInvalidationTests {
        @Mock private Sw360ModerationRequestService moderationRequestService;
        @Mock private Sw360ProjectService projectService;
        @Mock private Sw360ReleaseService releaseService;
        @Mock private Sw360ComponentService componentService;

        private ModerationRequestController controller;

        @BeforeEach
        void setUp() {
            controller = new ModerationRequestController(
                    moderationRequestService, restControllerHelper, projectService,
                    releaseService, componentService, cacheManager);
            when(restControllerHelper.getSw360UserFromAuthentication()).thenReturn(testUser);
        }

        @Test
        void acceptComponentModeration_invalidatesComponentCachesOnly() throws Exception {
            ModerationRequest mr = new ModerationRequest()
                    .setId("mr-1")
                    .setDocumentType(DocumentType.COMPONENT)
                    .setModerationState(ModerationState.PENDING)
                    .setModerators(Set.of("admin@sw360.org"));
            ModerationPatch patch = new ModerationPatch();
            patch.setAction(ModerationPatch.ModerationAction.ACCEPT);
            patch.setComment("approved");

            when(moderationRequestService.getModerationRequestById("mr-1")).thenReturn(mr);
            when(moderationRequestService.acceptRequest(mr, "approved", testUser)).thenReturn(ModerationState.APPROVED);

            controller.updateModerationRequestById("mr-1", patch);

            verify(cacheManager).invalidateComponentCaches("acceptModerationRequest");
        }

        @Test
        void acceptReleaseModeration_invalidatesReleaseAndComponentCaches() throws Exception {
            ModerationRequest mr = new ModerationRequest()
                    .setId("mr-2")
                    .setDocumentType(DocumentType.RELEASE)
                    .setModerationState(ModerationState.PENDING)
                    .setModerators(Set.of("admin@sw360.org"));
            ModerationPatch patch = new ModerationPatch();
            patch.setAction(ModerationPatch.ModerationAction.ACCEPT);
            patch.setComment("approved");

            when(moderationRequestService.getModerationRequestById("mr-2")).thenReturn(mr);
            when(moderationRequestService.acceptRequest(mr, "approved", testUser)).thenReturn(ModerationState.APPROVED);

            controller.updateModerationRequestById("mr-2", patch);

            verify(cacheManager).invalidateReleaseCaches("acceptModerationRequest");
            verify(cacheManager).invalidateComponentCaches("acceptModerationRequest");
        }

        @Test
        void rejectModeration_doesNotInvalidateAnyCache() throws Exception {
            ModerationRequest mr = new ModerationRequest()
                    .setId("mr-3")
                    .setDocumentType(DocumentType.COMPONENT)
                    .setModerationState(ModerationState.PENDING)
                    .setModerators(Set.of("admin@sw360.org"));
            ModerationPatch patch = new ModerationPatch();
            patch.setAction(ModerationPatch.ModerationAction.REJECT);
            patch.setComment("rejected");

            when(moderationRequestService.getModerationRequestById("mr-3")).thenReturn(mr);
            when(moderationRequestService.rejectRequest(mr, "rejected", testUser)).thenReturn(ModerationState.REJECTED);

            controller.updateModerationRequestById("mr-3", patch);

            verifyNoInteractions(cacheManager);
        }
    }

    @Nested
    class ImportExportControllerInvalidationTests {
        @Mock private Sw360ImportExportService importExportService;

        private ImportExportController controller;

        @BeforeEach
        void setUp() {
            controller = new ImportExportController(restControllerHelper, importExportService, cacheManager);
            when(restControllerHelper.getSw360UserFromAuthentication()).thenReturn(testUser);
        }

        @Test
        void uploadCsvEndpoints_invalidateRespectiveCachesOnSuccess() throws Exception {
            MockMultipartFile file = new MockMultipartFile("file", "test.csv", "text/csv", "a,b".getBytes());
            RequestSummary success = new RequestSummary().setRequestStatus(RequestStatus.SUCCESS);
            MockHttpServletRequest req = new MockHttpServletRequest();
            MockHttpServletResponse res = new MockHttpServletResponse();

            when(importExportService.uploadComponent(testUser, file, req, res)).thenReturn(success);
            controller.uploadComponentCsv(file, req, res);
            verify(cacheManager).invalidateComponentCaches("uploadComponentCsv");

            when(importExportService.uploadReleaseLink(testUser, file, req)).thenReturn(success);
            controller.uploadReleaseCsv(file, req);
            verify(cacheManager).invalidateReleaseCaches("uploadReleaseCsv");
        }
    }

    @Nested
    class ApiResponseCacheManagerHelperTests {
        @Test
        void invalidateComponentAndReleaseCaches_delegateToBothVariants() {
            ApiResponseCacheManager manager = org.mockito.Mockito.spy(new ApiResponseCacheManager());
            org.mockito.Mockito.doNothing().when(manager).invalidate(org.mockito.ArgumentMatchers.any(CachedEndpoint.class));

            manager.invalidateComponentCaches("test");
            verify(manager).invalidate(CachedEndpoint.COMPONENTS_ALL_DETAILS);
            verify(manager).invalidate(CachedEndpoint.COMPONENTS_WITHOUT_DETAILS);

            manager.invalidateReleaseCaches("test");
            verify(manager).invalidate(CachedEndpoint.RELEASES_ALL_DETAILS);
            verify(manager).invalidate(CachedEndpoint.RELEASES_WITHOUT_DETAILS);
        }
    }
}
