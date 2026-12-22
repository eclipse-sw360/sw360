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
package org.eclipse.sw360.datahandler.db;

import com.google.gson.JsonObject;
import org.eclipse.sw360.datahandler.TestUtils;
import org.eclipse.sw360.datahandler.cloudantclient.DatabaseConnectorCloudant;
import org.eclipse.sw360.datahandler.common.DatabaseSettingsTest;
import org.eclipse.sw360.datahandler.couchdb.lucene.NouveauLuceneAwareDatabaseConnector;
import org.eclipse.sw360.nouveau.LuceneAwareCouchDbConnector;
import org.eclipse.sw360.nouveau.NouveauQuery;
import org.eclipse.sw360.nouveau.designdocument.NouveauDesignDocument;
import org.eclipse.sw360.nouveau.designdocument.NouveauIndexFunction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.eclipse.sw360.datahandler.TestUtils.assumeCanConnectTo;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Nouveau in CouchDB 3.5.2+ (Lucene 10) refuses to create indexes that lack
 * {@code lucene_version} ("Cannot create a new version 9 index"), and CouchDB only adds
 * the field itself when a design document is first created. All search handlers share
 * {@code _design/lucene}, so SW360 must send the version for every index it adds or
 * updates. See eclipse-sw360/sw360#4314.
 */
class NouveauLuceneVersionTest {

    private static final String DB_NAME = DatabaseSettingsTest.COUCH_DB_DATABASE;
    private static final String DDOC = LuceneAwareCouchDbConnector.DEFAULT_DESIGN_PREFIX + "lucene";

    private DesignDocumentReader connector;

    @BeforeEach
    void setUp() throws IOException {
        assumeCanConnectTo(DatabaseSettingsTest.getCouchDbUrl());
        TestUtils.createDatabase(DatabaseSettingsTest.getConfiguredClient(), DB_NAME);
        DatabaseConnectorCloudant db = new DatabaseConnectorCloudant(DatabaseSettingsTest.getConfiguredClient(), DB_NAME);
        connector = new DesignDocumentReader(db);
    }

    @AfterEach
    void tearDown() throws IOException {
        TestUtils.deleteDatabase(DatabaseSettingsTest.getConfiguredClient(), DB_NAME);
    }

    @Test
    void indexesAddedToExistingDesignDocumentAreCreatedWithLuceneVersion() throws IOException {
        // The first handler creates _design/lucene, the second adds its index to the existing document.
        new VendorSearchHandler(DatabaseSettingsTest.getConfiguredClient(), DB_NAME);
        new LicenseSearchHandler(DatabaseSettingsTest.getConfiguredClient(), DB_NAME);

        for (String index : new String[]{"vendors", "licenses"}) {
            assertEquals(NouveauIndexFunction.LUCENE_VERSION, storedLuceneVersion(index),
                    "index '" + index + "' must be stored with lucene_version");
            assertQueryable(index);
        }
    }

    @Test
    void legacyIndexWithoutLuceneVersionIsUpgradedOnStartup() throws IOException {
        new LicenseSearchHandler(DatabaseSettingsTest.getConfiguredClient(), DB_NAME);
        new VendorSearchHandler(DatabaseSettingsTest.getConfiguredClient(), DB_NAME);

        // Rewrite the vendors index the way SW360 stored it before lucene_version was introduced.
        // This is an update of an existing design document, so CouchDB does not add the field.
        NouveauDesignDocument designDocument = connector.read();
        designDocument.getNouveau().getAsJsonObject("vendors").remove("lucene_version");
        connector.putNouveauDesignDocument(designDocument);
        assertFalse(connector.read().getNouveau().getAsJsonObject("vendors").has("lucene_version"),
                "precondition: vendors index should be stored without lucene_version");

        new VendorSearchHandler(DatabaseSettingsTest.getConfiguredClient(), DB_NAME);

        assertEquals(NouveauIndexFunction.LUCENE_VERSION, storedLuceneVersion("vendors"));
        assertEquals(NouveauIndexFunction.LUCENE_VERSION, storedLuceneVersion("licenses"),
                "upgrading one index must keep the other indexes of the design document");
        assertQueryable("vendors");
    }

    private int storedLuceneVersion(String index) {
        JsonObject definition = connector.read().getNouveau().getAsJsonObject(index);
        assertNotNull(definition, "index '" + index + "' missing from " + DDOC);
        assertNotNull(definition.get("lucene_version"), "index '" + index + "' has no lucene_version: " + definition);
        return definition.get("lucene_version").getAsInt();
    }

    private void assertQueryable(String index) {
        assertDoesNotThrow(() -> connector.queryNouveau(index, new NouveauQuery("*:*")),
                "Nouveau rejected a query on index '" + index + "'");
    }

    /** Exposes the stored design document, which the production connector only reads internally. */
    private static final class DesignDocumentReader extends NouveauLuceneAwareDatabaseConnector {
        DesignDocumentReader(DatabaseConnectorCloudant db) throws IOException {
            super(db, DDOC, DB_NAME, db.getInstance().getGson());
        }

        NouveauDesignDocument read() {
            return getNouveauDesignDocument(DDOC);
        }
    }
}
