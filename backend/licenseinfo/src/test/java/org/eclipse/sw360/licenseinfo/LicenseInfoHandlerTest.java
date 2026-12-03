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

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import org.apache.thrift.TException;
import org.eclipse.sw360.datahandler.db.AttachmentDatabaseHandler;
import org.eclipse.sw360.datahandler.couchdb.AttachmentConnector;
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
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.mockito.Mockito.when;

public class LicenseInfoHandlerTest {

    private LicenseInfoHandler handler;

    private AttachmentDatabaseHandler attachmentDatabaseHandler;

    private AttachmentConnector connector;

    private User user;

    @BeforeEach
    public void setUp() throws Exception {
        attachmentDatabaseHandler = Mockito.mock(AttachmentDatabaseHandler.class);
        connector = Mockito.mock(AttachmentConnector.class);
        user = Mockito.mock(User.class);
        when(attachmentDatabaseHandler.getAttachmentConnector()).thenReturn(connector);
        handler = new LicenseInfoHandler(attachmentDatabaseHandler, null, null);
    }

    @Test
    public void testThatAttachmentMustBePartOfTheRelease() throws TException {
        Release release = Mockito.mock(Release.class);
        Assertions.assertThrows(IllegalStateException.class,
                () -> handler.getLicenseInfoForAttachment(release, "123", true, user));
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
        Assertions.assertTrue(Matchers.containsInAnyOrder(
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
        Assertions.assertTrue(Matchers.containsInAnyOrder(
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
    public void testThatNotReadmeOssTagExcludesLicenseByDefaultForDisclosure() throws Exception {
        Release release = new Release().setId("release-id");
        LicenseInfoParsingResult parsedResult = createTaggedLicenseInfoResult();
        LicenseInfoHandler handlerSpy = handlerWithParsedResult(release, parsedResult);

        Collection<LicenseInfoParsingResult> results = handlerSpy.getAllReleaseLicenseInfos(
                selectedAttachments(release), user, Collections.emptyMap(), true);

        Assertions.assertEquals(Collections.singleton("Regular"), getLicenseNames(results));
        Assertions.assertEquals(2, parsedResult.getLicenseInfo().getLicenseNamesWithTextsSize());
    }

    @Test
    public void testThatExplicitSelectionOverridesNotReadmeOssDefault() throws Exception {
        Release release = new Release().setId("release-id");
        LicenseInfoHandler handlerSpy = handlerWithParsedResult(release, createTaggedLicenseInfoResult());

        Collection<LicenseInfoParsingResult> results = handlerSpy.getAllReleaseLicenseInfos(
                selectedAttachments(release), user,
                Collections.singletonMap("attachment-id", Collections.emptySet()), true);

        Assertions.assertEquals(ImmutableSet.of("Tagged", "Regular"), getLicenseNames(results));
    }

    @Test
    public void testThatNotReadmeOssTagDoesNotExcludeLicenseFromReport() throws Exception {
        Release release = new Release().setId("release-id");
        LicenseInfoHandler handlerSpy = handlerWithParsedResult(release, createTaggedLicenseInfoResult());

        Collection<LicenseInfoParsingResult> results = handlerSpy.getAllReleaseLicenseInfos(
                selectedAttachments(release), user, Collections.emptyMap(), false);

        Assertions.assertEquals(ImmutableSet.of("Tagged", "Regular"), getLicenseNames(results));
    }

    @Test
    public void testThatUiExclusionsRemoveTaggedLicenseAndPreserveCachedResults() throws Exception {
        Release release = new Release().setId("release-id");
        LicenseInfoParsingResult parsedResult = createTaggedLicenseInfoResult();
        LicenseInfoHandler handlerSpy = handlerWithParsedResult(release, parsedResult);
        LicenseNameWithText taggedLicense = parsedResult.getLicenseInfo().getLicenseNamesWithTexts().stream()
                .filter(license -> "Tagged".equals(license.getLicenseName())).findFirst().orElseThrow();

        Collection<LicenseInfoParsingResult> results = handlerSpy.getAllReleaseLicenseInfos(
                selectedAttachments(release), user,
                Collections.singletonMap("attachment-id", Collections.singleton(taggedLicense)), true);

        Assertions.assertEquals(Collections.singleton("Regular"), getLicenseNames(results));
        results.iterator().next().getLicenseInfo().getLicenseNamesWithTexts().iterator().next()
                .setLicenseText("Modified output");
        Assertions.assertEquals(2, parsedResult.getLicenseInfo().getLicenseNamesWithTextsSize());
        Assertions.assertTrue(parsedResult.getLicenseInfo().getLicenseNamesWithTexts().stream()
                .noneMatch(license -> "Modified output".equals(license.getLicenseText())));
    }

    private LicenseInfoHandler handlerWithParsedResult(Release release, LicenseInfoParsingResult parsedResult)
            throws Exception {
        AttachmentDatabaseHandler attachments = Mockito.mock(AttachmentDatabaseHandler.class);
        when(attachments.getAttachmentConnector()).thenReturn(Mockito.mock(AttachmentConnector.class));
        user = new User();
        LicenseInfoHandler handlerSpy = Mockito.spy(new LicenseInfoHandler(attachments, null, null));
        Mockito.doReturn(Collections.singletonList(parsedResult)).when(handlerSpy)
                .getLicenseInfoForAttachment(release, "attachment-id", false, user);
        return handlerSpy;
    }

    private LicenseInfoParsingResult createTaggedLicenseInfoResult() {
        LicenseNameWithText taggedLicense = new LicenseNameWithText()
                .setLicenseName("Tagged")
                .setLicenseText("Tagged license text")
                .setTags(ImmutableSet.of("not_readme_oss"));
        LicenseNameWithText regularLicense = new LicenseNameWithText()
                .setLicenseName("Regular")
                .setLicenseText("Regular license text");
        return new LicenseInfoParsingResult()
                .setLicenseInfo(new LicenseInfo()
                        .setLicenseNamesWithTexts(ImmutableSet.of(taggedLicense, regularLicense)));
    }

    private Map<Release, Map<String, Boolean>> selectedAttachments(Release release) {
        return Collections.singletonMap(release, Collections.singletonMap("attachment-id", false));
    }

    private Set<String> getLicenseNames(Collection<LicenseInfoParsingResult> results) {
        return results.stream()
                .flatMap(result -> result.getLicenseInfo().getLicenseNamesWithTexts().stream())
                .map(LicenseNameWithText::getLicenseName)
                .collect(Collectors.toSet());
    }

    private LicenseNameWithText createLicense(String name, String text, String acknowledgements) {
        LicenseNameWithText licenseNameWithText = new LicenseNameWithText();
        licenseNameWithText.setLicenseName(name);
        licenseNameWithText.setLicenseText(text);
        licenseNameWithText.setAcknowledgements(acknowledgements);
        return licenseNameWithText;
    }

    @Test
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
