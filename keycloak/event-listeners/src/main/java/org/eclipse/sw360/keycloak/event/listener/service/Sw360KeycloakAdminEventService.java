/*
SPDX-FileCopyrightText: © 2024-2026 Siemens AG
SPDX-License-Identifier: EPL-2.0
*/
package org.eclipse.sw360.keycloak.event.listener.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.eclipse.sw360.datahandler.common.ThriftEnumUtils;
import org.eclipse.sw360.datahandler.permissions.PermissionUtils;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.datahandler.thrift.users.UserGroup;
import org.eclipse.sw360.keycloak.common.Sw360UserService;
import org.eclipse.sw360.keycloak.event.model.Group;
import org.eclipse.sw360.keycloak.event.model.UserEntity;
import org.jboss.logging.Logger;
import org.keycloak.events.admin.AdminEvent;
import org.keycloak.events.admin.OperationType;
import org.keycloak.events.admin.ResourceType;
import org.keycloak.models.GroupModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.eclipse.sw360.datahandler.common.SW360Constants.TYPE_USER;
import static org.eclipse.sw360.keycloak.common.KeycloakConstants.ATTR_DEPARTMENT;
import static org.eclipse.sw360.keycloak.common.KeycloakConstants.ATTR_EXTERNAL_ID;
import static org.eclipse.sw360.keycloak.common.KeycloakConstants.DEFAULT_DEPARTMENT;
import static org.eclipse.sw360.keycloak.common.KeycloakConstants.DEFAULT_EXTERNAL_ID;
import static org.eclipse.sw360.keycloak.common.KeycloakConstants.ProviderService.LISTENER;
import static org.eclipse.sw360.keycloak.common.KeycloakConstants.REALM_SW360;

public class Sw360KeycloakAdminEventService {
    private static final Logger log = Logger.getLogger(Sw360KeycloakAdminEventService.class);
    private final ObjectMapper objectMapper;
    private final Sw360UserService userService;
    private final KeycloakSession keycloakSession;

    public Sw360KeycloakAdminEventService(
            Sw360UserService sw360UserService, ObjectMapper objectMapper,
            KeycloakSession keycloakSession
    ) {
        this.objectMapper = objectMapper;
        this.userService = sw360UserService;
        this.keycloakSession = keycloakSession;
    }

    /**
     * This method is called when an admin changes the group membership of a user
     * and updates the user group in the SW360 user database
     *
     * @param event to be triggered
     */
    public void groupMembershipOperationAdminEvent(AdminEvent event) {
        log.info("Event Resource path" + event.getResourcePath());
        String resourcePath = event.getResourcePath();
        UserModel userModel = getUserModelFromSession(resourcePath);
        if (userModel.getGroupsStream().count() > 1) {
            throw new RuntimeException("User can not have multiple groups.");
        }
        log.info("Email--->: " + userModel.getEmail());
        log.infof("Group Details:::(Group Membership Event: %s)", event.getOperationType().toString());
        Group userGroupModel;
        try {
            userGroupModel = objectMapper.readValue(event.getRepresentation(), Group.class);
            String userGroup = userGroupModel.getName();
            Optional<User> userFromSw360DB = Optional.ofNullable(
                    userService.getUserByEmail(userModel.getEmail()));
            userFromSw360DB.ifPresent(user -> {
                if (OperationType.DELETE.equals(event.getOperationType())) {
                    // While deleting, set group to default user group
                    user.setUserGroup(PermissionUtils.DEFAULT_USER_GROUP);
                } else {
                    user.setUserGroup(ThriftEnumUtils.stringToEnum(userGroup, UserGroup.class));
                }
                userService.createOrUpdateUser(user, LISTENER);
            });
        } catch (JsonProcessingException e) {
            log.error("CustomEventListenerSW360::onEvent(_,_)::Json processing error(GROUP)-->" + e);
        } catch (Exception e) {
            log.error("Error updating the user while updating the user group", e);
        }
    }

