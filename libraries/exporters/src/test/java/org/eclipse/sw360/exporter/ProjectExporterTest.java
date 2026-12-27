/*
 * Copyright Siemens AG, 2013-2017. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.exporter;

import org.eclipse.sw360.datahandler.thrift.components.ComponentService;
import org.eclipse.sw360.datahandler.thrift.projects.ProjectService;
import org.eclipse.sw360.datahandler.thrift.packages.PackageService;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import java.util.Collections;

/**
 * Created by heydenrb on 06.11.15.
 */
@RunWith(MockitoJUnitRunner.class)
public class ProjectExporterTest {
    @Mock
    ComponentService.Iface componentClient;

    @Mock
    ProjectService.Iface projectClient;

    @Mock
    PackageService.Iface packageClient;

    @Mock
    User user;

    @Test
    public void testEveryRenderedProjectFieldHasAHeader() throws Exception {
        ProjectExporter exporter = new ProjectExporter(componentClient,
                projectClient, packageClient, user, Collections.emptyList(), false);
        Assert.assertEquals(ProjectExporter.HEADERS.size(), ProjectExporter.PROJECT_RENDERED_FIELDS.size());
    }
}
