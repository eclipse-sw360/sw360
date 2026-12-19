/*
 * Copyright (c) 2026 Somdev Ganguli.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.nouveau.designdocument;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Nouveau in CouchDB 3.5.2+ rejects new index definitions without {@code lucene_version}
 * ("Cannot create a new version 9 index"), see eclipse-sw360/sw360#4314. These tests pin
 * the JSON that SW360 sends.
 */
class NouveauIndexFunctionTest {

    private static final String INDEX_JS = "function(doc) { if (doc.type == 'component') index('text', 'name', doc.name); }";
    private final Gson gson = new Gson();

    @Test
    void serializedIndexFunctionContainsLuceneVersion() {
        JsonObject json = gson.toJsonTree(new NouveauIndexFunction(INDEX_JS)).getAsJsonObject();

        assertTrue(json.has("lucene_version"), "lucene_version must be sent with every index: " + json);
        assertEquals(NouveauIndexFunction.LUCENE_VERSION, json.get("lucene_version").getAsInt());
        assertEquals(10, NouveauIndexFunction.LUCENE_VERSION);
    }

    @Test
    void serializedIndexFunctionUsesNouveauFieldNames() {
        NouveauIndexFunction function = new NouveauIndexFunction(INDEX_JS)
                .setDefaultAnalyzer("standard")
                .setFieldAnalyzer(Map.of("name", "keyword"));

        JsonObject json = gson.toJsonTree(function).getAsJsonObject();

        assertEquals(INDEX_JS, json.get("index").getAsString());
        assertEquals("standard", json.get("default_analyzer").getAsString());
        assertEquals("keyword", json.getAsJsonObject("field_analyzers").get("name").getAsString());
        assertEquals(4, json.size(), "unexpected fields in index definition: " + json);
    }

    @Test
    void everyIndexAddedToDesignDocumentCarriesLuceneVersion() {
        NouveauDesignDocument designDocument = new NouveauDesignDocument();
        designDocument.addNouveau(new NouveauIndexDesignDocument("components", new NouveauIndexFunction(INDEX_JS)), gson);
        designDocument.addNouveau(new NouveauIndexDesignDocument("releases", new NouveauIndexFunction(INDEX_JS + " ")), gson);

        for (String indexName : designDocument.getNouveau().keySet()) {
            JsonObject index = designDocument.getNouveau().getAsJsonObject(indexName);
            assertEquals(NouveauIndexFunction.LUCENE_VERSION, index.get("lucene_version").getAsInt(),
                    "index '" + indexName + "' is missing lucene_version");
        }
    }

    @Test
    void equalsAndHashCodeAgree() {
        NouveauIndexFunction first = new NouveauIndexFunction(INDEX_JS).setDefaultAnalyzer("standard");
        NouveauIndexFunction second = new NouveauIndexFunction(INDEX_JS).setDefaultAnalyzer("standard");
        NouveauIndexFunction other = new NouveauIndexFunction(INDEX_JS).setDefaultAnalyzer("keyword");

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertNotEquals(first, other);
    }

    @Test
    void emptyIndexIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new NouveauIndexFunction(""));
        assertThrows(IllegalArgumentException.class, () -> new NouveauIndexFunction(null));
    }
}
