/*
 * Copyright Siemens AG, 2024. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.nouveau.designdocument;

import com.google.gson.annotations.SerializedName;

import java.util.Map;
import java.util.Objects;

/**
 * Represents the index function for a nouveau index. Provide `default_analyzer`
 * and `field_analyzers` to specify the analyzers for the fields.
 */
public class NouveauIndexFunction {
    /**
     * Lucene major version written as {@code lucene_version} into every index definition.
     * <p>
     * Nouveau (CouchDB 3.5.2+) treats an index without {@code lucene_version} as Lucene 9
     * and refuses to create new Lucene 9 indexes. CouchDB only adds the field automatically
     * when a design document is first created, not when an index is added to an existing
     * one. All SW360 search handlers share {@code _design/lucene}, so the version must be
     * sent explicitly. Changing an existing index's version makes Nouveau rebuild it.
     *
     * @see <a href="https://docs.couchdb.org/en/stable/ddocs/nouveau.html#lucene-version-upgrade">Nouveau Lucene version upgrade</a>
     */
    public static final int LUCENE_VERSION = 10;

    @SerializedName("default_analyzer")
    private String defaultAnalyzer;
    @SerializedName("field_analyzers")
    private Map<String, String> fieldAnalyzer;
    @SerializedName("index")
    private final String index;
    @SerializedName("lucene_version")
    private final int luceneVersion = LUCENE_VERSION;

    public NouveauIndexFunction(String index) {
        if (index == null || index.isEmpty()) {
            throw new IllegalArgumentException("Index cannot cannot be empty!");
        }
        this.index = index;
    }

    public String getDefaultAnalyzer() {
        return defaultAnalyzer;
    }

    public NouveauIndexFunction setDefaultAnalyzer(String defaultAnalyzer) {
        this.defaultAnalyzer = defaultAnalyzer;
        return this;
    }

    public Map<String, String> getFieldAnalyzer() {
        return fieldAnalyzer;
    }

    public NouveauIndexFunction setFieldAnalyzer(Map<String, String> fieldAnalyzer) {
        this.fieldAnalyzer = fieldAnalyzer;
        return this;
    }

    public String getIndex() {
        return index;
    }

    public int getLuceneVersion() {
        return luceneVersion;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NouveauIndexFunction that = (NouveauIndexFunction) o;
        return luceneVersion == that.luceneVersion && Objects.equals(defaultAnalyzer, that.defaultAnalyzer) && Objects.equals(fieldAnalyzer, that.fieldAnalyzer) && Objects.equals(index, that.index);
    }

    @Override
    public int hashCode() {
        return Objects.hash(defaultAnalyzer, fieldAnalyzer, index, luceneVersion);
    }
}
