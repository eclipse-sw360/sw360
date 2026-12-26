/*
 * Copyright (c) 2026 RAJ ARYAN.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.schedule.timer;

import org.junit.jupiter.api.Test;

import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;

class ScheduleConstantsTest {
    @Test
    void zeroIntervalFallsBackWhileZeroOffsetIsValid() {
        Properties properties = new Properties();
        properties.setProperty("interval", "0");
        properties.setProperty("offset", "0");
        ConcurrentHashMap<String, Integer> values = new ConcurrentHashMap<>();
        String intervalService = "test-zero-interval";
        String offsetService = "test-zero-offset";
        try {
            ScheduleConstants.loadIntProperty(properties, intervalService, "interval", "86400", values, 1);
            ScheduleConstants.loadIntProperty(properties, offsetService, "offset", "3600", values, 0);
            assertThat(values).containsEntry(intervalService, 86400).containsEntry(offsetService, 0);
            assertThat(ScheduleConstants.invalidConfiguredServices).contains(intervalService).doesNotContain(offsetService);
        } finally {
            ScheduleConstants.invalidConfiguredServices.remove(intervalService);
            ScheduleConstants.invalidConfiguredServices.remove(offsetService);
        }
    }
}
