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
package org.eclipse.sw360.spdx;

import org.eclipse.sw360.datahandler.thrift.RequestStatus;
import org.eclipse.sw360.datahandler.thrift.RequestSummary;
import org.eclipse.sw360.datahandler.thrift.attachments.AttachmentContent;
import org.eclipse.sw360.datahandler.thrift.components.Component;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.eclipse.sw360.datahandler.thrift.projects.Project;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;

class SpdxBOMImporterCleanupTest {

    private SpdxBOMImporterSink spdxBOMImporterSink;
    private User user;
    private SpdxBOMImporter spdxBOMImporter;

    @BeforeEach
    void setUp() throws Exception {
        spdxBOMImporterSink = mock(SpdxBOMImporterSink.class);
        user = mock(User.class);
        spdxBOMImporter = new SpdxBOMImporter(spdxBOMImporterSink);
        lenient().when(spdxBOMImporterSink.addProject(any(Project.class))).then(i -> {
            Project project = i.getArgument(0);
            return new SpdxBOMImporterSink.Response(project.getName() + "-" + project.getVersion());
        });
        lenient().when(spdxBOMImporterSink.addRelease(any(Release.class))).then(i -> {
            Release release = i.getArgument(0);
            return new SpdxBOMImporterSink.Response(release.getName() + "-" + release.getVersion());
        });
        lenient().when(spdxBOMImporterSink.addComponent(any(Component.class))).then(i -> {
            Component component = i.getArgument(0);
            return new SpdxBOMImporterSink.Response(component.getName());
        });
        lenient().when(spdxBOMImporterSink.searchComponent(anyString())).thenReturn(new Component());
        lenient().when(spdxBOMImporterSink.searchRelease(anyString())).thenReturn(new Release());
    }

    @Test
    void importSpdxBOMAsRelease_validRdf_deletesTempFileAfterImport() throws Exception {
        String prefix = "sw360-bom-ok-" + UUID.randomUUID();
        AttachmentContent attachmentContent = new AttachmentContent()
                .setId(prefix)
                .setFilename("bom.spdx.rdf")
                .setContentType("application/rdf+xml");

        try (InputStream inputStream = getClass().getClassLoader().getResourceAsStream("bom.spdx.rdf")) {
            assertNotNull(inputStream);
            RequestSummary summary = spdxBOMImporter.importSpdxBOMAsRelease(inputStream, attachmentContent, user);
            assertEquals(RequestStatus.SUCCESS, summary.getRequestStatus());
        }

        assertNoTempFilesWithPrefix(prefix);
    }

    @Test
    void importSpdxBOMAsProject_invalidRdf_deletesTempFileWhenDeserializationThrows() throws Exception {
        String prefix = "sw360-bom-bad-" + UUID.randomUUID();
        AttachmentContent attachmentContent = new AttachmentContent()
                .setId(prefix)
                .setFilename("broken.spdx.rdf")
                .setContentType("application/rdf+xml");

        try (InputStream inputStream = new ByteArrayInputStream("not-valid-rdf".getBytes(StandardCharsets.UTF_8))) {
            assertThrows(RuntimeException.class,
                    () -> spdxBOMImporter.importSpdxBOMAsProject(inputStream, attachmentContent, user));
        }

        assertNoTempFilesWithPrefix(prefix);
    }

    @Test
    void importSpdxBOMAsProject_invalidTagValueSpdx_deletesTempFileOnFailure() throws Exception {
        String prefix = "sw360-bom-spdx-" + UUID.randomUUID();
        AttachmentContent attachmentContent = new AttachmentContent()
                .setId(prefix)
                .setFilename("incomplete.spdx")
                .setContentType("text/spdx");

        try (InputStream inputStream = new ByteArrayInputStream("SPDXVersion: SPDX-2.2\n".getBytes(StandardCharsets.UTF_8))) {
            RequestSummary summary = spdxBOMImporter.importSpdxBOMAsProject(inputStream, attachmentContent, user);
            assertEquals(RequestStatus.FAILURE, summary.getRequestStatus());
        }

        assertNoTempFilesWithPrefix(prefix);
    }

    @Test
    void importSpdxBOMAsProject_unsupportedExtension_returnsFailureWithoutTempFile() throws Exception {
        String prefix = "sw360-bom-ext-" + UUID.randomUUID();
        AttachmentContent attachmentContent = new AttachmentContent()
                .setId(prefix)
                .setFilename("notes.txt")
                .setContentType("text/plain");

        try (InputStream inputStream = new ByteArrayInputStream("plain-text".getBytes(StandardCharsets.UTF_8))) {
            RequestSummary summary = spdxBOMImporter.importSpdxBOMAsProject(inputStream, attachmentContent, user);
            assertEquals(RequestStatus.FAILURE, summary.getRequestStatus());
        }

        assertNoTempFilesWithPrefix(prefix);
    }

    private static void assertNoTempFilesWithPrefix(String prefix) throws Exception {
        Path tmpDir = Path.of(System.getProperty("java.io.tmpdir"));
        try (Stream<Path> entries = Files.list(tmpDir)) {
            List<Path> remaining = entries.filter(p -> p.getFileName().toString().startsWith(prefix)).toList();
            assertTrue(remaining.isEmpty(), "Expected temp files to be deleted, found: " + remaining);
        }
    }
}
