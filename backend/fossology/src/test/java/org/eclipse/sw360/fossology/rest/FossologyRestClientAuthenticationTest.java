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

import org.eclipse.sw360.fossology.config.FossologyConfig;
import org.eclipse.sw360.fossology.config.FossologyRestConfig;
import org.eclipse.sw360.fossology.config.FossologyRestConfig.OAuthCredentials;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.io.ByteArrayInputStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class FossologyRestClientAuthenticationTest {
    private FossologyRestConfig config;
    private FossologyRestClient client;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        config = mock(FossologyRestConfig.class);
        when(config.getV2BaseUrlWithSlash()).thenReturn("https://fossology.example/repo/api/v2/");
        when(config.getFolderId()).thenReturn("1");
        when(config.hasAuthenticationConfigured()).thenReturn(true);
        when(config.getOAuthCredentials()).thenReturn(
                new OAuthCredentials("https://identity.example/token", "application", "secret", "api://application/.default"));
        RestTemplate template = new RestTemplate();
        client = new FossologyRestClient(new FossologyConfig().objectMapper(), config, template);
        server = MockRestServiceServer.bindTo(template).build();
    }

    @Test
    void shouldUseOAuthToken_forGetAndMultipartPostRequests() {
        server.expect(requestTo("https://identity.example/token"))
                .andRespond(withSuccess("{\"access_token\":\"generated\",\"token_type\":\"Bearer\",\"expires_in\":3599}",
                        MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://fossology.example/repo/api/v2/info"))
                .andExpect(header("Authorization", "Bearer generated"))
                .andRespond(withSuccess("{\"version\":\"2.0\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://fossology.example/repo/api/v2/folders/1"))
                .andExpect(header("Authorization", "Bearer generated"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://fossology.example/repo/api/v2/uploads"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer generated"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.MULTIPART_FORM_DATA))
                .andRespond(withSuccess("{\"message\":\"1\"}", MediaType.APPLICATION_JSON));

        assertTrue(client.checkConnection());
        assertEquals(1, client.uploadFileAndScan("source.txt", new ByteArrayInputStream(new byte[] {1}),
                "description").getUploadId());
        verify(config, never()).getAccessToken();
        server.verify();
    }

    @Test
    void shouldReportConnectionFailure_whenTokenEndpointFails() {
        server.expect(requestTo("https://identity.example/token")).andRespond(withServerError());
        assertFalse(client.checkConnection());
        server.verify();
    }

    @Test
    void shouldKeepStaticBearerAuthentication_whenOAuthNotConfigured() {
        when(config.getOAuthCredentials()).thenReturn(null);
        when(config.getAccessToken()).thenReturn("legacy");
        server.expect(requestTo("https://fossology.example/repo/api/v2/info"))
                .andExpect(header("Authorization", "Bearer legacy"))
                .andRespond(withSuccess("{\"version\":\"2.0\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://fossology.example/repo/api/v2/folders/1"))
                .andExpect(header("Authorization", "Bearer legacy"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        assertTrue(client.checkConnection());
        server.verify();
    }
}
