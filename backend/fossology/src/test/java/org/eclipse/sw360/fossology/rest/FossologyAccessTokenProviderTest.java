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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static org.mockito.ArgumentMatchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class FossologyAccessTokenProviderTest {
    private static final String TOKEN_URL = "https://login.microsoftonline.com/tenant/oauth2/v2.0/token";
    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
    private FossologyRestConfig config;
    private Clock clock;
    private MockRestServiceServer server;
    private FossologyAccessTokenProvider provider;

    @BeforeEach
    void setUp() {
        config = mock(FossologyRestConfig.class);
        clock = mock(Clock.class);
        when(clock.instant()).thenReturn(NOW);
        when(config.getOAuthCredentials()).thenReturn(
                new OAuthCredentials(TOKEN_URL, "application", "secret+&=", "api://application/.default"));
        RestTemplate template = new RestTemplate();
        server = MockRestServiceServer.bindTo(template).build();
        provider = new FossologyAccessTokenProvider(config, template, clock);
    }

    private void expectToken(String token, long lifetime) {
        server.expect(requestTo(TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(request -> assertNull(request.getHeaders().getFirst("Authorization")))
                .andExpect(content().string("grant_type=client_credentials&client_id=application&client_secret=secret%2B%26%3D&scope=api%3A%2F%2Fapplication%2F.default"))
                .andRespond(withSuccess("{\"access_token\":\"" + token +
                        "\",\"token_type\":\"Bearer\",\"expires_in\":" + lifetime + "}", MediaType.APPLICATION_JSON));
    }

    @Test
    void shouldReuseToken_whenNotNearExpiry() {
        expectToken("first", 3599);
        assertEquals("first", provider.getAccessToken());
        when(clock.instant()).thenReturn(NOW.plusSeconds(3538));
        assertEquals("first", provider.getAccessToken());
        server.verify();
    }

    @Test
    void shouldRenewToken_whenAtRefreshBoundary() {
        expectToken("first", 3599);
        expectToken("second", 3599);
        assertEquals("first", provider.getAccessToken());
        when(clock.instant()).thenReturn(NOW.plusSeconds(3539));
        assertEquals("second", provider.getAccessToken());
        server.verify();
    }

    @Test
    void shouldRenewShortLivedToken_whenHalfLifetimeElapsed() {
        expectToken("first", 10);
        expectToken("second", 10);
        assertEquals("first", provider.getAccessToken());
        when(clock.instant()).thenReturn(NOW.plusSeconds(5));
        assertEquals("second", provider.getAccessToken());
        server.verify();
    }

    @Test
    void shouldAcquireOnlyOnce_whenRequestsAreConcurrent() throws Exception {
        expectToken("shared", 3599);
        try (var executor = Executors.newFixedThreadPool(8)) {
            var requests = new ArrayList<Callable<String>>();
            for (int i = 0; i < 20; i++) {
                requests.add(provider::getAccessToken);
            }
            for (var result : executor.invokeAll(requests)) {
                assertEquals("shared", result.get());
            }
        }
        server.verify();
    }

    @Test
    void shouldAcquireNewToken_whenCredentialsChange() {
        expectToken("first", 3599);
        assertEquals("first", provider.getAccessToken());
        server.verify();
        when(config.getOAuthCredentials()).thenReturn(
                new OAuthCredentials(TOKEN_URL, "application", "secret+&=", "api://application/.default changed"));
        server.reset();
        server.expect(requestTo(TOKEN_URL)).andExpect(content().string(
                "grant_type=client_credentials&client_id=application&client_secret=secret%2B%26%3D&scope=api%3A%2F%2Fapplication%2F.default+changed"))
                .andRespond(withSuccess("{\"access_token\":\"second\",\"token_type\":\"Bearer\",\"expires_in\":3599}",
                        MediaType.APPLICATION_JSON));
        assertEquals("second", provider.getAccessToken());
        server.verify();
    }

    @Test
    void shouldReturnStaticToken_whenOAuthNotConfigured() {
        when(config.getOAuthCredentials()).thenReturn(null);
        when(config.getAccessToken()).thenReturn("legacy");
        assertEquals("legacy", provider.getAccessToken());
        server.verify();
    }

    @Test
    void shouldFailWithoutFallback_whenOAuthRequestFails() {
        server.expect(requestTo(TOKEN_URL)).andRespond(withStatus(HttpStatus.UNAUTHORIZED)
                .body("sensitive response"));
        when(config.getAccessToken()).thenReturn("legacy");
        RestClientException exception = assertThrows(RestClientException.class, provider::getAccessToken);
        assertTrue(exception.getMessage().contains("401"));
        assertFalse(exception.getMessage().contains("sensitive"));
        assertNull(exception.getCause());
        verify(config, never()).getAccessToken();
        server.verify();
    }

    @Test
    void shouldRedactForm_whenRequestBodyIsLogged() {
        RestTemplate template = mock(RestTemplate.class);
        when(template.postForObject(eq(TOKEN_URL), any(HttpEntity.class), eq(String.class)))
                .thenReturn("{\"access_token\":\"generated\",\"token_type\":\"Bearer\",\"expires_in\":3599}");
        FossologyAccessTokenProvider tokenProvider =
                new FossologyAccessTokenProvider(config, template, clock);
        assertEquals("generated", tokenProvider.getAccessToken());
        ArgumentCaptor<HttpEntity> request = ArgumentCaptor.forClass(HttpEntity.class);
        verify(template).postForObject(eq(TOKEN_URL), request.capture(), eq(String.class));
        assertFalse(request.getValue().getBody().toString().contains("secret+&="));
    }

    @Test
    void shouldRejectInvalidResponses_withoutCaching() {
        for (String response : new String[] {
                "not-json", "null", "{}", "{\"access_token\":\"\",\"token_type\":\"Bearer\",\"expires_in\":10}",
                "{\"access_token\":\"token\",\"token_type\":\"Basic\",\"expires_in\":10}",
                "{\"access_token\":\"token\",\"token_type\":\"Bearer\",\"expires_in\":0}",
                "{\"access_token\":\"token\",\"token_type\":\"Bearer\",\"expires_in\":-1}",
                "{\"access_token\":\"token\",\"token_type\":\"Bearer\",\"expires_in\":\"invalid\"}"}) {
            server.reset();
            server.expect(requestTo(TOKEN_URL)).andRespond(withSuccess(response, MediaType.APPLICATION_JSON));
            assertThrows(RestClientException.class, provider::getAccessToken);
            server.verify();
        }
    }

    @Test
    void shouldNotUseCachedToken_whenRenewalFails() {
        expectToken("first", 10);
        server.expect(requestTo(TOKEN_URL)).andRespond(withServerError());
        assertEquals("first", provider.getAccessToken());
        when(clock.instant()).thenReturn(NOW.plusSeconds(5));
        assertThrows(RestClientException.class, provider::getAccessToken);
        server.verify();
    }

    @Test
    void shouldFailWithoutFallback_whenOAuthConfigurationIsIncomplete() {
        when(config.getOAuthCredentials()).thenThrow(new IllegalStateException("missing scope"));
        assertThrows(RestClientException.class, provider::getAccessToken);
        verify(config, never()).getAccessToken();
        server.verify();
    }
}
