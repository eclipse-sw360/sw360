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
package org.eclipse.sw360.datahandler.couchdb;

import com.sun.net.httpserver.HttpServer;
import org.eclipse.sw360.datahandler.common.CommonUtils;
import org.eclipse.sw360.datahandler.common.Duration;
import org.eclipse.sw360.datahandler.thrift.attachments.AttachmentContent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AttachmentContentDownloaderValidationTest {

    private final AttachmentContentDownloader downloader = new AttachmentContentDownloader();
    private final Duration shortTimeout = Duration.durationOf(2, TimeUnit.SECONDS);

    @Test
    void isValidUrl_rejectsFileAndJarSchemesEvenWithHost() {
        assertFalse(CommonUtils.isValidUrl("file:///etc/passwd"));
        assertFalse(CommonUtils.isValidUrl("file://localhost/etc/passwd"));
        assertFalse(CommonUtils.isValidUrl("file://127.0.0.1/etc/passwd"));
        assertFalse(CommonUtils.isValidUrl("jar:file:///tmp/test.jar!/entry.txt"));
        assertFalse(CommonUtils.isValidUrl("jar:http://example.com/test.jar!/entry.txt"));

        assertTrue(CommonUtils.isValidUrl("https://example.org/attachment.tar.gz"));
        assertTrue(CommonUtils.isValidUrl("HTTP://example.org/attachment.tar.gz"));
        assertTrue(CommonUtils.isValidUrl("ftp://example.org/archive.zip"));
    }

    @Test
    void download_rejectsFileSchemeUrl(@TempDir Path tempDir) throws IOException {
        Path secretFile = tempDir.resolve("secret.txt");
        Files.writeString(secretFile, "sensitive-data", StandardCharsets.UTF_8);

        AttachmentContent localFileContent = new AttachmentContent().setRemoteUrl(secretFile.toUri().toString());
        assertThrows(IOException.class, () -> downloader.download(localFileContent, shortTimeout));

        AttachmentContent hostFileContent =
                new AttachmentContent().setRemoteUrl("file://localhost" + secretFile.toAbsolutePath());
        assertThrows(IOException.class, () -> downloader.download(hostFileContent, shortTimeout));
    }

    @Test
    void download_rejectsNullOrBlankUrl() {
        assertThrows(IOException.class, () -> downloader.download(null, shortTimeout));
        assertThrows(IOException.class, () -> downloader.download(new AttachmentContent(), shortTimeout));
        assertThrows(IOException.class,
                () -> downloader.download(new AttachmentContent().setRemoteUrl("   "), shortTimeout));
    }

    @Test
    void download_validHttpUrlAndLargeTimeoutClampsCleanly() throws Exception {
        byte[] payload = "remote-attachment-bytes".getBytes(StandardCharsets.UTF_8);
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/bom.spdx", exchange -> {
            exchange.sendResponseHeaders(200, payload.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(payload);
            }
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/bom.spdx";
            AttachmentContent content = new AttachmentContent().setRemoteUrl(url);
            Duration overflowingTimeout = Duration.durationOf(30, TimeUnit.DAYS);

            try (InputStream stream = downloader.download(content, overflowingTimeout)) {
                assertEquals("remote-attachment-bytes", new String(stream.readAllBytes(), StandardCharsets.UTF_8));
            }
        } finally {
            server.stop(0);
        }
    }
}
