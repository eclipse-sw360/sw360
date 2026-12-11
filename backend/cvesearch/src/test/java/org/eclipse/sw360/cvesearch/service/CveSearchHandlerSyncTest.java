/*
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.cvesearch.service;

import org.eclipse.sw360.cvesearch.datasource.CveSearchWrapper;
import org.eclipse.sw360.cvesearch.datasource.heuristics.Heuristic;
import org.eclipse.sw360.cvesearch.datasink.VulnerabilityConnector;
import org.eclipse.sw360.datahandler.thrift.RequestStatus;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CveSearchHandlerSyncTest {

    @Test
    void shouldReconcileRelationsAfterCompleteSuccessfulSearch() {
        VulnerabilityConnector connector = mock(VulnerabilityConnector.class);
        CveSearchWrapper wrapper = mock(CveSearchWrapper.class);
        Release release = new Release().setId("release-1");
        when(connector.getRelease("release-1")).thenReturn(Optional.of(release));
        when(wrapper.searchForReleaseWithStatus(release))
                .thenReturn(Optional.of(new Heuristic.SearchResult(List.of(), Set.of("cpe-needle"), true)));
        when(connector.reconcileReleaseVulnerabilityRelations("release-1", Set.of(), Set.of("cpe-needle")))
                .thenReturn(RequestStatus.SUCCESS);
        CveSearchHandler handler = new CveSearchHandler(connector, wrapper);

        RequestStatus status = handler.updateForRelease("release-1").getRequestStatus();

        assertEquals(RequestStatus.SUCCESS, status);
        verify(connector).reconcileReleaseVulnerabilityRelations("release-1", Set.of(), Set.of("cpe-needle"));
    }

    @Test
    void shouldNotReconcileAfterIncompleteSearch() {
        VulnerabilityConnector connector = mock(VulnerabilityConnector.class);
        CveSearchWrapper wrapper = mock(CveSearchWrapper.class);
        Release release = new Release().setId("release-1");
        when(connector.getRelease("release-1")).thenReturn(Optional.of(release));
        when(wrapper.searchForReleaseWithStatus(release))
                .thenReturn(Optional.of(new Heuristic.SearchResult(List.of(), Set.of("cpe-completed"), false)));
        CveSearchHandler handler = new CveSearchHandler(connector, wrapper);

        RequestStatus status = handler.updateForRelease("release-1").getRequestStatus();

        assertEquals(RequestStatus.FAILURE, status);
        verify(connector, never()).reconcileReleaseVulnerabilityRelations(anyString(), anySet(), anySet());
    }
}
