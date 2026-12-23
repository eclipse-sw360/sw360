/*
 * Copyright SW360 Contributors, 2026.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.schedule.timer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;

class ScheduleConstantsTest {

    private static final String TEST_SERVICE = "testService";
    private ConcurrentHashMap<String, Integer> targetMap;

    @BeforeEach
    void setUp() {
        targetMap = new ConcurrentHashMap<>();
        ScheduleConstants.invalidConfiguredServices.remove(TEST_SERVICE);
    }

    @AfterEach
    void tearDown() {
        ScheduleConstants.invalidConfiguredServices.remove(TEST_SERVICE);
    }

    @Test
    void loadIntProperty_rejectsZeroIntervalAndUsesDefault() {
        Properties props = new Properties();
        props.setProperty("schedule.test.interval.seconds", "0");

        ScheduleConstants.loadIntProperty(
                props, TEST_SERVICE, "schedule.test.interval.seconds", "3600", targetMap, 1);

        assertThat(targetMap.get(TEST_SERVICE)).isEqualTo(3600);
        assertThat(ScheduleConstants.invalidConfiguredServices).contains(TEST_SERVICE);
    }

    @Test
    void loadIntProperty_allowsZeroOffset() {
        Properties props = new Properties();
        props.setProperty("schedule.test.firstOffset.seconds", "0");

        ScheduleConstants.loadIntProperty(
                props, TEST_SERVICE, "schedule.test.firstOffset.seconds", "3600", targetMap, 0);

        assertThat(targetMap.get(TEST_SERVICE)).isEqualTo(0);
        assertThat(ScheduleConstants.invalidConfiguredServices).doesNotContain(TEST_SERVICE);
    }

    @Test
    void loadIntProperty_rejectsNegativeValueAndUsesDefault() {
        Properties props = new Properties();
        props.setProperty("schedule.test.firstOffset.seconds", "-10");

        ScheduleConstants.loadIntProperty(
                props, TEST_SERVICE, "schedule.test.firstOffset.seconds", "3600", targetMap, 0);

        assertThat(targetMap.get(TEST_SERVICE)).isEqualTo(3600);
        assertThat(ScheduleConstants.invalidConfiguredServices).contains(TEST_SERVICE);
    }
}
