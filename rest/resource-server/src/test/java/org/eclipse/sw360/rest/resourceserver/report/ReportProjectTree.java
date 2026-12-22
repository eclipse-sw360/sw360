/*
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.rest.resourceserver.report;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.mockito.AdditionalAnswers.delegatesTo;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.net.MalformedURLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.eclipse.sw360.datahandler.couchdb.AttachmentConnector;
import org.eclipse.sw360.datahandler.db.AttachmentDatabaseHandler;
import org.eclipse.sw360.datahandler.db.ComponentDatabaseHandler;
import org.eclipse.sw360.datahandler.db.ProjectDatabaseHandler;
import org.eclipse.sw360.datahandler.thrift.ObligationStatus;
import org.eclipse.sw360.datahandler.thrift.ProjectReleaseRelationship;
import org.eclipse.sw360.datahandler.thrift.Source;
import org.eclipse.sw360.datahandler.thrift.ThriftClients;
import org.eclipse.sw360.datahandler.thrift.attachments.Attachment;
import org.eclipse.sw360.datahandler.thrift.attachments.AttachmentContent;
import org.eclipse.sw360.datahandler.thrift.attachments.AttachmentService;
import org.eclipse.sw360.datahandler.thrift.attachments.AttachmentType;
import org.eclipse.sw360.datahandler.thrift.attachments.AttachmentUsage;
import org.eclipse.sw360.datahandler.thrift.attachments.LicenseInfoUsage;
import org.eclipse.sw360.datahandler.thrift.attachments.UsageData;
import org.eclipse.sw360.datahandler.thrift.components.ComponentService;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.eclipse.sw360.datahandler.thrift.components.ReleaseLink;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.LicenseInfoService;
import org.eclipse.sw360.datahandler.thrift.licenses.LicenseService;
import org.eclipse.sw360.datahandler.thrift.projects.ObligationList;
import org.eclipse.sw360.datahandler.thrift.projects.ObligationStatusInfo;
import org.eclipse.sw360.datahandler.thrift.projects.Project;
import org.eclipse.sw360.datahandler.thrift.projects.ProjectLink;
import org.eclipse.sw360.datahandler.thrift.projects.ProjectProjectRelationship;
import org.eclipse.sw360.datahandler.thrift.projects.ProjectRelationship;
import org.eclipse.sw360.datahandler.thrift.projects.ProjectService;
import org.eclipse.sw360.datahandler.thrift.projects.SW360ReportBean;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.licenseinfo.LicenseInfoHandler;
import org.eclipse.sw360.rest.resourceserver.attachment.Sw360AttachmentService;
import org.eclipse.sw360.rest.resourceserver.component.Sw360ComponentService;
import org.eclipse.sw360.rest.resourceserver.licenseinfo.Sw360LicenseInfoService;
import org.eclipse.sw360.rest.resourceserver.project.Sw360ProjectService;

/** Storage and Thrift transport are in memory; report selection, CLI parsing and rendering run unchanged. */
final class ReportProjectTree {
    static final String ROOT = "RootLibrary", CHILD = "ChildLibrary", DEEP = "DeepLibrary", SHARED = "SharedLibrary";
    private static final User USER = new User().setEmail("report-tester@example.org");
    private final Map<String, List<AttachmentUsage>> usages = new HashMap<>();
    private final Map<String, Project> projects = new HashMap<>();
    private final Map<String, Release> releases = new HashMap<>();
    private final Map<String, ObligationList> decisions = new HashMap<>();
    private final AttachmentDatabaseHandler attachments = mock(AttachmentDatabaseHandler.class);
    private final ComponentDatabaseHandler components = mock(ComponentDatabaseHandler.class);
    private final ProjectDatabaseHandler projectStore = mock(ProjectDatabaseHandler.class);
    private final ProjectLink tree;
    private final LicenseInfoHandler handler;

    ReportProjectTree() throws Exception {
        var connector = mock(AttachmentConnector.class);
        when(attachments.getAttachmentConnector()).thenReturn(connector);
        String template;
        try (var stream = Objects.requireNonNull(getClass().getResourceAsStream(
                "/report-scenarios/library-with-license-specific-obligations.xml"))) {
            template = new String(stream.readAllBytes(), UTF_8);
        }
        when(connector.getAttachmentStream(any(AttachmentContent.class), any(), any())).thenAnswer(i ->
                new ByteArrayInputStream(template.replace("${library}", i.<AttachmentContent>getArgument(0).getId())
                        .getBytes(UTF_8)));
        for (String id : List.of(ROOT, CHILD, DEEP, SHARED)) {
            var cli = new Attachment(id, id + "-licenses.xml").setAttachmentType(AttachmentType.COMPONENT_LICENSE_INFO_XML);
            releases.put(id, new Release().setId(id).setName(id).setVersion("1.0").setLanguages(Set.of("Java"))
                    .setAttachments(Set.of(cli)));
            when(attachments.getAttachmentContent(id)).thenReturn(new AttachmentContent().setId(id)
                    .setFilename(cli.getFilename()).setContentType("application/xml"));
        }
        var deep = project("grandchild", DEEP);
        var child = project("child", CHILD);
        tree = project("root", ROOT);
        link(child, deep);
        link(tree, child);
        when(components.getRelease(any(), eq(USER))).thenAnswer(i -> releases.get(i.<String>getArgument(0)).deepCopy());
        when(projectStore.getProjectById(any(), eq(USER))).thenAnswer(i -> projects.get(i.<String>getArgument(0)).deepCopy());
        when(projectStore.getLinkedObligations(any(), eq(USER))).thenAnswer(i -> decisions.get(i.<String>getArgument(0)).deepCopy());
        handler = new InMemoryLicenseInfoHandler(attachments, components, projectStore);
    }

