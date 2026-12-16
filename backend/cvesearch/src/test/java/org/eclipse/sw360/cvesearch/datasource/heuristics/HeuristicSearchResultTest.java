/*
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.cvesearch.datasource.heuristics;

import com.google.gson.Gson;
import org.eclipse.sw360.cvesearch.datasource.CveSearchApi;
import org.eclipse.sw360.cvesearch.datasource.CveSearchData;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.junit.jupiter.api.Test;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HeuristicSearchResultTest {

    private static final String CPE = "cpe:2.3:a:apache:log4net:1.2.9_beta";

    @Test
    void shouldMarkSuccessfulMatchesAsComplete() throws IOException {
        CveSearchApi api = mock(CveSearchApi.class);
        CveSearchData cve = new Gson().fromJson("{\"id\":\"CVE-2026-1234\"}", CveSearchData.class);
        when(api.cvefor(anyString())).thenReturn(List.of(cve));

        Heuristic.SearchResult result = heuristic(api).runWithStatus(release());

        assertTrue(result.complete());
        assertEquals(List.of("CVE-2026-1234"), result.results().stream().map(CveSearchData::getId).toList());
        assertTrue(result.completedNeedles().contains(CPE));
    }

    @Test
    void shouldTreatNotFoundAsACompletedSearchWithNoMatches() throws IOException {
        CveSearchApi api = mock(CveSearchApi.class);
        when(api.cvefor(anyString())).thenThrow(new FileNotFoundException("not found"));

        Heuristic.SearchResult result = heuristic(api).runWithStatus(release());

        assertTrue(result.complete());
        assertTrue(result.results().isEmpty());
        assertTrue(result.completedNeedles().contains(CPE));
    }

    @Test
    void shouldMarkOtherSearchFailuresAsIncomplete() throws IOException {
        CveSearchApi api = mock(CveSearchApi.class);
        when(api.cvefor(anyString())).thenThrow(new IOException("service unavailable"));

        Heuristic.SearchResult result = heuristic(api).runWithStatus(release());

        assertFalse(result.complete());
        assertTrue(result.results().isEmpty());
        assertTrue(result.completedNeedles().isEmpty());
    }

    private Heuristic heuristic(CveSearchApi api) {
        return new Heuristic(new SearchLevels(api), api, 1);
    }

    private Release release() {
        return new Release().setId("release-1").setName("Log4Net").setVersion("1.2.9_beta").setCpeid(CPE);
    }
}
