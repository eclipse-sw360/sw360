/*
 * Copyright Siemens AG, 2014-2018. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.datahandler.permissions;

import com.google.common.collect.ImmutableSet;

import org.eclipse.sw360.datahandler.common.CommonUtils;
import org.eclipse.sw360.datahandler.common.SW360Utils;
import org.eclipse.sw360.datahandler.thrift.Visibility;
import org.eclipse.sw360.datahandler.thrift.attachments.Attachment;
import org.eclipse.sw360.datahandler.thrift.projects.Project;
import org.eclipse.sw360.datahandler.thrift.projects.ProjectClearingState;
import org.eclipse.sw360.datahandler.thrift.users.RequestedAction;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.datahandler.thrift.users.UserGroup;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static com.google.common.base.Strings.isNullOrEmpty;
import static org.eclipse.sw360.datahandler.common.CommonUtils.nullToEmptySet;
import static org.eclipse.sw360.datahandler.common.CommonUtils.toSingletonSet;
import static org.eclipse.sw360.datahandler.common.SW360ConfigKeys.IS_ADMIN_PRIVATE_ACCESS_ENABLED;
import static org.eclipse.sw360.datahandler.common.SW360Utils.getBUFromOrganisation;
import static org.eclipse.sw360.datahandler.permissions.PermissionUtils.isUserAtLeast;
import static org.eclipse.sw360.datahandler.thrift.users.UserGroup.ADMIN;
import static org.eclipse.sw360.datahandler.thrift.users.UserGroup.CLEARING_ADMIN;

/**
 * Created by bodet on 16/02/15.
 *
 * @author cedric.bodet@tngtech.com
 * @author alex.borodin@evosoft.com
 */
public class ProjectPermissions extends DocumentPermissions<Project> {

    private final Set<String> moderators;
    private final Set<String> contributors;
    private final Set<String> securityResponsibles;
    private final Set<String> attachmentContentIds;

    protected ProjectPermissions(Project document, User user) {
        super(document, user);

        moderators = new ImmutableSet.Builder<String>()
                .addAll(toSingletonSet(document.getCreatedBy()))
                .addAll(toSingletonSet(document.getProjectResponsible()))
                .addAll(nullToEmptySet(document.getModerators()))
                .build();
        contributors = new ImmutableSet.Builder<String>()
                .addAll(moderators)
                .addAll(nullToEmptySet(document.getContributors()))
                .addAll(toSingletonSet(document.getLeadArchitect()))
                .build();
        securityResponsibles = new ImmutableSet.Builder<String>()
                .addAll(nullToEmptySet(document.getSecurityResponsibles()))
                .build();
        attachmentContentIds = nullToEmptySet(document.getAttachments()).stream()
                .map(Attachment::getAttachmentContentId)
                .collect(Collectors.toSet());
    }

    public static boolean isUserInBU(Project document, String bu) {
        final String buFromOrganisation = getBUFromOrganisation(bu);
        return !isNullOrEmpty(bu) && !isNullOrEmpty(buFromOrganisation) && !isNullOrEmpty(document.getBusinessUnit())
                && document.getBusinessUnit().equals(buFromOrganisation);
    }

    public static boolean userIsEquivalentToModeratorInProject(Project input, String user) {
        final HashSet<String> allowedUsers = new HashSet<>();
        if (input.isSetCreatedBy()) allowedUsers.add(input.getCreatedBy());
        if (input.isSetLeadArchitect()) allowedUsers.add(input.getLeadArchitect());
        if (input.isSetProjectResponsible()) allowedUsers.add(input.getProjectResponsible());
        if (input.isSetModerators()) allowedUsers.addAll(input.getModerators());
        if (input.isSetContributors()) allowedUsers.addAll(input.getContributors());

        return allowedUsers.contains(user);
    }

    @NotNull
    public static Predicate<Project> isVisible(final User user) {
        return isVisible(user, true);
    }

    /**
     * Predicate used to decide whether a project should be classified as
     * "visible" (as opposed to "restricted") for a given user, for example
     * in the "used by" widgets on release/component pages.
     * <p>
     * Unlike {@link #isVisible(User)}, this does not treat ADMIN's
     * {@code IS_ADMIN_PRIVATE_ACCESS_ENABLED} override or the security-user
     * bypass as making a PRIVATE/ME_AND_MODERATORS project "visible": those
     * overrides grant an administrator the ability to open the project
     * directly, but they do not make the project genuinely visible to the
     * current user, so it should still be reported as restricted.
     */
    @NotNull
    public static Predicate<Project> isVisibleExcludingAdminOverride(final User user) {
        return isVisible(user, false);
    }

