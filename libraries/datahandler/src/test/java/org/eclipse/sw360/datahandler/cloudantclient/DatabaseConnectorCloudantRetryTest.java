/*
 * Copyright Parth Salunke, 2026.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.datahandler.cloudantclient;

import com.ibm.cloud.sdk.core.service.exception.ConflictException;
import com.ibm.cloud.sdk.core.service.exception.TooManyRequestsException;
import okhttp3.MediaType;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseConnectorCloudantRetryTest {

    private static Response dummyResponse(int code) {
        return new Response.Builder()
                .request(new Request.Builder().url("http://localhost/").build())
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("status-" + code)
                .body(ResponseBody.create("{}", MediaType.get("application/json")))
                .build();
    }

    @Test
    void executeWithBackoffRetry_succeedsOnRetryAfterTooManyRequests() {
        AtomicInteger calls = new AtomicInteger();
        String result = DatabaseConnectorCloudant.executeWithBackoffRetry(
                () -> {
                    calls.incrementAndGet();
                    throw new TooManyRequestsException(dummyResponse(429));
                },
                () -> {
                    calls.incrementAndGet();
                    return "ok";
                });

        assertEquals("ok", result);
        assertEquals(2, calls.get());
    }

    @Test
    void executeWithBackoffRetry_restoresInterruptFlagWhenSleepIsInterrupted() {
        Thread.currentThread().interrupt();
        try {
            assertThrows(ConflictException.class, () -> DatabaseConnectorCloudant.executeWithBackoffRetry(
                    () -> {
                        throw new ConflictException(dummyResponse(409));
                    },
                    () -> "unreachable"));
            assertTrue(Thread.currentThread().isInterrupted(),
                    "Expected thread interrupt flag to be restored after InterruptedException");
        } finally {
            Thread.interrupted();
        }
    }
}
