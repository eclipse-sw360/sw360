/*
 * Copyright Siemens Healthineers AG, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.rest.resourceserver.configuration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SW360UiConfigurationEventServiceTest {
    @Test
    void shouldBroadcastChangesAndHeartbeats_whenClientsSubscribe() throws Exception {
        SW360UiConfigurationEventService service = new SW360UiConfigurationEventService();
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new EventsEndpoint(service)).build();
        service.publishConfigurationChange();

        MvcResult first = mvc.perform(get("/events"))
                .andExpect(status().isOk())
                .andExpect(request().asyncStarted())
                .andReturn();
        MvcResult second = mvc.perform(get("/events"))
                .andExpect(status().isOk())
                .andExpect(request().asyncStarted())
                .andReturn();

        assertThat(first.getResponse().getContentAsString())
                .contains("event:connected")
                .doesNotContain("event:ui-config-changed");
        service.publishConfigurationChange();
        service.sendHeartbeats();

        assertThat(first.getResponse().getContentAsString())
                .contains("event:ui-config-changed", ":keep-alive");
        assertThat(second.getResponse().getContentAsString())
                .contains("event:connected", "event:ui-config-changed", ":keep-alive");
    }

    @RestController
    static class EventsEndpoint {
        private final SW360UiConfigurationEventService service;

        EventsEndpoint(SW360UiConfigurationEventService service) {
            this.service = service;
        }

        @GetMapping(value = "/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
        SseEmitter subscribe() {
            return service.subscribe();
        }
    }
}
