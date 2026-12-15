/*
 * Copyright Siemens AG, 2015. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.datahandler.thrift;

import com.google.common.collect.ImmutableList;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.eclipse.sw360.datahandler.common.CustomThriftDeserializer;
import org.eclipse.sw360.datahandler.common.CustomThriftSerializer;
import org.eclipse.sw360.datahandler.thrift.attachments.Attachment;
import org.eclipse.sw360.datahandler.thrift.components.Component;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.junit.Before;
import org.junit.Test;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.core.Is.is;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * @author daniele.fognini@tngtech.com
 */
public class ThriftUtilsTest {


    private Function<Attachment, Object> objectIdExtractor;
    private Function<Attachment, String> stringIdExtractor;
    private final Gson gson = new GsonBuilder()
            .registerTypeAdapter(Component.class, new CustomThriftSerializer())
            .registerTypeAdapter(Component.class, new CustomThriftDeserializer())
            .registerTypeAdapter(Release.class, new CustomThriftSerializer())
            .registerTypeAdapter(Release.class, new CustomThriftDeserializer())
            .create();

    @Before
    public void setUp() throws Exception {
        objectIdExtractor = ThriftUtils.extractField(Attachment._Fields.ATTACHMENT_CONTENT_ID);
        stringIdExtractor = ThriftUtils.extractField(Attachment._Fields.ATTACHMENT_CONTENT_ID, String.class);
    }

    @Test
    public void testExtractId() throws Exception {
        String contentId = "42";
        Attachment attachment = getAttachment(contentId);

        assertThat(objectIdExtractor.apply(attachment), is((Object) contentId));
        assertThat(stringIdExtractor.apply(attachment), is(contentId));
    }

    @Test
    public void testExtractIdTransformer() throws Exception {
        String contentId = "42";
        String contentId1 = "44";
        List<Attachment> input = ImmutableList.of(getAttachment(contentId), getAttachment(contentId1));
        List<String> expected = ImmutableList.of(contentId, contentId1);

        assertThat(input.stream().map(stringIdExtractor).collect(Collectors.toList()), is(expected));
    }

    @Test
    public void deprecationFieldsAreWrittenAndReadByTheThriftDocumentSerializer() {
        Component component = new Component().setId("component-id").setName("Deprecated component")
                .setDeprecated(true).setSuccessorComponentId("successor-id");
        JsonObject persistedDocument = JsonParser.parseString(gson.toJson(component)).getAsJsonObject();
        assertTrue(persistedDocument.get("deprecated").getAsBoolean());
        assertEquals("successor-id", persistedDocument.get("successorComponentId").getAsString());
        Component restoredComponent = gson.fromJson(persistedDocument, Component.class);
        assertTrue(restoredComponent.isDeprecated());
        assertEquals("successor-id", restoredComponent.getSuccessorComponentId());
    }

    @Test
    public void missingDeprecationFieldsInLegacyDocumentsDefaultToFalseAndNoSuccessor() {
        JsonObject legacyDocument = JsonParser.parseString("""
                {"_id":"legacy-component","_rev":"1-revision","name":"Legacy component"}
                """).getAsJsonObject();
        Component restoredComponent = gson.fromJson(legacyDocument, Component.class);
        assertFalse(restoredComponent.isDeprecated());
        assertFalse(restoredComponent.isSetDeprecated());
        assertFalse(restoredComponent.isSetSuccessorComponentId());
    }

    @Test
    public void needsCleanupIsWrittenAndReadByTheThriftDocumentSerializer() {
        Release release = new Release("release", "1.0", "component")
                .setId("release-id").setRevision("1-revision").setNeedsCleanup(true);
        JsonObject persistedDocument = JsonParser.parseString(gson.toJson(release)).getAsJsonObject();
        assertTrue(persistedDocument.get("needsCleanup").getAsBoolean());
        assertTrue(gson.fromJson(persistedDocument, Release.class).isNeedsCleanup());
    }

    @Test
    public void missingNeedsCleanupInLegacyDocumentsDefaultsToFalse() {
        JsonObject legacyDocument = JsonParser.parseString("""
                {"_id":"legacy-release","_rev":"1-revision","name":"release","version":"1.0","componentId":"component"}
                """).getAsJsonObject();
        assertFalse(gson.fromJson(legacyDocument, Release.class).isNeedsCleanup());
    }

    private static Attachment getAttachment(String contentId) {
        return new Attachment().setAttachmentContentId(contentId);
    }
}