    private UserModel getUserModelFromSession(String resourcePath) {
        String userId = getUserIdfromResourcePath(resourcePath);
        RealmModel realm = keycloakSession.realms().getRealmByName(REALM_SW360);
        return keycloakSession.users().getUserById(realm, userId);
    }

    private String getUserIdfromResourcePath(String resourcePath) {
        int startIndex = resourcePath.indexOf("users/") + "users/".length();
        int endIndex = resourcePath.indexOf("/", startIndex);
        if (endIndex == -1) {
            return resourcePath.substring(startIndex);
        }
        return resourcePath.substring(startIndex, endIndex);
    }

    public void createUserOperation(AdminEvent event) {
        log.debugf("User Details:::(CREATE Event): %s" ,event.getRepresentation());
        try {
            UserEntity userEntity = objectMapper.readValue(event.getRepresentation(), UserEntity.class);
            User existingUserForAttributes = resolveExistingUserForPreservation(userEntity, false);
            User sw360User = convertEntityToUserThriftObj(userEntity, true, existingUserForAttributes);
            log.debugf("Converted Entity:: %s", sw360User);
            // Set user group if exists in CouchDB
            Optional<User> existingUser = Optional.ofNullable(userService.getUserByEmail(sw360User.getEmail()));
            existingUser.ifPresent(eu -> {
                sw360User.setUserGroup(eu.getUserGroup());
                updateKeycloakUserGroup(event, eu.getUserGroup());
            });

            Optional<User> user = Optional.ofNullable(userService.createOrUpdateUser(sw360User, LISTENER));
            user.ifPresentOrElse((u) -> {
                log.infof("Saved User Couchdb Id:: %s", u.getId());
            }, () -> {
                log.info("User not saved may be as it returned null!");
            });
        } catch (JsonMappingException e) {
            log.errorf("CustomEventListenerSW360::onEvent(_,_)::Json mapping error: %s", e);
        } catch (JsonProcessingException e) {
            log.errorf("CustomEventListenerSW360::onEvent(_,_)::Json processing error: %s", e);
        }
    }

    public void updateUserOperation(AdminEvent event) {
        log.debugf("User Details:::(Update Event): %s" ,event.getRepresentation());
        if (!event.getResourceType().equals(ResourceType.USER)) {
            log.debugf("Not designed to process resource of type: %s", event.getResourceType());
        }
        try {
            UserEntity userEntity = objectMapper.readValue(event.getRepresentation(), UserEntity.class);
            User existingUser;
            try {
                existingUser = resolveExistingUserForPreservation(userEntity, true);
            } catch (IllegalStateException e) {
                log.errorf("Skipping UPDATE admin event to avoid unsafe attribute synchronization: %s", e.getMessage());
                return;
            }
            User user = convertEntityToUserThriftObj(userEntity, true, existingUser);
            log.debugf("Converted Entity: %s" ,user);
            Optional<User> rs;
            try {
                rs = Optional.ofNullable(userService.createOrUpdateUser(user, LISTENER));
                rs.ifPresentOrElse((u) -> {
                    log.debugf("Update Status: %s" ,u);
                }, () -> {
                    log.debug("User not UPDATED may be as it returned null status!");
                });
            } catch (Exception e) {
                log.errorf("Something went wrong while updating the user %s", e);
            }
        } catch (JsonMappingException e) {
            log.errorf("CustomEventListenerSW360::onEvent(_,_)::Json mapping error--> %s" , e);
        } catch (JsonProcessingException e) {
            log.errorf("CustomEventListenerSW360::onEvent(_,_)::Json processing error--> %s" + e);
        }
    }

    public void actionUserOperation(AdminEvent event) {
        log.debugf("ActionEvent Triggered", event.getOperationType());
    }

