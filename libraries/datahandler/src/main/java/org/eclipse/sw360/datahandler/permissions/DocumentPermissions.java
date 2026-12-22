/*
 * Copyright Siemens AG, 2014-2017. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.datahandler.permissions;

import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Sets;

import org.eclipse.sw360.datahandler.common.CommonUtils;
import org.eclipse.sw360.datahandler.thrift.attachments.AttachmentContent;
import org.eclipse.sw360.datahandler.thrift.users.RequestedAction;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.datahandler.thrift.users.UserGroup;

import java.util.*;
import java.util.stream.Collectors;

import static org.eclipse.sw360.datahandler.common.CommonUtils.nullToEmptySet;
import static org.eclipse.sw360.datahandler.thrift.users.RequestedAction.*;
import static org.eclipse.sw360.datahandler.thrift.users.UserGroup.ADMIN;

/**
 * Created by bodet on 16/02/15.
 *
 * @author cedric.bodet@tngtech.com
 * @author alex.borodin@evosoft.com
 */
public abstract class DocumentPermissions<T> {

    protected final T document;
    protected final User user;

    protected DocumentPermissions(T document, User user) {
        this.document = document;
        this.user = user;
    }

    public abstract void fillPermissions(T other, Map<RequestedAction, Boolean> permissions);

    public abstract boolean isActionAllowed(RequestedAction action);

    protected abstract Set<String> getContributors();

    protected abstract Set<String> getModerators();

    protected abstract Set<String> getSecurityResponsibles();

    public boolean areActionsAllowed(List<RequestedAction> actions) {
        boolean result = true;

        if (actions != null) {
            for (RequestedAction action : actions) {
                if (!isActionAllowed(action)) {
                    result = false;
                    break;
                }
            }
        }

        return result;
    }

    protected Set<String> getAttachmentContentIds() {
        return Collections.emptySet();
    }

    protected boolean isContributor() {
        return user != null && CommonUtils.contains(user.email, getContributors());
    }

    protected boolean isModerator() {
        return user != null && CommonUtils.contains(user.email, getModerators());
    }

    protected boolean isSecurityResponsible() {
        return user != null && CommonUtils.contains(user.email, getSecurityResponsibles());
    }

    public void fillPermissions() {
        fillPermissions(document, getPermissionMap());
    }

    public void fillPermissionsInOther(T other) {
        fillPermissions(other, getPermissionMap());
    }

    public Map<RequestedAction, Boolean> getPermissionMap() {
        Map<RequestedAction, Boolean> permissions = new EnumMap<>(RequestedAction.class);
        for (RequestedAction action : values()) {
            permissions.put(action, isActionAllowed(action));
        }
        return permissions;
    }

    protected boolean getStandardPermissions(RequestedAction action) {
        ImmutableSet<UserGroup> clearingAdminRoles = ImmutableSet.of(UserGroup.CLEARING_ADMIN,
                UserGroup.CLEARING_EXPERT);
        ImmutableSet<UserGroup> adminRoles = ImmutableSet.of(UserGroup.ADMIN, UserGroup.SW360_ADMIN, UserGroup.SUPER_ADMIN);
        switch (action) {
            case READ:
                return true;
            case WRITE:
            case ATTACHMENTS:
                return PermissionUtils.isUserAtLeast(ADMIN, user) || isContributor() || isUserOfOwnGroupHasRole(clearingAdminRoles, UserGroup.CLEARING_ADMIN) || isUserOfOwnGroupHasRole(adminRoles, UserGroup.ADMIN);
            case WRITE_VULNERABILITY:
                return PermissionUtils.isSecurityAdmin(user) && isSecurityResponsible();
            case DELETE:
            case USERS:
            case CLEARING:
                return PermissionUtils.isAdmin(user) || isModerator() || isUserOfOwnGroupHasRole(adminRoles, UserGroup.ADMIN) || isUserOfOwnGroupHasRole(clearingAdminRoles, UserGroup.CLEARING_ADMIN);
            case WRITE_ECC:
                return PermissionUtils.isAdmin(user) || isUserOfOwnGroupHasRole(adminRoles, UserGroup.ADMIN);
            default:
                throw new IllegalArgumentException("Unknown action: " + action);
        }
    }

    public boolean isUserOfOwnGroupHasRole(Set<UserGroup> desiredRoles, UserGroup checkPermissionForGroup) {
        if (user == null) {
            return false;
        }
        Set<String> userEquivalentOwnerGroups = getUserEquivalentOwnerGroup();
        if (CommonUtils.isNullOrEmptyCollection(userEquivalentOwnerGroups)) {
            return false;
        }
        Map<String, Set<UserGroup>> secondaryDepartmentsAndRoles = user.getSecondaryDepartmentsAndRoles();
        for (String userEquivalentOwnerGroup : userEquivalentOwnerGroups) {
            if (userEquivalentOwnerGroup == null) {
                continue;
            }
            if (userEquivalentOwnerGroup.isEmpty() || userEquivalentOwnerGroup.equals(user.getDepartment())) {
                switch (checkPermissionForGroup) {
                case CLEARING_ADMIN:
                    if (PermissionUtils.isClearingAdmin(user)) {
                        return true;
                    }
                    break;
                case ADMIN:
                    if (PermissionUtils.isAdmin(user)) {
                        return true;
                    }
                    break;
                case CLEARING_EXPERT:
                    if (PermissionUtils.isClearingExpert(user)) {
                        return true;
                    }
                    break;
                }
            }
            if (!CommonUtils.isNullOrEmptyMap(secondaryDepartmentsAndRoles)) {
                Set<UserGroup> secondaryRoles = secondaryDepartmentsAndRoles.get(userEquivalentOwnerGroup);
                if (!CommonUtils.isNullOrEmptyCollection(secondaryRoles)) {
                    for (UserGroup role : secondaryRoles) {
                        if (desiredRoles.contains(role)) {
                            return true;
                        }
                    }
                }
            }
        }

        return false;
    }

    // useful for tests, maybe this needs to go somewhere else
    public List<RequestedAction> getAllAllowedActions(){
        return ImmutableSet
                .of(READ, WRITE, WRITE_ECC, WRITE_VULNERABILITY, ATTACHMENTS, DELETE, USERS, CLEARING)
                .stream()
                .filter(this::isActionAllowed)
                .collect(Collectors.toList());
    }

    public boolean isAllowedToDownload(AttachmentContent attachment){
        return isAllowedToDownload(attachment.getId());
    }

    public boolean isAllowedToDownload(String attachmentContentId){
        return nullToEmptySet(getAttachmentContentIds()).contains(attachmentContentId) &&
                isActionAllowed(RequestedAction.READ);
    }

    protected Set<String> getUserEquivalentOwnerGroup() {
        Set<String> userEquivalentOwnerGroup = new HashSet<String>();
        userEquivalentOwnerGroup.add("");
        return userEquivalentOwnerGroup;
    }
}
