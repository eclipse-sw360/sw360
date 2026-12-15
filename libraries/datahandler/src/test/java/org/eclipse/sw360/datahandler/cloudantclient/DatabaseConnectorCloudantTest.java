/*
 * Copyright Manthan Sharma, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.datahandler.cloudantclient;

import com.ibm.cloud.cloudant.v1.Cloudant;
import com.ibm.cloud.cloudant.v1.model.AllDocsResult;
import com.ibm.cloud.cloudant.v1.model.DocsResultRow;
import com.ibm.cloud.cloudant.v1.model.Document;
import com.ibm.cloud.cloudant.v1.model.DocumentResult;
import com.ibm.cloud.cloudant.v1.model.PostAllDocsOptions;
import com.ibm.cloud.cloudant.v1.model.PostBulkDocsOptions;
import com.ibm.cloud.sdk.core.http.Response;
import com.ibm.cloud.sdk.core.http.ServiceCall;
import org.eclipse.sw360.datahandler.thrift.SW360Exception;
import org.eclipse.sw360.datahandler.thrift.components.Component;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link DatabaseConnectorCloudant} covering missing-document
 * handling in {@code getDocumentWithPost} and safe empty-list returns in
 * {@code executeBulk}.
 */
class DatabaseConnectorCloudantTest {

    private Cloudant client;
    private DatabaseConnectorCloudant connector;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        client = mock(Cloudant.class);
        ServiceCall<List<String>> allDbsCall = mock(ServiceCall.class);
        Response<List<String>> allDbsResponse = mock(Response.class);
        when(client.getAllDbs()).thenReturn(allDbsCall);
        when(allDbsCall.execute()).thenReturn(allDbsResponse);
        when(allDbsResponse.getResult()).thenReturn(List.of("sw360db"));

        connector = new DatabaseConnectorCloudant(client, "sw360db");
    }

    @SuppressWarnings("unchecked")
    private void stubPostAllDocs(AllDocsResult result) {
        ServiceCall<AllDocsResult> postAllDocsCall = mock(ServiceCall.class);
        Response<AllDocsResult> postAllDocsResponse = mock(Response.class);
        when(client.postAllDocs(any(PostAllDocsOptions.class))).thenReturn(postAllDocsCall);
        when(postAllDocsCall.execute()).thenReturn(postAllDocsResponse);
        when(postAllDocsResponse.getResult()).thenReturn(result);
    }

    @Test
    void getDocument_throwsSW360Exception_whenPostAllDocsReturnsEmptyRows() {
        AllDocsResult result = mock(AllDocsResult.class);
        when(result.getRows()).thenReturn(Collections.emptyList());
        stubPostAllDocs(result);

        SW360Exception ex = assertThrows(SW360Exception.class, () -> connector.getDocument("GPL-2.0+"));
        assertEquals("Cannot find document: GPL-2.0+", ex.getWhy());
    }

    @Test
    void getDocument_throwsSW360Exception_whenPostAllDocsRowDocIsNull() {
        DocsResultRow row = mock(DocsResultRow.class);
        when(row.getDoc()).thenReturn(null);
        AllDocsResult result = mock(AllDocsResult.class);
        when(result.getRows()).thenReturn(List.of(row));
        stubPostAllDocs(result);

        SW360Exception ex = assertThrows(SW360Exception.class, () -> connector.getDocument("GPL-2.0+"));
        assertEquals("Cannot find document: GPL-2.0+", ex.getWhy());
    }

    @Test
    void get_returnsNull_whenDocumentWithPlusInIdIsMissing() {
        DocsResultRow row = mock(DocsResultRow.class);
        when(row.getDoc()).thenReturn(null);
        AllDocsResult result = mock(AllDocsResult.class);
        when(result.getRows()).thenReturn(List.of(row));
        stubPostAllDocs(result);

        assertNull(connector.get(Component.class, "comp+missing"));
    }

    @Test
    void getDocument_returnsDocument_whenPostAllDocsFindsDoc() throws Exception {
        Document expected = new Document();
        expected.setId("comp+1");
        DocsResultRow row = mock(DocsResultRow.class);
        when(row.getDoc()).thenReturn(expected);
        AllDocsResult result = mock(AllDocsResult.class);
        when(result.getRows()).thenReturn(List.of(row));
        stubPostAllDocs(result);

        Document actual = connector.getDocument("comp+1");
        assertSame(expected, actual);
    }

    @Test
    void executeBulk_returnsEmptyList_whenInputIsEmpty() {
        List<DocumentResult> result = connector.executeBulk(Collections.emptyList());

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(client, never()).postBulkDocs(any(PostBulkDocsOptions.class));
    }

    @Test
    void executeBulk_returnsEmptyList_whenPostBulkDocsThrowsException() {
        when(client.postBulkDocs(any(PostBulkDocsOptions.class))).thenThrow(new RuntimeException("DB error"));

        List<DocumentResult> result = connector.executeBulk(List.of(new Document()));

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @SuppressWarnings("unchecked")
    @Test
    void executeBulk_returnsResults_whenPostBulkDocsSucceeds() {
        DocumentResult docResult = mock(DocumentResult.class);
        when(docResult.getId()).thenReturn("doc-1");
        when(docResult.getRev()).thenReturn("1-abc");

        ServiceCall<List<DocumentResult>> bulkCall = mock(ServiceCall.class);
        Response<List<DocumentResult>> bulkResponse = mock(Response.class);
        when(client.postBulkDocs(any(PostBulkDocsOptions.class))).thenReturn(bulkCall);
        when(bulkCall.execute()).thenReturn(bulkResponse);
        when(bulkResponse.getResult()).thenReturn(List.of(docResult));

        List<DocumentResult> result = connector.executeBulk(List.of(new Document()));

        assertEquals(1, result.size());
        assertSame(docResult, result.get(0));
    }
}
