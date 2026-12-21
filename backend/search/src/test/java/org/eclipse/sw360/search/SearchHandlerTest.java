/*
 * Copyright Siemens AG, 2013-2015. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.search;

import org.apache.thrift.TException;
import org.eclipse.sw360.datahandler.common.DatabaseSettingsTest;
import org.junit.Before;
import org.junit.Test;
import org.eclipse.sw360.datahandler.thrift.search.SearchResult;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertEquals;

public class SearchHandlerTest {

    SearchHandler handler;

    @Before
    public void setUp() throws Exception {
        handler = new SearchHandler(DatabaseSettingsTest.getConfiguredClient(), DatabaseSettingsTest.COUCH_DB_DATABASE);
    }

    @Test(expected = TException.class)
    public void testSearchNull() throws Exception {
        handler.search(null, null);
    }

    public void testSearchEmpty() throws Exception {
        assertThat(handler.search("", null).size(), is(0));
    }

    @Test
    public void sortsResultsByDescendingScore() {
        SearchHandler.SearchResultComparator comparator = handler.new SearchResultComparator();
        SearchResult low = new SearchResult("low", "project", "Low", 0.1);
        SearchResult high = new SearchResult("high", "project", "High", 9.5);
        SearchResult middle = new SearchResult("middle", "project", "Middle", 2.0);
        List<SearchResult> results = new ArrayList<>(List.of(low, high, middle));

        results.sort(comparator);

        assertEquals(List.of(high, middle, low), results);
    }

    @Test
    public void considersEqualScoresEqual() {
        SearchHandler.SearchResultComparator comparator = handler.new SearchResultComparator();
        SearchResult first = new SearchResult("first", "project", "First", 1.0);
        SearchResult second = new SearchResult("second", "release", "Second", 1.0);

        assertEquals(0, comparator.compare(first, second));
        assertEquals(0, comparator.compare(second, first));
    }
}
