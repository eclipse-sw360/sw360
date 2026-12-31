/*
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.keycloak.event.listener.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.datahandler.thrift.users.UserGroup;
import org.eclipse.sw360.keycloak.common.Sw360UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.keycloak.events.admin.AdminEvent;
import org.keycloak.events.admin.OperationType;
import org.keycloak.events.admin.ResourceType;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.RealmProvider;
import org.keycloak.models.UserProvider;
import org.mockito.ArgumentCaptor;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.eclipse.sw360.keycloak.common.KeycloakConstants.*;
import static org.eclipse.sw360.keycloak.common.KeycloakConstants.ProviderService.LISTENER;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Regression coverage for missing and empty Keycloak admin-event attributes.
 *
 * <p>The tests deliberately use a real {@link ObjectMapper} and exercise the
 * production conversion path. Only the SW360 persistence service and the
 * Keycloak session are mocked, so assertions describe the {@link User} actually
 * handed to {@code createOrUpdateUser()}.</p>
 */
class Sw360KeycloakAdminEventServiceTest {

    private static final String TEST_EMAIL = "test.user@example.com";
    private static final String TEST_DEPARTMENT = "Engineering";
    private static final String TEST_EXTERNAL_ID = "GID-123";
    private static final String EXISTING_DEPARTMENT = "Legacy Department";
    private static final String EXISTING_EXTERNAL_ID = "GID-OLD";
    private static final String USER_ID = "keycloak-user-id";

    private Sw360UserService userService;
    private ObjectMapper objectMapper;
    private KeycloakSession keycloakSession;
    private RealmProvider realmProvider;
    private RealmModel realmModel;
    private UserProvider userProvider;
    private Sw360KeycloakAdminEventService service;

    @BeforeEach
    void setUp() {
        userService = mock(Sw360UserService.class);
        objectMapper = new ObjectMapper();
        keycloakSession = mock(KeycloakSession.class);
        realmProvider = mock(RealmProvider.class);
        realmModel = mock(RealmModel.class);
        userProvider = mock(UserProvider.class);

        when(keycloakSession.realms()).thenReturn(realmProvider);
        when(keycloakSession.users()).thenReturn(userProvider);
        when(realmProvider.getRealmByName(REALM_SW360)).thenReturn(realmModel);

        service = new Sw360KeycloakAdminEventService(userService, objectMapper, keycloakSession);
    }

    @Test
    void shouldPreserveExistingDepartmentAndExternalId_whenCreateOmitsAttributesAndUserExists() throws Exception {
        when(userService.getUserByEmail(TEST_EMAIL)).thenReturn(existingUser());

        service.createUserOperation(adminEvent(representation(null), OperationType.CREATE));

        User captured = captureUpsertedUser();
        assertAll(
                () -> assertEquals(TEST_EMAIL, captured.getEmail()),
                () -> assertTrue(captured.isSetDepartment(), "department must always be set for Thrift"),
                () -> assertEquals(EXISTING_DEPARTMENT, captured.getDepartment()),
                () -> assertEquals(EXISTING_EXTERNAL_ID, captured.getExternalid())
        );
    }

    @Test
    void shouldApplyDefaults_whenCreateHasNullAttributesAndNoExistingUser() throws Exception {
        service.createUserOperation(adminEvent(representation("null"), OperationType.CREATE));

        assertUpsertedUser(defaultDepartment(), DEFAULT_EXTERNAL_ID);
    }

    @Test
    void shouldApplyDefaults_whenCreateHasEmptyAttributesMap() throws Exception {
        when(userService.getUserByEmail(TEST_EMAIL)).thenReturn(existingUser());

        service.createUserOperation(adminEvent(representation("{}"), OperationType.CREATE));

        assertUpsertedUser(defaultDepartment(), DEFAULT_EXTERNAL_ID);
    }

    @Test
    void shouldDefaultDepartment_whenCreateOmitsDepartmentKey() throws Exception {
        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_EXTERNAL_ID, values(TEST_EXTERNAL_ID));

        service.createUserOperation(adminEvent(representation(attributesJson(attributes)), OperationType.CREATE));

