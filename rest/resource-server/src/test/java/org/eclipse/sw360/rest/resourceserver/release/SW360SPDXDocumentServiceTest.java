/*
 * Copyright (c) 2026 Vishwajit Suryawanshi. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License v. 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.rest.resourceserver.release;

import com.fasterxml.jackson.databind.module.SimpleModule;
import org.apache.thrift.TException;
import org.eclipse.sw360.datahandler.common.SW360Utils;
import org.eclipse.sw360.datahandler.thrift.AddDocumentRequestSummary;
import org.eclipse.sw360.datahandler.thrift.ThriftClients;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.eclipse.sw360.datahandler.thrift.spdx.annotations.Annotations;
import org.eclipse.sw360.datahandler.thrift.spdx.documentcreationinformation.CheckSum;
import org.eclipse.sw360.datahandler.thrift.spdx.documentcreationinformation.Creator;
import org.eclipse.sw360.datahandler.thrift.spdx.documentcreationinformation.DocumentCreationInformation;
import org.eclipse.sw360.datahandler.thrift.spdx.documentcreationinformation.DocumentCreationInformationService;
import org.eclipse.sw360.datahandler.thrift.spdx.documentcreationinformation.ExternalDocumentReferences;
import org.eclipse.sw360.datahandler.thrift.spdx.otherlicensinginformationdetected.OtherLicensingInformationDetected;
import org.eclipse.sw360.datahandler.thrift.spdx.relationshipsbetweenspdxelements.RelationshipsBetweenSPDXElements;
import org.eclipse.sw360.datahandler.thrift.spdx.snippetinformation.SnippetInformation;
import org.eclipse.sw360.datahandler.thrift.spdx.snippetinformation.SnippetRange;
import org.eclipse.sw360.datahandler.thrift.spdx.spdxdocument.SPDXDocument;
import org.eclipse.sw360.datahandler.thrift.spdx.spdxdocument.SPDXDocumentService;
import org.eclipse.sw360.datahandler.thrift.spdx.spdxpackageinfo.ExternalReference;
import org.eclipse.sw360.datahandler.thrift.spdx.spdxpackageinfo.PackageInformation;
import org.eclipse.sw360.datahandler.thrift.spdx.spdxpackageinfo.PackageInformationService;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.rest.resourceserver.core.BadRequestClientException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class
SW360SPDXDocumentServiceTest {

    private SW360SPDXDocumentService service;

    @BeforeEach
    void setUp() {
        service = new SW360SPDXDocumentService(new SimpleModule());
    }

    @Test
    void testUpdateSPDXDocumentFromRequest_Success() {
        SnippetRange range = new SnippetRange().setIndex(0).setStartPointer("1").setEndPointer("10");
        SnippetInformation snippet = new SnippetInformation()
                .setIndex(0)
                .setSnippetRanges(new LinkedHashSet<>(Set.of(range)));
        RelationshipsBetweenSPDXElements rel = new RelationshipsBetweenSPDXElements().setIndex(0);
        Annotations ann = new Annotations().setIndex(0);
        OtherLicensingInformationDetected lic = new OtherLicensingInformationDetected().setIndex(0);

        SPDXDocument request = new SPDXDocument()
                .setSnippets(new LinkedHashSet<>(Set.of(snippet)))
                .setRelationships(new LinkedHashSet<>(Set.of(rel)))
                .setAnnotations(new LinkedHashSet<>(Set.of(ann)))
                .setOtherLicensingInformationDetecteds(new LinkedHashSet<>(Set.of(lic)));

        SPDXDocument actual = new SPDXDocument()
                .setId("spdx-1")
                .setRevision("rev-1")
                .setSpdxDocumentCreationInfoId("dci-1")
                .setSpdxPackageInfoIds(Set.of("pkg-1"));

        Set<String> moderators = Set.of("admin@sw360.org");
        SPDXDocument updated = service.updateSPDXDocumentFromRequest(request, actual, moderators);

        assertEquals("spdx-1", updated.getId());
        assertEquals("rev-1", updated.getRevision());
        assertEquals("dci-1", updated.getSpdxDocumentCreationInfoId());
        assertEquals(Set.of("pkg-1"), updated.getSpdxPackageInfoIds());
        assertEquals(moderators, updated.getModerators());
    }

    @Test
    void testUpdateSPDXDocumentFromRequest_InvalidIndexesThrowBadRequest() {
        SPDXDocument actual = new SPDXDocument().setId("spdx-1");
        Set<String> moderators = Set.of("admin@sw360.org");

        SPDXDocument badSnippet = new SPDXDocument()
                .setSnippets(Set.of(new SnippetInformation().setIndex(1)));
        assertThrows(BadRequestClientException.class,
                () -> service.updateSPDXDocumentFromRequest(badSnippet, actual, moderators));

        SnippetRange r1 = new SnippetRange().setIndex(0).setStartPointer("1");
        SnippetRange r2 = new SnippetRange().setIndex(0).setStartPointer("2");
        SPDXDocument badRange = new SPDXDocument()
                .setSnippets(Set.of(new SnippetInformation()
                        .setIndex(0)
                        .setSnippetRanges(new LinkedHashSet<>(List.of(r1, r2)))));
        assertThrows(BadRequestClientException.class,
                () -> service.updateSPDXDocumentFromRequest(badRange, actual, moderators));

        SPDXDocument badRel = new SPDXDocument()
                .setRelationships(Set.of(new RelationshipsBetweenSPDXElements().setIndex(2)));
        assertThrows(BadRequestClientException.class,
                () -> service.updateSPDXDocumentFromRequest(badRel, actual, moderators));

        SPDXDocument badAnn = new SPDXDocument()
                .setAnnotations(Set.of(new Annotations().setIndex(2)));
        assertThrows(BadRequestClientException.class,
                () -> service.updateSPDXDocumentFromRequest(badAnn, actual, moderators));

        SPDXDocument badLic = new SPDXDocument()
                .setOtherLicensingInformationDetecteds(Set.of(new OtherLicensingInformationDetected().setIndex(2)));
        assertThrows(BadRequestClientException.class,
                () -> service.updateSPDXDocumentFromRequest(badLic, actual, moderators));
    }

    @Test
    void testUpdateDocumentCreationInformationFromRequest() {
        DocumentCreationInformation valid = new DocumentCreationInformation()
                .setExternalDocumentRefs(Set.of(new ExternalDocumentReferences().setIndex(0)))
                .setCreator(Set.of(new Creator().setIndex(0)));
        SPDXDocument actual = new SPDXDocument().setSpdxDocumentCreationInfoId("dci-1");
        Set<String> moderators = Set.of("admin@sw360.org");

        DocumentCreationInformation result =
                service.updateDocumentCreationInformationFromRequest(valid, actual, moderators);
        assertEquals("dci-1", result.getId());
        assertEquals(moderators, result.getModerators());

        DocumentCreationInformation badRef = new DocumentCreationInformation()
                .setExternalDocumentRefs(Set.of(new ExternalDocumentReferences().setIndex(1)));
        assertThrows(BadRequestClientException.class,
                () -> service.updateDocumentCreationInformationFromRequest(badRef, actual, moderators));

        DocumentCreationInformation badCreator = new DocumentCreationInformation()
                .setCreator(Set.of(new Creator().setIndex(1)));
        assertThrows(BadRequestClientException.class,
                () -> service.updateDocumentCreationInformationFromRequest(badCreator, actual, moderators));
    }

    @Test
    void testUpdatePackageInformationFromRequest() {
        PackageInformation valid = new PackageInformation()
                .setIndex(0)
                .setExternalRefs(Set.of(new ExternalReference().setIndex(0)))
                .setAnnotations(Set.of(new Annotations().setIndex(0)))
                .setRelationships(Set.of(new RelationshipsBetweenSPDXElements().setIndex(0)))
                .setChecksums(Set.of(new CheckSum().setIndex(0)));
        SPDXDocument actual = new SPDXDocument().setSpdxPackageInfoIds(Set.of("pkg-1"));
        Set<String> moderators = Set.of("admin@sw360.org");

        PackageInformation result = service.updatePackageInformationFromRequest(valid, actual, moderators);
        assertEquals("pkg-1", result.getId());
        assertEquals(moderators, result.getModerators());

        PackageInformation badPkgIndex = new PackageInformation().setIndex(1);
        assertThrows(BadRequestClientException.class,
                () -> service.updatePackageInformationFromRequest(badPkgIndex, actual, moderators));

        PackageInformation badExtRef = new PackageInformation()
                .setIndex(0)
                .setExternalRefs(Set.of(new ExternalReference().setIndex(1)));
        assertThrows(BadRequestClientException.class,
                () -> service.updatePackageInformationFromRequest(badExtRef, actual, moderators));

        PackageInformation badAnn = new PackageInformation()
                .setIndex(0)
                .setAnnotations(Set.of(new Annotations().setIndex(1)));
        assertThrows(BadRequestClientException.class,
                () -> service.updatePackageInformationFromRequest(badAnn, actual, moderators));

        PackageInformation badRel = new PackageInformation()
                .setIndex(0)
                .setRelationships(Set.of(new RelationshipsBetweenSPDXElements().setIndex(1)));
        assertThrows(BadRequestClientException.class,
                () -> service.updatePackageInformationFromRequest(badRel, actual, moderators));

        PackageInformation badChecksum = new PackageInformation()
                .setIndex(0)
                .setChecksums(Set.of(new CheckSum().setIndex(1)));
        assertThrows(BadRequestClientException.class,
                () -> service.updatePackageInformationFromRequest(badChecksum, actual, moderators));
    }

    @Test
    void testCheckIndexSnippetRanges() {
        assertTrue(service.checkIndexSnippetRanges(null));
        assertTrue(service.checkIndexSnippetRanges(Collections.emptySet()));

        SnippetRange r0 = new SnippetRange().setIndex(0).setStartPointer("1");
        SnippetRange r1 = new SnippetRange().setIndex(1).setStartPointer("2");
        SnippetInformation validSnippet = new SnippetInformation()
                .setIndex(0)
                .setSnippetRanges(new LinkedHashSet<>(List.of(r0, r1)));
        assertTrue(service.checkIndexSnippetRanges(Set.of(validSnippet)));

        SnippetRange dup0 = new SnippetRange().setIndex(0).setStartPointer("3");
        SnippetInformation invalidSnippet = new SnippetInformation()
                .setIndex(0)
                .setSnippetRanges(new LinkedHashSet<>(List.of(r0, dup0)));
        assertFalse(service.checkIndexSnippetRanges(Set.of(invalidSnippet)));
    }

    @Test
    void testSortSectionForSPDXDocument() {
        SnippetRange sr1 = new SnippetRange().setIndex(1).setStartPointer("10");
        SnippetRange sr0 = new SnippetRange().setIndex(0).setStartPointer("1");
        SnippetInformation s1 = new SnippetInformation()
                .setIndex(1)
                .setSnippetRanges(new LinkedHashSet<>(List.of(sr1, sr0)));
        SnippetInformation s0 = new SnippetInformation()
                .setIndex(0)
                .setSnippetRanges(new LinkedHashSet<>());

        SPDXDocument doc = new SPDXDocument()
                .setSnippets(new LinkedHashSet<>(List.of(s1, s0)))
                .setOtherLicensingInformationDetecteds(new LinkedHashSet<>(List.of(
                        new OtherLicensingInformationDetected().setIndex(1).setLicenseId("L1"),
                        new OtherLicensingInformationDetected().setIndex(0).setLicenseId("L0"))))
                .setRelationships(new LinkedHashSet<>(List.of(
                        new RelationshipsBetweenSPDXElements().setIndex(1).setSpdxElementId("R1"),
                        new RelationshipsBetweenSPDXElements().setIndex(0).setSpdxElementId("R0"))))
                .setAnnotations(new LinkedHashSet<>(List.of(
                        new Annotations().setIndex(1).setAnnotator("A1"),
                        new Annotations().setIndex(0).setAnnotator("A0"))));

        service.sortSectionForSPDXDocument(doc);

        List<SnippetInformation> sortedSnippets = new ArrayList<>(doc.getSnippets());
        assertEquals(0, sortedSnippets.get(0).getIndex());
        assertEquals(1, sortedSnippets.get(1).getIndex());
        assertEquals(0, sortedSnippets.get(1).getSnippetRanges().iterator().next().getIndex());
        assertEquals(0, doc.getOtherLicensingInformationDetecteds().iterator().next().getIndex());
        assertEquals(0, doc.getRelationships().iterator().next().getIndex());
        assertEquals(0, doc.getAnnotations().iterator().next().getIndex());
    }

    @Test
    void testSortSectionForPackageInformationAndDocumentCreation() {
        PackageInformation pkg = new PackageInformation()
                .setChecksums(new LinkedHashSet<>(List.of(
                        new CheckSum().setIndex(1).setChecksumValue("c1"),
                        new CheckSum().setIndex(0).setChecksumValue("c0"))))
                .setExternalRefs(new LinkedHashSet<>(List.of(
                        new ExternalReference().setIndex(1).setReferenceLocator("e1"),
                        new ExternalReference().setIndex(0).setReferenceLocator("e0"))))
                .setRelationships(new LinkedHashSet<>(List.of(
                        new RelationshipsBetweenSPDXElements().setIndex(1).setSpdxElementId("r1"),
                        new RelationshipsBetweenSPDXElements().setIndex(0).setSpdxElementId("r0"))))
                .setAnnotations(new LinkedHashSet<>(List.of(
                        new Annotations().setIndex(1).setAnnotator("a1"),
                        new Annotations().setIndex(0).setAnnotator("a0"))));

        service.sortSectionForPackageInformation(pkg);
        assertEquals(0, pkg.getChecksums().iterator().next().getIndex());
        assertEquals(0, pkg.getExternalRefs().iterator().next().getIndex());
        assertEquals(0, pkg.getRelationships().iterator().next().getIndex());
        assertEquals(0, pkg.getAnnotations().iterator().next().getIndex());

        DocumentCreationInformation dci = new DocumentCreationInformation()
                .setExternalDocumentRefs(new LinkedHashSet<>(List.of(
                        new ExternalDocumentReferences().setIndex(1).setExternalDocumentId("d1"),
                        new ExternalDocumentReferences().setIndex(0).setExternalDocumentId("d0"))));

        service.sortSectionForDocumentCreation(dci);
        assertEquals(0, dci.getExternalDocumentRefs().iterator().next().getIndex());
    }

    @Test
    void testConvertMethods() {
        SPDXDocument spdx = service.convertToSPDXDocument(Map.of("id", "spdx-1", "releaseId", "rel-1"));
        assertNotNull(spdx);
        assertEquals("spdx-1", spdx.getId());
        assertEquals("rel-1", spdx.getReleaseId());

        DocumentCreationInformation dci =
                service.convertToDocumentCreationInformation(Map.of("id", "dci-1", "name", "DocName"));
        assertNotNull(dci);
        assertEquals("dci-1", dci.getId());
        assertEquals("DocName", dci.getName());

        PackageInformation pkg =
                service.convertToPackageInformation(Map.of("id", "pkg-1", "name", "PkgName"));
        assertNotNull(pkg);
        assertEquals("pkg-1", pkg.getId());
        assertEquals("PkgName", pkg.getName());
    }

    @Test
    void testAddSPDX_Success() throws TException {
        User user = new User().setEmail("admin@sw360.org");
        Release release = new Release().setId("rel-1").setModerators(Set.of("admin@sw360.org"));

        SPDXDocumentService.Iface spdxClient = mock(SPDXDocumentService.Iface.class);
        DocumentCreationInformationService.Iface docInfoClient = mock(DocumentCreationInformationService.Iface.class);
        PackageInformationService.Iface pkgInfoClient = mock(PackageInformationService.Iface.class);

        when(spdxClient.addSPDXDocument(any(SPDXDocument.class), eq(user)))
                .thenReturn(new AddDocumentRequestSummary().setId("spdx-123"));

        try (MockedStatic<ThriftClients> thriftMock = Mockito.mockStatic(ThriftClients.class);
             MockedStatic<SW360Utils> utilsMock = Mockito.mockStatic(SW360Utils.class)) {
            thriftMock.when(ThriftClients::makeSPDXClient).thenReturn(spdxClient);
            thriftMock.when(ThriftClients::makeSPDXDocumentInfoClient).thenReturn(docInfoClient);
            thriftMock.when(ThriftClients::makeSPDXPackageInfoClient).thenReturn(pkgInfoClient);

            utilsMock.when(SW360Utils::generateSpdxDocument).thenReturn(new SPDXDocument());
            utilsMock.when(SW360Utils::generateDocumentCreationInformation)
                    .thenReturn(new DocumentCreationInformation());
            utilsMock.when(SW360Utils::generatePackageInformation).thenReturn(new PackageInformation());

            String spdxId = service.addSPDX(release, user);

            assertEquals("spdx-123", spdxId);
            verify(spdxClient).addSPDXDocument(any(SPDXDocument.class), eq(user));
            verify(docInfoClient).addDocumentCreationInformation(any(DocumentCreationInformation.class), eq(user));
            verify(pkgInfoClient).addPackageInformation(any(PackageInformation.class), eq(user));
        }
    }

    @Test
    void testAddSPDX_ThrowsWhenSpdxIdIsBlank() throws TException {
        User user = new User().setEmail("admin@sw360.org");
        Release release = new Release().setId("rel-1").setModerators(Set.of("admin@sw360.org"));
        SPDXDocumentService.Iface spdxClient = mock(SPDXDocumentService.Iface.class);

        when(spdxClient.addSPDXDocument(any(SPDXDocument.class), eq(user)))
                .thenReturn(new AddDocumentRequestSummary().setId(""));

        try (MockedStatic<ThriftClients> thriftMock = Mockito.mockStatic(ThriftClients.class);
             MockedStatic<SW360Utils> utilsMock = Mockito.mockStatic(SW360Utils.class)) {
            thriftMock.when(ThriftClients::makeSPDXClient).thenReturn(spdxClient);
            utilsMock.when(SW360Utils::generateSpdxDocument).thenReturn(new SPDXDocument());

            assertThrows(BadRequestClientException.class, () -> service.addSPDX(release, user));
        }
    }
}
