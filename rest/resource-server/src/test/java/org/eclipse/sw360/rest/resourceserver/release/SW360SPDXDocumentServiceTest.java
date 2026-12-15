/*
 * Copyright (c) 2026 Shreyas Shrinivas Kulkarni.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.rest.resourceserver.release;

import com.fasterxml.jackson.databind.Module;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.BeforeEach;
import com.fasterxml.jackson.core.Version;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class SW360SPDXDocumentServiceTest {

    @Mock
    private Module sw360Module;

    @InjectMocks
    private SW360SPDXDocumentService service;

    @Test
    void testUpdateSPDXDocumentFromRequestSuccess() {
        SnippetRange range1 = new SnippetRange().setIndex(0);
        SnippetRange range2 = new SnippetRange().setIndex(0);

        SnippetInformation snippet1 = new SnippetInformation().setIndex(0).setSnippetRanges(Set.of(range1));
        SnippetInformation snippet2 = new SnippetInformation().setIndex(1).setSnippetRanges(Set.of(range2));

        RelationshipsBetweenSPDXElements relationship1 = new RelationshipsBetweenSPDXElements().setIndex(0);
        RelationshipsBetweenSPDXElements relationship2 = new RelationshipsBetweenSPDXElements().setIndex(1);

        Annotations annotation1 = new Annotations().setIndex(0);
        Annotations annotation2 = new Annotations().setIndex(1);

        OtherLicensingInformationDetected licensing1 = new OtherLicensingInformationDetected().setIndex(0);
        OtherLicensingInformationDetected licensing2 = new OtherLicensingInformationDetected().setIndex(1);

        SPDXDocument request = new SPDXDocument()
                .setSnippets(Set.of(snippet1, snippet2))
                .setRelationships(Set.of(relationship1, relationship2))
                .setAnnotations(Set.of(annotation1, annotation2))
                .setOtherLicensingInformationDetecteds(Set.of(licensing1, licensing2));
        SPDXDocument actual = new SPDXDocument()
                .setId("spdx-1")
                .setRevision("1-rev")
                .setSpdxDocumentCreationInfoId("doc-info-1")
                .setSpdxPackageInfoIds(Set.of("pkg-1"));

        Set<String> moderators = Set.of("mod@sw360.org");

        SPDXDocument result = service.updateSPDXDocumentFromRequest(request, actual, moderators);

        assertThat(result).isSameAs(request);
        assertThat(result.getId()).isEqualTo("spdx-1");
        assertThat(result.getRevision()).isEqualTo("1-rev");
        assertThat(result.getSpdxDocumentCreationInfoId()).isEqualTo("doc-info-1");
        assertThat(result.getSpdxPackageInfoIds()).containsExactly("pkg-1");
        assertThat(result.getModerators()).containsExactly("mod@sw360.org");
    }

    @Test
    void testUpdateSPDXDocumentFromRequestInvalidIndexes() {
        SPDXDocument actual = new SPDXDocument();
        Set<String> moderators = Set.of("mod@sw360.org");

        SPDXDocument badSnippet = new SPDXDocument().setSnippets(Set.of(new SnippetInformation().setIndex(2)));
        assertThatThrownBy(() -> service.updateSPDXDocumentFromRequest(badSnippet, actual, moderators))
                .isInstanceOf(BadRequestClientException.class)
                .hasMessage("Index of SnippetInformations invalid!");

        SnippetInformation snippetWithBadRange = new SnippetInformation()
                .setIndex(0)
                .setSnippetRanges(Set.of(new SnippetRange().setIndex(1)));
        SPDXDocument badRange = new SPDXDocument().setSnippets(Set.of(snippetWithBadRange));
        assertThatThrownBy(() -> service.updateSPDXDocumentFromRequest(badRange, actual, moderators))
                .isInstanceOf(BadRequestClientException.class)
                .hasMessage("Index of SnippetRanges invalid!");

        SPDXDocument badRel = new SPDXDocument()
                .setRelationships(Set.of(new RelationshipsBetweenSPDXElements().setIndex(1)));
        assertThatThrownBy(() -> service.updateSPDXDocumentFromRequest(badRel, actual, moderators))
                .isInstanceOf(BadRequestClientException.class)
                .hasMessage("Index of Relationships SPDXDocument invalid!");

        SPDXDocument badAnn = new SPDXDocument().setAnnotations(Set.of(new Annotations().setIndex(1)));
        assertThatThrownBy(() -> service.updateSPDXDocumentFromRequest(badAnn, actual, moderators))
                .isInstanceOf(BadRequestClientException.class)
                .hasMessage("Index of Annotations SPDXDocument invalid!");

        SPDXDocument badLic = new SPDXDocument()
                .setOtherLicensingInformationDetecteds(Set.of(new OtherLicensingInformationDetected().setIndex(1)));
        assertThatThrownBy(() -> service.updateSPDXDocumentFromRequest(badLic, actual, moderators))
                .isInstanceOf(BadRequestClientException.class)
                .hasMessage("Index of OtherLicensingInformationDetecteds invalid!");
    }

    @Test
    void testUpdateSPDXDocumentFromRequestWithEmptyCollections() {
        SPDXDocument request = new SPDXDocument()
                .setSnippets(Set.of())
                .setRelationships(Set.of())
                .setAnnotations(Set.of())
                .setOtherLicensingInformationDetecteds(Set.of());
        SPDXDocument actual = new SPDXDocument().setId("spdx-1").setRevision("1-rev");
        Set<String> moderators = Set.of("mod@sw360.org");

        SPDXDocument result = service.updateSPDXDocumentFromRequest(request, actual, moderators);

        assertThat(result).isSameAs(request);
        assertThat(result.getId()).isEqualTo("spdx-1");
        assertThat(result.getModerators()).containsExactly("mod@sw360.org");
    }

    @Test
    void shouldUpdateDocumentCreationInformationSuccessfully() {
        SPDXDocument actual = new SPDXDocument().setSpdxDocumentCreationInfoId("doc-info-1");
        Set<String> moderators = Set.of("mod@sw360.org");

        DocumentCreationInformation request = new DocumentCreationInformation()
                .setExternalDocumentRefs(Set.of(new ExternalDocumentReferences().setIndex(0)))
                .setCreator(Set.of(new Creator().setIndex(0)));

        DocumentCreationInformation result = service
                .updateDocumentCreationInformationFromRequest(request, actual, moderators);

        assertThat(result).isSameAs(request);
        assertThat(result.getId()).isEqualTo("doc-info-1");
        assertThat(result.getModerators()).containsExactly("mod@sw360.org");
    }

    @Test
    void shouldRejectInvalidExternalDocumentReferenceIndex() {
        SPDXDocument actual = new SPDXDocument();
        Set<String> moderators = Set.of("mod@sw360.org");

        DocumentCreationInformation request = new DocumentCreationInformation()
                .setExternalDocumentRefs(Set.of(new ExternalDocumentReferences().setIndex(1)));

        assertThatThrownBy(() -> service.updateDocumentCreationInformationFromRequest(request, actual, moderators))
                .isInstanceOf(BadRequestClientException.class)
                .hasMessage("Index of xternalDocumentReferences invalid!");
    }

    @Test
    void shouldRejectInvalidCreatorIndex() {
        SPDXDocument actual = new SPDXDocument();
        Set<String> moderators = Set.of("mod@sw360.org");

        DocumentCreationInformation request = new DocumentCreationInformation()
                .setCreator(Set.of(new Creator().setIndex(1)));

        assertThatThrownBy(() -> service.updateDocumentCreationInformationFromRequest(request, actual, moderators))
                .isInstanceOf(BadRequestClientException.class)
                .hasMessage("Index of Creators invalid!");
    }

    @Test
    void testUpdatePackageInformationFromRequestSuccessAndInvalid() {
        SPDXDocument actual = new SPDXDocument().setSpdxPackageInfoIds(Set.of("pkg-1"));
        Set<String> moderators = Set.of("mod@sw360.org");

        PackageInformation validRequest = new PackageInformation()
                .setIndex(0)
                .setExternalRefs(Set.of(new ExternalReference().setIndex(0)))
                .setAnnotations(Set.of(new Annotations().setIndex(0)))
                .setRelationships(Set.of(new RelationshipsBetweenSPDXElements().setIndex(0)))
                .setChecksums(Set.of(new CheckSum().setIndex(0)));

        PackageInformation result = service.updatePackageInformationFromRequest(validRequest, actual, moderators);

        assertThat(result).isSameAs(validRequest);
        assertThat(result.getId()).isEqualTo("pkg-1");
        assertThat(result.getModerators()).containsExactly("mod@sw360.org");

        PackageInformation badPkgIdx = new PackageInformation().setIndex(1);
        assertThatThrownBy(() -> service.updatePackageInformationFromRequest(badPkgIdx, actual, moderators))
                .isInstanceOf(BadRequestClientException.class)
                .hasMessage("Index of PackageInformation invalid!");

        PackageInformation badExtRef = new PackageInformation()
                .setIndex(0)
                .setExternalRefs(Set.of(new ExternalReference().setIndex(1)));
        assertThatThrownBy(() -> service.updatePackageInformationFromRequest(badExtRef, actual, moderators))
                .isInstanceOf(BadRequestClientException.class)
                .hasMessage("Index of ExternalReference invalid!");

        PackageInformation badAnn = new PackageInformation()
                .setIndex(0)
                .setAnnotations(Set.of(new Annotations().setIndex(1)));
        assertThatThrownBy(() -> service.updatePackageInformationFromRequest(badAnn, actual, moderators))
                .isInstanceOf(BadRequestClientException.class)
                .hasMessage("Index of Annotations PackageInformation invalid!");

        PackageInformation badRel = new PackageInformation()
                .setIndex(0)
                .setRelationships(Set.of(new RelationshipsBetweenSPDXElements().setIndex(1)));
        assertThatThrownBy(() -> service.updatePackageInformationFromRequest(badRel, actual, moderators))
                .isInstanceOf(BadRequestClientException.class)
                .hasMessage("Index of Relationships PackageInformation invalid!");

        PackageInformation badChecksum = new PackageInformation()
                .setIndex(0)
                .setChecksums(Set.of(new CheckSum().setIndex(1)));
        assertThatThrownBy(() -> service.updatePackageInformationFromRequest(badChecksum, actual, moderators))
                .isInstanceOf(BadRequestClientException.class)
                .hasMessage("Index of Checksums PackageInformation invalid!");
    }

    @Test
    void testUpdatePackageInformationFromRequestWhenNoExistingPackageId() {
        SPDXDocument actual = new SPDXDocument().setSpdxPackageInfoIds(Set.of());
        Set<String> moderators = Set.of("mod@sw360.org");

        PackageInformation request = new PackageInformation().setIndex(0).setId("existing-request-id");
        PackageInformation result = service.updatePackageInformationFromRequest(request, actual, moderators);

        assertThat(result).isSameAs(request);
        assertThat(result.getId()).isEqualTo("existing-request-id");
        assertThat(result.getModerators()).containsExactly("mod@sw360.org");
    }

    @Test
    void testAddSPDXSuccess() throws TException {
        Release release = new Release().setId("rel-1").setModerators(Set.of("mod@sw360.org"));
        User user = new User().setEmail("user@sw360.org");

        SPDXDocumentService.Iface spdxClient = mock(SPDXDocumentService.Iface.class);
        DocumentCreationInformationService.Iface docInfoClient = mock(DocumentCreationInformationService.Iface.class);
        PackageInformationService.Iface pkgInfoClient = mock(PackageInformationService.Iface.class);

        SPDXDocument generatedDoc = new SPDXDocument();
        AddDocumentRequestSummary savedSummary = new AddDocumentRequestSummary().setId("spdx-123");
        DocumentCreationInformation generatedDocInfo = new DocumentCreationInformation();
        PackageInformation generatedPkgInfo = new PackageInformation();

        try (MockedStatic<ThriftClients> thriftClientsMock = mockStatic(ThriftClients.class);
             MockedStatic<SW360Utils> sw360UtilsMock = mockStatic(SW360Utils.class)) {

            thriftClientsMock.when(ThriftClients::makeSPDXClient).thenReturn(spdxClient);
            thriftClientsMock.when(ThriftClients::makeSPDXDocumentInfoClient).thenReturn(docInfoClient);
            thriftClientsMock.when(ThriftClients::makeSPDXPackageInfoClient).thenReturn(pkgInfoClient);

            sw360UtilsMock.when(SW360Utils::generateSpdxDocument).thenReturn(generatedDoc);
            sw360UtilsMock.when(SW360Utils::generateDocumentCreationInformation).thenReturn(generatedDocInfo);
            sw360UtilsMock.when(SW360Utils::generatePackageInformation).thenReturn(generatedPkgInfo);

            when(spdxClient.addSPDXDocument(generatedDoc, user)).thenReturn(savedSummary);

            String resultId = service.addSPDX(release, user);

            assertThat(resultId).isEqualTo("spdx-123");
            assertThat(generatedDoc.getReleaseId()).isEqualTo("rel-1");
            assertThat(generatedDoc.getModerators()).containsExactly("mod@sw360.org");
            assertThat(generatedDocInfo.getSpdxDocumentId()).isEqualTo("spdx-123");
            assertThat(generatedDocInfo.getModerators()).containsExactly("mod@sw360.org");
            assertThat(generatedPkgInfo.getSpdxDocumentId()).isEqualTo("spdx-123");
            assertThat(generatedPkgInfo.getModerators()).containsExactly("mod@sw360.org");

            verify(spdxClient).addSPDXDocument(generatedDoc, user);
            verify(docInfoClient).addDocumentCreationInformation(generatedDocInfo, user);
            verify(pkgInfoClient).addPackageInformation(generatedPkgInfo, user);

            thriftClientsMock.verify(ThriftClients::makeSPDXClient, times(1));
            thriftClientsMock.verify(ThriftClients::makeSPDXDocumentInfoClient, times(1));
            thriftClientsMock.verify(ThriftClients::makeSPDXPackageInfoClient, times(1));
        }
    }

    @Test
    void testAddSPDXThrowsWhenSpdxIdIsEmpty() throws TException {
        Release release = new Release().setId("rel-1").setModerators(Set.of("mod@sw360.org"));
        User user = new User().setEmail("user@sw360.org");

        SPDXDocumentService.Iface spdxClient = mock(SPDXDocumentService.Iface.class);
        SPDXDocument generatedDoc = new SPDXDocument();
        AddDocumentRequestSummary savedSummaryWithBlankId = new AddDocumentRequestSummary().setId("   ");

        try (MockedStatic<ThriftClients> thriftClientsMock = mockStatic(ThriftClients.class);
             MockedStatic<SW360Utils> sw360UtilsMock = mockStatic(SW360Utils.class)) {

            thriftClientsMock.when(ThriftClients::makeSPDXClient).thenReturn(spdxClient);
            sw360UtilsMock.when(SW360Utils::generateSpdxDocument).thenReturn(generatedDoc);
            when(spdxClient.addSPDXDocument(generatedDoc, user)).thenReturn(savedSummaryWithBlankId);

            assertThatThrownBy(() -> service.addSPDX(release, user))
                    .isInstanceOf(BadRequestClientException.class)
                    .hasMessage("Add SPDXDocument Failed!");

            verify(spdxClient, times(1)).addSPDXDocument(generatedDoc, user);
            thriftClientsMock.verify(ThriftClients::makeSPDXDocumentInfoClient, never());
            thriftClientsMock.verify(ThriftClients::makeSPDXPackageInfoClient, never());
        }
    }

    @Test
    void testAddSPDXDocumentSkipsThriftCallWhenIdAlreadyPresent() throws TException {
        Release release = new Release().setId("rel-1").setModerators(Set.of("mod@sw360.org"));
        User user = new User().setEmail("user@sw360.org");

        SPDXDocumentService.Iface spdxClient = mock(SPDXDocumentService.Iface.class);
        SPDXDocument generatedDoc = new SPDXDocument().setId("preset-id");

        try (MockedStatic<ThriftClients> thriftClientsMock = mockStatic(ThriftClients.class);
             MockedStatic<SW360Utils> sw360UtilsMock = mockStatic(SW360Utils.class)) {

            thriftClientsMock.when(ThriftClients::makeSPDXClient).thenReturn(spdxClient);
            sw360UtilsMock.when(SW360Utils::generateSpdxDocument).thenReturn(generatedDoc);

            String resultId = service.addSPDXDocument(release, user);

            assertThat(resultId).isEmpty();
            assertThat(generatedDoc.getReleaseId()).isEqualTo("rel-1");
            assertThat(generatedDoc.getModerators()).containsExactly("mod@sw360.org");
            verify(spdxClient, never()).addSPDXDocument(any(), any());
            thriftClientsMock.verify(ThriftClients::makeSPDXClient, times(1));
        }
    }

    @Test
    void testAddDocumentCreationAndPackageInfoSkipWhenIdsAlreadySet() throws TException {
        User user = new User().setEmail("user@sw360.org");
        Set<String> moderators = Set.of("mod@sw360.org");

        DocumentCreationInformationService.Iface docInfoClient = mock(DocumentCreationInformationService.Iface.class);
        PackageInformationService.Iface pkgInfoClient = mock(PackageInformationService.Iface.class);

        DocumentCreationInformation existingDocInfo = new DocumentCreationInformation()
                .setId("existing-doc-info")
                .setSpdxDocumentId("existing-spdx");
        PackageInformation existingPkgInfo = new PackageInformation()
                .setId("existing-pkg-info")
                .setSpdxDocumentId("existing-spdx");

        try (MockedStatic<ThriftClients> thriftClientsMock = mockStatic(ThriftClients.class);
             MockedStatic<SW360Utils> sw360UtilsMock = mockStatic(SW360Utils.class)) {

            thriftClientsMock.when(ThriftClients::makeSPDXDocumentInfoClient).thenReturn(docInfoClient);
            thriftClientsMock.when(ThriftClients::makeSPDXPackageInfoClient).thenReturn(pkgInfoClient);

            sw360UtilsMock.when(SW360Utils::generateDocumentCreationInformation).thenReturn(existingDocInfo);
            sw360UtilsMock.when(SW360Utils::generatePackageInformation).thenReturn(existingPkgInfo);

            service.addDocumentCreationInformation("new-spdx", moderators, user);
            service.addPackageInformation("new-spdx", moderators, user);

            assertThat(existingDocInfo.getSpdxDocumentId()).isEqualTo("existing-spdx");
            assertThat(existingPkgInfo.getSpdxDocumentId()).isEqualTo("existing-spdx");
            assertThat(existingDocInfo.getModerators()).containsExactly("mod@sw360.org");
            assertThat(existingPkgInfo.getModerators()).containsExactly("mod@sw360.org");
            verify(docInfoClient, never()).addDocumentCreationInformation(any(), any());
            verify(pkgInfoClient, never()).addPackageInformation(any(), any());

            thriftClientsMock.verify(ThriftClients::makeSPDXDocumentInfoClient, times(1));
            thriftClientsMock.verify(ThriftClients::makeSPDXPackageInfoClient, times(1));
        }
    }

    @Test
    void testAddDocumentCreationInformationSavesWhenIdIsMissing() throws TException {
        User user = new User().setEmail("user@sw360.org");
        Set<String> moderators = Set.of("mod@sw360.org");

        DocumentCreationInformationService.Iface docInfoClient = mock(DocumentCreationInformationService.Iface.class);
        DocumentCreationInformation generatedDocInfo = new DocumentCreationInformation();

        try (MockedStatic<ThriftClients> thriftClientsMock = mockStatic(ThriftClients.class);
             MockedStatic<SW360Utils> sw360UtilsMock = mockStatic(SW360Utils.class)) {

            thriftClientsMock.when(ThriftClients::makeSPDXDocumentInfoClient).thenReturn(docInfoClient);
            sw360UtilsMock.when(SW360Utils::generateDocumentCreationInformation).thenReturn(generatedDocInfo);

            service.addDocumentCreationInformation("spdx-123", moderators, user);

            assertThat(generatedDocInfo.getSpdxDocumentId()).isEqualTo("spdx-123");
            assertThat(generatedDocInfo.getModerators()).containsExactly("mod@sw360.org");

            verify(docInfoClient, times(1)).addDocumentCreationInformation(generatedDocInfo, user);
            thriftClientsMock.verify(ThriftClients::makeSPDXDocumentInfoClient, times(1));
        }
    }

    @Test
    void testAddPackageInformationSavesWhenIdIsMissing() throws TException {
        User user = new User().setEmail("user@sw360.org");
        Set<String> moderators = Set.of("mod@sw360.org");

        PackageInformationService.Iface pkgInfoClient = mock(PackageInformationService.Iface.class);
        PackageInformation generatedPkgInfo = new PackageInformation();

        try (MockedStatic<ThriftClients> thriftClientsMock = mockStatic(ThriftClients.class);
             MockedStatic<SW360Utils> sw360UtilsMock = mockStatic(SW360Utils.class)) {

            thriftClientsMock.when(ThriftClients::makeSPDXPackageInfoClient).thenReturn(pkgInfoClient);
            sw360UtilsMock.when(SW360Utils::generatePackageInformation).thenReturn(generatedPkgInfo);

            service.addPackageInformation("spdx-123", moderators, user);

            assertThat(generatedPkgInfo.getSpdxDocumentId()).isEqualTo("spdx-123");
            assertThat(generatedPkgInfo.getModerators()).containsExactly("mod@sw360.org");

            verify(pkgInfoClient, times(1)).addPackageInformation(generatedPkgInfo, user);
            thriftClientsMock.verify(ThriftClients::makeSPDXPackageInfoClient, times(1));
        }
    }

    @Test
    void testSortSectionForSPDXDocument() {
        SnippetRange range1 = new SnippetRange().setIndex(1);
        SnippetRange range0 = new SnippetRange().setIndex(0);

        SnippetInformation snippet1 = new SnippetInformation()
                .setIndex(1)
                .setComment("second-snippet")
                .setSnippetRanges(new LinkedHashSet<>(Arrays.asList(range1, range0)));
        SnippetInformation snippet0 = new SnippetInformation()
                .setIndex(0)
                .setComment("first-snippet")
                .setSnippetRanges(new LinkedHashSet<>());

        OtherLicensingInformationDetected lic1 = new OtherLicensingInformationDetected()
                .setIndex(1)
                .setLicenseId("LicenseRef-1");
        OtherLicensingInformationDetected lic0 = new OtherLicensingInformationDetected()
                .setIndex(0)
                .setLicenseId("LicenseRef-0");

        RelationshipsBetweenSPDXElements rel1 = new RelationshipsBetweenSPDXElements().setIndex(1);
        RelationshipsBetweenSPDXElements rel0 = new RelationshipsBetweenSPDXElements().setIndex(0);

        Annotations ann1 = new Annotations().setIndex(1);
        Annotations ann0 = new Annotations().setIndex(0);

        SPDXDocument doc = new SPDXDocument()
                .setSnippets(new LinkedHashSet<>(Arrays.asList(snippet1, snippet0)))
                .setOtherLicensingInformationDetecteds(new LinkedHashSet<>(Arrays.asList(lic1, lic0)))
                .setRelationships(new LinkedHashSet<>(Arrays.asList(rel1, rel0)))
                .setAnnotations(new LinkedHashSet<>(Arrays.asList(ann1, ann0)));

        service.sortSectionForSPDXDocument(doc);

        assertThat(doc.getSnippets()).extracting(SnippetInformation::getIndex).containsExactly(0, 1);

        SnippetInformation sortedSecondSnippet = doc.getSnippets().stream()
                .filter(s -> s.getIndex() == 1)
                .findFirst()
                .orElseThrow();

        assertThat(sortedSecondSnippet.getSnippetRanges()).extracting(SnippetRange::getIndex).containsExactly(0, 1);
        assertThat(doc.getOtherLicensingInformationDetecteds())
                .extracting(OtherLicensingInformationDetected::getIndex)
                .containsExactly(0, 1);
        assertThat(doc.getRelationships())
                .extracting(RelationshipsBetweenSPDXElements::getIndex)
                .containsExactly(0, 1);
        assertThat(doc.getAnnotations()).extracting(Annotations::getIndex).containsExactly(0, 1);
    }

    @Test
    void testSortSectionForPackageInformation() {
        CheckSum cs1 = new CheckSum().setIndex(1).setAlgorithm("SHA256");
        CheckSum cs0 = new CheckSum().setIndex(0).setAlgorithm("SHA1");

        ExternalReference ext1 = new ExternalReference().setIndex(1).setReferenceLocator("pkg:1");
        ExternalReference ext0 = new ExternalReference().setIndex(0).setReferenceLocator("pkg:0");

        RelationshipsBetweenSPDXElements rel1 = new RelationshipsBetweenSPDXElements().setIndex(1);
        RelationshipsBetweenSPDXElements rel0 = new RelationshipsBetweenSPDXElements().setIndex(0);

        Annotations ann1 = new Annotations().setIndex(1);
        Annotations ann0 = new Annotations().setIndex(0);

        PackageInformation pkgInfo = new PackageInformation()
                .setChecksums(new LinkedHashSet<>(Arrays.asList(cs1, cs0)))
                .setExternalRefs(new LinkedHashSet<>(Arrays.asList(ext1, ext0)))
                .setRelationships(new LinkedHashSet<>(Arrays.asList(rel1, rel0)))
                .setAnnotations(new LinkedHashSet<>(Arrays.asList(ann1, ann0)));

        service.sortSectionForPackageInformation(pkgInfo);

        assertThat(pkgInfo.getChecksums()).extracting(CheckSum::getIndex).containsExactly(0, 1);
        assertThat(pkgInfo.getExternalRefs()).extracting(ExternalReference::getIndex).containsExactly(0, 1);
        assertThat(pkgInfo.getRelationships())
                .extracting(RelationshipsBetweenSPDXElements::getIndex)
                .containsExactly(0, 1);
        assertThat(pkgInfo.getAnnotations()).extracting(Annotations::getIndex).containsExactly(0, 1);
        assertThat(pkgInfo.getChecksums()).extracting(CheckSum::getAlgorithm).containsExactly("SHA1", "SHA256");
    }

    @Test
    void testSortSectionForDocumentCreation() {
        ExternalDocumentReferences ref1 = new ExternalDocumentReferences()
                .setIndex(1)
                .setExternalDocumentId("DocumentRef-1");
        ExternalDocumentReferences ref0 = new ExternalDocumentReferences()
                .setIndex(0)
                .setExternalDocumentId("DocumentRef-0");

        DocumentCreationInformation docInfo = new DocumentCreationInformation()
                .setExternalDocumentRefs(new LinkedHashSet<>(Arrays.asList(ref1, ref0)));

        service.sortSectionForDocumentCreation(docInfo);

        assertThat(docInfo.getExternalDocumentRefs())
                .extracting(ExternalDocumentReferences::getIndex)
                .containsExactly(0, 1);
        assertThat(docInfo.getExternalDocumentRefs())
                .extracting(ExternalDocumentReferences::getExternalDocumentId)
                .containsExactly("DocumentRef-0", "DocumentRef-1");
    }

    @Test
    void testConvertToSPDXDocument() {
        Map<String, Object> rawInput = Map.of(
                "id", "spdx-100",
                "spdxDocumentCreationInfoId", "doc-info-100",
                "unknownFieldShouldBeIgnored", "ignored-value"
        );

        SPDXDocument result = service.convertToSPDXDocument(rawInput);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo("spdx-100");
        assertThat(result.getSpdxDocumentCreationInfoId()).isEqualTo("doc-info-100");
    }

    @Test
    void testConvertToDocumentCreationInformation() {
        Map<String, Object> rawInput = Map.of(
                "id", "doc-info-200",
                "spdxDocumentId", "spdx-200",
                "name", "SPDX-2.3-Doc"
        );

        DocumentCreationInformation result = service.convertToDocumentCreationInformation(rawInput);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo("doc-info-200");
        assertThat(result.getSpdxDocumentId()).isEqualTo("spdx-200");
        assertThat(result.getName()).isEqualTo("SPDX-2.3-Doc");
    }

    @Test
    void testConvertToPackageInformation() {
        Map<String, Object> rawInput = Map.of(
                "id", "pkg-300",
                "spdxDocumentId", "spdx-300",
                "name", "openssl",
                "versionInfo", "3.0.12"
        );

        PackageInformation result = service.convertToPackageInformation(rawInput);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo("pkg-300");
        assertThat(result.getSpdxDocumentId()).isEqualTo("spdx-300");
        assertThat(result.getName()).isEqualTo("openssl");
        assertThat(result.getVersionInfo()).isEqualTo("3.0.12");
    }
    @BeforeEach
    void setUp() {
        lenient().when(sw360Module.getModuleName())
                .thenReturn("sw360-test-module");

        lenient().when(sw360Module.version())
                .thenReturn(Version.unknownVersion());
    }
    @Test
    void testUpdateSPDXDocumentFromRequestRejectsDuplicateIndexesWithValidSum() {
        SPDXDocument actual = new SPDXDocument();
        Set<String> moderators = Set.of("mod@sw360.org");

        // Three distinct Annotations with indexes {1, 1, 1}: sum is 3 (equals 0 + 1 + 2),
        // so a sum-only check falsely passes even though indexes are duplicated and missing 0 and 2.
        Annotations ann1 = new Annotations().setIndex(1).setAnnotator("Person: Alice");
        Annotations ann2 = new Annotations().setIndex(1).setAnnotator("Person: Bob");
        Annotations ann3 = new Annotations().setIndex(1).setAnnotator("Person: Charlie");

        SPDXDocument duplicateSumRequest = new SPDXDocument()
                .setAnnotations(Set.of(ann1, ann2, ann3));

        assertThatThrownBy(() -> service.updateSPDXDocumentFromRequest(duplicateSumRequest, actual, moderators))
                .isInstanceOf(BadRequestClientException.class)
                .hasMessage("Index of Annotations SPDXDocument invalid!");
    }
}
