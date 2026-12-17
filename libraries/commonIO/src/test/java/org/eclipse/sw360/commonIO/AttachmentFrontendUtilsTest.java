/*
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.commonIO;

import org.eclipse.sw360.datahandler.cloudantclient.DatabaseConnectorCloudant;
import org.eclipse.sw360.datahandler.common.Duration;
import org.eclipse.sw360.datahandler.couchdb.AttachmentStreamConnector;
import org.eclipse.sw360.datahandler.thrift.SW360Exception;
import org.eclipse.sw360.datahandler.thrift.attachments.AttachmentContent;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AttachmentFrontendUtilsTest {

    @Test
    void uploadAttachmentContentPropagatesUploadFailure() {
        SW360Exception uploadFailure = new SW360Exception("Attachment upload failed");
        AttachmentStreamConnector connector = new AttachmentStreamConnector((DatabaseConnectorCloudant) null,
                Duration.durationOf(1, TimeUnit.SECONDS)) {
            @Override
            public void uploadAttachment(AttachmentContent attachment, InputStream stream) throws SW360Exception {
                throw uploadFailure;
            }
        };

        AttachmentFrontendUtils utils = new AttachmentFrontendUtils() {
            @Override
            public AttachmentStreamConnector getConnector() {
                return connector;
            }
        };

        AttachmentContent attachmentContent = new AttachmentContent()
                .setId("attachment-content-id")
                .setFilename("source.zip");

        SW360Exception thrown = assertThrows(SW360Exception.class,
                () -> utils.uploadAttachmentContent(attachmentContent,
                        new ByteArrayInputStream("content".getBytes()), null));

        assertSame(uploadFailure, thrown);
    }
}
