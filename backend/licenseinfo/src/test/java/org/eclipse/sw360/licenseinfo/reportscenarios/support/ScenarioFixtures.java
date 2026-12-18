/*
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.licenseinfo.reportscenarios.support;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

import org.apache.thrift.TException;
import org.eclipse.sw360.datahandler.couchdb.AttachmentConnector;
import org.eclipse.sw360.datahandler.thrift.attachments.Attachment;
import org.eclipse.sw360.datahandler.thrift.attachments.AttachmentContent;
import org.eclipse.sw360.datahandler.thrift.attachments.AttachmentType;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoParsingResult;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.ObligationParsingResult;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.licenseinfo.parsers.CLIParser;

/**
 * Loads the dummy CLI fixtures from {@code src/test/resources/report-scenarios/cli}
 * and parses them with the real {@link CLIParser}. Only the attachment storage
 * (CouchDB) is replaced by a Mockito mock, so the fixture bytes travel through the
 * production parsing code unchanged.
 */
public final class ScenarioFixtures {

    public static final String FIXTURE_ROOT = "/report-scenarios/cli/";
    public static final User USER = new User().setEmail("report-tester@sw360.org").setDepartment("REPORT-SCENARIOS");

    private final AttachmentConnector connector;
    private final CLIParser parser;
    private final Map<String, AttachmentContent> contentsById = new HashMap<>();
    private final Map<String, String> resourceById = new HashMap<>();
    private final AtomicInteger sequence = new AtomicInteger();

    public ScenarioFixtures() {
        connector = mock(AttachmentConnector.class);
        try {
            when(connector.getAttachmentStream(any(AttachmentContent.class), any(), any()))
                    .thenAnswer(invocation -> open(resourceById.get(
                            invocation.<AttachmentContent>getArgument(0).getId())));
        } catch (TException e) {
            throw new IllegalStateException(e);
        }
        parser = new CLIParser(connector, attachment -> contentsById.get(attachment.getAttachmentContentId()));
    }

    public AttachmentConnector connector() {
        return connector;
    }

    public CLIParser parser() {
        return parser;
    }

    /** Registers a fixture as attachment, using the fixture name as attachment file name. */
    public Attachment attachment(String fixture) {
        return attachment(fixture, fixture);
    }

    /** Registers a fixture as attachment, but announces it under a different file name. */
    public Attachment attachment(String fixture, String announcedFilename) {
        String contentId = "content-" + sequence.incrementAndGet() + "-" + fixture;
        contentsById.put(contentId, new AttachmentContent()
                .setId(contentId)
                .setFilename(announcedFilename)
                .setContentType("application/xml"));
        resourceById.put(contentId, FIXTURE_ROOT + fixture);
        return new Attachment(contentId, announcedFilename)
                .setAttachmentType(AttachmentType.COMPONENT_LICENSE_INFO_XML)
                .setAttachmentContentId(contentId);
    }

    public AttachmentContent content(Attachment attachment) {
        return contentsById.get(attachment.getAttachmentContentId());
    }

    /** Parses a fixture exactly as the production parser returns it (no post-processing). */
    public LicenseInfoParsingResult parseRaw(String fixture) {
        return parseRaw(attachment(fixture));
    }

    public LicenseInfoParsingResult parseRaw(Attachment attachment) {
        try {
            List<LicenseInfoParsingResult> results = parser.getLicenseInfos(attachment, USER, null);
            if (results.size() != 1) {
                throw new IllegalStateException("CLIParser is expected to return exactly one result, got " + results.size());
            }
            return results.get(0);
        } catch (TException e) {
            throw new IllegalStateException(e);
        }
    }

    public LicenseInfoParsingResult parseRawWithFileHash(String fixture) {
        try {
            return parser.getLicenseInfos(attachment(fixture), USER, null, true).get(0);
        } catch (TException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Parses a fixture and attaches it to a release, the same way
     * {@code LicenseInfoHandler.assignRelease} does. The Thrift deep copy turns the
     * fixed-size filename list into a mutable list for generators that merge attachments.
     * Use {@link #parseRaw(String)} to test the parser's original result.
     */
    public LicenseInfoParsingResult parse(String fixture, ScenarioReleases.ReleaseCoordinates release) {
        return release.assignTo(new LicenseInfoParsingResult(parseRaw(fixture)));
    }

    public ObligationParsingResult obligations(String fixture) {
        try {
            return parser.getObligations(attachment(fixture), USER, null);
        } catch (TException e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean isApplicable(Attachment attachment) {
        try {
            return parser.isApplicableTo(attachment, USER, null);
        } catch (TException e) {
            throw new IllegalStateException(e);
        }
    }

    public static InputStream open(String resource) {
        return Objects.requireNonNull(ScenarioFixtures.class.getResourceAsStream(resource),
                () -> "Missing test fixture " + resource);
    }
}
