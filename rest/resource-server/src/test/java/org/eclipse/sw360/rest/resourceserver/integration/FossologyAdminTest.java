/*
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
 * Copyright Harsh Kumar, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.rest.resourceserver.integration;

import org.apache.thrift.TException;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.rest.resourceserver.TestHelper;
import org.eclipse.sw360.rest.resourceserver.admin.fossology.Sw360FossologyAdminServices;
import org.eclipse.sw360.rest.resourceserver.core.BadRequestClientException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.io.IOException;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doThrow;

class FossologyAdminTest extends TestIntegrationBase {

    @LocalServerPort
    private int port;

    @MockitoBean
    private Sw360FossologyAdminServices fossologyAdminServices;

    @BeforeEach
    void before() {
        User user = TestHelper.getTestUser();
        given(this.userServiceMock.getUserByEmailOrExternalId("admin@sw360.org")).willReturn(user);
    }

    @Test
    void shouldReturnConfigData_whenAdminRequestsConfigData() throws IOException, TException {
        given(fossologyAdminServices.getConfig(any())).willReturn(Map.of(
                "url", "https://fossology.example/repo/api/v2/",
                "folderId", "2",
                "isTokenSet", true
        ));

        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/fossology/configData",
                HttpMethod.GET,
                new HttpEntity<>(null, headers),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("isTokenSet", "true");
    }

    @Test
    void shouldReturnForbidden_whenGetConfigThrowsAccessDenied() throws IOException, TException {
        given(fossologyAdminServices.getConfig(any()))
                .willThrow(new AccessDeniedException("User is not an admin"));

        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/fossology/configData",
                HttpMethod.GET,
                new HttpEntity<>(null, headers),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void shouldReturnBadRequest_whenSaveConfigReceivesInvalidInput() throws IOException, TException {
        doThrow(new BadRequestClientException("Missing required FOSSology configuration parameters"))
                .when(fossologyAdminServices).saveConfig(any(), any(), any(), any(), any(), any());

        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/fossology/saveConfig",
                HttpMethod.POST,
                new HttpEntity<>(Map.of("url", ""), headers),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void shouldReturnInternalServerError_whenSaveConfigThrowsSW360Exception() throws IOException, TException {
        doThrow(new org.eclipse.sw360.datahandler.thrift.SW360Exception("Backend failure"))
                .when(fossologyAdminServices).saveConfig(any(), any(), any(), any(), any(), any());

        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/fossology/saveConfig",
                HttpMethod.POST,
                new HttpEntity<>(Map.of("url", "http://test", "folderId", "1", "token", "t"), headers),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Test
    void shouldReturnOk_whenServerConnectionSucceeds() throws IOException, TException {
        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/fossology/reServerConnection",
                HttpMethod.GET,
                new HttpEntity<>(null, headers),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void shouldReturnForbidden_whenServerConnectionThrowsAccessDenied() throws IOException, TException {
        doThrow(new AccessDeniedException("User is not admin"))
                .when(fossologyAdminServices).serverConnection(any());

        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/fossology/reServerConnection",
                HttpMethod.GET,
                new HttpEntity<>(null, headers),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
