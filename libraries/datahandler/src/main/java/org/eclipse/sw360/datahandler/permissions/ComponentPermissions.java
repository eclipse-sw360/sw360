/*
 * Copyright Siemens AG, 2014-2016. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.datahandler.permissions;

import com.google.common.collect.Sets;
import org.eclipse.sw360.datahandler.common.SW360Utils;
import org.eclipse.sw360.datahandler.thrift.Visibility;
import org.eclipse.sw360.datahandler.common.CommonUtils;
import org.eclipse.sw360.datahandler.thrift.attachments.Attachment;
import org.eclipse.sw360.datahandler.thrift.attachments.CheckStatus;
import org.eclipse.sw360.datahandler.thrift.components.Component;
import org.eclipse.sw360.datahandler.thrift.users.RequestedAction;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.datahandler.thrift.users.UserGroup;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static com.google.common.base.Strings.isNullOrEmpty;
import static org.eclipse.sw360.datahandler.common.CommonUtils.nullToEmptySet;
import static org.eclipse.sw360.datahandler.common.CommonUtils.toSingletonSet;
import static org.eclipse.sw360.datahandler.common.SW360ConfigKeys.IS_COMPONENT_VISIBILITY_RESTRICTION_ENABLED;
import static org.eclipse.sw360.datahandler.common.SW360Utils.getBUFromOrganisation;
import static org.eclipse.sw360.datahandler.permissions.PermissionUtils.*;
import static org.eclipse.sw360.datahandler.thrift.users.UserGroup.CLEARING_ADMIN;
import static org.eclipse.sw360.datahandler.thrift.users.UserGroup.ECC_ADMIN;


/**
 * Created by bodet on 16/02/15.
 *
 * @author cedric.bodet@tngtech.com
 * @author alex.borodin@evosoft.com
 */
public class ComponentPermissions extends DocumentPermissions<Component> {

    private final Set<String> createdBy;
    private final Set<String> moderators;
    private final Set<String> attachmentContentIds;

    protected ComponentPermissions(Component document, User user) {
        super(document, user);
        //Should depend on permissions of contained releases
        this.createdBy = toSingletonSet(document.createdBy);
        moderators = Sets.union(toSingletonSet(document.createdBy), nullToEmptySet(document.moderators));
        attachmentContentIds = nullToEmptySet(document.getAttachments()).stream()
                .map(a -> a.getAttachmentContentId())
                .collect(Collectors.toSet());
    }

    public static boolean isUserInBU(Component document, String bu) {
        return !isNullOrEmpty(bu) && !isNullOrEmpty(document.getBusinessUnit())
                && document.getBusinessUnit().equals(bu);
    }

    public static boolean userIsEquivalentToModeratorInComponent(Component input, String user) {
        final HashSet<String> allowedUsers = new HashSet<>();
        if (input.isSetCreatedBy()) allowedUsers.add(input.getCreatedBy());
        if (input.isSetModerators()) allowedUsers.addAll(input.getModerators());

        return allowedUsers.contains(user);
    }

