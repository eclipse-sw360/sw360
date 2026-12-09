/*
 * Copyright Siemens AG, 2026.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.fossology.config;

import org.eclipse.sw360.datahandler.db.ConfigContainerRepository;
import org.eclipse.sw360.datahandler.thrift.ConfigContainer;
import org.eclipse.sw360.datahandler.thrift.ConfigFor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FossologyRestConfigTest {
    private ConfigContainerRepository repository;
    private FossologyRestConfig config;

    @BeforeEach
    void setUp() throws Exception {
        repository = mock(ConfigContainerRepository.class);
        when(repository.getByConfigFor(ConfigFor.FOSSOLOGY_REST))
                .thenReturn(new ConfigContainer(ConfigFor.FOSSOLOGY_REST, new HashMap<>()));
        config = new FossologyRestConfig(repository);
    }

    private Map<String, Set<String>> oauthValues() {
        return new HashMap<>(Map.of(
                "url", Set.of("https://fossology.example/repo/api/v2/"), "folderId", Set.of("1"),
                "tokenUrl", Set.of("https://login.microsoftonline.com/tenant/oauth2/v2.0/token"),
                "clientId", Set.of("application"), "clientSecret", Set.of("test-secret"),
                "scope", Set.of("api://application/.default")));
    }

    @Test
    void shouldSaveOAuthConfiguration_withoutStaticToken() {
        config.update(new ConfigContainer(ConfigFor.FOSSOLOGY_REST, oauthValues()));
        verify(repository).update(any(ConfigContainer.class));
    }

    @Test
    void shouldRejectIncompleteOAuth_evenWithStaticToken() {
        for (String key : Set.of("tokenUrl", "clientId", "clientSecret", "scope")) {
            Map<String, Set<String>> values = oauthValues();
            values.remove(key);
            values.put("token", Set.of("legacy"));
            assertThrows(IllegalStateException.class,
                    () -> config.update(new ConfigContainer(ConfigFor.FOSSOLOGY_REST, values)));
        }
        verify(repository, never()).update(any(ConfigContainer.class));
    }

    @Test
    void shouldRejectUnsafeTokenUrls() {
        for (String url : Set.of("http://identity.example/token", "https://user:secret@identity.example/token",
                "https://identity.example/token#fragment", "https://identity.example/token?secret=value", "not a URL")) {
            Map<String, Set<String>> values = oauthValues();
            values.put("tokenUrl", Set.of(url));
            assertThrows(IllegalStateException.class,
                    () -> config.update(new ConfigContainer(ConfigFor.FOSSOLOGY_REST, values)));
        }
        verify(repository, never()).update(any(ConfigContainer.class));
    }

    @Test
    void shouldPreserveLegacyConfiguration() {
        Map<String, Set<String>> values = new HashMap<>(Map.of(
                "url", Set.of("https://fossology.example/repo/api/v2/"), "folderId", Set.of("1"),
                "token", Set.of("legacy")));
        config.update(new ConfigContainer(ConfigFor.FOSSOLOGY_REST, values));
        verify(repository).update(any(ConfigContainer.class));
    }

    @Test
    void shouldRejectMissingAuthentication() {
        Map<String, Set<String>> values = oauthValues();
        Set.of("tokenUrl", "clientId", "clientSecret", "scope").forEach(values::remove);
        assertThrows(IllegalStateException.class,
                () -> config.update(new ConfigContainer(ConfigFor.FOSSOLOGY_REST, values)));
    }

    @Test
    void shouldRejectBlankOAuthFields_evenWithStaticToken() {
        Map<String, Set<String>> values = oauthValues();
        Set.of("tokenUrl", "clientId", "clientSecret", "scope").forEach(key -> values.put(key, Set.of("")));
        values.put("token", Set.of("legacy"));
        assertThrows(IllegalStateException.class,
                () -> config.update(new ConfigContainer(ConfigFor.FOSSOLOGY_REST, values)));
    }
}
