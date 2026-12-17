/*
 * Copyright Eclipse SW360 contributors, 2026.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.datahandler.db;

import org.eclipse.sw360.datahandler.common.SW360ConfigKeys;
import org.eclipse.sw360.datahandler.common.SW360Utils;
import org.eclipse.sw360.datahandler.couchdb.AttachmentConnector;
import org.eclipse.sw360.datahandler.thrift.CycloneDxComponentType;
import org.eclipse.sw360.datahandler.thrift.RequestStatus;
import org.eclipse.sw360.datahandler.thrift.SW360Exception;
import org.eclipse.sw360.datahandler.thrift.packages.Package;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.datahandler.thrift.users.UserGroup;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class PackageDatabaseHandlerAuthTest {

    @Test
    public void updatePackageRejectsSpoofedCreatedByAgainstPersistedOwner() throws SW360Exception {
        PackageRepository packageRepository = mock(PackageRepository.class);
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        ComponentDatabaseHandler componentDatabaseHandler = mock(ComponentDatabaseHandler.class);
        DatabaseHandlerUtil databaseHandlerUtil = mock(DatabaseHandlerUtil.class);
        AttachmentConnector attachmentConnector = mock(AttachmentConnector.class);
        AttachmentDatabaseHandler attachmentDatabaseHandler = mock(AttachmentDatabaseHandler.class);

        PackageDatabaseHandler handler = new PackageDatabaseHandler(
                packageRepository,
                projectRepository,
                componentDatabaseHandler,
                databaseHandlerUtil,
                attachmentConnector,
                attachmentDatabaseHandler
        );

        Package persistedPkg = new Package()
                .setId("pkg-1")
                .setName("demo")
                .setVersion("1.0.0")
                .setPurl("pkg:npm/demo@1.0.0")
                .setPackageType(CycloneDxComponentType.LIBRARY)
                .setCreatedBy("owner@sw360.org")
                .setCreatedOn("2025-01-01");

        // Attacker supplies their own email in createdBy trying to satisfy isWriteAccessUser
        Package spoofedPkg = persistedPkg.deepCopy()
                .setCreatedBy("attacker@sw360.org")
                .setDescription("tampered");

        User attacker = new User()
                .setEmail("attacker@sw360.org")
                .setUserGroup(UserGroup.USER);

        when(packageRepository.get("pkg-1")).thenReturn(persistedPkg);

        try (MockedStatic<SW360Utils> sw360Utils = mockStatic(SW360Utils.class, Answers.CALLS_REAL_METHODS)) {
            sw360Utils.when(() -> SW360Utils.readConfig(SW360ConfigKeys.PACKAGE_PORTLET_WRITE_ACCESS_USER_ROLE, UserGroup.USER))
                    .thenReturn(UserGroup.ADMIN);

            RequestStatus status = handler.updatePackage(spoofedPkg, attacker);

            assertEquals(RequestStatus.ACCESS_DENIED, status);
            verify(packageRepository, never()).update(any());
            verify(packageRepository, never()).updateWithResponse(any());
        }
    }
}
