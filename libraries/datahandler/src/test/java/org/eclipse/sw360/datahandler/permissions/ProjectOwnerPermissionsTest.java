/*
 * Copyright Eclipse SW360 contributors, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.datahandler.permissions;

import org.eclipse.sw360.datahandler.thrift.Visibility;
import org.eclipse.sw360.datahandler.thrift.projects.Project;
import org.eclipse.sw360.datahandler.thrift.projects.ProjectClearingState;
import org.eclipse.sw360.datahandler.thrift.users.RequestedAction;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.datahandler.thrift.users.UserGroup;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProjectOwnerPermissionsTest {
    private static final String OWNER = "owner@sw360.org";
    private static final String OTHER_USER = "other@sw360.org";
    private static final String BU = "DE PT BU";

    private static User user(String email) {
        return new User(email, BU).setUserGroup(UserGroup.USER);
    }

    private static Project project() {
        return new Project().setBusinessUnit(BU).setVisbility(Visibility.EVERYONE)
                .setClearingState(ProjectClearingState.OPEN);
    }

    private static boolean canWrite(Project project, User user) {
        return PermissionUtils.makePermission(project, user).isActionAllowed(RequestedAction.WRITE);
    }

    @Test
    void shouldAllowWriteForProjectOwner() {
        User owner = user(OWNER);
        for (ProjectClearingState state : ProjectClearingState.values()) {
            assertTrue(canWrite(project().setProjectOwner(OWNER).setClearingState(state), owner), state.name());
        }
    }

    @Test
    void shouldGiveProjectOwnerSamePermissionsAsProjectResponsible() {
        User owner = user(OWNER);
        assertEquals(
                PermissionUtils.makePermission(project().setProjectResponsible(OWNER), owner).getPermissionMap(),
                PermissionUtils.makePermission(project().setProjectOwner(OWNER), owner).getPermissionMap());
    }

    @Test
    void shouldPreserveWriteForProjectResponsibleAndModerator() {
        User member = user(OWNER);
        assertTrue(canWrite(project().setProjectResponsible(OWNER), member));
        assertTrue(canWrite(project().setModerators(Set.of(OWNER)), member));
    }

    @Test
    void shouldDenyWriteForUnrelatedUser() {
        assertFalse(canWrite(project().setProjectOwner(OWNER), user(OTHER_USER)));
        assertFalse(canWrite(project(), user(OWNER)));
    }

    @Test
    void shouldNotGrantWriteOnOtherProjectOwnedByDifferentUser() {
        Project ownedProject = project().setProjectOwner(OWNER);
        Project otherProject = project().setProjectOwner(OTHER_USER);
        assertTrue(canWrite(ownedProject, user(OWNER)));
        assertFalse(canWrite(otherProject, user(OWNER)));
    }
}
