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
package org.eclipse.sw360.rest.resourceserver.admin.fossology;

import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.rest.resourceserver.core.RestControllerHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class FossologyAdminControllerTest {
    private MockMvc mvc;
    private Sw360FossologyAdminServices service;
    private User user;

    @BeforeEach
    void setUp() {
        service = mock(Sw360FossologyAdminServices.class);
        RestControllerHelper helper = mock(RestControllerHelper.class);
        user = new User();
        when(helper.getSw360UserFromAuthentication()).thenReturn(user);
        mvc = MockMvcBuilders.standaloneSetup(new FossologyAdminController(helper, service)).build();
    }

    @Test
    void shouldForwardOAuthConfiguration_withoutRequiringStaticToken() throws Exception {
        Map<String, String> request = Map.of(
                "url", "https://fossology.example/repo/api/v2/", "folderId", "1",
                "tokenUrl", "https://identity.example/token", "clientId", "application",
                "clientSecret", "test-secret", "scope", "api://application/.default");
        mvc.perform(post("/fossology/saveConfig").contentType(MediaType.APPLICATION_JSON)
                .content(JsonMapper.builder().build().writeValueAsString(request))).andExpect(status().isOk());
        verify(service).saveConfig(user, request);
    }

    @Test
    void shouldReturnCredentialPresence_withoutSecretValues() throws Exception {
        when(service.getConfig(user)).thenReturn(Map.of("isTokenSet", false, "isClientSecretSet", true));
        mvc.perform(get("/fossology/configData")).andExpect(status().isOk())
                .andExpect(jsonPath("$.isClientSecretSet").value(true))
                .andExpect(jsonPath("$.token").doesNotExist())
                .andExpect(jsonPath("$.clientSecret").doesNotExist());
    }

    @Test
    void shouldCheckConnection() throws Exception {
        mvc.perform(get("/fossology/reServerConnection")).andExpect(status().isOk());
        verify(service).serverConnection(user);
    }
}
