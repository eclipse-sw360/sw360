/*
 * Copyright Siemens AG, 2019. Part of the SW360 Portal Project.
 * Copyright Ritankar Saha<ritankar.saha786@gmail.com>, 2025. Part of the SW360 Portal Project.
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

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.eclipse.sw360.datahandler.thrift.SW360Exception;
import org.springframework.stereotype.Component;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.eclipse.sw360.datahandler.common.CommonUtils.isNotNullEmptyOrWhitespace;
import static org.eclipse.sw360.datahandler.common.CommonUtils.isNullEmptyOrWhitespace;

/**
 * Settings for the fossology rest connection (v2 API)
 */
@Component
public class FossologyRestConfig {

    private final Logger log = LogManager.getLogger(this.getClass());

    public static final String CONFIG_KEY_URL = "url";
    public static final String CONFIG_KEY_TOKEN = "token";
    public static final String CONFIG_KEY_TOKEN_URL = "tokenUrl";
    public static final String CONFIG_KEY_CLIENT_ID = "clientId";
    public static final String CONFIG_KEY_CLIENT_SECRET = "clientSecret";
    public static final String CONFIG_KEY_SCOPE = "scope";
    public static final String CONFIG_KEY_FOLDER_ID = "folderId";
    public static final String CONFIG_KEY_DOWNLOAD_TIMEOUT = "fossology.downloadTimeout";
    public static final String CONFIG_KEY_DOWNLOAD_TIMEOUT_UNIT = "fossology.downloadTimeoutUnit";

    // v2 API specific configuration keys
    public static final String CONFIG_KEY_DEFAULT_GROUP = "fossology.defaultGroup";

    private final ConfigContainerRepository repository;

    private ConfigContainer config;

    private boolean outdated;

    private static final String BASEURL_VERSION_SUFFIX = "/api/v2";

    public FossologyRestConfig(ConfigContainerRepository repository) throws SW360Exception {
        this.repository = repository;
        // eager loading (or initial insert)
        get();
    }

    /**
     * Get the v2 API base URL with proper path
     * @return Base URL with v2 API path
     */
    public String getV2BaseUrlWithSlash() {
        String baseUrl = getFirstValue(CONFIG_KEY_URL);

        if (baseUrl != null && !baseUrl.endsWith("/")) {
            baseUrl += "/";
        }

        if (baseUrl != null) {
            if (baseUrl.contains("/api/v1")) {
                throw new IllegalArgumentException("API v1 is no longer supported and deprecated. Please use /api/v2 instead.");
            }
            // If no version specified, add v2
            if (!baseUrl.contains("/api/v2/")) {
                if (!baseUrl.endsWith("/")) {
                    baseUrl += "/";
                }
                baseUrl += "api/v2/";
            }
        }
        return baseUrl;
    }

    public String getAccessToken() {
        return getFirstValue(CONFIG_KEY_TOKEN);
    }

    public OAuthCredentials getOAuthCredentials() {
        try {
            return getOAuthCredentials(get().getConfigKeyToValues());
        } catch (SW360Exception e) {
            throw new IllegalStateException("Unable to load FOSSology authentication configuration.", e);
        }
    }

    public boolean hasAuthenticationConfigured() {
        try {
            return getOAuthCredentials() != null ||
                    isNotNullEmptyOrWhitespace(getAccessToken());
        } catch (IllegalStateException e) {
            log.error("FOSSology authentication configuration is incomplete.");
            return false;
        }
    }

    public record OAuthCredentials(String tokenUrl, String clientId, String clientSecret, String scope) {
        @Override
        public String toString() {
            return "FOSSology OAuth credentials [redacted]";
        }
    }

