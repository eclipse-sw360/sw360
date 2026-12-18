/*
 * Copyright Raj Aryan, 2026.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.search;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.sw360.datahandler.thrift.search.SearchResult;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class SearchResultComparatorTest {

    @Test
    void sortsResultsByDescendingScore() {
        SearchHandler handler = mock(SearchHandler.class);
        var comparator = handler.new SearchResultComparator();
        var low = new SearchResult("low", "project", "Low", 0.1);
        var high = new SearchResult("high", "project", "High", 9.5);
        var middle = new SearchResult("middle", "project", "Middle", 2.0);
        var results = new ArrayList<>(List.of(low, high, middle));

        results.sort(comparator);

        assertThat(results).containsExactly(high, middle, low);
    }

    @Test
    void considersEqualScoresEqual() {
        SearchHandler handler = mock(SearchHandler.class);
        var comparator = handler.new SearchResultComparator();
        var first = new SearchResult("first", "project", "First", 1.0);
        var second = new SearchResult("second", "release", "Second", 1.0);

        assertThat(comparator.compare(first, second)).isZero();
        assertThat(comparator.compare(second, first)).isZero();
    }
}
