/*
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
        List<SearchResult> results = new ArrayList<>(List.of(
                new SearchResult().setScore(1.0),
                new SearchResult().setScore(3.0),
                new SearchResult().setScore(2.0),
                new SearchResult().setScore(3.0)));

        results.sort(handler.new SearchResultComparator());

        assertThat(results).extracting(SearchResult::getScore)
                .containsExactly(3.0, 3.0, 2.0, 1.0);
    }
}
