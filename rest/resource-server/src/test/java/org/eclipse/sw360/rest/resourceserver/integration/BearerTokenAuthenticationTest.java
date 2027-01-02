/*
 * Copyright SW360 Authors, 2027. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.rest.resourceserver.integration;

import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.rest.resourceserver.TestHelper;
import org.eclipse.sw360.rest.resourceserver.configuration.security.MockOAuth2Tokens;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

/**
 * Checks that the security setup of the tests accepts only valid OAuth2 bearer tokens.
 */
public class BearerTokenAuthenticationTest extends TestIntegrationBase {

    private static final String EMAIL = "token.owner@sw360.org";

    @Value("${local.server.port}")
    private int port;

    @BeforeEach
    public void before() {
        User user = new User(EMAIL, "sw360").setId("42");
        given(userServiceMock.getUserByEmailOrExternalId(EMAIL)).willReturn(user);
    }

    @Test
    public void should_resolve_user_from_bearer_token() {
        assertEquals(HttpStatus.OK, callProfile(TestHelper.generateAuthHeader(EMAIL)));
        verify(userServiceMock).getUserByEmailOrExternalId(EMAIL);
    }

    @Test
    public void should_reject_token_signed_with_unknown_key() {
        assertEquals(HttpStatus.UNAUTHORIZED,
                callProfile("Bearer " + MockOAuth2Tokens.accessTokenWithUnknownKeyFor(EMAIL)));
    }

    @Test
    public void should_reject_expired_token() {
        assertEquals(HttpStatus.UNAUTHORIZED,
                callProfile("Bearer " + MockOAuth2Tokens.expiredAccessTokenFor(EMAIL)));
    }

    @Test
    public void should_reject_username_and_password() {
        assertEquals(HttpStatus.UNAUTHORIZED, callProfile("Basic "
                + HttpHeaders.encodeBasicAuth("admin@sw360.org", "12345", StandardCharsets.UTF_8)));
    }

    private HttpStatusCode callProfile(String authorizationHeader) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.AUTHORIZATION, authorizationHeader);
        return new TestRestTemplate().exchange("http://localhost:" + port + "/api/users/profile",
                HttpMethod.GET, new HttpEntity<>(headers), String.class).getStatusCode();
    }
}