    private static Predicate<Project> isVisible(final User user, final boolean includeAdminOverride) {
        return input -> {
            Visibility visibility = input.getVisbility();
            if (visibility == null) {
                visibility = Visibility.BUISNESSUNIT_AND_MODERATORS; // the current default
            }

            boolean isPrivateAccessAllowed = includeAdminOverride
                    && SW360Utils.readConfig(IS_ADMIN_PRIVATE_ACCESS_ENABLED, false) && isUserAtLeast(ADMIN, user);
            boolean isSecurityUser = includeAdminOverride && PermissionUtils.isSecurityUser(user);

            switch (visibility) {
                case PRIVATE:
                    return user.getEmail().equals(input.getCreatedBy()) || isPrivateAccessAllowed || isSecurityUser;
                case ME_AND_MODERATORS: {
                    return userIsEquivalentToModeratorInProject(input, user.getEmail()) || isPrivateAccessAllowed || isSecurityUser;
                }
            case BUISNESSUNIT_AND_MODERATORS: {
                boolean isVisibleBasedOnPrimaryCondition = isUserInBU(input, user.getDepartment())
                        || userIsEquivalentToModeratorInProject(input, user.getEmail())
                        || isUserAtLeast(CLEARING_ADMIN, user)
                        || isSecurityUser;
                boolean isVisibleBasedOnSecondaryCondition = false;
                if (!isVisibleBasedOnPrimaryCondition) {
                    Map<String, Set<UserGroup>> secondaryDepartmentsAndRoles = user.getSecondaryDepartmentsAndRoles();
                    if (!CommonUtils.isNullOrEmptyMap(secondaryDepartmentsAndRoles)) {
                        if (getDepartmentIfUserInBU(input, secondaryDepartmentsAndRoles.keySet()) != null) {
                            isVisibleBasedOnSecondaryCondition = true;
                        }
                    }
                }

                return isVisibleBasedOnPrimaryCondition || isVisibleBasedOnSecondaryCondition;
            }
                case EVERYONE:
                    return true;
            }

            return false;
        };
    }

    @Override
    public void fillPermissions(Project other, Map<RequestedAction, Boolean> permissions) {
        other.permissions=permissions;
    }

    @Override
    public boolean isActionAllowed(RequestedAction action) {
        ImmutableSet<UserGroup> clearingAdminRoles=ImmutableSet.of(UserGroup.CLEARING_ADMIN,
                UserGroup.CLEARING_EXPERT);
        ImmutableSet<UserGroup> adminRoles=ImmutableSet.of(UserGroup.ADMIN,
                UserGroup.SW360_ADMIN);
        if (action == RequestedAction.READ) {
            return isVisible(user).test(document);
        } else if (document.getClearingState() == ProjectClearingState.CLOSED) {
            switch (action) {
                case WRITE:
                case ATTACHMENTS:
                    return PermissionUtils.isUserAtLeast(ADMIN, user) || isContributor() || isUserOfOwnGroupHasRole(clearingAdminRoles, UserGroup.CLEARING_ADMIN) || isUserOfOwnGroupHasRole(adminRoles, UserGroup.ADMIN);
                case WRITE_VULNERABILITY:
                    return PermissionUtils.isSecurityAdmin(user) && isSecurityResponsible();
                case DELETE:
                case USERS:
                case CLEARING:
                case WRITE_ECC:
                    return PermissionUtils.isAdmin(user) || isUserOfOwnGroupHasRole(adminRoles, UserGroup.ADMIN);
                default:
                    throw new IllegalArgumentException("Unknown action: " + action);
            }
        } else {
            return getStandardPermissions(action);
        }
    }

    @Override
    protected Set<String> getContributors() {
        return contributors;
    }

    @Override
    protected Set<String> getModerators() {
        return moderators;
    }

    @Override
    protected Set<String> getSecurityResponsibles() {
        return securityResponsibles;
    }

    @Override
    protected Set<String> getAttachmentContentIds() {
        return attachmentContentIds;
    }

    @Override
    protected Set<String> getUserEquivalentOwnerGroup() {
        Set<String> departments = new HashSet<>();
        if (!CommonUtils.isNullOrEmptyMap(user.getSecondaryDepartmentsAndRoles())) {
            departments.addAll(user.getSecondaryDepartmentsAndRoles().keySet());
        }
        if (CommonUtils.isNotNullEmptyOrWhitespace(user.getDepartment())) {
            departments.add(user.getDepartment());
        }
        return getDepartmentsIfUserInBU(document, departments);
    }

    private static String getDepartmentIfUserInBU(Project document, Set<String> BUs) {
        for (String bu : BUs) {
            if (isUserInBU(document, bu)) {
                return bu;
            }
        }
        return null;
    }

    private static Set<String> getDepartmentsIfUserInBU(Project document, Set<String> BUs) {
        Set<String> matchingDepartments = new HashSet<>();
        if (CommonUtils.isNullOrEmptyCollection(BUs)) {
            return matchingDepartments;
        }
        for (String bu : BUs) {
            if (isUserInBU(document, bu)) {
                matchingDepartments.add(bu);
            }
        }
        return matchingDepartments;
    }
}
