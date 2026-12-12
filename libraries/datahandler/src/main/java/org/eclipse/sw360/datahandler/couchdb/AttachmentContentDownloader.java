/*
 * Copyright Siemens AG, 2014-2015. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.datahandler.couchdb;

import org.eclipse.sw360.datahandler.common.CommonUtils;
import org.eclipse.sw360.datahandler.common.Duration;
import org.eclipse.sw360.datahandler.thrift.attachments.AttachmentContent;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLConnection;

/**
 * @author daniele.fognini@tngtech.com
 */
public class AttachmentContentDownloader {
    /**
     * download an incomplete AttachmentContent from its URL
     *
     * @todo setup DI and move timeout to a member
     */
    public InputStream download(AttachmentContent attachmentContent, Duration timeout) throws IOException, URISyntaxException {
        if (attachmentContent == null || !CommonUtils.isValidUrl(attachmentContent.getRemoteUrl())) {
            throw new IOException("Invalid or unsupported remote URL for attachment download");
        }
        int millisTimeout = clampTimeoutMillis(timeout);

        URL remoteURL = new URI(attachmentContent.getRemoteUrl()).toURL();
        URLConnection urlConnection = remoteURL.openConnection();

        urlConnection.setConnectTimeout(millisTimeout);
        urlConnection.setReadTimeout(millisTimeout);
        urlConnection.setAllowUserInteraction(false);
        urlConnection.setUseCaches(false);

        InputStream downloadStream = urlConnection.getInputStream();
        return new BufferedInputStream(downloadStream);
    }

    private static int clampTimeoutMillis(Duration timeout) {
        if (timeout == null) {
            return 0;
        }
        long millis = timeout.toMillis();
        if (millis <= 0L) {
            return 0;
        }
        return millis > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) millis;
    }
}
