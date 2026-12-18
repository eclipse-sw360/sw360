/*
 * Copyright Siemens AG, 2019. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.spdx;

import org.eclipse.sw360.datahandler.thrift.RequestSummary;
import org.eclipse.sw360.datahandler.thrift.attachments.AttachmentContent;
import org.eclipse.sw360.datahandler.thrift.components.Component;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.eclipse.sw360.datahandler.thrift.projects.Project;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.MockedStatic;
import org.eclipse.sw360.datahandler.common.SW360Utils;
import org.eclipse.sw360.datahandler.common.SW360ConfigKeys;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

public class SpdxBOMImporterTest {

    private InputStream inputStream;
    private AttachmentContent attachmentContent;

    @Mock
    private SpdxBOMImporterSink spdxBOMImporterSink;

    private SpdxBOMImporter spdxBOMImporter;
    private MockedStatic<SW360Utils> configuration;
    private AutoCloseable mocks;

    @Mock
    private User user;

    @BeforeEach
    public void before() throws Exception {
        mocks = MockitoAnnotations.openMocks(this);
        configuration = mockStatic(SW360Utils.class, CALLS_REAL_METHODS);
        configuration.when(() -> SW360Utils.getConfigByKey(SW360ConfigKeys.UI_PROJECT_BA_BL))
                .thenReturn("[\"SHS DI DnA\"]");
        spdxBOMImporter = new SpdxBOMImporter(spdxBOMImporterSink);
        spdxBOMImporter.setBaBl("SHS DI DnA");

        inputStream = getClass()
             .getClassLoader().getResourceAsStream("bom.spdx.rdf");

        when(spdxBOMImporterSink.addProject(any(Project.class))).then(i -> {
            Project project = i.getArgument(0);
            assertEquals("SHS DI DnA", project.getBaBl());
            return new SpdxBOMImporterSink.Response(project.getName() + "-" + project.getVersion());
        });
        when(spdxBOMImporterSink.addRelease(any(Release.class))).then(i -> {
            Release release = i.getArgument(0);
            return new SpdxBOMImporterSink.Response(release.getName() + "-" + release.getVersion());
        });
        when(spdxBOMImporterSink.addComponent(any(Component.class))).then(i -> {
            Component component = i.getArgument(0);
            return new SpdxBOMImporterSink.Response(component.getName());
        });
        when(spdxBOMImporterSink.searchComponent(anyString())).thenReturn(new Component());
        when(spdxBOMImporterSink.searchRelease(anyString())).thenReturn(new Release());

        attachmentContent = new AttachmentContent();
        attachmentContent.setFilename("attchmentContentFilename.rdf");
        attachmentContent.setContentType("contentType");
        attachmentContent.setId("attachmentContentId");
    }

    @AfterEach
    public void after() throws Exception {
        if (configuration != null) configuration.close();
        if (mocks != null) mocks.close();
        if(inputStream != null) {
            inputStream.close();
        }
    }

    @Test
    public void testProject() throws  Exception {
        final RequestSummary requestSummary = spdxBOMImporter.importSpdxBOMAsProject(inputStream, attachmentContent, user);
        assertNotNull(requestSummary);

        verify(spdxBOMImporterSink, times(1)).addProject(ArgumentMatchers.any());
        verify(spdxBOMImporterSink, times(3)).addComponent(ArgumentMatchers.any());
        verify(spdxBOMImporterSink, times(3)).addRelease(ArgumentMatchers.any());
    }

    @Test
    public void testRelease() throws  Exception {
        final RequestSummary requestSummary = spdxBOMImporter.importSpdxBOMAsRelease(inputStream, attachmentContent, user);
        assertNotNull(requestSummary);

        verify(spdxBOMImporterSink, times(4)).addComponent(ArgumentMatchers.any());
        verify(spdxBOMImporterSink, times(4)).addRelease(ArgumentMatchers.any());
    }
}
