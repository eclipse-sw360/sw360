/*
 * Copyright Siemens Healthineers GmBH, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.common.utils;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * Tests for {@link RepositoryURL} that cover hosts written with capital letters and hosts that have no
 * configured url format.
 */
class RepositoryURLTest {

    @BeforeEach
    void setUp() throws Exception {
        setKnownVcsHosts(Map.of("github.com", "https://github.com/%s/%s"));
    }

    @Test
    void sanitizesUrlWithLowercaseHost() {
        assertEquals("https://github.com", RepositoryURL.sanitizeVCSByHost("https://github.com/eclipse/sw360", "github.com"));
    }

    @Test
    void sanitizesUrlWhoseHostIsCapitalized() {
        assertDoesNotThrow(() -> RepositoryURL.sanitizeVCSByHost("https://GitHub.com/eclipse/sw360", "github.com"));
        assertEquals("https://github.com", RepositoryURL.sanitizeVCSByHost("https://GitHub.com/eclipse/sw360", "github.com"));
    }

    @Test
    void sanitizesUrlWhoseHostIsUppercase() {
        assertEquals("https://github.com", RepositoryURL.sanitizeVCS("https://GITHUB.COM/eclipse/sw360"));
    }

    @Test
    void returnsUrlUnchangedWhenHostIsAbsent() {
        assertEquals("https://gitlab.com/eclipse/sw360",
                RepositoryURL.sanitizeVCSByHost("https://gitlab.com/eclipse/sw360", "github.com"));
    }

    @Test
    void returnsUrlUnchangedWhenHostHasNoConfiguredFormat() throws Exception {
        setKnownVcsHosts(new HashMap<>());

        assertEquals("https://github.com/eclipse/sw360",
                RepositoryURL.sanitizeVCSByHost("https://github.com/eclipse/sw360", "github.com"));
    }

    private static void setKnownVcsHosts(Map<String, String> hosts) throws Exception {
        Field field = RepositoryURL.class.getDeclaredField("KNOWN_VCS_HOSTS");
        field.setAccessible(true);
        field.set(null, hosts);
    }
}