        assertUpsertedUser(defaultDepartment(), TEST_EXTERNAL_ID);
    }

    @Test
    void shouldDefaultExternalId_whenCreateOmitsExternalIdKey() throws Exception {
        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_DEPARTMENT, values(TEST_DEPARTMENT));

        service.createUserOperation(adminEvent(representation(attributesJson(attributes)), OperationType.CREATE));

        assertUpsertedUser(mappedDepartment(TEST_DEPARTMENT), DEFAULT_EXTERNAL_ID);
    }

    @Test
    void shouldDefaultDepartment_whenCreateDepartmentListIsNull() throws Exception {
        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_DEPARTMENT, null);
        attributes.put(ATTR_EXTERNAL_ID, values(TEST_EXTERNAL_ID));

        service.createUserOperation(adminEvent(representation(attributesJson(attributes)), OperationType.CREATE));

        assertUpsertedUser(defaultDepartment(), TEST_EXTERNAL_ID);
    }

    @Test
    void shouldDefaultExternalId_whenCreateExternalIdListIsNull() throws Exception {
        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_DEPARTMENT, values(TEST_DEPARTMENT));
        attributes.put(ATTR_EXTERNAL_ID, null);

        service.createUserOperation(adminEvent(representation(attributesJson(attributes)), OperationType.CREATE));

        assertUpsertedUser(mappedDepartment(TEST_DEPARTMENT), DEFAULT_EXTERNAL_ID);
    }

    @Test
    void shouldApplyDefaults_whenCreateAttributeListsAreEmpty() throws Exception {
        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_DEPARTMENT, List.of());
        attributes.put(ATTR_EXTERNAL_ID, List.of());

        service.createUserOperation(adminEvent(representation(attributesJson(attributes)), OperationType.CREATE));

        assertUpsertedUser(defaultDepartment(), DEFAULT_EXTERNAL_ID);
    }

    @Test
    void shouldApplyDefaults_whenCreateAttributeListsAreNullOnly() throws Exception {
        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_DEPARTMENT, values((String) null));
        attributes.put(ATTR_EXTERNAL_ID, values((String) null));

        service.createUserOperation(adminEvent(representation(attributesJson(attributes)), OperationType.CREATE));

        assertUpsertedUser(defaultDepartment(), DEFAULT_EXTERNAL_ID);
    }

    @Test
    void shouldApplyDefaults_whenCreateAttributeListsAreBlankOnly() throws Exception {
        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_DEPARTMENT, values("   "));
        attributes.put(ATTR_EXTERNAL_ID, values("\t"));

        service.createUserOperation(adminEvent(representation(attributesJson(attributes)), OperationType.CREATE));

        assertUpsertedUser(defaultDepartment(), DEFAULT_EXTERNAL_ID);
    }

    @Test
    void shouldSynchronizeValues_whenCreateHasValidDepartmentAndExternalId() throws Exception {
        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_DEPARTMENT, values(TEST_DEPARTMENT));
        attributes.put(ATTR_EXTERNAL_ID, values(TEST_EXTERNAL_ID));

        service.createUserOperation(adminEvent(representation(attributesJson(attributes)), OperationType.CREATE));

        assertUpsertedUser(mappedDepartment(TEST_DEPARTMENT), TEST_EXTERNAL_ID);
    }

    @Test
    void shouldUseFirstNonBlankValue_whenCreateListsMixBlankAndValidValues() throws Exception {
        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_DEPARTMENT, values("  ", TEST_DEPARTMENT, "Ignored Department"));
        attributes.put(ATTR_EXTERNAL_ID, values(null, "\t", TEST_EXTERNAL_ID, "GID-IGNORED"));

        service.createUserOperation(adminEvent(representation(attributesJson(attributes)), OperationType.CREATE));

        assertUpsertedUser(mappedDepartment(TEST_DEPARTMENT), TEST_EXTERNAL_ID);
    }

    @Test
    void shouldPreserveExistingValues_whenUpdateOmitsAttributesAndUserExists() throws Exception {
        when(userService.getUserByEmail(TEST_EMAIL)).thenReturn(existingUser());

        service.updateUserOperation(adminEvent(representation(null), OperationType.UPDATE));

        assertUpsertedUser(EXISTING_DEPARTMENT, EXISTING_EXTERNAL_ID);
    }

    @Test
    void shouldSkipUpdate_whenAttributesAreOmittedAndIdentityCannotBeResolved() {
        AdminEvent event = adminEvent(representation(null), OperationType.UPDATE);

        assertDoesNotThrow(() -> service.updateUserOperation(event));

        verify(userService).getUserByEmail(TEST_EMAIL);
        verify(userService, never()).getUserByEmailOrExternalId(anyString());
        verify(userService, never()).createOrUpdateUser(any(User.class), eq(LISTENER));
    }

    @Test
    void shouldApplyDefaults_whenUpdateHasEmptyAttributesMapEvenIfUserExists() throws Exception {
        when(userService.getUserByEmail(TEST_EMAIL)).thenReturn(existingUser());

        service.updateUserOperation(adminEvent(representation("{}"), OperationType.UPDATE));

        assertUpsertedUser(defaultDepartment(), DEFAULT_EXTERNAL_ID);
    }

    @Test
    void shouldPreserveExistingDepartment_whenUpdateDepartmentListIsNull() throws Exception {
        when(userService.getUserByEmail(TEST_EMAIL)).thenReturn(existingUser());
        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_DEPARTMENT, null);
        attributes.put(ATTR_EXTERNAL_ID, values(TEST_EXTERNAL_ID));

        service.updateUserOperation(adminEvent(representation(attributesJson(attributes)), OperationType.UPDATE));

        assertUpsertedUser(EXISTING_DEPARTMENT, TEST_EXTERNAL_ID);
    }

    @Test
    void shouldPreserveExistingExternalId_whenUpdateExternalIdListIsNull() throws Exception {
        when(userService.getUserByEmail(TEST_EMAIL)).thenReturn(existingUser());
        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_DEPARTMENT, values(TEST_DEPARTMENT));
        attributes.put(ATTR_EXTERNAL_ID, null);

        service.updateUserOperation(adminEvent(representation(attributesJson(attributes)), OperationType.UPDATE));

        assertUpsertedUser(mappedDepartment(TEST_DEPARTMENT), EXISTING_EXTERNAL_ID);
    }

    @Test
    void shouldPreserveDepartment_whenUpdateEmailChangedAndExternalIdFallbackResolvesUser() throws Exception {
        String changedEmail = "new.user@example.com";
        when(userService.getUserByEmail(changedEmail)).thenReturn(null);
        when(userService.getUserByEmailOrExternalId(TEST_EXTERNAL_ID)).thenReturn(existingUser());

        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_DEPARTMENT, null);
        attributes.put(ATTR_EXTERNAL_ID, values(TEST_EXTERNAL_ID));

        service.updateUserOperation(adminEvent(representation(changedEmail, attributesJson(attributes)), OperationType.UPDATE));

        User captured = captureUpsertedUser();
        assertAll(
                () -> assertEquals(changedEmail, captured.getEmail()),
                () -> assertTrue(captured.isSetDepartment(), "department must always be set for Thrift"),
                () -> assertEquals(EXISTING_DEPARTMENT, captured.getDepartment()),
                () -> assertEquals(TEST_EXTERNAL_ID, captured.getExternalid())
        );
        verify(userService).getUserByEmail(changedEmail);
        verify(userService).getUserByEmailOrExternalId(TEST_EXTERNAL_ID);
    }

    @Test
    void shouldSkipUpdate_whenEmailChangedAndExternalIdIsNullListWithoutUsableIdentity() throws Exception {
        String changedEmail = "new.user@example.com";
        when(userService.getUserByEmail(changedEmail)).thenReturn(null);

        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_DEPARTMENT, values(TEST_DEPARTMENT));
        attributes.put(ATTR_EXTERNAL_ID, null);

        AdminEvent event = adminEvent(representation(changedEmail, attributesJson(attributes)), OperationType.UPDATE);

        assertDoesNotThrow(() -> service.updateUserOperation(event));
        verify(userService).getUserByEmail(changedEmail);
        verify(userService, never()).getUserByEmailOrExternalId(anyString());
        verify(userService, never()).createOrUpdateUser(any(User.class), eq(LISTENER));
    }

    @Test
    void shouldApplyDefaults_whenUpdateDepartmentListIsNullAndNoExistingUserResolvedByExternalId() throws Exception {
        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_DEPARTMENT, null);
        attributes.put(ATTR_EXTERNAL_ID, values(TEST_EXTERNAL_ID));

        service.updateUserOperation(adminEvent(representation(attributesJson(attributes)), OperationType.UPDATE));

        assertUpsertedUser(defaultDepartment(), TEST_EXTERNAL_ID);
        verify(userService).getUserByEmail(TEST_EMAIL);
        verify(userService).getUserByEmailOrExternalId(TEST_EXTERNAL_ID);
    }

    @Test
    void shouldSkipUpdate_whenExternalIdListIsNullAndIdentityCannotBeResolved() throws Exception {
        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_DEPARTMENT, values(TEST_DEPARTMENT));
        attributes.put(ATTR_EXTERNAL_ID, null);

        AdminEvent event = adminEvent(representation(attributesJson(attributes)), OperationType.UPDATE);

        assertDoesNotThrow(() -> service.updateUserOperation(event));
        verify(userService).getUserByEmail(TEST_EMAIL);
        verify(userService, never()).getUserByEmailOrExternalId(anyString());
        verify(userService, never()).createOrUpdateUser(any(User.class), eq(LISTENER));
    }

    @Test
    void shouldApplyDefaults_whenUpdateAttributeListsAreEmptyEvenIfUserExists() throws Exception {
        when(userService.getUserByEmail(TEST_EMAIL)).thenReturn(existingUser());
        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_DEPARTMENT, List.of());
        attributes.put(ATTR_EXTERNAL_ID, List.of());

        service.updateUserOperation(adminEvent(representation(attributesJson(attributes)), OperationType.UPDATE));

        assertUpsertedUser(defaultDepartment(), DEFAULT_EXTERNAL_ID);
    }

    @Test
    void shouldApplyDefaults_whenUpdateAttributeListsAreNullOnlyEvenIfUserExists() throws Exception {
        when(userService.getUserByEmail(TEST_EMAIL)).thenReturn(existingUser());
        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_DEPARTMENT, values((String) null));
        attributes.put(ATTR_EXTERNAL_ID, values((String) null));

        service.updateUserOperation(adminEvent(representation(attributesJson(attributes)), OperationType.UPDATE));

        assertUpsertedUser(defaultDepartment(), DEFAULT_EXTERNAL_ID);
    }

    @Test
    void shouldApplyDefaults_whenUpdateAttributeListsAreBlankOnlyEvenIfUserExists() throws Exception {
        when(userService.getUserByEmail(TEST_EMAIL)).thenReturn(existingUser());
        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_DEPARTMENT, values("  "));
        attributes.put(ATTR_EXTERNAL_ID, values("\t"));

        service.updateUserOperation(adminEvent(representation(attributesJson(attributes)), OperationType.UPDATE));

        assertUpsertedUser(defaultDepartment(), DEFAULT_EXTERNAL_ID);
    }

    @Test
    void shouldSynchronizeDepartmentAndDefaultExternalId_whenUpdateOmitsExternalIdKey() throws Exception {
        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_DEPARTMENT, values(TEST_DEPARTMENT));

        service.updateUserOperation(adminEvent(representation(attributesJson(attributes)), OperationType.UPDATE));

        assertUpsertedUser(mappedDepartment(TEST_DEPARTMENT), DEFAULT_EXTERNAL_ID);
    }

    @Test
    void shouldSynchronizeExternalIdAndDefaultDepartment_whenUpdateOmitsDepartmentKey() throws Exception {
        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_EXTERNAL_ID, values(TEST_EXTERNAL_ID));

        service.updateUserOperation(adminEvent(representation(attributesJson(attributes)), OperationType.UPDATE));

        assertUpsertedUser(defaultDepartment(), TEST_EXTERNAL_ID);
    }

    @Test
    void shouldSynchronizeBothValues_whenUpdateHasValidDepartmentAndExternalId() throws Exception {
        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_DEPARTMENT, values(TEST_DEPARTMENT));
        attributes.put(ATTR_EXTERNAL_ID, values(TEST_EXTERNAL_ID));

        service.updateUserOperation(adminEvent(representation(attributesJson(attributes)), OperationType.UPDATE));

        assertUpsertedUser(mappedDepartment(TEST_DEPARTMENT), TEST_EXTERNAL_ID);
    }

    @Test
    void shouldUseFirstNonBlankValue_whenUpdateListsMixBlankAndValidValues() throws Exception {
        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_DEPARTMENT, values("  ", TEST_DEPARTMENT));
        attributes.put(ATTR_EXTERNAL_ID, values(null, "\t", TEST_EXTERNAL_ID));

        service.updateUserOperation(adminEvent(representation(attributesJson(attributes)), OperationType.UPDATE));

        assertUpsertedUser(mappedDepartment(TEST_DEPARTMENT), TEST_EXTERNAL_ID);
    }

    @Test
    void shouldNotOverwriteNameWithNulls_whenUpdatePayloadOmitsFirstAndLastName() throws Exception {
        when(userService.getUserByEmail(TEST_EMAIL)).thenReturn(existingUser()
                .setGivenname("John")
                .setLastname("Doe")
                .setFullname("John Doe"));
        Map<String, List<String>> attributes = new LinkedHashMap<>();
        attributes.put(ATTR_DEPARTMENT, values(TEST_DEPARTMENT));
        attributes.put(ATTR_EXTERNAL_ID, values(TEST_EXTERNAL_ID));
        String representation = "{\"id\":\"" + USER_ID + "\",\"username\":\"" + TEST_EMAIL + "\","
                + "\"email\":\"" + TEST_EMAIL + "\",\"attributes\":" + attributesJson(attributes) + "}";

        service.updateUserOperation(adminEvent(representation, OperationType.UPDATE));

        User captured = captureUpsertedUser();
        assertAll(
                () -> assertEquals(mappedDepartment(TEST_DEPARTMENT), captured.getDepartment()),
                () -> assertEquals(TEST_EXTERNAL_ID, captured.getExternalid()),
                () -> assertFalse(captured.isSetGivenname(), "missing givenname must not overwrite existing value"),
                () -> assertFalse(captured.isSetLastname(), "missing lastname must not overwrite existing value"),
                () -> assertFalse(captured.isSetFullname(), "missing fullname must not become \"null null\""),
                () -> assertNull(captured.getGivenname()),
                () -> assertNull(captured.getLastname()),
                () -> assertNull(captured.getFullname())
        );
    }

    private void assertUpsertedUser(String expectedDepartment, String expectedExternalId) {
        User captured = captureUpsertedUser();
        assertAll(
                () -> assertEquals(TEST_EMAIL, captured.getEmail()),
                () -> assertTrue(captured.isSetDepartment(), "department must always be set for Thrift"),
                () -> assertEquals(expectedDepartment, captured.getDepartment()),
                () -> assertEquals(expectedExternalId, captured.getExternalid())
        );
    }

    private User captureUpsertedUser() {
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userService).createOrUpdateUser(userCaptor.capture(), eq(LISTENER));
        return userCaptor.getValue();
    }

    private AdminEvent adminEvent(String representation, OperationType operationType) {
        AdminEvent event = mock(AdminEvent.class);
        when(event.getRepresentation()).thenReturn(representation);
        when(event.getResourceType()).thenReturn(ResourceType.USER);
        when(event.getOperationType()).thenReturn(operationType);
        when(event.getResourcePath()).thenReturn("users/" + USER_ID);
        return event;
    }

    private String representation(String attributesJson) {
        return representation(TEST_EMAIL, attributesJson);
    }

    private String representation(String email, String attributesJson) {
        String json = "{\"id\":\"" + USER_ID + "\",\"username\":\"" + email + "\","
                + "\"email\":\"" + email + "\",\"firstName\":\"Test\",\"lastName\":\"User\"";
        if (attributesJson != null) {
            json += ",\"attributes\":" + attributesJson;
        }
        return json + "}";
    }

    private String attributesJson(Map<String, List<String>> attributes) throws JsonProcessingException {
        return objectMapper.writeValueAsString(attributes);
    }

    private static User existingUser() {
        return new User()
                .setId("sw360-user-id")
                .setRevision("1-abc")
                .setEmail(TEST_EMAIL)
                .setDepartment(EXISTING_DEPARTMENT)
                .setExternalid(EXISTING_EXTERNAL_ID)
                .setUserGroup(UserGroup.USER);
    }

    private static List<String> values(String... values) {
        return Arrays.asList(values);
    }

    private static String defaultDepartment() {
        return OrganizationMapper.mapOrganizationName(DEFAULT_DEPARTMENT);
    }

    private static String mappedDepartment(String department) {
        return OrganizationMapper.mapOrganizationName(department);
    }
}