    private ProjectLink project(String id, String library) {
        var project = new Project().setId(id).setName(id).setVersion("1.0").setLinkedObligationId(id + "-decisions");
        var link = new ProjectLink(id, id).setRelation(ProjectRelationship.CONTAINED);
        var saved = new HashMap<String, ObligationStatusInfo>();
        usages.put(id, new ArrayList<>());
        for (String release : List.of(library, SHARED)) {
            project.putToReleaseIdToUsage(release, new ProjectReleaseRelationship());
            link.addToLinkedReleases(new ReleaseLink().setId(release)
                    .setAttachments(List.copyOf(releases.get(release).getAttachments())));
            usages.get(id).add(new AttachmentUsage().setOwner(Source.releaseId(release)).setUsedBy(Source.projectId(id))
                    .setAttachmentContentId(release).setUsageData(UsageData.licenseInfo(new LicenseInfoUsage(Set.of()))));
            for (String kind : List.of("permission", "attribution")) {
                saved.put("Provide " + kind + " for " + release, new ObligationStatusInfo()
                        .setStatus(kind.equals("permission") ? ObligationStatus.ACKNOWLEDGED_OR_FULFILLED : ObligationStatus.OPEN)
                        .setComment("Reviewed " + kind + " for " + release).setReleaseIdToAcceptedCLI(Map.of(release, release)));
            }
        }
        projects.put(id, project);
        decisions.put(project.getLinkedObligationId(), new ObligationList().setProjectId(id).setLinkedObligationStatus(saved));
        return link;
    }

    private void link(ProjectLink parent, ProjectLink child) {
        parent.addToSubprojects(child);
        projects.get(parent.getId()).putToLinkedProjects(child.getId(),
                new ProjectProjectRelationship().setProjectRelationship(ProjectRelationship.CONTAINED));
    }

    void deselectCli(String project, String release) {
        usages.get(project).removeIf(usage -> usage.getOwner().equals(Source.releaseId(release)));
    }

    void excludeLicense(String project, String release) {
        usages.get(project).stream().filter(usage -> usage.getOwner().equals(Source.releaseId(release)))
                .findFirst().orElseThrow().getUsageData().getLicenseInfo().setExcludedLicenseIds(Set.of("MIT"));
    }

    /** Changes the status a project saved for the permission or attribution obligation of one release. */
    void decide(String project, String kind, String release, ObligationStatus status) {
        decisions.get(project + "-decisions").getLinkedObligationStatus().get("Provide " + kind + " for " + release)
                .setStatus(status);
    }

    byte[] download(String generator, String variant, boolean recursive) throws Exception {
        try (var clients = mockStatic(ThriftClients.class)) {
            var project = mock(ProjectService.Iface.class);
            var component = mock(ComponentService.Iface.class);
            var attachment = mock(AttachmentService.Iface.class);
            var license = mock(LicenseService.Iface.class);
            var transport = mock(LicenseInfoService.Client.class, delegatesTo(handler));
            clients.when(ThriftClients::makeProjectClient).thenReturn(project);
            clients.when(ThriftClients::makeComponentClient).thenReturn(component);
            clients.when(ThriftClients::makeAttachmentClient).thenReturn(attachment);
            clients.when(ThriftClients::makeLicenseClient).thenReturn(license);
            clients.when(ThriftClients::makeLicenseInfoClient).thenReturn(transport);
            when(project.getProjectById(any(), eq(USER))).thenAnswer(i -> projects.get(i.<String>getArgument(0)).deepCopy());
            when(project.getLinkedProjectsOfProject(any(), eq(true), eq(USER))).thenAnswer(i -> List.of(tree.deepCopy()));
            when(component.getLinkedReleasesWithAccessibility(eq(projects.get("root").getReleaseIdToUsage()), eq(USER)))
                    .thenAnswer(i -> tree.deepCopy().getLinkedReleases());
            when(component.getReleaseById(any(), eq(USER))).thenAnswer(i -> releases.get(i.<String>getArgument(0)).deepCopy());
            when(attachment.getUsedAttachments(any(), any())).thenAnswer(i -> usages.get(i.<Source>getArgument(0).getProjectId()));
            var service = new SW360ReportService(mock(Sw360ProjectService.class, CALLS_REAL_METHODS),
                    mock(Sw360ComponentService.class, CALLS_REAL_METHODS), mock(Sw360AttachmentService.class, CALLS_REAL_METHODS),
                    new Sw360LicenseInfoService());
            var bytes = service.getLicenseInfoBuffer(USER, "root", new SW360ReportBean().setWithSubProject(recursive)
                    .setGeneratorClassName(generator).setVariant(variant).setExternalIds(""));
            var result = new byte[bytes.remaining()];
            bytes.get(result);
            return result;
        }
    }

    private static final class InMemoryLicenseInfoHandler extends LicenseInfoHandler {
        InMemoryLicenseInfoHandler(AttachmentDatabaseHandler attachments, ComponentDatabaseHandler components,
                ProjectDatabaseHandler projects) throws MalformedURLException {
            super(attachments, components, projects);
        }
    }
}