    private static OAuthCredentials getOAuthCredentials(Map<String, Set<String>> values) {
        boolean oauthConfigured = Set.of(CONFIG_KEY_TOKEN_URL, CONFIG_KEY_CLIENT_ID, CONFIG_KEY_CLIENT_SECRET,
                CONFIG_KEY_SCOPE).stream().anyMatch(values::containsKey);
        if (!oauthConfigured) {
            return null;
        }
        String tokenUrl = requireValue(values, CONFIG_KEY_TOKEN_URL);
        URI uri;
        try {
            uri = new URI(tokenUrl);
        } catch (URISyntaxException e) {
            throw new IllegalStateException("FOSSology tokenUrl must be a valid HTTPS URL.");
        }
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null ||
                uri.getUserInfo() != null || uri.getFragment() != null || uri.getQuery() != null) {
            throw new IllegalStateException("FOSSology tokenUrl must be a valid HTTPS URL without credentials, query or fragment.");
        }
        return new OAuthCredentials(tokenUrl, requireValue(values, CONFIG_KEY_CLIENT_ID),
                requireValue(values, CONFIG_KEY_CLIENT_SECRET), requireValue(values, CONFIG_KEY_SCOPE));
    }

    private static String firstValue(Map<String, Set<String>> values, String key) {
        Set<String> entries = values.get(key);
        return entries == null ? null : entries.stream().findFirst().orElse(null);
    }

    private static String requireValue(Map<String, Set<String>> values, String key) {
        String value = firstValue(values, key);
        if (isNullEmptyOrWhitespace(value)) {
            throw new IllegalStateException("The new FOSSology REST configuration does not contain " + key + ".");
        }
        return value;
    }

    public String getFolderId() {
        return getFirstValue(CONFIG_KEY_FOLDER_ID);
    }

    public String getDownloadTimeout() {
        return getFirstValue(CONFIG_KEY_DOWNLOAD_TIMEOUT);
    }

    public String getDownloadTimeoutUnit() {
        return getFirstValue(CONFIG_KEY_DOWNLOAD_TIMEOUT_UNIT);
    }

    /**
     * Get default group name for operations
     */
    public String getDefaultGroup() {
        return getFirstValue(CONFIG_KEY_DEFAULT_GROUP);
    }

    private String getFirstValue(String key) {
        try {
            return get().getConfigKeyToValues().getOrDefault(key, new HashSet<>()).stream().findFirst().orElse(null);
        } catch (SW360Exception e) {
            log.error(e);
            return null;
        }
    }

    public synchronized ConfigContainer update(ConfigContainer newConfig) {
        if (!ConfigFor.FOSSOLOGY_REST.equals(newConfig.getConfigFor())) {
            throw new IllegalArgumentException(
                    "A ConfigContainer was given that is not meant to carry FOSSology REST configuration. It is for "
                            + newConfig.getConfigFor());
        }

        String url = requireValue(newConfig.getConfigKeyToValues(), CONFIG_KEY_URL);
        try {
            new URI(url).toURL();
        } catch (MalformedURLException | URISyntaxException | IllegalArgumentException e) {
            throw new IllegalStateException("The new FOSSology REST configuration does not contain a valid URL.");
        }

        if (getOAuthCredentials(newConfig.getConfigKeyToValues()) == null) {
            requireValue(newConfig.getConfigKeyToValues(), CONFIG_KEY_TOKEN);
        }

        String folderId = requireValue(newConfig.getConfigKeyToValues(), CONFIG_KEY_FOLDER_ID);
        try {
            Long.parseLong(folderId);
        } catch (NumberFormatException e) {
            throw new IllegalStateException("The new FOSSology REST configuration does not contain a valid folder id.");
        }

        // Validate v2 configuration options
        if (!url.contains(BASEURL_VERSION_SUFFIX)) {
            throw new IllegalStateException("Base URL for API must be 'v2'.");
        }

        String downloadTimeout = newConfig.getConfigKeyToValues().getOrDefault(CONFIG_KEY_DOWNLOAD_TIMEOUT, new HashSet<>()).stream()
                .findFirst().orElse("");
        try {
            if (!downloadTimeout.isEmpty()) {
                Long.parseLong(downloadTimeout);
            }
        } catch (NumberFormatException e) {
            throw new IllegalStateException(
                    "The new FOSSology REST configuration does not contain a valid download timeout.");
        }

        String downloadTimeoutUnit = newConfig.getConfigKeyToValues().getOrDefault(CONFIG_KEY_DOWNLOAD_TIMEOUT_UNIT, new HashSet<>()).stream()
                .findFirst().orElse("");
        try {
            if (!downloadTimeoutUnit.isEmpty()) {
                TimeUnit.valueOf(downloadTimeoutUnit.toUpperCase());
            }
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(
                    "The new FOSSology REST configuration does not contain a valid download timeout unit.");
        }

        ConfigContainer current;
        try {
            current = get();
        } catch (SW360Exception e) {
            log.error(e);
            throw new IllegalStateException("Unable to get container config.");
        }
        current.setConfigKeyToValues(newConfig.getConfigKeyToValues());

        repository.update(current);
        outdated = true;

        log.info("Successfully updated FOSSology configuration.");

        return current;
    }

    public synchronized ConfigContainer get() throws SW360Exception {
        if (config == null || outdated) {
            try {
                config = repository.getByConfigFor(ConfigFor.FOSSOLOGY_REST);
                outdated = false;
            } catch (IllegalStateException e) {
                ConfigContainer newConfig = new ConfigContainer(ConfigFor.FOSSOLOGY_REST, new HashMap<>());
                repository.add(newConfig);
            }
        }
        return config;
    }
}