    private User convertEntityToUserThriftObj(UserEntity userEntity,
            boolean preserveMissingAttributes, User existingUser) {
        User user = new User();
        user.setType(TYPE_USER);
        user.setEmail(userEntity.getEmail());
        if (userEntity.getFirstName() != null) {
            user.setGivenname(userEntity.getFirstName());
        }
        if (userEntity.getLastName() != null) {
            user.setLastname(userEntity.getLastName());
        }
        if (userEntity.getFirstName() != null || userEntity.getLastName() != null) {
            String first = userEntity.getFirstName() == null ? "" : userEntity.getFirstName();
            String last = userEntity.getLastName() == null ? "" : userEntity.getLastName();
            user.setFullname((first + " " + last).trim());
        }
        setDepartment(userEntity, user, preserveMissingAttributes, existingUser);
        setExternalId(userEntity, user, preserveMissingAttributes, existingUser);
        setUserGroup(userEntity, user);
        return user;
    }

    private void setUserGroup(UserEntity userEntity, User user) {
        Optional<List<String>> userGroups = Optional.ofNullable(userEntity.getGroups());
        log.debugf("User groups: %s", userGroups.map(List::toString).orElse("[]"));
        userGroups.ifPresent((ug) -> {
            ug.stream().findFirst().ifPresentOrElse((usergroup) -> {
                String groupName = usergroup.replaceFirst("/", "");
                user.setUserGroup(ThriftEnumUtils.stringToEnum(groupName, UserGroup.class));
            }, () -> {
                user.setUserGroup(PermissionUtils.DEFAULT_USER_GROUP);
            });
        });
    }

    private static void setDepartment(UserEntity userEntity, User user,
            boolean preserveMissingValue, User existingUser) {
        Map<String, List<String>> attributes = userEntity.getAttributes();
        if (attributes == null) {
            String preservedValue = preserveMissingValue ? existingDepartment(existingUser) : null;
            user.setDepartment(preservedValue != null
                    ? preservedValue
                    : Sw360KeycloakUserEventService.sanitizeDepartment(DEFAULT_DEPARTMENT));
            return;
        }

        List<String> values = attributes.get(ATTR_DEPARTMENT);
        if (hasExplicitNullList(attributes, ATTR_DEPARTMENT)) {
            String preservedValue = preserveMissingValue ? existingDepartment(existingUser) : null;
            user.setDepartment(preservedValue != null
                    ? preservedValue
                    : Sw360KeycloakUserEventService.sanitizeDepartment(DEFAULT_DEPARTMENT));
            return;
        }

        String value = firstNonBlank(values).orElse(DEFAULT_DEPARTMENT);
        user.setDepartment(Sw360KeycloakUserEventService.sanitizeDepartment(value));
    }

    private static void setExternalId(UserEntity userEntity, User user,
            boolean preserveMissingValue, User existingUser) {
        Map<String, List<String>> attributes = userEntity.getAttributes();
        if (attributes == null) {
            String preservedValue = preserveMissingValue ? existingExternalId(existingUser) : null;
            user.setExternalid(preservedValue != null
                    ? preservedValue
                    : Sw360KeycloakUserEventService.sanitizeExternalId(DEFAULT_EXTERNAL_ID));
            return;
        }

        List<String> values = attributes.get(ATTR_EXTERNAL_ID);
        if (hasExplicitNullList(attributes, ATTR_EXTERNAL_ID)) {
            String preservedValue = preserveMissingValue ? existingExternalId(existingUser) : null;
            user.setExternalid(preservedValue != null
                    ? preservedValue
                    : Sw360KeycloakUserEventService.sanitizeExternalId(DEFAULT_EXTERNAL_ID));
            return;
        }

        String value = firstNonBlank(values).orElse(DEFAULT_EXTERNAL_ID);
        user.setExternalid(Sw360KeycloakUserEventService.sanitizeExternalId(value));
    }

    private static String existingDepartment(User existingUser) {
        if (existingUser == null || existingUser.getDepartment() == null
                || existingUser.getDepartment().isBlank()) {
            return null;
        }
        return existingUser.getDepartment();
    }

    private static String existingExternalId(User existingUser) {
        if (existingUser == null || existingUser.getExternalid() == null
                || existingUser.getExternalid().isBlank()) {
            return null;
        }
        return existingUser.getExternalid();
    }

