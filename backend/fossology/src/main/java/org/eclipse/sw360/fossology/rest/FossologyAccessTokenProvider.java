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
package org.eclipse.sw360.fossology.rest;

import org.eclipse.sw360.fossology.config.FossologyRestConfig;
import org.eclipse.sw360.fossology.config.FossologyRestConfig.OAuthCredentials;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import static org.eclipse.sw360.datahandler.common.CommonUtils.isNullEmptyOrWhitespace;

/**
 * Obtains and caches client-credentials tokens; never persists generated tokens.
 */
public class FossologyAccessTokenProvider {
    private static final ObjectMapper OBJECT_MAPPER = JsonMapper.builder().build();

    private final FossologyRestConfig config;
    private final RestTemplate restTemplate;
    private final Clock clock;
    private OAuthCredentials cachedCredentials;
    private String accessToken;
    private Instant refreshAt = Instant.MIN;

    public FossologyAccessTokenProvider(FossologyRestConfig config, RestTemplate restTemplate) {
        this(config, restTemplate, Clock.systemUTC());
    }

    FossologyAccessTokenProvider(FossologyRestConfig config, RestTemplate restTemplate, Clock clock) {
        this.config = config;
        this.restTemplate = restTemplate;
        this.clock = clock;
    }

    public synchronized String getAccessToken() {
        OAuthCredentials credentials;
        try {
            credentials = config.getOAuthCredentials();
        } catch (IllegalStateException e) {
            throw new RestClientException("Invalid FOSSology OAuth configuration.");
        }
        if (credentials == null) {
            cachedCredentials = null;
            accessToken = null;
            String token = config.getAccessToken();
            if (isNullEmptyOrWhitespace(token)) {
                throw new RestClientException("FOSSology authentication is not configured.");
            }
            return token;
        }
        if (credentials.equals(cachedCredentials) && clock.instant().isBefore(refreshAt)) {
            return accessToken;
        }
        cachedCredentials = null;
        accessToken = null;
        Instant requestedAt = clock.instant();
        MultiValueMap<String, String> form = new SensitiveForm();
        form.add("grant_type", "client_credentials");
        form.add("client_id", credentials.clientId());
        form.add("client_secret", credentials.clientSecret());
        form.add("scope", credentials.scope());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        try {
            String response = restTemplate.postForObject(credentials.tokenUrl(), new HttpEntity<>(form, headers),
                    String.class);
            JsonNode json = response == null ? null : OBJECT_MAPPER.readTree(response);
            if (json == null || !json.path("access_token").isString() ||
                    isNullEmptyOrWhitespace(json.path("access_token").asString()) ||
                    !json.path("token_type").isString() ||
                    !"Bearer".equalsIgnoreCase(json.path("token_type").asString()) ||
                    !json.path("expires_in").canConvertToLong() || json.path("expires_in").asLong() <= 0) {
                throw new RestClientException("Invalid FOSSology OAuth token response.");
            }
            long expiresIn = json.path("expires_in").asLong();
            // Renew before expiry, including for tokens with lifetimes shorter than one minute.
            Instant nextRefresh = requestedAt.plusSeconds(expiresIn - Math.min(60, expiresIn / 2));
            if (!clock.instant().isBefore(nextRefresh)) {
                throw new RestClientException("FOSSology OAuth token expired while being acquired.");
            }
            accessToken = json.path("access_token").asString();
            refreshAt = nextRefresh;
            cachedCredentials = credentials;
            return accessToken;
        } catch (HttpStatusCodeException e) {
            throw new RestClientException("FOSSology OAuth token endpoint returned HTTP " + e.getStatusCode().value() + ".");
        } catch (RestClientException | JacksonException | java.time.DateTimeException | ArithmeticException e) {
            throw new RestClientException("Unable to obtain a FOSSology OAuth access token.");
        }
    }

    private static final class SensitiveForm extends LinkedMultiValueMap<String, String> {
        @Override
        public String toString() {
            // RestTemplate logs the request body's toString() at DEBUG level.
            return "[redacted FOSSology OAuth request]";
        }
    }
}
