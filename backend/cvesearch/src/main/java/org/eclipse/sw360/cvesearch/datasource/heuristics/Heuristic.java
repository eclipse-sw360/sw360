/*
 * Copyright (c) Bosch Software Innovations GmbH 2016.
 * Copyright Siemens AG, 2016.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.cvesearch.datasource.heuristics;

import org.eclipse.sw360.cvesearch.datasource.CveSearchApi;
import org.eclipse.sw360.cvesearch.datasource.CveSearchData;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class Heuristic {

    private final SearchLevels searchLevels;
    private final CveSearchApi cveSearchApi;
    private final int maxDepth;
    private Logger log = LogManager.getLogger(Heuristic.class);

    public Heuristic(SearchLevels searchLevels, CveSearchApi cveSearchApi) {
        this.searchLevels = searchLevels;
        this.cveSearchApi = cveSearchApi;
        this.maxDepth = 0;
    }

    public Heuristic(SearchLevels searchLevels, CveSearchApi cveSearchApi, int maxDepth) {
        this.searchLevels = searchLevels;
        this.cveSearchApi = cveSearchApi;
        this.maxDepth = maxDepth;
    }

    private record NeedleSearchResult(List<CveSearchData> results, boolean complete) {
    }

    public record SearchResult(List<CveSearchData> results, Set<String> completedNeedles, boolean complete) {
    }

    private NeedleSearchResult runForNeedleWithMeta(SearchLevels.NeedleWithMeta needleWithMeta) {
        try {
            List<CveSearchData> results = cveSearchApi.cvefor(needleWithMeta.needle).stream()
                    .map(cveSearchData -> cveSearchData
                            .setUsedNeedle(needleWithMeta.needle)
                            .setMatchedBy(needleWithMeta.description))
                    .collect(Collectors.toList());
            return new NeedleSearchResult(results, true);
        } catch (FileNotFoundException e) {
            log.debug("No CVEs found for search needle {}", needleWithMeta.needle);
            return new NeedleSearchResult(List.of(), true);
        } catch (IOException e) {
            log.error("IOException in search level for needle {}", needleWithMeta.needle, e);
            return new NeedleSearchResult(List.of(), false);
        }
    }

    public SearchResult runWithStatus(Release release) throws IOException {
        boolean complete = true;
        Set<String> completedNeedles = new HashSet<>();
        try (Stream<List<SearchLevels.NeedleWithMeta>> levels = searchLevels.apply(release)
                .limit(maxDepth == 0 ? Integer.MAX_VALUE : maxDepth)) {
            Iterator<List<SearchLevels.NeedleWithMeta>> levelIterator = levels.iterator();
            while (levelIterator.hasNext()) {
                List<CveSearchData> levelResults = new ArrayList<>();
                for (SearchLevels.NeedleWithMeta needle : levelIterator.next()) {
                    NeedleSearchResult needleResult = runForNeedleWithMeta(needle);
                    levelResults.addAll(needleResult.results());
                    if (needleResult.complete()) {
                        completedNeedles.add(needle.needle);
                    } else {
                        complete = false;
                    }
                }
                if (!levelResults.isEmpty()) {
                    return new SearchResult(levelResults, completedNeedles, complete);
                }
            }
        } catch (SearchLevels.UncheckedIOException e) {
            log.error("IOException while preparing CVE search levels for release {}", release.getId(), e);
            return new SearchResult(List.of(), completedNeedles, false);
        }
        return new SearchResult(List.of(), completedNeedles, complete);
    }

    public List<CveSearchData> run(Release release) throws IOException {
        return runWithStatus(release).results();
    }
}