    @NotNull
    public static Predicate<Component> isVisible(final User user) {
        return input -> {

            if(!SW360Utils.readConfig(IS_COMPONENT_VISIBILITY_RESTRICTION_ENABLED, false)) {
                return true;
            }

            Visibility visibility = input.getVisbility();
            if (visibility == null) {
                visibility = Visibility.BUISNESSUNIT_AND_MODERATORS; // the current default
            }

            switch (visibility) {
                case PRIVATE:
                    return PermissionUtils.isAdmin(user) || user.getEmail().equals(input.getCreatedBy());
                case ME_AND_MODERATORS: {
                    return PermissionUtils.isAdmin(user) || userIsEquivalentToModeratorInComponent(input, user.getEmail());
                }
            case BUISNESSUNIT_AND_MODERATORS: {
                boolean isVisibleBasedOnPrimaryCondition = isUserInBU(input, user.getDepartment())
                        || userIsEquivalentToModeratorInComponent(input, user.getEmail())
                        || isUserAtLeast(CLEARING_ADMIN, user);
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
    public void fillPermissions(Component other, Map<RequestedAction, Boolean> permissions) {
        other.permissions = permissions;
    }

    @Override
    public boolean isActionAllowed(RequestedAction action) {
        if (action == RequestedAction.READ) {
            return isVisible(user).test(document);
        } else if (action == RequestedAction.ATTACHMENTS && isEccAdmin() && isVisible(user).test(document)) {
            return true;
        } else {
            return getStandardPermissions(action);
        }
    }

    public static boolean isOnlyAttachmentsAdded(Component original, Component updated) {
        if (original == null || updated == null) {
            return false;
        }
        Set<Attachment> before = nullToEmptySet(original.getAttachments());
        Set<Attachment> after = nullToEmptySet(updated.getAttachments());
        if (after.size() <= before.size() || before.stream().anyMatch(oldAttachment ->
                after.stream().noneMatch(newAttachment -> sameExistingAttachment(oldAttachment, newAttachment)))) {
            return false;
        }
        if (after.stream().anyMatch(attachment ->
                before.stream().noneMatch(old -> Objects.equals(old.getAttachmentContentId(), attachment.getAttachmentContentId()))
                        && attachment.getCheckStatus() != null && attachment.getCheckStatus() != CheckStatus.NOTCHECKED)) {
            return false;
        }

        for (Component._Fields field : Component._Fields.values()) {
            if (field == Component._Fields.ATTACHMENTS || field == Component._Fields.PERMISSIONS
                    || field == Component._Fields.RELEASES || field == Component._Fields.DEFAULT_VENDOR
                    || field == Component._Fields.MAIN_LICENSE_IDS) {
                continue;
            }
            if (field == Component._Fields.RELEASE_IDS && !updated.isSetReleaseIds()) {
                continue;
            }
            Object originalValue = original.getFieldValue(field);
            Object updatedValue = updated.getFieldValue(field);
            if (!Objects.equals(originalValue, updatedValue)
                    && !(isEmptyValue(originalValue) && isEmptyValue(updatedValue))) {
                return false;
            }
        }
        return true;
    }

    private static boolean isEmptyValue(Object value) {
        if (value == null || "".equals(value)) {
            return true;
        }
        if (value instanceof Collection<?> collection) {
            return collection.isEmpty();
        }
        if (value instanceof Map<?, ?> map) {
            return map.values().stream().allMatch(ComponentPermissions::isEmptyValue);
        }
        return false;
    }

    private static boolean sameExistingAttachment(Attachment original, Attachment updated) {
        Attachment oldCopy = original.deepCopy();
        Attachment newCopy = updated.deepCopy();
        normalizeUncheckedAttachment(oldCopy);
        normalizeUncheckedAttachment(newCopy);
        return oldCopy.equals(newCopy);
    }

    private static void normalizeUncheckedAttachment(Attachment attachment) {
        if (attachment.getCheckStatus() == null || attachment.getCheckStatus() == CheckStatus.NOTCHECKED) {
            attachment.setCheckStatus(CheckStatus.NOTCHECKED);
            attachment.unsetCheckedBy();
            attachment.unsetCheckedTeam();
            attachment.unsetCheckedOn();
            attachment.setCheckedComment("");
        }
    }

    private boolean isEccAdmin() {
        if (isUserAtLeast(ECC_ADMIN, user)) {
            return true;
        }
        if (user == null || CommonUtils.isNullOrEmptyMap(user.getSecondaryDepartmentsAndRoles())) {
            return false;
        }

        Set<UserGroup> secondaryRoles = user.getSecondaryDepartmentsAndRoles().values().stream()
                .filter(Objects::nonNull)
                .flatMap(Set::stream)
                .collect(Collectors.toSet());
        return isUserAtLeastDesiredRoleInSecondaryGroup(ECC_ADMIN, secondaryRoles);
    }

    @Override
    protected Set<String> getContributors() {
        return moderators;
    }

    @Override
    protected Set<String> getModerators() {
        return moderators;
    }

    @Override
    protected Set<String> getSecurityResponsibles() {
        return Collections.emptySet();
    }

    @Override
    protected Set<String> getAttachmentContentIds() {
        return attachmentContentIds;
    }

    @Override
    protected Set<String> getUserEquivalentOwnerGroup() {
        Set<String> departments = new HashSet<String>();
        if (!CommonUtils.isNullOrEmptyMap(user.getSecondaryDepartmentsAndRoles())) {
            departments.addAll(user.getSecondaryDepartmentsAndRoles().keySet());
        }
        departments.add(user.getDepartment());
        if(!SW360Utils.readConfig(IS_COMPONENT_VISIBILITY_RESTRICTION_ENABLED, false)) {
            return departments;
        }
        Set<String> finalDepartments = new HashSet<String>();
        String departmentIfUserInBU = getDepartmentIfUserInBU(document, departments);
        finalDepartments.add(departmentIfUserInBU);
        return departmentIfUserInBU == null ? null : finalDepartments;
    }

    private static String getDepartmentIfUserInBU(Component document, Set<String> BUs) {
        for (String bu:BUs) {
            String buFromOrganisation = getBUFromOrganisation(bu);
            boolean isUserInBU = !isNullOrEmpty(bu) && !isNullOrEmpty(buFromOrganisation)
            && !isNullOrEmpty(document.getBusinessUnit()) && document.getBusinessUnit().equals(buFromOrganisation);
            if (isUserInBU) {
                return bu;
            }
        }

        return null;
    }
}
