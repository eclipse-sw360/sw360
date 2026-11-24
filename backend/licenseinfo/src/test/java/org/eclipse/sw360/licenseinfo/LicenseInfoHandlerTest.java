/*
 * Copyright Siemens AG, 2016-2017. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.licenseinfo;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.thrift.TException;
import org.eclipse.sw360.datahandler.couchdb.AttachmentConnector;
import org.eclipse.sw360.datahandler.db.AttachmentDatabaseHandler;
import org.eclipse.sw360.datahandler.db.ComponentDatabaseHandler;
import org.eclipse.sw360.datahandler.thrift.SW360Exception;
import org.eclipse.sw360.datahandler.thrift.attachments.Attachment;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfo;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseNameWithText;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseObligationsStatusInfo;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.ObligationAtProject;
import org.eclipse.sw360.datahandler.thrift.projects.ObligationStatusInfo;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.jupiter.api.Assertions;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import static org.mockito.Mockito.when;
import org.mockito.junit.MockitoJUnitRunner;

import com.google.common.cache.CacheBuilder;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;

@RunWith(MockitoJUnitRunner.class)
public class LicenseInfoHandlerTest {

    /** Larger than the internal batch size so that several batches are processed. */
    private static final int LARGE_PROJECT_SIZE = 250;

    private LicenseInfoHandler handler;

    @Mock
    private AttachmentDatabaseHandler attachmentDatabaseHandler;

    @Mock
    private AttachmentConnector connector;

    @Mock
    private User user;

    @Before
    public void setUp() throws Exception {
        when(attachmentDatabaseHandler.getAttachmentConnector()).thenReturn(connector);
        handler = new LicenseInfoHandler(attachmentDatabaseHandler, null, null);
    }

    @Test(expected = IllegalStateException.class)
    public void testThatAttachmentMustBePartOfTheRelease() throws TException {
        Release release = Mockito.mock(Release.class);
        handler.getLicenseInfoForAttachment(release, "123", true, user);
    }

    @Test
    public void testThatEmptyLicensesAreFiltered() {
        LicenseInfoParsingResult emptyResult = new LicenseInfoParsingResult();

        LicenseInfoParsingResult emptyLicenseInfo = new LicenseInfoParsingResult();
        emptyLicenseInfo.setLicenseInfo(new LicenseInfo());

        LicenseInfoParsingResult parsingResults = new LicenseInfoParsingResult();
        LicenseInfo licenseInfo = new LicenseInfo();
        // @formatter:off
        licenseInfo.setLicenseNamesWithTexts(ImmutableSet.of(
                createLicense("nameOnly", null, null),
                createLicense(null, null, null),
                createLicense(null, "textOnly", null),
                createLicense("", null, null),
                createLicense(null, null, "ackOnly"),
                createLicense("", "", ""),
                createLicense("name", "text", "ack")
        ));
        // @formatter:on
        parsingResults.setLicenseInfo(licenseInfo);

        handler.filterEmptyLicenses(ImmutableList.of(emptyResult, emptyLicenseInfo, parsingResults));

        // @formatter:off
        Assert.assertTrue(Matchers.containsInAnyOrder(
                createLicense("nameOnly", null, null),
                createLicense(null, "textOnly", null),
                createLicense(null, null, "ackOnly"),
                createLicense("name", "text", "ack")
        ).matches(parsingResults.getLicenseInfo().getLicenseNamesWithTexts()));
        // @formatter:on
    }

    @Test
    public void testThatLicensesAreFilteredAndOriginalObejctIsNotTouched() {
        LicenseInfoParsingResult parsingResults = new LicenseInfoParsingResult();
        LicenseInfo licenseInfo = new LicenseInfo();
        // @formatter:off
        licenseInfo.setLicenseNamesWithTexts(ImmutableSet.of(
                createLicense("l1", null, null),
                createLicense("l1", "t1", null),
                createLicense("l2", "t2", null),
                createLicense("l3", "t3", null),
                createLicense("l3", "t3", "a3"),
                createLicense(null, "t4", null),
                createLicense("l4", "t4", null),
                createLicense(null, null, "a5"),
                createLicense("l5", null, "a5"),
                createLicense("l", "t", "a6"),
                createLicense("l", "t", "a7"),
                createLicense("l8", null, null),
                createLicense("l8", "t8", null),
                createLicense("l9", "t9", "a9"),
                createLicense(null, "t9", "a9")
        ));
        // @formatter:on
        parsingResults.setLicenseInfo(licenseInfo);

        // @formatter:off
        LicenseInfoParsingResult filteredResult = handler.filterLicenses(parsingResults, ImmutableSet.of(
                createLicense("l1", "t1", null),
                createLicense("l3", "t3", "a3"),
                createLicense(null, "t4", null),
                createLicense(null, null, "a5"),
                createLicense("l", "t", "a6"),
                createLicense("l8", null, null),
                createLicense(null, "t9", "a9")
        ));
        // @formatter:on

        // @formatter:off
        Assert.assertTrue(Matchers.containsInAnyOrder(
                createLicense("l1", null, null),
                createLicense("l2", "t2", null),
                createLicense("l3", "t3", null),
                createLicense("l4", "t4", null),
                createLicense("l5", null, "a5"),
                createLicense("l", "t", "a7"),
                createLicense("l8", "t8", null),
                createLicense("l9", "t9", "a9")
        ).matches(filteredResult.getLicenseInfo().getLicenseNamesWithTexts()));
        // @formatter:on
    }

    @Test
    public void testThatReleasesAreFetchedInBatchesForAllIds() throws Exception {
        ComponentDatabaseHandler componentHandler = Mockito.mock(ComponentDatabaseHandler.class);
        LicenseInfoHandler batchHandler = new LicenseInfoHandler(attachmentDatabaseHandler, componentHandler, null);
        Map<String, Map<String, Boolean>> releaseIdsToAttachmentIds = new LinkedHashMap<>();
        for (int i = 0; i < LARGE_PROJECT_SIZE; i++) {
            String id = "rel-" + i;
            releaseIdsToAttachmentIds.put(id, Collections.singletonMap("att-" + i, false));
            when(componentHandler.getRelease(id, user)).thenReturn(new Release().setId(id));
        }

        Map<Release, Map<String, Boolean>> result = batchHandler.mapKeysToReleases(releaseIdsToAttachmentIds, user);

        Assert.assertEquals(LARGE_PROJECT_SIZE, result.size());
        for (int i = 0; i < LARGE_PROJECT_SIZE; i++) {
            Assert.assertEquals(Collections.singletonMap("att-" + i, false), result.get(new Release().setId("rel-" + i)));
        }
    }

    @Test
    public void testThatFailureWhileFetchingReleasesIsPropagated() throws Exception {
        ComponentDatabaseHandler componentHandler = Mockito.mock(ComponentDatabaseHandler.class);
        LicenseInfoHandler batchHandler = new LicenseInfoHandler(attachmentDatabaseHandler, componentHandler, null);
        Map<String, Map<String, Boolean>> releaseIdsToAttachmentIds = new LinkedHashMap<>();
        for (int i = 0; i < 10; i++) {
            String id = "rel-" + i;
            releaseIdsToAttachmentIds.put(id, Collections.singletonMap("att-" + i, false));
            // lenient: the remaining tasks may be cancelled once the failure is detected
            if (i == 5) {
                Mockito.lenient().when(componentHandler.getRelease(id, user)).thenThrow(new SW360Exception("not found"));
            } else {
                Mockito.lenient().when(componentHandler.getRelease(id, user)).thenReturn(new Release().setId(id));
            }
        }

        try {
            batchHandler.mapKeysToReleases(releaseIdsToAttachmentIds, user);
            Assert.fail("Expected SW360Exception");
        } catch (SW360Exception e) {
            Assert.assertEquals("not found", e.getWhy());
        }
    }

    @Test
    public void testThatLicenseInfosKeepTheOrderOfTheReleasesWhenParsedInBatches() throws Exception {
        handler.licenseInfoCache = CacheBuilder.newBuilder().build();
        Map<Release, Map<String, Boolean>> releaseToAttachmentIds = new LinkedHashMap<>();
        for (int i = 0; i < LARGE_PROJECT_SIZE; i++) {
            Release release = new Release().setId("rel-" + i);
            releaseToAttachmentIds.put(release, Collections.singletonMap("att-" + i, false));
            handler.licenseInfoCache.put("att-" + i + ":false",
                    Collections.singletonList(new LicenseInfoParsingResult().setName("result-" + i)));
        }

        Collection<LicenseInfoParsingResult> results = handler.getAllReleaseLicenseInfos(releaseToAttachmentIds, user,
                Collections.emptyMap());

        Assert.assertEquals(LARGE_PROJECT_SIZE, results.size());
        int index = 0;
        for (LicenseInfoParsingResult result : results) {
            Assert.assertEquals("result-" + index++, result.getName());
        }
    }

    private LicenseNameWithText createLicense(String name, String text, String acknowledgements) {
        LicenseNameWithText licenseNameWithText = new LicenseNameWithText();
        licenseNameWithText.setLicenseName(name);
        licenseNameWithText.setLicenseText(text);
        licenseNameWithText.setAcknowledgements(acknowledgements);
        return licenseNameWithText;
    }

    @org.junit.jupiter.api.Test
    public void testGetProjectObligationStatusInitializesNewObligationsAsOpen() throws Exception {
        handler = new LicenseInfoHandler(Mockito.mock(AttachmentDatabaseHandler.class), null, null);
        Attachment att =
                new Attachment()
                        .setAttachmentContentId("att-1");
        Release release = new Release().setId("rel-1").setAttachments(ImmutableSet.of(att));

        ObligationAtProject obl =
                new ObligationAtProject()
                        .setTopic("Provide Source")
                        .setId("obl-1")
                        .setText("Must provide source")
                        .setType("OBLIGATION");

        LicenseNameWithText license = new LicenseNameWithText()
                .setLicenseSpdxId("GPL-2.0")
                .setLicenseName("GPL 2.0")
                .setObligationsAtProject(ImmutableSet.of(obl, obl.deepCopy().setTopic("Existing topic")));

        LicenseInfo licenseInfo = new LicenseInfo()
                .setLicenseNamesWithTexts(ImmutableSet.of(license));

        LicenseInfoParsingResult parsingResult = new LicenseInfoParsingResult()
                .setAttachmentContentId("att-1")
                .setRelease(release)
                .setLicenseInfo(licenseInfo);

        var saved = new ObligationStatusInfo()
                .setStatus(org.eclipse.sw360.datahandler.thrift.ObligationStatus.ACKNOWLEDGED_OR_FULFILLED)
                .setComment("Preserve this comment");
        LicenseObligationsStatusInfo result =
                handler.getProjectObligationStatus(
                        new java.util.HashMap<>(java.util.Map.of("Existing topic", saved)),
                        ImmutableList.of(parsingResult),
                        java.util.Collections.emptyMap());

        Assertions.assertNotNull(result.getObligationStatusMap().get("Provide Source"));
        Assertions.assertEquals(
                org.eclipse.sw360.datahandler.thrift.ObligationStatus.OPEN,
                result.getObligationStatusMap().get("Provide Source").getStatus());
        Assertions.assertEquals(
                org.eclipse.sw360.datahandler.thrift.ObligationStatus.ACKNOWLEDGED_OR_FULFILLED,
                result.getObligationStatusMap().get("Existing topic").getStatus());
        Assertions.assertEquals("Preserve this comment",
                result.getObligationStatusMap().get("Existing topic").getComment());
    }
}
