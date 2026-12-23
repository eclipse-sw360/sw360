/*
 * Copyright (c) 2026 Vladyslav Livandovskyi. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License v. 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.rest.resourceserver.release;

import org.eclipse.sw360.rest.resourceserver.cache.CacheCondition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReleaseCacheConditionTest {

    private static final List<String> BOOLEAN_FILTER_PARAMS = List.of(
            "luceneSearch", "isNewClearingWithSourceAvailable", "recentReleasesWithoutClearing");

    private static final List<String> TRUTHY_BOOLEAN_VALUES = List.of(
            "true",
            "TRUE",
            "1",
            "yes",
            "on",
            " true ");

    private CacheCondition withoutDetailsCondition;
    private CacheCondition allDetailsCondition;

    @BeforeEach
    void setUp() {
        ReleaseCacheCondition config = new ReleaseCacheCondition();
        withoutDetailsCondition = config.releasesWithoutDetailsCacheCondition();
        allDetailsCondition = config.releasesAllDetailsCacheCondition();
    }

    @Test
    void withoutDetailsCondition_shouldBeCacheable_whenNoFiltersPresent() {
        MockHttpServletRequest request = releasesRequest();
        assertThat(withoutDetailsCondition.isCacheable(request)).isTrue();
    }

    @Test
    void allDetailsCondition_shouldBeCacheable_whenAllDetailsTrueAndNoFilters() {
        MockHttpServletRequest request = releasesRequest();
        request.setParameter("allDetails", "true");
        assertThat(allDetailsCondition.isCacheable(request)).isTrue();
    }

    @Test
    void withoutDetailsCondition_shouldBypass_whenBooleanFilterIsTruthy() {
        for (String param : BOOLEAN_FILTER_PARAMS) {
            for (String value : TRUTHY_BOOLEAN_VALUES) {
                MockHttpServletRequest request = releasesRequest();
                request.setParameter(param, value);
                assertThat(withoutDetailsCondition.isCacheable(request))
                        .as("%s=%s", param, value).isFalse();
            }
        }
    }

    @Test
    void allDetailsCondition_shouldBypass_whenBooleanFilterIsTruthy() {
        for (String param : BOOLEAN_FILTER_PARAMS) {
            for (String value : TRUTHY_BOOLEAN_VALUES) {
                MockHttpServletRequest request = releasesRequest();
                request.setParameter("allDetails", "true");
                request.setParameter(param, value);
                assertThat(allDetailsCondition.isCacheable(request))
                        .as("allDetails=true&%s=%s", param, value).isFalse();
            }
        }
    }

    @Test
    void withoutDetailsCondition_shouldBeCacheable_whenBooleanFiltersAreFalse() {
        MockHttpServletRequest request = releasesRequest();
        for (String param : BOOLEAN_FILTER_PARAMS) {
            request.setParameter(param, "false");
        }
        assertThat(withoutDetailsCondition.isCacheable(request)).isTrue();
    }

    @Test
    void allDetailsCondition_shouldBeCacheable_whenBooleanFiltersAreFalse() {
        MockHttpServletRequest request = releasesRequest();
        request.setParameter("allDetails", "true");
        for (String param : BOOLEAN_FILTER_PARAMS) {
            request.setParameter(param, "false");
        }
        assertThat(allDetailsCondition.isCacheable(request)).isTrue();
    }

    private static MockHttpServletRequest releasesRequest() {
        return new MockHttpServletRequest("GET", "/api/releases");
    }
}
