/*
 * Copyright Rohit Borra, 2025. Part of the SW360 GSOC Project.
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.rest.resourceserver.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.thrift.TException;
import org.eclipse.sw360.datahandler.thrift.ModerationState;
import org.eclipse.sw360.datahandler.thrift.PaginationData;
import org.eclipse.sw360.datahandler.thrift.RequestStatus;
import org.eclipse.sw360.datahandler.thrift.Visibility;
import org.eclipse.sw360.datahandler.thrift.moderation.DocumentType;
import org.eclipse.sw360.datahandler.thrift.moderation.ModerationRequest;
import org.eclipse.sw360.datahandler.thrift.projects.Project;
import org.eclipse.sw360.datahandler.thrift.projects.ProjectClearingState;
import org.eclipse.sw360.datahandler.thrift.spdx.annotations.Annotations;
import org.eclipse.sw360.datahandler.thrift.spdx.documentcreationinformation.CheckSum;
import org.eclipse.sw360.datahandler.thrift.spdx.documentcreationinformation.Creator;
import org.eclipse.sw360.datahandler.thrift.spdx.documentcreationinformation.DocumentCreationInformation;
import org.eclipse.sw360.datahandler.thrift.spdx.spdxdocument.SPDXDocument;
import org.eclipse.sw360.datahandler.thrift.spdx.spdxpackageinfo.PackageInformation;
import org.eclipse.sw360.datahandler.thrift.spdx.spdxpackageinfo.PackageVerificationCode;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.datahandler.thrift.users.UserGroup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willReturn;

public class ModerationRequestTest extends TestIntegrationBase {

    @Value("${local.server.port}")
    private int port;

    private User adminUser;
    private ModerationRequest openMr;

    @BeforeEach
    public void setUp() throws TException {
        adminUser = new User();
        adminUser.setEmail("admin@sw360.org");
        adminUser.setId("123456789");
        adminUser.setUserGroup(UserGroup.ADMIN);
        given(userServiceMock.getUserByEmailOrExternalId(anyString())).willReturn(adminUser);
        given(userServiceMock.getUserByEmail(anyString())).willReturn(adminUser);

        openMr = new ModerationRequest();
        openMr.setId("MR-1");
        openMr.setDocumentId("R-1");
        openMr.setDocumentType(DocumentType.RELEASE);
        openMr.setRequestingUser("admin@sw360.org");
        Set<String> moderators = new HashSet<>();
        moderators.add("admin@sw360.org");
        openMr.setModerators(moderators);
        openMr.setModerationState(ModerationState.INPROGRESS);

        // Stubs for embedding calls in controller when fetching by ID
        given(projectServiceMock.getProjectForUserById(anyString(), any())).willReturn(new org.eclipse.sw360.datahandler.thrift.projects.Project());
        given(releaseServiceMock.getReleaseForUserById(anyString(), any())).willReturn(new org.eclipse.sw360.datahandler.thrift.components.Release());
        willReturn(new org.eclipse.sw360.datahandler.thrift.components.Component()).given(componentServiceMock).getComponentForUserById(anyString(), any());
    }

    @Test
    public void should_get_moderation_request_by_id() throws IOException, TException {
        given(moderationServiceMock.getModerationRequestById(anyString())).willReturn(openMr);

        HttpHeaders headers = getHeaders(port);
        HttpEntity<Void> request = new HttpEntity<>(headers);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/MR-1",
                HttpMethod.GET,
                request,
                String.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assert response.getBody() != null;
        assertTrue(response.getBody().contains("MR-1"));
        assertTrue(response.getBody().contains("requestingUser"));
    }

    @Test
    public void should_patch_accept_moderation_request() throws IOException, TException {
        given(moderationServiceMock.getModerationRequestById(anyString())).willReturn(openMr);
        given(moderationServiceMock.acceptRequest(any(), anyString(), any())).willReturn(ModerationState.APPROVED);

        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);
        Map<String, Object> patch = new HashMap<>();
        patch.put("action", "ACCEPT");
        patch.put("comment", "ok");
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(patch, headers);

        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/MR-1",
                HttpMethod.PATCH,
                request,
                String.class
        );

        assertEquals(HttpStatus.ACCEPTED, response.getStatusCode());
        assert response.getBody() != null;
        assertTrue(response.getBody().contains("APPROVED"));
    }

    @Test
    public void should_patch_reject_moderation_request() throws IOException, TException {
        given(moderationServiceMock.getModerationRequestById(anyString())).willReturn(openMr);
        given(moderationServiceMock.rejectRequest(any(), anyString(), any())).willReturn(ModerationState.REJECTED);

        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);
        Map<String, Object> patch = new HashMap<>();
        patch.put("action", "REJECT");
        patch.put("comment", "nope");
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(patch, headers);

        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/MR-1",
                HttpMethod.PATCH,
                request,
                String.class
        );

        assertEquals(HttpStatus.ACCEPTED, response.getStatusCode());
        assert response.getBody() != null;
        assertTrue(response.getBody().contains("REJECTED"));
    }

    @Test
    public void should_patch_unassign_moderation_request() throws IOException, TException {
        given(moderationServiceMock.getModerationRequestById(anyString())).willReturn(openMr);
        given(moderationServiceMock.removeMeFromModerators(any(), any())).willReturn(ModerationState.PENDING);

        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);
        Map<String, Object> patch = new HashMap<>();
        patch.put("action", "UNASSIGN");
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(patch, headers);

        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/MR-1",
                HttpMethod.PATCH,
                request,
                String.class
        );

        assertEquals(HttpStatus.ACCEPTED, response.getStatusCode());
        assert response.getBody() != null;
        assertTrue(response.getBody().contains("PENDING"));
    }

    @Test
    public void should_patch_assign_moderation_request() throws IOException, TException {
        given(moderationServiceMock.getModerationRequestById(anyString())).willReturn(openMr);
        given(moderationServiceMock.assignRequest(any(), any())).willReturn(ModerationState.INPROGRESS);

        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);
        Map<String, Object> patch = new HashMap<>();
        patch.put("action", "ASSIGN");
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(patch, headers);

        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/MR-1",
                HttpMethod.PATCH,
                request,
                String.class
        );

        assertEquals(HttpStatus.ACCEPTED, response.getStatusCode());
        assert response.getBody() != null;
        assertTrue(response.getBody().contains("INPROGRESS"));
    }

    @Test
    public void should_patch_postpone_moderation_request() throws IOException, TException {
        given(moderationServiceMock.getModerationRequestById(anyString())).willReturn(openMr);
        given(moderationServiceMock.postponeRequest(any(), anyString())).willReturn(ModerationState.INPROGRESS);

        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);
        Map<String, Object> patch = new HashMap<>();
        patch.put("action", "POSTPONE");
        patch.put("comment", "later");
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(patch, headers);

        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/MR-1",
                HttpMethod.PATCH,
                request,
                String.class
        );

        assertEquals(HttpStatus.ACCEPTED, response.getStatusCode());
        assert response.getBody() != null;
        assertTrue(response.getBody().contains("INPROGRESS"));
    }

    @Test
    public void should_error_when_action_invalid() throws IOException, TException {
        given(moderationServiceMock.getModerationRequestById(anyString())).willReturn(openMr);

        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);
        Map<String, Object> patch = new HashMap<>();
        // leave empty to trigger invalid action
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(patch, headers);

        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/MR-1",
                HttpMethod.PATCH,
                request,
                String.class
        );

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    public void should_delete_moderation_request_info() throws IOException, TException {
        given(moderationServiceMock.getModerationRequestById(anyString())).willReturn(openMr);
        given(moderationServiceMock.deleteModerationRequestInfo(any(), anyString(), any())).willReturn(RequestStatus.SUCCESS);

        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);
        java.util.List<String> ids = java.util.List.of("MR-1");
        HttpEntity<java.util.List<String>> request = new HttpEntity<>(ids, headers);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/delete",
                HttpMethod.DELETE,
                request,
                String.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assert response.getBody() != null;
        assertTrue(response.getBody().contains("deleted"));
    }

    @Test
    public void should_conflict_when_permission_denied_in_delete() throws IOException, TException {
        given(moderationServiceMock.getModerationRequestById(anyString())).willReturn(openMr);
        given(moderationServiceMock.deleteModerationRequestInfo(any(), anyString(), any())).willReturn(RequestStatus.FAILURE);

        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);
        java.util.List<String> ids = new java.util.ArrayList<>(java.util.List.of("MR-1"));
        HttpEntity<java.util.List<String>> request = new HttpEntity<>(ids, headers);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/delete",
                HttpMethod.DELETE,
                request,
                String.class
        );

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assert response.getBody() != null;
        assertTrue(response.getBody().contains("permission"));
    }

    @Test
    public void should_conflict_when_some_deleted_and_some_open() throws IOException, TException {
        given(moderationServiceMock.getModerationRequestById(anyString())).willReturn(openMr);
        // First id returns SUCCESS, second returns null (open state)
        given(moderationServiceMock.deleteModerationRequestInfo(any(), anyString(), any()))
                .willReturn(RequestStatus.SUCCESS)
                .willReturn(null);

        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);
        java.util.List<String> ids = new java.util.ArrayList<>(java.util.List.of("MR-1", "MR-2"));
        HttpEntity<java.util.List<String>> request = new HttpEntity<>(ids, headers);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/delete",
                HttpMethod.DELETE,
                request,
                String.class
        );

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assert response.getBody() != null;
        assertTrue(response.getBody().contains("Some requests were deleted"));
    }

    @Test
    public void should_conflict_when_open_or_no_permission_generic() throws IOException, TException {
        given(moderationServiceMock.getModerationRequestById(anyString())).willReturn(openMr);
        given(moderationServiceMock.deleteModerationRequestInfo(any(), anyString(), any())).willReturn(null);

        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);
        java.util.List<String> ids = new java.util.ArrayList<>(java.util.List.of("MR-1"));
        HttpEntity<java.util.List<String>> request = new HttpEntity<>(ids, headers);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/delete",
                HttpMethod.DELETE,
                request,
                String.class
        );

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    }

    @Test
    public void should_conflict_when_invalid_ids_in_delete() throws IOException, TException {
        given(moderationServiceMock.getModerationRequestById(anyString()))
                .willThrow(new org.springframework.data.rest.webmvc.ResourceNotFoundException("not found"));

        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);
        java.util.List<String> ids = new java.util.ArrayList<>(java.util.List.of("MR-unknown"));
        HttpEntity<java.util.List<String>> request = new HttpEntity<>(ids, headers);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/delete",
                HttpMethod.DELETE,
                request,
                String.class
        );

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assert response.getBody() != null;
        assertTrue(response.getBody().contains("invalid"));
    }

    @Test
    public void should_bad_request_when_delete_no_ids() throws IOException, TException {
        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);
        java.util.List<String> ids = new java.util.ArrayList<>();
        HttpEntity<java.util.List<String>> request = new HttpEntity<>(ids, headers);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/delete",
                HttpMethod.DELETE,
                request,
                String.class
        );

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    public void should_validate_ok_when_write_allowed() throws IOException, TException {
        // Component path
        given(componentServiceMock.getComponentForUserById(anyString(), any())).willReturn(new org.eclipse.sw360.datahandler.thrift.components.Component());

        HttpHeaders headers = getHeaders(port);
        HttpEntity<Void> request = new HttpEntity<>(headers);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/validate?entityType=COMPONENT&entityId=C-1",
                HttpMethod.POST,
                request,
                String.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    public void should_validate_ok_for_project_primary_group_clearing_admin() throws IOException, TException {
        assertProjectValidation("DE PT BU PRIMARY", UserGroup.CLEARING_ADMIN, Map.of(), HttpStatus.OK);
    }

    @Test
    public void should_validate_ok_for_project_secondary_group_clearing_admin() throws IOException, TException {
        assertProjectValidation("OT HER BU", UserGroup.USER,
                Map.of("DE PT BU SECONDARY", Set.of(UserGroup.CLEARING_ADMIN)), HttpStatus.OK);
    }

    @Test
    public void should_validate_all_departments_matching_project_group() throws IOException, TException {
        assertProjectValidation("DE PT BU PRIMARY", UserGroup.USER,
                Map.of("DE PT BU SECONDARY", Set.of(UserGroup.CLEARING_ADMIN),
                        "DE PT BU OTHER", Set.of(UserGroup.USER)), HttpStatus.OK);
    }

    @Test
    public void should_validate_secondary_role_with_same_key_as_primary_department() throws IOException, TException {
        assertProjectValidation("DE PT BU", UserGroup.USER,
                Map.of("DE PT BU", Set.of(UserGroup.CLEARING_ADMIN)), HttpStatus.OK);
    }

    @Test
    public void should_validate_moderation_required_for_unrelated_primary_clearing_role() throws IOException, TException {
        assertProjectValidation("OT HER BU", UserGroup.CLEARING_ADMIN,
                Map.of("DE PT BU", Set.of(UserGroup.USER)), HttpStatus.ACCEPTED);
    }

    @Test
    public void should_validate_moderation_required_for_unrelated_secondary_clearing_role() throws IOException, TException {
        assertProjectValidation("DE PT BU", UserGroup.USER,
                Map.of("OT HER BU", Set.of(UserGroup.CLEARING_ADMIN)), HttpStatus.ACCEPTED);
    }

    private void assertProjectValidation(String primaryDepartment, UserGroup primaryRole,
            Map<String, Set<UserGroup>> secondaryRoles, HttpStatus expectedStatus) throws IOException, TException {
        adminUser.setDepartment(primaryDepartment).setUserGroup(primaryRole)
                .setSecondaryDepartmentsAndRoles(secondaryRoles);
        HttpHeaders headers = getHeaders(port);
        for (ProjectClearingState state : List.of(ProjectClearingState.OPEN, ProjectClearingState.CLOSED)) {
            // Authentication erases the password on the previously returned mock user.
            setupMockerUser();
            Project project = new Project().setId("P-1").setBusinessUnit("DE PT BU")
                    .setCreatedBy("another-user@sw360.org").setVisbility(Visibility.EVERYONE).setClearingState(state);
            given(projectServiceMock.getProjectForUserById(anyString(), any())).willReturn(project);

            ResponseEntity<String> response = new TestRestTemplate().exchange(
                    "http://localhost:" + port + "/api/moderationrequest/validate?entityType=PROJECT&entityId=P-1",
                    HttpMethod.POST,
                    new HttpEntity<Void>(headers),
                    String.class);

            assertEquals(expectedStatus, response.getStatusCode(), state.name());
            assertEquals(expectedStatus == HttpStatus.OK
                            ? "User can write to the entity. MR is not required."
                            : "User allowed to perform write on entity. MR is required.",
                    new ObjectMapper().readValue(response.getBody(), String.class), state.name());
        }
    }

    @Test
    public void should_validate_not_found_when_entity_missing() throws IOException, TException {
        given(projectServiceMock.getProjectForUserById(anyString(), any())).willReturn(null);

        HttpHeaders headers = getHeaders(port);
        HttpEntity<Void> request = new HttpEntity<>(headers);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/validate?entityType=PROJECT&entityId=P-404",
                HttpMethod.POST,
                request,
                String.class
        );

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    public void should_validate_bad_request_for_invalid_entity_type() throws IOException, TException {
        HttpHeaders headers = getHeaders(port);
        HttpEntity<Void> request = new HttpEntity<>(headers);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/validate?entityType=UNKNOWN&entityId=ID",
                HttpMethod.POST,
                request,
                String.class
        );

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    public void should_validate_internal_error_on_thrift_exception() throws IOException, TException {
        org.apache.thrift.TException tex = new org.apache.thrift.TException("err");
        given(releaseServiceMock.getReleaseForUserById(anyString(), any())).willThrow(tex);

        HttpHeaders headers = getHeaders(port);
        HttpEntity<Void> request = new HttpEntity<>(headers);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/validate?entityType=RELEASE&entityId=R-1",
                HttpMethod.POST,
                request,
                String.class
        );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
    }

    @Test
    public void should_expose_moderation_link_in_root() throws IOException {
        HttpHeaders headers = getHeaders(port);
        HttpEntity<Void> request = new HttpEntity<>(headers);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api",
                HttpMethod.GET,
                request,
                String.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody() != null && response.getBody().contains("moderationrequest"));
    }

    @Test
    public void should_list_moderation_requests_empty_page() throws IOException, TException {
        given(moderationServiceMock.searchModerationRequestsByExactValues(any(), any(), any())).willReturn(
                Collections.singletonMap(
                        new PaginationData().setRowsPerPage(0).setDisplayStart(0).setTotalRowCount(0),
                        List.of()
                )
        );

        HttpHeaders headers = getHeaders(port);
        HttpEntity<Void> request = new HttpEntity<>(headers);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest",
                HttpMethod.GET,
                request,
                String.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody() != null && response.getBody().contains("_embedded"));
    }

    @Test
    public void should_search_moderation_requests_with_exact_filters() throws IOException, TException {
        ModerationRequest mrSearch = new ModerationRequest(openMr);
        mrSearch.setId("MR-S1");
        given(moderationServiceMock.searchModerationRequestsByExactValues(any(), any(), any()))
            .willReturn(
                    Collections.singletonMap(
                            new PaginationData().setRowsPerPage(10).setDisplayStart(0).setTotalRowCount(1),
                            new ArrayList<>(List.of(mrSearch))
                    )
            );

        HttpHeaders headers = getHeaders(port);
        HttpEntity<Void> request = new HttpEntity<>(headers);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
            "http://localhost:" + port + "/api/moderationrequest?type=RELEASE&documentName=Release%201&requestingUser=admin@sw360.org&requestingUserDepartment=DEPT&moderationState=INPROGRESS&requestDate=2026-01-01&moderators=admin@sw360.org&page=0&page_entries=10&luceneSearch=false",
            HttpMethod.GET,
            request,
            String.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody() != null && response.getBody().contains("MR-S1"));
    }

    @Test
    public void should_search_moderation_requests_with_lucene() throws IOException, TException {
        ModerationRequest mrSearch = new ModerationRequest(openMr);
        mrSearch.setId("MR-L1");
        given(moderationServiceMock.refineSearch(any(), any(), any()))
            .willReturn(
                    Collections.singletonMap(
                            new PaginationData().setRowsPerPage(10).setDisplayStart(0).setTotalRowCount(1),
                            new ArrayList<>(List.of(mrSearch))
                    )
            );

        HttpHeaders headers = getHeaders(port);
        HttpEntity<Void> request = new HttpEntity<>(headers);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
            "http://localhost:" + port + "/api/moderationrequest?documentName=Release&luceneSearch=true&page=0&page_entries=10",
            HttpMethod.GET,
            request,
            String.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody() != null && response.getBody().contains("MR-L1"));
    }

    @Test
    public void should_error_on_invalid_state() throws IOException, TException {
        HttpHeaders headers = getHeaders(port);
        HttpEntity<Void> request = new HttpEntity<>(headers);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/byState?state=invalid",
                HttpMethod.GET,
                request,
                String.class
        );

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    public void should_get_my_submissions() throws IOException, TException {
        java.util.Map<PaginationData, java.util.List<ModerationRequest>> map = new java.util.HashMap<>();
        PaginationData pd = new PaginationData();
        pd.setTotalRowCount(0);
        map.put(pd, java.util.List.of());
        given(moderationServiceMock.getRequestsByRequestingUser(any(), any())).willReturn(map);

        HttpHeaders headers = getHeaders(port);
        HttpEntity<Void> request = new HttpEntity<>(headers);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/mySubmissions",
                HttpMethod.GET,
                request,
                String.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
    }

    @Test
    public void should_list_moderation_requests_by_state_open_with_details() throws IOException, TException {
        ModerationRequest mrS = new ModerationRequest(openMr);
        mrS.setId("MR-10");
        java.util.Map<PaginationData, java.util.List<ModerationRequest>> map = new java.util.HashMap<>();
        PaginationData pd = new PaginationData();
        pd.setTotalRowCount(1);
        map.put(pd, new java.util.ArrayList<>(java.util.List.of(mrS)));
        given(moderationServiceMock.getRequestsByState(any(), any(), anyBoolean(), anyBoolean())).willReturn(map);

        HttpHeaders headers = getHeaders(port);
        HttpEntity<Void> request = new HttpEntity<>(headers);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/byState?state=open&allDetails=true&page=0&page_entries=20",
                HttpMethod.GET,
                request,
                String.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody() != null && response.getBody().contains("MR-10"));
    }

    @Test
    public void should_list_moderation_requests_with_details_and_pagination() throws IOException, TException {
        // prepare two MRs so pagination resources non-empty
        ModerationRequest mr1 = new ModerationRequest(openMr);
        mr1.setId("MR-2");
        ModerationRequest mr2 = new ModerationRequest(openMr);
        mr2.setId("MR-3");
        java.util.List<ModerationRequest> list = new java.util.ArrayList<>(java.util.List.of(mr1, mr2));

        given(moderationServiceMock.searchModerationRequestsByExactValues(any(), any(), any())).willReturn(
                Collections.singletonMap(
                        new PaginationData().setRowsPerPage(20).setDisplayStart(0).setTotalRowCount(list.size()),
                        list
                )
        );

        HttpHeaders headers = getHeaders(port);
        HttpEntity<Void> request = new HttpEntity<>(headers);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest?allDetails=true&page=0&page_entries=20&luceneSearch=false",
                HttpMethod.GET,
                request,
                String.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        String body = response.getBody();
        assertTrue(body != null && body.contains("MR-2"));
        assertTrue(body.contains("MR-3"));
        // when allDetails=true, embedded requestingUser is added
        assertTrue(body.contains("requestingUser"));
    }

    @Test
    public void should_list_with_all_details_and_trigger_duplicate_filters() throws IOException, TException {
        ModerationRequest dupMr = new ModerationRequest(openMr);
        dupMr.setId("MR-DUP");
        // prepare additions and deletions for all supported entities
        dupMr.setProjectAdditions(new org.eclipse.sw360.datahandler.thrift.projects.Project().setId("P1").setName("P"));
        dupMr.setProjectDeletions(new org.eclipse.sw360.datahandler.thrift.projects.Project().setId("P1").setName("P"));
        dupMr.setReleaseAdditions(new org.eclipse.sw360.datahandler.thrift.components.Release().setId("R1").setName("R"));
        dupMr.setReleaseDeletions(new org.eclipse.sw360.datahandler.thrift.components.Release().setId("R1").setName("R"));
        dupMr.setComponentAdditions(new org.eclipse.sw360.datahandler.thrift.components.Component().setId("C1").setName("C"));
        dupMr.setComponentDeletions(new org.eclipse.sw360.datahandler.thrift.components.Component().setId("C1").setName("C"));
        dupMr.setLicenseAdditions(new org.eclipse.sw360.datahandler.thrift.licenses.License().setId("L1").setFullname("Lf"));
        dupMr.setLicenseDeletions(new org.eclipse.sw360.datahandler.thrift.licenses.License().setId("L1").setFullname("Lf"));
        dupMr.setPackageInfoAdditions(new org.eclipse.sw360.datahandler.thrift.spdx.spdxpackageinfo.PackageInformation().setId("PK1").setName("PK"));
        dupMr.setPackageInfoDeletions(new org.eclipse.sw360.datahandler.thrift.spdx.spdxpackageinfo.PackageInformation().setId("PK1").setName("PK"));
        dupMr.setSPDXDocumentAdditions(new org.eclipse.sw360.datahandler.thrift.spdx.spdxdocument.SPDXDocument().setId("SD1"));
        dupMr.setSPDXDocumentDeletions(new org.eclipse.sw360.datahandler.thrift.spdx.spdxdocument.SPDXDocument().setId("SD1"));
        dupMr.setDocumentCreationInfoAdditions(new org.eclipse.sw360.datahandler.thrift.spdx.documentcreationinformation.DocumentCreationInformation().setId("DC1"));
        dupMr.setDocumentCreationInfoDeletions(new org.eclipse.sw360.datahandler.thrift.spdx.documentcreationinformation.DocumentCreationInformation().setId("DC1"));

        given(moderationServiceMock.searchModerationRequestsByExactValues(any(), any(), any())).willReturn(
                Collections.singletonMap(
                        new PaginationData().setRowsPerPage(10).setDisplayStart(0).setTotalRowCount(1),
                        new ArrayList<>(List.of(dupMr))
                )
        );

        HttpHeaders headers = getHeaders(port);
        HttpEntity<Void> request = new HttpEntity<>(headers);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest?allDetails=true&page=0&page_entries=20&luceneSearch=false",
                HttpMethod.GET,
                request,
                String.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody() != null && response.getBody().contains("MR-DUP"));
    }

    @Test
    public void should_list_by_state_with_all_details_and_trigger_duplicate_filters() throws IOException, TException {
        ModerationRequest dupMr = new ModerationRequest(openMr);
        dupMr.setId("MR-DUP2");
        dupMr.setProjectAdditions(new org.eclipse.sw360.datahandler.thrift.projects.Project().setId("P2"));
        dupMr.setProjectDeletions(new org.eclipse.sw360.datahandler.thrift.projects.Project().setId("P2"));
        java.util.Map<PaginationData, java.util.List<ModerationRequest>> map = new java.util.HashMap<>();
        PaginationData pd = new PaginationData();
        pd.setTotalRowCount(1);
        map.put(pd, new java.util.ArrayList<>(java.util.List.of(dupMr)));
        given(moderationServiceMock.getRequestsByState(any(), any(), anyBoolean(), anyBoolean())).willReturn(map);

        HttpHeaders headers = getHeaders(port);
        HttpEntity<Void> request = new HttpEntity<>(headers);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/byState?state=open&allDetails=true&page=0&page_entries=20",
                HttpMethod.GET,
                request,
                String.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody() != null && response.getBody().contains("MR-DUP2"));
    }

    @Test
    public void should_include_spdx_document_changes_when_all_details_requested() throws IOException, TException {
        ModerationRequest spdxDocMr = new ModerationRequest(openMr)
                .setId("MR-SPDX-DOC")
                .setDocumentId("SD-1")
                .setDocumentType(DocumentType.SPDX_DOCUMENT)
                .setSPDXDocumentAdditions(new SPDXDocument().setId("SD-1").setReleaseId("R-NEW"))
                .setSPDXDocumentDeletions(new SPDXDocument().setId("SD-1").setReleaseId("R-OLD"));
        ModerationRequest docInfoMr = new ModerationRequest(openMr)
                .setId("MR-SPDX-DCI")
                .setDocumentId("DC-1")
                .setDocumentType(DocumentType.SPDX_DOCUMENT_CREATION_INFO)
                .setDocumentCreationInfoAdditions(new DocumentCreationInformation().setId("DC-1").setName("New Doc"))
                .setDocumentCreationInfoDeletions(new DocumentCreationInformation().setId("DC-1").setName("Old Doc"));
        ModerationRequest pkgInfoMr = new ModerationRequest(openMr)
                .setId("MR-SPDX-PKG")
                .setDocumentId("PK-1")
                .setDocumentType(DocumentType.SPDX_PACKAGE_INFO)
                .setPackageInfoAdditions(new PackageInformation().setId("PK-1").setName("New Pkg"))
                .setPackageInfoDeletions(new PackageInformation().setId("PK-1").setName("Old Pkg"));

        List<ModerationRequest> list = List.of(spdxDocMr, docInfoMr, pkgInfoMr);
        given(moderationServiceMock.searchModerationRequestsByExactValues(any(), any(), any())).willReturn(
                Collections.singletonMap(
                        new PaginationData().setRowsPerPage(10).setDisplayStart(0).setTotalRowCount(list.size()),
                        new ArrayList<>(list)
                )
        );

        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest?allDetails=true&page=0&page_entries=20&luceneSearch=false",
                HttpMethod.GET,
                new HttpEntity<Void>(headers),
                String.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        JsonNode items = new ObjectMapper().readTree(response.getBody()).path("_embedded").path("sw360:moderationRequests");
        assertEquals(3, items.size());
        assertEquals("R-NEW", items.get(0).path("SPDXDocumentAdditions").path("releaseId").asText());
        assertEquals("R-OLD", items.get(0).path("SPDXDocumentDeletions").path("releaseId").asText());
        assertEquals("New Doc", items.get(1).path("documentCreationInfoAdditions").path("name").asText());
        assertEquals("Old Doc", items.get(1).path("documentCreationInfoDeletions").path("name").asText());
        assertEquals("New Pkg", items.get(2).path("packageInfoAdditions").path("name").asText());
        assertEquals("Old Pkg", items.get(2).path("packageInfoDeletions").path("name").asText());
    }

    @Test
    public void should_include_spdx_document_changes_by_state_with_all_details() throws IOException, TException {
        ModerationRequest spdxMr = new ModerationRequest(openMr)
                .setId("MR-SPDX-STATE")
                .setDocumentId("SD-2")
                .setDocumentType(DocumentType.SPDX_DOCUMENT)
                .setSPDXDocumentAdditions(new SPDXDocument().setId("SD-2").setReleaseId("R-ADD"))
                .setSPDXDocumentDeletions(new SPDXDocument().setId("SD-2").setReleaseId("R-DEL"));
        Map<PaginationData, List<ModerationRequest>> map = new HashMap<>();
        map.put(new PaginationData().setTotalRowCount(1), new ArrayList<>(List.of(spdxMr)));
        given(moderationServiceMock.getRequestsByState(any(), any(), anyBoolean(), anyBoolean())).willReturn(map);

        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/byState?state=open&allDetails=true&page=0&page_entries=20",
                HttpMethod.GET,
                new HttpEntity<Void>(getHeaders(port)),
                String.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        JsonNode item = new ObjectMapper().readTree(response.getBody())
                .path("_embedded").path("sw360:moderationRequests").get(0);
        assertEquals("R-ADD", item.path("SPDXDocumentAdditions").path("releaseId").asText());
        assertEquals("R-DEL", item.path("SPDXDocumentDeletions").path("releaseId").asText());
    }

    @Test
    public void should_get_moderation_request_by_id_for_spdx_document() throws IOException, TException {
        SPDXDocument currentDoc = new SPDXDocument().setId("SD-1").setReleaseId("R-CUR");
        ModerationRequest spdxDocMr = new ModerationRequest(openMr)
                .setId("MR-SPDX-1")
                .setDocumentId("SD-1")
                .setDocumentType(DocumentType.SPDX_DOCUMENT)
                .setSPDXDocumentAdditions(new SPDXDocument().setId("SD-1").setReleaseId("R-NEW"))
                .setSPDXDocumentDeletions(new SPDXDocument().setId("SD-1").setReleaseId("R-CUR"));
        given(moderationServiceMock.getModerationRequestById("MR-SPDX-1")).willReturn(spdxDocMr);
        given(releaseServiceMock.getSPDXDocumentById(anyString(), any())).willReturn(currentDoc);

        ResponseEntity<String> docResp = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/MR-SPDX-1",
                HttpMethod.GET,
                new HttpEntity<Void>(getHeaders(port)),
                String.class
        );
        assertEquals(HttpStatus.OK, docResp.getStatusCode());
        JsonNode docRoot = new ObjectMapper().readTree(docResp.getBody());
        assertEquals("R-NEW", docRoot.path("SPDXDocumentAdditions").path("releaseId").asText());
        assertEquals("R-CUR", docRoot.path("SPDXDocumentDeletions").path("releaseId").asText());
        assertEquals("R-CUR", docRoot.path("_embedded").path("sw360:spdxDocument").path("releaseId").asText());
    }

    @Test
    public void should_get_moderation_request_by_id_for_spdx_document_creation_info() throws IOException, TException {
        DocumentCreationInformation currentDci = new DocumentCreationInformation().setId("DC-1").setName("Cur Doc");
        ModerationRequest dciMr = new ModerationRequest(openMr)
                .setId("MR-SPDX-2")
                .setDocumentId("DC-1")
                .setDocumentType(DocumentType.SPDX_DOCUMENT_CREATION_INFO)
                .setDocumentCreationInfoAdditions(new DocumentCreationInformation().setId("DC-1").setName("New Doc"))
                .setDocumentCreationInfoDeletions(currentDci);
        given(moderationServiceMock.getModerationRequestById("MR-SPDX-2")).willReturn(dciMr);
        given(releaseServiceMock.getDocumentCreationInformationById(anyString(), any())).willReturn(currentDci);

        ResponseEntity<String> dciResp = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/MR-SPDX-2",
                HttpMethod.GET,
                new HttpEntity<Void>(getHeaders(port)),
                String.class
        );
        assertEquals(HttpStatus.OK, dciResp.getStatusCode());
        JsonNode dciRoot = new ObjectMapper().readTree(dciResp.getBody());
        assertEquals("New Doc", dciRoot.path("documentCreationInfoAdditions").path("name").asText());
        assertEquals("Cur Doc", dciRoot.path("_embedded").path("sw360:documentCreationInformation").path("name").asText());
    }

    @Test
    public void should_get_moderation_request_by_id_for_spdx_package_info() throws IOException, TException {
        PackageInformation currentPkg = new PackageInformation().setId("PK-1").setName("Cur Pkg");
        ModerationRequest pkgMr = new ModerationRequest(openMr)
                .setId("MR-SPDX-3")
                .setDocumentId("PK-1")
                .setDocumentType(DocumentType.SPDX_PACKAGE_INFO)
                .setPackageInfoAdditions(new PackageInformation().setId("PK-1").setName("New Pkg"))
                .setPackageInfoDeletions(currentPkg);
        given(moderationServiceMock.getModerationRequestById("MR-SPDX-3")).willReturn(pkgMr);
        given(releaseServiceMock.getPackageInformationById(anyString(), any())).willReturn(currentPkg);

        ResponseEntity<String> pkgResp = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/MR-SPDX-3",
                HttpMethod.GET,
                new HttpEntity<Void>(getHeaders(port)),
                String.class
        );
        assertEquals(HttpStatus.OK, pkgResp.getStatusCode());
        JsonNode pkgRoot = new ObjectMapper().readTree(pkgResp.getBody());
        assertEquals("New Pkg", pkgRoot.path("packageInfoAdditions").path("name").asText());
        assertEquals("Cur Pkg", pkgRoot.path("_embedded").path("sw360:packageInformation").path("name").asText());
    }

    @Test
    public void should_filter_duplicate_spdx_fields_and_omit_when_all_details_false() throws IOException, TException {
        ModerationRequest spdxMr = new ModerationRequest(openMr)
                .setId("MR-SPDX-FILTER")
                .setDocumentId("PK-2")
                .setDocumentType(DocumentType.SPDX_PACKAGE_INFO)
                .setPackageInfoAdditions(new PackageInformation().setId("PK-2").setName("Same").setSummary("NewSum"))
                .setPackageInfoDeletions(new PackageInformation().setId("PK-2").setName("Same").setSummary("OldSum"));
        given(moderationServiceMock.searchModerationRequestsByExactValues(any(), any(), any())).willReturn(
                Collections.singletonMap(
                        new PaginationData().setRowsPerPage(10).setDisplayStart(0).setTotalRowCount(1),
                        new ArrayList<>(List.of(spdxMr))
                )
        );

        ResponseEntity<String> summaryResp = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest?allDetails=false&page=0&page_entries=20&luceneSearch=false",
                HttpMethod.GET,
                new HttpEntity<Void>(getHeaders(port)),
                String.class
        );
        assertEquals(HttpStatus.OK, summaryResp.getStatusCode());
        JsonNode summaryItem = new ObjectMapper().readTree(summaryResp.getBody())
                .path("_embedded").path("sw360:moderationRequests").get(0);
        assertTrue(summaryItem.path("packageInfoAdditions").isMissingNode());

        setupMockerUser();
        ResponseEntity<String> detailResp = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest?allDetails=true&page=0&page_entries=20&luceneSearch=false",
                HttpMethod.GET,
                new HttpEntity<Void>(getHeaders(port)),
                String.class
        );
        assertEquals(HttpStatus.OK, detailResp.getStatusCode());
        JsonNode detailItem = new ObjectMapper().readTree(detailResp.getBody())
                .path("_embedded").path("sw360:moderationRequests").get(0);
        assertTrue(detailItem.path("packageInfoAdditions").path("name").isMissingNode());
        assertEquals("NewSum", detailItem.path("packageInfoAdditions").path("summary").asText());
        assertEquals("OldSum", detailItem.path("packageInfoDeletions").path("summary").asText());
    }

    @Test
    public void should_serialize_nested_spdx_collections_and_structs_in_moderation_request()
            throws IOException, TException {
        Annotations annotation = new Annotations()
                .setAnnotator("Person: Jane Doe")
                .setAnnotationDate("2026-01-01T00:00:00Z")
                .setAnnotationType("REVIEW")
                .setSpdxIdRef("SPDXRef-DOCUMENT")
                .setAnnotationComment("Reviewed");
        Creator creator = new Creator().setType("Tool").setValue("sw360-test");
        CheckSum checkSum = new CheckSum().setAlgorithm("SHA256").setChecksumValue("abc123");
        PackageVerificationCode pvc = new PackageVerificationCode()
                .setValue("deadbeef")
                .setExcludedFiles(Set.of("ignored.spdx"));

        SPDXDocument spdxAdd = new SPDXDocument()
                .setId("SPDX-NESTED")
                .setReleaseId("R-NESTED")
                .setAnnotations(Set.of(annotation));
        DocumentCreationInformation dciAdd = new DocumentCreationInformation()
                .setId("DCI-NESTED")
                .setName("Nested DCI")
                .setCreator(Set.of(creator));
        PackageInformation pkgAdd = new PackageInformation()
                .setId("PKG-NESTED")
                .setName("Nested Pkg")
                .setChecksums(Set.of(checkSum))
                .setPackageVerificationCode(pvc)
                .setAnnotations(Set.of(annotation));

        ModerationRequest nestedMr = new ModerationRequest(openMr)
                .setId("MR-SPDX-NESTED")
                .setDocumentId("PKG-NESTED")
                .setDocumentType(DocumentType.SPDX_PACKAGE_INFO)
                .setSPDXDocumentAdditions(spdxAdd)
                .setDocumentCreationInfoAdditions(dciAdd)
                .setPackageInfoAdditions(pkgAdd);

        given(moderationServiceMock.getModerationRequestById("MR-SPDX-NESTED")).willReturn(nestedMr);
        given(moderationServiceMock.searchModerationRequestsByExactValues(any(), any(), any())).willReturn(
                Collections.singletonMap(
                        new PaginationData().setRowsPerPage(10).setDisplayStart(0).setTotalRowCount(1),
                        new ArrayList<>(List.of(nestedMr))
                )
        );
        given(releaseServiceMock.getPackageInformationById(anyString(), any())).willReturn(pkgAdd);

        ResponseEntity<String> singleResp = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/MR-SPDX-NESTED",
                HttpMethod.GET,
                new HttpEntity<Void>(getHeaders(port)),
                String.class
        );
        assertEquals(HttpStatus.OK, singleResp.getStatusCode());
        JsonNode singleRoot = new ObjectMapper().readTree(singleResp.getBody());
        assertEquals("Reviewed",
                singleRoot.path("SPDXDocumentAdditions").path("annotations").get(0).path("annotationComment").asText());
        assertEquals("sw360-test",
                singleRoot.path("documentCreationInfoAdditions").path("creator").get(0).path("value").asText());
        assertEquals("deadbeef",
                singleRoot.path("packageInfoAdditions").path("packageVerificationCode").path("value").asText());
        assertEquals("SHA256",
                singleRoot.path("packageInfoAdditions").path("checksums").get(0).path("algorithm").asText());

        setupMockerUser();
        ResponseEntity<String> listResp = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest?allDetails=true&page=0&page_entries=20&luceneSearch=false",
                HttpMethod.GET,
                new HttpEntity<Void>(getHeaders(port)),
                String.class
        );
        assertEquals(HttpStatus.OK, listResp.getStatusCode());
        JsonNode listItem = new ObjectMapper().readTree(listResp.getBody())
                .path("_embedded").path("sw360:moderationRequests").get(0);
        assertEquals("Reviewed",
                listItem.path("SPDXDocumentAdditions").path("annotations").get(0).path("annotationComment").asText());
        assertEquals("sw360-test",
                listItem.path("documentCreationInfoAdditions").path("creator").get(0).path("value").asText());
        assertEquals("deadbeef",
                listItem.path("packageInfoAdditions").path("packageVerificationCode").path("value").asText());
    }

    @Test
    public void should_return_moderation_request_by_id_when_embedded_spdx_document_is_null()
            throws IOException, TException {
        ModerationRequest spdxMr = new ModerationRequest(openMr)
                .setId("MR-SPDX-NULL")
                .setDocumentId("SPDX-MISSING")
                .setDocumentType(DocumentType.SPDX_DOCUMENT)
                .setSPDXDocumentAdditions(new SPDXDocument().setId("SPDX-MISSING").setReleaseId("R-ADD"));
        given(moderationServiceMock.getModerationRequestById("MR-SPDX-NULL")).willReturn(spdxMr);
        given(releaseServiceMock.getSPDXDocumentById(anyString(), any())).willReturn(null);

        ResponseEntity<String> resp = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/moderationrequest/MR-SPDX-NULL",
                HttpMethod.GET,
                new HttpEntity<Void>(getHeaders(port)),
                String.class
        );
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        JsonNode root = new ObjectMapper().readTree(resp.getBody());
        assertEquals("R-ADD", root.path("SPDXDocumentAdditions").path("releaseId").asText());
        assertTrue(root.path("_embedded").path("sw360:spdxDocument").isMissingNode());
    }
}
