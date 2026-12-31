/*
 * Copyright Rudransh Mishra, 2026.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.http;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class NativeMultipartTest {

    @Test
    void sendsJsonAndBinaryFilePartsOverHttp(@TempDir Path folder) throws Exception {
        byte[] fileContents = {0, 1, (byte) 0xff};
        Path file = Files.write(folder.resolve("sample.bin"), fileContents);
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/upload", exchange -> {
            try (exchange) {
                byte[] requestBody = exchange.getRequestBody().readAllBytes();
                String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
                if (contentType != null) {
                    exchange.getResponseHeaders().set("Content-Type", contentType);
                }
                exchange.sendResponseHeaders(200, requestBody.length);
                exchange.getResponseBody().write(requestBody);
            }
        });
        server.start();

        try (HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            NewRequestBuilderImpl builder = new NewRequestBuilderImpl(new ObjectMapper());
            builder.uri("http://127.0.0.1:" + server.getAddress().getPort() + "/upload")
                    .method(RequestBuilder.Method.POST)
                    .header("Content-Type", "application/json")
                    .multiPart("metadata", part -> part.json(Map.of("name", "sample")))
                    .multiPart("file", part -> part.file(file, "application/octet-stream"));

            HttpResponse<byte[]> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray());

            assertThat(response.statusCode()).isEqualTo(200);
            String contentType = response.headers().firstValue("Content-Type").orElseThrow();
            String prefix = "multipart/form-data; boundary=";
            assertThat(contentType).startsWith(prefix);
            String boundary = contentType.substring(prefix.length());
            assertThat(boundary).isNotBlank();
            assertThat(new String(response.body(), ISO_8859_1)).isEqualTo(
                    "--" + boundary + "\r\n"
                    + "Content-Disposition: form-data; name=\"metadata\"\r\n"
                    + "Content-Type: application/json\r\n\r\n"
                    + "{\"name\":\"sample\"}\r\n"
                    + "--" + boundary + "\r\n"
                    + "Content-Disposition: form-data; name=\"file\"; filename=\"sample.bin\"\r\n"
                    + "Content-Type: application/octet-stream\r\n\r\n"
                    + new String(fileContents, ISO_8859_1) + "\r\n"
                    + "--" + boundary + "--\r\n");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsNormalBodyAfterMultipartPart() {
        NewRequestBuilderImpl builder = new NewRequestBuilderImpl(new ObjectMapper());
        builder.multiPart("field", part -> part.string("part", "text/plain"));

        assertThatIllegalStateException().isThrownBy(() -> builder.body(part -> part.string("body", "text/plain")));
    }

    @Test
    void rejectsMultipartPartAfterNormalBody() {
        NewRequestBuilderImpl builder = new NewRequestBuilderImpl(new ObjectMapper());
        builder.body(part -> part.string("body", "text/plain"));

        assertThatIllegalStateException().isThrownBy(() -> builder.multiPart("field", part -> part.string("part", "text/plain")));
    }
}