    private static Optional<String> firstNonBlank(List<String> values) {
        if (values == null) {
            return Optional.empty();
        }
        return values.stream()
                .filter(value -> value != null && !value.isBlank())
                .findFirst();
    }

    private User resolveExistingUserForPreservation(UserEntity userEntity, boolean failWhenIdentityUnresolvable) {
        if (!needsExistingUser(userEntity)) {
            return null;
        }

        User existingUser = userService.getUserByEmail(userEntity.getEmail());
        if (existingUser != null) {
            return existingUser;
        }

        String externalId = usableExternalIdFromEvent(userEntity);
        if (externalId != null) {
            existingUser = userService.getUserByEmailOrExternalId(externalId);
            if (existingUser != null) {
                log.debugf("Resolved existing user for UPDATE preservation via external ID: %s", externalId);
                return existingUser;
            }

            // Both email and the usable external ID were checked and no existing user was found.
            // There is no existing record to preserve from, so defaults may be applied safely.
            log.debugf("No existing SW360 user found by email or external ID '%s' during attribute preservation; "
                    + "defaulting missing attributes.", externalId);
            return null;
        }

        if (failWhenIdentityUnresolvable) {
            throw new IllegalStateException(
                    "Cannot safely preserve missing Keycloak admin-event attributes for UPDATE because no existing "
                            + "SW360 user could be resolved by email and the event did not contain a usable external ID.");
        }
        return null;
    }

    private static String usableExternalIdFromEvent(UserEntity userEntity) {
        Map<String, List<String>> attributes = userEntity.getAttributes();
        if (attributes == null) {
            return null;
        }

        List<String> values = attributes.get(ATTR_EXTERNAL_ID);
        if (hasExplicitNullList(attributes, ATTR_EXTERNAL_ID)) {
            return null;
        }

        Optional<String> nonBlank = firstNonBlank(values).map(String::trim);
        if (nonBlank.isEmpty()) {
            return null;
        }
        String externalId = nonBlank.get();
        return Sw360UserService.isUsableExternalId(externalId) ? externalId : null;
    }

    private static boolean needsExistingUser(UserEntity userEntity) {
        Map<String, List<String>> attributes = userEntity.getAttributes();
        if (attributes == null) {
            return true;
        }
        return hasExplicitNullList(attributes, ATTR_DEPARTMENT)
                || hasExplicitNullList(attributes, ATTR_EXTERNAL_ID);
    }

    private static boolean hasExplicitNullList(Map<String, List<String>> attributes, String attributeName) {
        return attributes.containsKey(attributeName) && attributes.get(attributeName) == null;
    }

    /**
     * User was created in CouchDB (prob by SW360 application). Update
     * KeyCloak's user model to have the group membership from CouchDB values.
     * @param event     Event which is triggered.
     * @param userGroup New UserGroup to assign to KC user
     */
    private void updateKeycloakUserGroup(@Nonnull AdminEvent event, @Nonnull UserGroup userGroup) {
        String resourcePath = event.getResourcePath();
        RealmModel realm = keycloakSession.realms().getRealmByName(REALM_SW360);
        UserModel userModel = getUserModelFromSession(event.getResourcePath());

        if (userModel != null) {
            String groupName = userGroup.toString();
            Optional<GroupModel> groupModel = realm.getGroupsStream()
                    .filter(g -> g.getName().equalsIgnoreCase(groupName))
                    .findFirst();

            groupModel.ifPresent(g -> {
                if (!userModel.isMemberOf(g)) {
                    userModel.getGroupsStream().forEach(userModel::leaveGroup);
                    userModel.joinGroup(g);
                    log.infof("Updated KeyCloak user group to %s for user %s", groupName, userModel.getEmail());
                }
            });

            if (groupModel.isEmpty()) {
                log.warnf("Group %s not found in KeyCloak", groupName);
            }
        } else {
            log.warnf("User with id %s not found in Keycloak", getUserIdfromResourcePath(resourcePath));
        }
    }
}
