/*
 * Copyright Siemens AG, 2017-2018. Part of the SW360 Portal Project.
 * Copyright Bosch Software Innovations GmbH, 2018.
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
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.thrift.TException;
import org.eclipse.sw360.datahandler.thrift.PaginationData;
import org.eclipse.sw360.datahandler.thrift.RequestStatus;
import org.eclipse.sw360.datahandler.thrift.Source;
import org.eclipse.sw360.datahandler.thrift.attachments.Attachment;
import org.eclipse.sw360.datahandler.thrift.attachments.AttachmentContent;
import org.eclipse.sw360.datahandler.thrift.components.Component;
import org.eclipse.sw360.datahandler.thrift.components.ReleaseLink;
import org.eclipse.sw360.datahandler.thrift.MainlineState;
import org.eclipse.sw360.datahandler.thrift.components.ClearingState;
import org.eclipse.sw360.datahandler.thrift.vulnerabilities.VulnerabilityDTO;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.datahandler.thrift.users.UserGroup;
import org.eclipse.sw360.rest.resourceserver.TestHelper;
import org.eclipse.sw360.rest.resourceserver.cache.CacheReadFilter;
import org.eclipse.sw360.rest.resourceserver.cache.CacheStatistics;
import org.eclipse.sw360.rest.resourceserver.cache.CachedEndpoint;
import org.eclipse.sw360.rest.resourceserver.cache.ResponseCache;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.data.rest.webmvc.ResourceNotFoundException;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.context.WebApplicationContext;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;


public class ComponentTest extends TestIntegrationBase {
    private static final Logger log = LogManager.getLogger(ComponentTest.class);

    @LocalServerPort
    private int port;

    private Component component;
    private final String componentId = "123456789";

    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private FilterRegistrationBean<CacheReadFilter> cacheReadFilterRegistration;

    @BeforeEach
    public void before() throws TException {
        List<Component> componentList = new ArrayList<>();
        component = new Component();
        component.setName("Component name");
        component.setHomepage("http://example-component.com");
        component.setOwnerGroup("ownerGroup1");
        component.setDescription("Component description");
        component.setId(componentId);
        component.setCreatedBy("admin@sw360.org");
        component.setComponentType(org.eclipse.sw360.datahandler.thrift.components.ComponentType.OSS);
        componentList.add(component);

        Map<PaginationData, List<Component>> paginationMap = Collections.singletonMap(
                new PaginationData().setRowsPerPage(10).setDisplayStart(0).setTotalRowCount(componentList.size()),
                componentList
        );

        Mockito.doReturn(paginationMap).when(componentServiceMock)
                .getRecentComponentsSummaryWithPagination(any(), any());

        Mockito.doReturn(paginationMap).when(componentServiceMock)
                .searchComponentByExactValues(any(), any(), any());

        User user = TestHelper.getTestUser();

        given(this.userServiceMock.getUserByEmailOrExternalId("admin@sw360.org")).willReturn(user);
        given(this.userServiceMock.getUserByEmail("admin@sw360.org")).willReturn(user);

        Mockito.doReturn(RequestStatus.SUCCESS).when(componentServiceMock)
                .splitComponents(any(), any(), any());

        Mockito.doReturn(ByteBuffer.allocate(10000)).when(sw360ReportServiceMock)
                .getComponentBuffer(any(), anyBoolean(), any());
    }

    @Test
    public void should_get_all_components() throws Exception {
        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components",
                        HttpMethod.GET,
                        new HttpEntity<>(null, headers),
                        String.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());

        TestHelper.checkResponse(response.getBody(), "components", 1);
    }

    @Test
    public void should_download_attachment_form_component() throws Exception {
        String componentId  = "abc";
        String attachmentId = "def";

        AttachmentContent attachmentContent = TestHelper.getDummyAttachmentContent();

        Mockito.doReturn(component).when(this.componentServiceMock)
                .getComponentForUserById(eq(componentId), any());
        given(this.attachmentServiceMock.getAttachmentContent(attachmentId))
                .willReturn(attachmentContent);

        InputStream mockInputStream = mock(InputStream.class);
        given(this.attachmentServiceMock.getStreamToAttachments(any(), any(), any()))
                .willReturn(mockInputStream);

        doCallRealMethod().when(attachmentServiceMock)
                .downloadAttachmentWithContext(any(), any(), any(), any());

        HttpHeaders headers = getHeaders(port);
        headers.add("Accept", "application/octet-stream");

        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/components/" + componentId + "/attachments/" + attachmentId,
                HttpMethod.GET,
                new HttpEntity<>(null, headers),
                String.class
        );
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("application/pdf", response.getHeaders().getContentType().toString());
        assertEquals("attachment; filename=\"dummy.txt\"", response.getHeaders().get("Content-Disposition").get(0));
    }

    @Test
    public void should_add_attachment_to_component() throws Exception{
        String componentId = "abc";

        Mockito.doReturn(component).when(componentServiceMock)
                .getComponentForUserById(eq(componentId), any());
        given(attachmentServiceMock.uploadAttachment(any(), any(), any())).willReturn(TestHelper.getDummyAttachmentsListForTest().getFirst())
        ;
        Mockito.doReturn(RequestStatus.SUCCESS).when(componentServiceMock)
                .updateComponent(any(), any());
        Resource fileResource = new ByteArrayResource("Dummy file content".getBytes(StandardCharsets.UTF_8)) {
            @Override
            public String getFilename() {
                return "test.txt";
            }
        };

        Attachment attachment = TestHelper.getDummyAttachmentsListForTest().getFirst();
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", fileResource);
        body.add("attachment", attachment);
        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/components/" + componentId + "/attachments" ,
                HttpMethod.POST,
                new HttpEntity<>(body, headers),
                String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());

    }

    @Test
    public void should_get_all_components_empty_list() throws IOException, TException {
        Mockito.doReturn(Collections.singletonMap(
                        new PaginationData().setRowsPerPage(10).setDisplayStart(0).setTotalRowCount(0),
                        new ArrayList<>()
                ))
                .when(componentServiceMock)
                .getRecentComponentsSummaryWithPagination(any(), any());
        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components",
                        HttpMethod.GET,
                        new HttpEntity<>(null, headers),
                        String.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());

        TestHelper.checkResponse(response.getBody(), "components", 0);
    }

    @Test
    public void should_include_deprecation_in_component_list_when_requested() throws IOException {
        component.setDeprecated(true);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/components?fields=deprecated",
                HttpMethod.GET, new HttpEntity<>(null, getHeaders(port)), String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JsonNode components = new ObjectMapper().readTree(response.getBody()).get("_embedded").get("sw360:components");
        assertTrue(components.get(0).get("deprecated").booleanValue());
    }

    @Test
    public void should_get_all_components_wrong_page() throws IOException, TException {
        Mockito.doReturn(Collections.singletonMap(
                        new PaginationData().setRowsPerPage(10).setDisplayStart(0).setTotalRowCount(0),
                        new ArrayList<>()
                ))
                .when(componentServiceMock)
                .getRecentComponentsSummaryWithPagination(any(), any());
        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components?page=5&page_entries=10",
                        HttpMethod.GET,
                        new HttpEntity<>(null, headers),
                        String.class);
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    public void should_get_all_components_with_field() throws IOException {
        String extraField = "ownerGroup";
        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components?fields=" + extraField,
                        HttpMethod.GET,
                        new HttpEntity<>(null, headers),
                        String.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());

        TestHelper.checkResponse(response.getBody(), "components", 1, Collections.singletonList(extraField));
    }

    @Test
    public void should_update_component_valid() throws IOException, TException {
        String updatedComponentName = "updatedComponentName";
        String body = "{\n" +
                "  \"name\": \"updatedComponentName\",\n" +
                "  \"invalid_property\": \"abcde123\",\n" +
                "  \"attachmentDTOs\": [\n" +
                "    {\n" +
                "        \"attachmentContentId\": \"1231231255\",\n" +
                "        \"filename\": \"spring-mvc-4.3.4.RELEASE.jar\"\n" +
                "    }\n" +
                "  ]\n" +
                "}";

        Mockito.doReturn(RequestStatus.SUCCESS).when(this.componentServiceMock)
                .updateComponent(any(), any());
        Mockito.doReturn(component).when(this.componentServiceMock)
                .getComponentForUserById(eq(componentId), any());
        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components/" + componentId,
                        HttpMethod.PATCH,
                        new HttpEntity<>(body, headers),
                        String.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        JsonNode responseBodyJsonNode = new ObjectMapper().readTree(response.getBody());
        assertEquals(responseBodyJsonNode.get("name").textValue(), updatedComponentName);
        assertNull(responseBodyJsonNode.get("invalid_property"));

    }

    @Test
    public void should_patch_component_deprecation_fields() throws Exception {
        given(this.userServiceMock.getUserByEmailOrExternalId("admin@sw360.org"))
                .willReturn(TestHelper.getTestUser().setUserGroup(UserGroup.CLEARING_ADMIN));
        Component existingComponent = new Component(component).setDeprecated(false);
        AtomicReference<Component> updatedComponent = new AtomicReference<>();
        Mockito.doReturn(existingComponent).when(componentServiceMock)
                .getComponentForUserById(eq(componentId), any());
        Mockito.doAnswer(invocation -> {
            Component update = new Component((Component) invocation.getArgument(0));
            updatedComponent.set(update);
            return RequestStatus.SUCCESS;
        }).when(componentServiceMock).updateComponent(any(), any());

        String body = """
                {
                  "deprecated": true,
                  "successorComponentId": "successor-component"
                }
                """;
        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/components/" + componentId,
                HttpMethod.PATCH,
                new HttpEntity<>(body, headers),
                String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(updatedComponent.get().isDeprecated());
        assertEquals("successor-component", updatedComponent.get().getSuccessorComponentId());

        JsonNode responseBody = new ObjectMapper().readTree(response.getBody());
        assertTrue(responseBody.get("deprecated").booleanValue());
        assertEquals("successor-component", responseBody.get("successorComponentId").textValue());
        assertFalse(responseBody.has("deprecatedIsSet"));
        assertFalse(responseBody.has("successorComponentIdIsSet"));
    }

    @Test
    public void should_reject_deprecation_without_successor() throws Exception {
        given(this.userServiceMock.getUserByEmailOrExternalId("admin@sw360.org"))
                .willReturn(TestHelper.getTestUser().setUserGroup(UserGroup.CLEARING_ADMIN));
        Mockito.doReturn(new Component(component).setDeprecated(false)).when(componentServiceMock)
                .getComponentForUserById(eq(componentId), any());
        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);

        for (String body : List.of(
                "{\"deprecated\":true}",
                "{\"deprecated\":true,\"successorComponentId\":null}",
                "{\"deprecated\":true,\"successorComponentId\":\"  \"}")) {
            setupMockerUser();
            ResponseEntity<String> response = new TestRestTemplate().exchange(
                    "http://localhost:" + port + "/api/components/" + componentId,
                    HttpMethod.PATCH, new HttpEntity<>(body, headers), String.class);
            assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
            assertTrue(response.getBody().contains("successor component is required"));
        }
        verify(componentServiceMock, never()).updateComponent(any(), any());
    }

    @Test
    public void should_clear_component_successor_when_deprecation_is_disabled() throws Exception {
        given(this.userServiceMock.getUserByEmailOrExternalId("admin@sw360.org"))
                .willReturn(TestHelper.getTestUser().setUserGroup(UserGroup.CLEARING_ADMIN));
        Component existingComponent = new Component(component)
                .setDeprecated(true)
                .setSuccessorComponentId("successor-component");
        AtomicReference<Component> updatedComponent = new AtomicReference<>();
        Mockito.doReturn(existingComponent).when(componentServiceMock)
                .getComponentForUserById(eq(componentId), any());
        Mockito.doAnswer(invocation -> {
            Component update = new Component((Component) invocation.getArgument(0));
            updatedComponent.set(update);
            return RequestStatus.SUCCESS;
        }).when(componentServiceMock).updateComponent(any(), any());

        String body = """
                {
                  "deprecated": false
                }
                """;
        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/components/" + componentId,
                HttpMethod.PATCH,
                new HttpEntity<>(body, headers),
                String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertFalse(updatedComponent.get().isDeprecated());
        assertFalse(updatedComponent.get().isSetSuccessorComponentId());
        JsonNode responseBody = new ObjectMapper().readTree(response.getBody());
        assertFalse(responseBody.get("deprecated").booleanValue());
        assertNull(responseBody.get("successorComponentId"));
    }

    @Test
    public void should_forbid_non_clearing_admin_from_changing_component_deprecation() throws Exception {
        given(this.userServiceMock.getUserByEmailOrExternalId("admin@sw360.org"))
                .willReturn(TestHelper.getTestUser().setUserGroup(UserGroup.ADMIN));
        Mockito.doReturn(new Component(component).setDeprecated(false)).when(componentServiceMock)
                .getComponentForUserById(eq(componentId), any());

        String body = """
                {
                  "deprecated": true,
                  "successorComponentId": "successor-component"
                }
                """;
        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/components/" + componentId,
                HttpMethod.PATCH,
                new HttpEntity<>(body, headers),
                String.class);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        verify(componentServiceMock, never()).updateComponent(any(), any());
    }

    @Test
    public void should_update_component_invalid() throws IOException, TException {
        Mockito.doThrow(new ResourceNotFoundException("Component not found")).when(this.componentServiceMock)
                .getComponentForUserById(any(), any());
        String updatedComponentName = "updatedComponentName";
        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);
        Map<String, String> body = new HashMap<>();
        body.put("name", updatedComponentName);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components/someRandomId123",
                        HttpMethod.PATCH,
                        new HttpEntity<>(body, headers),
                        String.class);
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    public void should_delete_component_valid() throws IOException, TException {
        Mockito.doReturn(RequestStatus.SUCCESS).when(this.componentServiceMock)
                .deleteComponent(eq(componentId), any());
        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components/" + componentId,
                        HttpMethod.DELETE,
                        new HttpEntity<>(null, headers),
                        String.class);
        TestHelper.handleBatchDeleteResourcesResponse(response, componentId, 200);
    }

    @Test
    public void should_delete_component_invalid() throws IOException, TException {
        String invalidComponentId = "2734982743928374";
        Mockito.doReturn(RequestStatus.FAILURE).when(this.componentServiceMock)
                .deleteComponent(any(), any());
        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components/" + invalidComponentId,
                        HttpMethod.DELETE,
                        new HttpEntity<>(null, headers),
                        String.class);
        TestHelper.handleBatchDeleteResourcesResponse(response, invalidComponentId, 500);
    }

    @Test
    public void should_delete_attachments_successfully() throws TException, IOException {
        final AtomicReference<Component> refUpdatedComponent = new AtomicReference<>();
        List<Attachment> attachments = TestHelper.getDummyAttachmentsListForTest();
        List<String> attachmentIds = Arrays.asList(attachments.get(0).attachmentContentId, "otherAttachmentId");
        String strIds = String.join(",", attachmentIds);
        component.setAttachments(new HashSet<>(attachments));
        Mockito.doReturn(component).when(componentServiceMock)
                .getComponentForUserById(eq(componentId), eq(TestHelper.getTestUser()));
        Mockito.doAnswer(invocationOnMock -> {
            refUpdatedComponent.set(new Component((Component) invocationOnMock.getArguments()[0]));
            return RequestStatus.SUCCESS;
        }).when(componentServiceMock).updateComponent(any(), eq(TestHelper.getTestUser()));
        given(attachmentServiceMock.filterAttachmentsToRemove(Source.componentId(componentId),
                component.getAttachments(), attachmentIds))
                .willReturn(Collections.singleton(attachments.get(1)));

        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components/" +
                                componentId + "/attachments/" + strIds,
                        HttpMethod.DELETE,
                        new HttpEntity<>(null, getHeaders(port)),
                        String.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        JsonNode jsonResponse = new ObjectMapper().readTree(response.getBody());
        JsonNode jsonAttachments = jsonResponse.get("_embedded").get("sw360:attachments");
        assertTrue(jsonAttachments.isArray());
        Set<String> attachmentFileNames = StreamSupport.stream(jsonAttachments.spliterator(), false)
                .map(node -> node.get("filename").textValue())
                .collect(Collectors.toSet());
        assertEquals(1, attachmentFileNames.size());
        assertTrue(attachmentFileNames.contains(attachments.get(0).getFilename()));

        Component updatedComponent = refUpdatedComponent.get();
        assertNotNull(updatedComponent);
        assertEquals(1, updatedComponent.getAttachments().size());
        assertTrue(updatedComponent.getAttachments().contains(attachments.get(0)));
    }

    @Test
    public void should_delete_attachments_with_failure_handling() throws TException, IOException {
        String attachmentId = TestHelper.getDummyAttachmentInfoListForTest().get(0).getAttachment()
                .getAttachmentContentId();
        Set<Attachment> attachments = new HashSet<>(TestHelper.getDummyAttachmentsListForTest());
        component.setAttachments(attachments);
        Mockito.doReturn(component).when(componentServiceMock)
                .getComponentForUserById(eq(componentId), eq(TestHelper.getTestUser()));
        given(attachmentServiceMock.filterAttachmentsToRemove(Source.releaseId(componentId),
                component.getAttachments(), Collections.singletonList(attachmentId)))
                .willReturn(Collections.emptySet());

        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components/" +
                                componentId + "/attachments/" + attachmentId,
                        HttpMethod.DELETE,
                        new HttpEntity<>(null, getHeaders(port)),
                        String.class);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        Mockito.verify(componentServiceMock, Mockito.never())
                .updateComponent(any(), any());
    }

    @Test
    public void should_merge_component_with_failure_handling() throws IOException {
        Component mergeSelection = new Component();
        mergeSelection.setCategories(Set.of("category1", "category2"));
        mergeSelection.setName("Component name");

        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components/mergecomponents?" +
                                "mergeTargetId={targetId}&mergeSourceId={sourceId}",
                        HttpMethod.PATCH,
                        new HttpEntity<>(mergeSelection, getHeaders(port)),
                        String.class,
                        "targetId", "sourceId"
                );

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    public void should_create_component() throws Exception {
        given(this.userServiceMock.getUserByEmailOrExternalId("admin@sw360.org"))
                .willReturn(TestHelper.getTestUser().setUserGroup(UserGroup.CLEARING_ADMIN));
        Map<String, Object> newComponent = new HashMap<>();
        newComponent.put("name", "Component name");
        newComponent.put("description", "Component description");
        newComponent.put("componentType", "OSS");
        newComponent.put("homepage", "https://spring.io");
        newComponent.put("deprecated", true);
        newComponent.put("successorComponentId", "successor-component");

        AtomicReference<Component> requestedComponent = new AtomicReference<>();
        Mockito.doAnswer(invocation -> {
            Component requested = (Component) invocation.getArgument(0);
            requestedComponent.set(new Component(requested));
            component.setDeprecated(requested.isDeprecated())
                    .setSuccessorComponentId(requested.getSuccessorComponentId());
            return component;
        }).when(componentServiceMock).createComponent(any(), any());

        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components",
                        HttpMethod.POST,
                        new HttpEntity<>(newComponent, headers),
                        String.class);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        JsonNode responseNode = new ObjectMapper().readTree(response.getBody());
        assertEquals(component.getName(), responseNode.get("name").textValue());
        assertEquals(component.getId(), responseNode.get("id").textValue());
        assertEquals(component.getCreatedBy(), responseNode.get("_embedded").get("createdBy").get("email").textValue());
        assertTrue(requestedComponent.get().isDeprecated());
        assertEquals("successor-component", requestedComponent.get().getSuccessorComponentId());
        assertTrue(responseNode.get("deprecated").booleanValue());
        assertEquals("successor-component", responseNode.get("successorComponentId").textValue());
    }

    @Test
    public void should_reject_creating_deprecated_component_without_successor() throws Exception {
        given(this.userServiceMock.getUserByEmailOrExternalId("admin@sw360.org"))
                .willReturn(TestHelper.getTestUser().setUserGroup(UserGroup.CLEARING_ADMIN));
        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);

        for (String body : List.of(
                "{\"name\":\"Component\",\"componentType\":\"OSS\",\"deprecated\":true}",
                "{\"name\":\"Component\",\"componentType\":\"OSS\",\"deprecated\":true,\"successorComponentId\":\"  \"}")) {
            setupMockerUser();
            ResponseEntity<String> response = new TestRestTemplate().exchange(
                    "http://localhost:" + port + "/api/components",
                    HttpMethod.POST, new HttpEntity<>(body, headers), String.class);
            assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
            assertTrue(response.getBody().contains("successor component is required"));
        }
        verify(componentServiceMock, never()).createComponent(any(), any());
    }

    @Test
    public void should_get_component_by_id() throws Exception {
        component.setHomepage("https://angular.io");
        component.setDeprecated(true).setSuccessorComponentId("successor-component");

        Mockito.doReturn(component).when(componentServiceMock)
                .getComponentForUserById(eq(componentId), any());

        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components/" + componentId,
                        HttpMethod.GET,
                        new HttpEntity<>(null, headers),
                        String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JsonNode responseNode = new ObjectMapper().readTree(response.getBody());
        assertEquals(component.getName(), responseNode.get("name").textValue());
        assertEquals(componentId, responseNode.get("id").textValue());
        assertEquals(component.getDescription(),
                responseNode.get("description").textValue());
        assertEquals(component.getHomepage(), responseNode.get("homepage").textValue());
        assertTrue(responseNode.get("deprecated").booleanValue());
        assertEquals("successor-component", responseNode.get("successorComponentId").textValue());
    }

    @Test
    public void should_get_legacy_component_with_deprecated_false() throws Exception {
        component.unsetDeprecated();
        component.unsetSuccessorComponentId();
        Mockito.doReturn(component).when(componentServiceMock)
                .getComponentForUserById(eq(componentId), any());

        ResponseEntity<String> response = new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/components/" + componentId,
                HttpMethod.GET,
                new HttpEntity<>(null, getHeaders(port)),
                String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JsonNode responseNode = new ObjectMapper().readTree(response.getBody());
        assertFalse(responseNode.get("deprecated").booleanValue());
        assertNull(responseNode.get("successorComponentId"));
    }

    @Test
    public void should_get_components_by_type() throws Exception {
        String componentType = "OSS";
        List<Component> filteredComponents = new ArrayList<>();
        filteredComponents.add(component);

        Map<PaginationData, List<Component>> paginationMap = Collections.singletonMap(
                new PaginationData().setRowsPerPage(10).setDisplayStart(0).setTotalRowCount(filteredComponents.size()),
                filteredComponents
        );

        // Mock the correct method that gets called for type filtering (searchComponentByExactValues)
        Mockito.doReturn(paginationMap).when(componentServiceMock)
                .searchComponentByExactValues(any(), any(), any());

        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components?type=" + componentType + "&page=0&page_entries=5&sort=name,desc",
                        HttpMethod.GET,
                        new HttpEntity<>(null, headers),
                        String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JsonNode responseNode = new ObjectMapper().readTree(response.getBody());
        JsonNode components = responseNode.get("_embedded").get("sw360:components");
        assertTrue(components.isArray());
        assertEquals(1, components.size());
        assertEquals(component.getName(), components.get(0).get("name").textValue());
        assertEquals(component.getComponentType().toString(), components.get(0).get("componentType").textValue());
    }

    @Test
    public void should_get_components_by_name() throws Exception {
        List<Component> filteredComponents = new ArrayList<>();
        filteredComponents.add(component);

        Map<PaginationData, List<Component>> paginationMap = Collections.singletonMap(
                new PaginationData().setRowsPerPage(10).setDisplayStart(0).setTotalRowCount(filteredComponents.size()),
                filteredComponents
        );

        Mockito.doReturn(paginationMap).when(componentServiceMock)
                .searchComponentByExactValues(any(), any(), any());

        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components?name=" + component.getName() + "&page=0&page_entries=5&sort=name,desc",
                        HttpMethod.GET,
                        new HttpEntity<>(null, headers),
                        String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JsonNode responseNode = new ObjectMapper().readTree(response.getBody());
        JsonNode components = responseNode.get("_embedded").get("sw360:components");
        assertTrue(components.isArray());
        assertEquals(1, components.size());
        assertEquals(component.getName(), components.get(0).get("name").textValue());
        assertEquals(component.getComponentType().toString(), components.get(0).get("componentType").textValue());
    }

    @Test
    public void should_get_components_by_lucene_search() throws Exception {
        List<Component> searchResults = new ArrayList<>();
        searchResults.add(component);

        Map<PaginationData, List<Component>> paginationMap = Collections.singletonMap(
                new PaginationData().setRowsPerPage(10).setDisplayStart(0).setTotalRowCount(searchResults.size()),
                searchResults
        );

        // Mock the refineSearch method that gets called for lucene search
        Mockito.doReturn(paginationMap).when(componentServiceMock)
                .refineSearch(any(), any(), any());

        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components?name=" + component.getName() + "&luceneSearch=true&page=0&page_entries=5&sort=name,desc",
                        HttpMethod.GET,
                        new HttpEntity<>(null, headers),
                        String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JsonNode responseNode = new ObjectMapper().readTree(response.getBody());
        JsonNode components = responseNode.get("_embedded").get("sw360:components");
        assertTrue(components.isArray());
        assertEquals(1, components.size());
        assertEquals(component.getName(), components.get(0).get("name").textValue());
    }

    @Test
    public void should_get_components_by_type_and_created_on() throws Exception {
        String componentType = "OSS";
        String createdOn = "2016-12-15";
        String categories = "javascript,sql";

        List<Component> filteredComponents = new ArrayList<>();
        component.setCreatedOn(createdOn);
        component.setCategories(Set.of("javascript", "sql"));
        filteredComponents.add(component);

        Map<PaginationData, List<Component>> paginationMap = Collections.singletonMap(
                new PaginationData().setRowsPerPage(10).setDisplayStart(0).setTotalRowCount(filteredComponents.size()),
                filteredComponents
        );

        // Mock the searchComponentByExactValues method for multiple filter criteria
        Mockito.doReturn(paginationMap).when(componentServiceMock)
                .searchComponentByExactValues(any(), any(), any());

        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components?componentType=" + componentType + "&createdOn=" + createdOn + "&categories=" + categories + "&luceneSearch=false&page=0&page_entries=5&sort=name,desc",
                        HttpMethod.GET,
                        new HttpEntity<>(null, headers),
                        String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JsonNode responseNode = new ObjectMapper().readTree(response.getBody());
        JsonNode components = responseNode.get("_embedded").get("sw360:components");
        assertTrue(components.isArray());
        assertEquals(1, components.size());
        assertEquals(component.getName(), components.get(0).get("name").textValue());
    }

    @Test
    public void should_get_components_by_external_ids() throws Exception {
        Set<Component> componentsWithExternalIds = new HashSet<>();
        Component component1 = new Component();
        component1.setId("component-1");
        component1.setName("Component 1");
        component1.setComponentType(org.eclipse.sw360.datahandler.thrift.components.ComponentType.OSS);
        Map<String, String> externalIds1 = new HashMap<>();
        externalIds1.put("component-id-key", "1831A3");
        component1.setExternalIds(externalIds1);
        componentsWithExternalIds.add(component1);

        Component component2 = new Component();
        component2.setId("component-2");
        component2.setName("Component 2");
        component2.setComponentType(org.eclipse.sw360.datahandler.thrift.components.ComponentType.OSS);
        Map<String, String> externalIds2 = new HashMap<>();
        externalIds2.put("component-id-key", "c77321");
        component2.setExternalIds(externalIds2);
        componentsWithExternalIds.add(component2);

        Mockito.doReturn(componentsWithExternalIds).when(componentServiceMock)
                .searchByExternalIds(any(), any());

        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components/searchByExternalIds?component-id-key=1831A3&component-id-key=c77321",
                        HttpMethod.GET,
                        new HttpEntity<>(null, headers),
                        String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JsonNode responseNode = new ObjectMapper().readTree(response.getBody());
        JsonNode components = responseNode.get("_embedded").get("sw360:components");
        assertTrue(components.isArray());
        assertEquals(2, components.size());
    }

    @Test
    public void should_get_components_with_all_details() throws Exception {
        List<Component> detailedComponents = new ArrayList<>();
        component.setCreatedOn("2016-12-15");
        component.setComponentOwner("John Doe");
        component.setOwnerAccountingUnit("4822");
        component.setOwnerGroup("AA BB 123 GHV2-DE");
        component.setOwnerCountry("DE");
        detailedComponents.add(component);

        Map<PaginationData, List<Component>> paginationMap = Collections.singletonMap(
                new PaginationData().setRowsPerPage(10).setDisplayStart(0).setTotalRowCount(detailedComponents.size()),
                detailedComponents
        );

        Mockito.doReturn(paginationMap).when(componentServiceMock)
                .getRecentComponentsSummaryWithPagination(any(), any());

        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components?allDetails=true&page=0&page_entries=5&sort=name,desc",
                        HttpMethod.GET,
                        new HttpEntity<>(null, headers),
                        String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JsonNode responseNode = new ObjectMapper().readTree(response.getBody());
        JsonNode components = responseNode.get("_embedded").get("sw360:components");
        assertTrue(components.isArray());
        assertEquals(1, components.size());
        assertEquals(component.getName(), components.get(0).get("name").textValue());
        // Assert fields that are only returned with allDetails=true (not in convertToEmbeddedComponent)
        assertEquals(component.getOwnerAccountingUnit(), components.get(0).get("ownerAccountingUnit").textValue());
        assertEquals(component.getOwnerGroup(), components.get(0).get("ownerGroup").textValue());
        assertEquals(component.getOwnerCountry(), components.get(0).get("ownerCountry").textValue());
    }

    @Test
    public void should_bypass_empty_component_cache_for_other_all_details_true_values() throws Exception {
        component.setOwnerAccountingUnit("4822");
        InMemoryResponseCache withoutDetailsCache = enableComponentCache();

        MockHttpServletResponse allDetailsResponse = getComponentsPage("allDetails=1&page=0&page_entries=1000");
        assertEquals(HttpStatus.OK.value(), allDetailsResponse.getStatus());
        assertTrue(hasAllDetails(allDetailsResponse.getContentAsString()));
        verify(withoutDetailsCache, after(500).never()).putBytes(any());

        MockHttpServletResponse documentedResponse = getComponentsPage("page=0&page_entries=1000");
        assertEquals(HttpStatus.OK.value(), documentedResponse.getStatus());
        assertFalse(hasAllDetails(documentedResponse.getContentAsString()));
        verify(withoutDetailsCache, timeout(2000)).putBytes(any());
        assertFalse(hasAllDetails(withoutDetailsCache.content()));
    }

    @Test
    public void should_bypass_populated_component_cache_for_other_all_details_true_values() throws Exception {
        component.setOwnerAccountingUnit("4822");
        InMemoryResponseCache withoutDetailsCache = enableComponentCache();

        MockHttpServletResponse firstResponse = getComponentsPage("page=0&page_entries=1000");
        assertEquals(HttpStatus.OK.value(), firstResponse.getStatus());
        String documentedBody = firstResponse.getContentAsString();
        assertFalse(hasAllDetails(documentedBody));
        verify(withoutDetailsCache, timeout(2000)).putBytes(any());

        MockHttpServletResponse allDetailsResponse = getComponentsPage("allDetails=1&page=0&page_entries=1000");
        assertEquals(HttpStatus.OK.value(), allDetailsResponse.getStatus());
        assertTrue(hasAllDetails(allDetailsResponse.getContentAsString()));

        MockHttpServletResponse documentedResponse = getComponentsPage("page=0&page_entries=1000");
        assertEquals(HttpStatus.OK.value(), documentedResponse.getStatus());
        assertEquals(documentedBody, documentedResponse.getContentAsString());
        verify(withoutDetailsCache, after(500).times(1)).putBytes(any());
    }

    private InMemoryResponseCache enableComponentCache() {
        InMemoryResponseCache allDetailsCache = spy(new InMemoryResponseCache(CachedEndpoint.COMPONENTS_ALL_DETAILS));
        InMemoryResponseCache withoutDetailsCache =
                spy(new InMemoryResponseCache(CachedEndpoint.COMPONENTS_WITHOUT_DETAILS));
        given(cacheManagerMock.isEnabled()).willReturn(true);
        given(cacheManagerMock.isEndpointEnabled(any())).willReturn(true);
        given(cacheManagerMock.isPerRoleCachingEnabled(any())).willReturn(false);
        doReturn(allDetailsCache).when(cacheManagerMock).getCache(eq(CachedEndpoint.COMPONENTS_ALL_DETAILS), anyString());
        doReturn(withoutDetailsCache).when(cacheManagerMock)
                .getCache(eq(CachedEndpoint.COMPONENTS_WITHOUT_DETAILS), anyString());
        return withoutDetailsCache;
    }

    /**
     * Sends GET /api/components through the real cache filter and controller. The authenticated
     * user with READ is set the way the security chain leaves it, since the filter reads it from
     * the security context on the request thread.
     */
    private MockHttpServletResponse getComponentsPage(String query) throws Exception {
        MockMvc cacheMockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .addFilters(cacheReadFilterRegistration.getFilter())
                .build();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "admin@sw360.org", "12345",
                List.of(new SimpleGrantedAuthority("READ"), new SimpleGrantedAuthority("WRITE"))));
        try {
            return cacheMockMvc.perform(get("/api/components?" + query)).andReturn().getResponse();
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private boolean hasAllDetails(String body) throws IOException {
        JsonNode components = new ObjectMapper().readTree(body).get("_embedded").get("sw360:components");
        return components.get(0).has("ownerAccountingUnit");
    }

    /** Minimal in-memory {@link ResponseCache} so the cache filter can be exercised end to end. */
    private static class InMemoryResponseCache implements ResponseCache<Object> {
        private final CachedEndpoint endpoint;
        private volatile byte[] content;

        InMemoryResponseCache(CachedEndpoint endpoint) {
            this.endpoint = endpoint;
        }

        String content() {
            return content == null ? null : new String(content, StandardCharsets.UTF_8);
        }

        @Override
        public CachedEndpoint endpoint() {
            return endpoint;
        }

        @Override
        public Optional<InputStream> getAsStream() {
            return content == null ? Optional.empty() : Optional.of(new ByteArrayInputStream(content));
        }

        @Override
        public void putBytes(byte[] serializedBytes) {
            content = serializedBytes;
        }

        @Override
        public void invalidate() {
            content = null;
        }

        @Override
        public boolean isEnabled() {
            return true;
        }

        @Override
        public CacheStatistics getStatistics() {
            return null;
        }
    }

    @Test
    public void should_get_components_no_paging_params() throws Exception {
        List<Component> componentList = new ArrayList<>();
        componentList.add(component);

        Map<PaginationData, List<Component>> paginationMap = Collections.singletonMap(
                new PaginationData().setRowsPerPage(20).setDisplayStart(0).setTotalRowCount(componentList.size()),
                componentList
        );

        Mockito.doReturn(paginationMap).when(componentServiceMock)
                .getRecentComponentsSummaryWithPagination(any(), any());

        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components",
                        HttpMethod.GET,
                        new HttpEntity<>(null, headers),
                        String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JsonNode responseNode = new ObjectMapper().readTree(response.getBody());
        JsonNode components = responseNode.get("_embedded").get("sw360:components");
        assertTrue(components.isArray());
        assertEquals(1, components.size());

        // Verify pagination info is present
        JsonNode page = responseNode.get("page");
        assertNotNull(page);
        assertTrue(page.has("size"));
        assertTrue(page.has("totalElements"));
        assertTrue(page.has("totalPages"));
        assertTrue(page.has("number"));
    }

    @Test
    public void should_get_my_components() throws Exception {
        List<Component> myComponents = new ArrayList<>();
        myComponents.add(component);

        Mockito.doReturn(myComponents).when(componentServiceMock)
                .getMyComponentsForUser(any());

        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components/mycomponents",
                        HttpMethod.GET,
                        new HttpEntity<>(null, headers),
                        String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JsonNode responseNode = new ObjectMapper().readTree(response.getBody());
        JsonNode components = responseNode.get("_embedded").get("sw360:components");
        assertTrue(components.isArray());
        assertEquals(1, components.size());
        assertEquals(component.getName(), components.get(0).get("name").textValue());
    }

    @Test
    public void should_get_my_subscriptions_components() throws Exception {
        List<Component> subscribedComponents = new ArrayList<>();
        component.setSubscribers(Set.of("admin@sw360.org"));
        subscribedComponents.add(component);

        Mockito.doReturn(subscribedComponents).when(componentServiceMock)
                .getComponentSubscriptions(any());

        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components/mySubscriptions",
                        HttpMethod.GET,
                        new HttpEntity<>(null, headers),
                        String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JsonNode responseNode = new ObjectMapper().readTree(response.getBody());
        JsonNode components = responseNode.get("_embedded").get("sw360:components");
        assertTrue(components.isArray());
        assertEquals(1, components.size());
        assertEquals(component.getName(), components.get(0).get("name").textValue());
    }

    @Test
    public void should_get_recent_components() throws Exception {
        List<Component> recentComponents = new ArrayList<>();
        recentComponents.add(component);

        Mockito.doReturn(recentComponents).when(componentServiceMock)
                .getRecentComponents(any());

        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components/recentComponents",
                        HttpMethod.GET,
                        new HttpEntity<>(null, headers),
                        String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JsonNode responseNode = new ObjectMapper().readTree(response.getBody());
        JsonNode components = responseNode.get("_embedded").get("sw360:components");
        assertTrue(components.isArray());
        assertEquals(1, components.size());
        assertEquals(component.getName(), components.get(0).get("name").textValue());
    }

    @Test
    public void should_get_releases_by_component() throws Exception {
        List<ReleaseLink> releaseLinks = new ArrayList<>();
        ReleaseLink releaseLink1 = new ReleaseLink();
        releaseLink1.setId("release-1");
        releaseLink1.setName("Angular");
        releaseLink1.setVersion("2.3.0");
        releaseLink1.setMainlineState(MainlineState.OPEN);
        releaseLink1.setClearingState(ClearingState.APPROVED);
        releaseLinks.add(releaseLink1);

        ReleaseLink releaseLink2 = new ReleaseLink();
        releaseLink2.setId("release-2");
        releaseLink2.setName("Angular");
        releaseLink2.setVersion("2.4.0");
        releaseLink2.setMainlineState(MainlineState.MAINLINE);
        releaseLink2.setClearingState(ClearingState.UNDER_CLEARING);
        releaseLinks.add(releaseLink2);

        Mockito.doReturn(Collections.singletonMap(
                new PaginationData().setRowsPerPage(releaseLinks.size()).setDisplayStart(0).setTotalRowCount(releaseLinks.size()),
                releaseLinks
        )).when(componentServiceMock)
                .searchReleaseLinksByComponentWithLucene(eq("component-1"), any(), any(), any());

        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components/component-1/releases",
                        HttpMethod.GET,
                        new HttpEntity<>(null, headers),
                        String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JsonNode responseNode = new ObjectMapper().readTree(response.getBody());
        JsonNode releaseLinksNode = responseNode.get("_embedded").get("sw360:releaseLinks");
        assertTrue(releaseLinksNode.isArray());
        assertEquals(2, releaseLinksNode.size());
        assertEquals("Angular", releaseLinksNode.get(0).get("name").textValue());
        assertEquals("2.3.0", releaseLinksNode.get(0).get("version").textValue());
        assertEquals("OPEN", releaseLinksNode.get(0).get("mainlineState").textValue());
        assertEquals("APPROVED", releaseLinksNode.get(0).get("clearingState").textValue());
    }

    private static Map<PaginationData, List<ReleaseLink>> releaseLinkPage(String... versions) {
        List<ReleaseLink> links = new ArrayList<>();
        for (int i = 0; i < versions.length; i++) {
            links.add(new ReleaseLink().setId("release-" + i).setName("Angular").setVersion(versions[i])
                    .setMainlineState(MainlineState.OPEN).setClearingState(ClearingState.APPROVED));
        }
        return Collections.singletonMap(
                new PaginationData().setRowsPerPage(Math.max(links.size(), 1)).setDisplayStart(0)
                        .setTotalRowCount(links.size()),
                links);
    }

    private ResponseEntity<String> getComponentReleases(String query) throws IOException {
        return new TestRestTemplate().exchange(
                "http://localhost:" + port + "/api/components/component-1/releases" + query,
                HttpMethod.GET, new HttpEntity<>(null, getHeaders(port)), String.class);
    }

    private static List<String> versionsOf(ResponseEntity<String> response) throws IOException {
        JsonNode links = new ObjectMapper().readTree(response.getBody()).get("_embedded").get("sw360:releaseLinks");
        List<String> versions = new ArrayList<>();
        links.forEach(link -> versions.add(link.get("version").textValue()));
        return versions;
    }

    @Test
    public void should_use_lucene_for_component_releases_by_default_without_search_text() throws Exception {
        Mockito.doReturn(releaseLinkPage("1.0.0")).when(componentServiceMock)
                .searchReleaseLinksByComponentWithLucene(eq("component-1"), any(), any(), any());

        ResponseEntity<String> response = getComponentReleases("");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(componentServiceMock).searchReleaseLinksByComponentWithLucene(eq("component-1"), eq(""), any(), any());
        verify(componentServiceMock, never()).getReleaseLinksByComponentIdWithPagination(any(), any(), any());
    }

    @Test
    public void should_use_lucene_for_component_releases_when_lucene_search_true() throws Exception {
        Mockito.doReturn(releaseLinkPage("1.0.0")).when(componentServiceMock)
                .searchReleaseLinksByComponentWithLucene(eq("component-1"), any(), any(), any());

        ResponseEntity<String> response = getComponentReleases("?luceneSearch=true");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(componentServiceMock).searchReleaseLinksByComponentWithLucene(eq("component-1"), eq(""), any(), any());
        verify(componentServiceMock, never()).getReleaseLinksByComponentIdWithPagination(any(), any(), any());
    }

    @Test
    public void should_pass_search_text_to_lucene_for_component_releases() throws Exception {
        Mockito.doReturn(releaseLinkPage("2.4.0")).when(componentServiceMock)
                .searchReleaseLinksByComponentWithLucene(eq("component-1"), any(), any(), any());

        ResponseEntity<String> response = getComponentReleases("?searchText=2.4&luceneSearch=true");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(componentServiceMock).searchReleaseLinksByComponentWithLucene(eq("component-1"), eq("2.4"), any(), any());
        assertEquals(List.of("2.4.0"), versionsOf(response));
    }

    @Test
    public void should_use_couchdb_for_component_releases_when_lucene_search_false() throws Exception {
        Mockito.doReturn(releaseLinkPage("1.0.0", "2.0.0")).when(componentServiceMock)
                .getReleaseLinksByComponentIdWithPagination(eq("component-1"), any(), any());

        ResponseEntity<String> response = getComponentReleases("?luceneSearch=false");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(componentServiceMock).getReleaseLinksByComponentIdWithPagination(eq("component-1"), any(), any());
        verify(componentServiceMock, never()).searchReleaseLinksByComponentWithLucene(any(), any(), any(), any());
        assertEquals(List.of("1.0.0", "2.0.0"), versionsOf(response));
    }

    @Test
    public void should_filter_by_name_for_component_releases_when_lucene_search_false() throws Exception {
        Map<PaginationData, List<ReleaseLink>> page = releaseLinkPage("1.0.0", "2.0.0");
        page.values().iterator().next().get(1).setName("Other");
        Mockito.doReturn(page).when(componentServiceMock)
                .getReleaseLinksByComponentIdWithPagination(eq("component-1"), any(), any());

        ResponseEntity<String> response = getComponentReleases("?luceneSearch=false&searchText=angular");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(componentServiceMock, never()).searchReleaseLinksByComponentWithLucene(any(), any(), any(), any());
        assertEquals(List.of("1.0.0"), versionsOf(response));
    }

    @Test
    public void should_pass_version_asc_sort_to_lucene_for_component_releases() throws Exception {
        Mockito.doReturn(releaseLinkPage("1.0.0")).when(componentServiceMock)
                .searchReleaseLinksByComponentWithLucene(eq("component-1"), any(), any(), any());

        getComponentReleases("?sort=version,asc&page=0&page_entries=10");

        org.mockito.ArgumentCaptor<org.springframework.data.domain.Pageable> captor =
                org.mockito.ArgumentCaptor.forClass(org.springframework.data.domain.Pageable.class);
        verify(componentServiceMock).searchReleaseLinksByComponentWithLucene(eq("component-1"), eq(""), any(), captor.capture());
        org.springframework.data.domain.Sort.Order order = captor.getValue().getSort().getOrderFor("version");
        assertNotNull(order);
        assertTrue(order.isAscending());
    }

    @Test
    public void should_pass_version_desc_sort_to_lucene_for_component_releases() throws Exception {
        Mockito.doReturn(releaseLinkPage("1.0.0")).when(componentServiceMock)
                .searchReleaseLinksByComponentWithLucene(eq("component-1"), any(), any(), any());

        getComponentReleases("?sort=version,desc&page=0&page_entries=10");

        org.mockito.ArgumentCaptor<org.springframework.data.domain.Pageable> captor =
                org.mockito.ArgumentCaptor.forClass(org.springframework.data.domain.Pageable.class);
        verify(componentServiceMock).searchReleaseLinksByComponentWithLucene(eq("component-1"), eq(""), any(), captor.capture());
        org.springframework.data.domain.Sort.Order order = captor.getValue().getSort().getOrderFor("version");
        assertNotNull(order);
        assertTrue(order.isDescending());
    }

    @Test
    public void should_preserve_lucene_version_order_for_component_releases() throws Exception {
        String[] sorted = {"1", "1.0.0-alpha", "1.0.0", "1.2.0", "1.2.15", "2.0.0", "3.5 SP1", "4.0.0",
                "4.0.0.0_conflict", "4.10.2", "10.0.10-servicing.26427.1", "10.0.10", "10.0.25.35903", "abc"};
        Mockito.doReturn(releaseLinkPage(sorted)).when(componentServiceMock)
                .searchReleaseLinksByComponentWithLucene(eq("component-1"), any(), any(), any());

        ResponseEntity<String> response = getComponentReleases("?sort=version,asc&page=0&page_entries=20");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(Arrays.asList(sorted), versionsOf(response));
    }

    @Test
    public void should_return_empty_page_for_component_without_releases() throws Exception {
        Mockito.doReturn(releaseLinkPage()).when(componentServiceMock)
                .searchReleaseLinksByComponentWithLucene(eq("component-1"), any(), any(), any());

        ResponseEntity<String> response = getComponentReleases("?sort=version,asc");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JsonNode body = new ObjectMapper().readTree(response.getBody());
        assertEquals(0, body.get("page").get("totalElements").asInt());
    }

    @Test
    public void should_get_component_vulnerabilities() throws Exception {
        List<VulnerabilityDTO> vulnerabilities = new ArrayList<>();
        VulnerabilityDTO vulnerability1 = new VulnerabilityDTO();
        vulnerability1.setExternalId("CVE-2023-1234");
        vulnerability1.setTitle("Test Vulnerability");
        vulnerability1.setDescription("Test vulnerability description");
        vulnerabilities.add(vulnerability1);

        VulnerabilityDTO vulnerability2 = new VulnerabilityDTO();
        vulnerability2.setExternalId("CVE-2023-5678");
        vulnerability2.setTitle("Another Test Vulnerability");
        vulnerability2.setDescription("Another test vulnerability description");
        vulnerabilities.add(vulnerability2);

        Mockito.doReturn(vulnerabilities).when(componentServiceMock)
                .getVulnerabilitiesByComponent(eq("component-1"), any());

        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components/component-1/vulnerabilities",
                        HttpMethod.GET,
                        new HttpEntity<>(null, headers),
                        String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JsonNode responseNode = new ObjectMapper().readTree(response.getBody());
        JsonNode vulnerabilitiesNode = responseNode.get("_embedded").get("sw360:vulnerabilityDTOes");
        assertTrue(vulnerabilitiesNode.isArray());
        assertEquals(2, vulnerabilitiesNode.size());
        assertEquals("CVE-2023-1234", vulnerabilitiesNode.get(0).get("externalId").textValue());
        assertEquals("Test Vulnerability", vulnerabilitiesNode.get(0).get("title").textValue());
    }

    @Test
    public void should_split_components() throws Exception {
        Component srcComponent = new Component();
        srcComponent.setId("17653524");
        srcComponent.setName("Angular");
        srcComponent.setComponentOwner("John");
        srcComponent.setDescription("Angular is a development platform for building mobile and desktop web applications.");

        Component targetComponent = new Component();
        targetComponent.setId("87654321");
        targetComponent.setName("Angular");
        targetComponent.setComponentOwner("John");
        targetComponent.setDescription("Angular is a development platform for building mobile and desktop web applications.");

        Map<String, Object> componentsMap = new HashMap<>();
        componentsMap.put("srcComponent", srcComponent);
        componentsMap.put("targetComponent", targetComponent);

        HttpHeaders headers = getHeaders(port);
        headers.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/components/splitComponents",
                        HttpMethod.PATCH,
                        new HttpEntity<>(componentsMap, headers),
                        String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
    }

    @Test
    public void should_get_component_report() throws Exception {
        HttpHeaders headers = getHeaders(port);
        ResponseEntity<String> response =
                new TestRestTemplate().exchange("http://localhost:" + port + "/api/reports?withlinkedreleases=true&module=components&excludeReleaseVersion=false",
                        HttpMethod.GET,
                        new HttpEntity<>(null, headers),
                        String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
    }

    @Test
    public void should_search_components_by_name_with_lucene() throws Exception {
        mockRefineSearch(List.of(component));

        ResponseEntity<String> response = luceneGet("/api/components?name=Component&luceneSearch=true&page=0&page_entries=5");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JsonNode components = new ObjectMapper().readTree(response.getBody())
                .get("_embedded").get("sw360:components");
        assertEquals(1, components.size());
        assertEquals(component.getName(), components.get(0).get("name").textValue());
    }

    @Test
    public void should_search_with_multiple_filters_lucene() throws Exception {
        Component filtered = new Component();
        filtered.setName("Apache Commons");
        filtered.setId("filtered-1");
        filtered.setComponentType(org.eclipse.sw360.datahandler.thrift.components.ComponentType.OSS);
        filtered.setCreatedBy("admin@sw360.org");
        mockRefineSearch(List.of(filtered));

        ResponseEntity<String> response = luceneGet("/api/components?name=Apache&type=OSS&luceneSearch=true");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, new ObjectMapper().readTree(response.getBody())
                .get("_embedded").get("sw360:components").size());
    }

    @Test
    public void should_return_empty_when_lucene_finds_nothing() throws Exception {
        mockRefineSearch(new ArrayList<>());

        ResponseEntity<String> response = luceneGet("/api/components?name=NonExistent&luceneSearch=true");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        TestHelper.checkResponse(response.getBody(), "components", 0);
    }

    @Test
    public void should_search_with_sort_params() throws Exception {
        mockRefineSearch(List.of(component));

        assertEquals(HttpStatus.OK, luceneGet("/api/components?name=X&luceneSearch=true&sort=name,desc").getStatusCode());
    }

    @Test
    public void should_search_without_name_filter() throws Exception {
        mockRefineSearch(List.of(component));

        assertEquals(HttpStatus.OK, luceneGet("/api/components?type=OSS&luceneSearch=true").getStatusCode());
    }

    @Test
    public void should_fall_back_to_exact_search_when_lucene_disabled() throws Exception {
        Mockito.doReturn(paginationMapOf(List.of(component))).when(componentServiceMock)
                .searchComponentByExactValues(any(), any(), any());

        assertEquals(HttpStatus.OK, luceneGet("/api/components?name=Component&luceneSearch=false").getStatusCode());
        verify(componentServiceMock, atLeastOnce()).searchComponentByExactValues(any(), any(), any());
    }

    @Test
    public void should_search_with_pagination_page_2() throws Exception {
        Mockito.doReturn(Collections.singletonMap(
                new PaginationData().setRowsPerPage(5).setDisplayStart(5).setTotalRowCount(10),
                List.of(component)
        )).when(componentServiceMock).refineSearch(any(), any(), any());

        ResponseEntity<String> response = luceneGet("/api/components?name=X&luceneSearch=true&page=1&page_entries=5");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JsonNode responseNode = new ObjectMapper().readTree(response.getBody());
        assertTrue(responseNode.has("page"));
        assertEquals(1, responseNode.get("page").get("number").intValue());
    }

    @Test
    public void should_search_by_vendor_filter() throws Exception {
        mockRefineSearch(List.of(component));
        assertEquals(HttpStatus.OK, luceneGet("/api/components?vendors=Siemens&luceneSearch=true").getStatusCode());
    }

    @Test
    public void should_search_by_createdOn_filter() throws Exception {
        component.setCreatedOn("2026-07-01");
        mockRefineSearch(List.of(component));
        assertEquals(HttpStatus.OK, luceneGet("/api/components?createdOn=2026-07-01&luceneSearch=true").getStatusCode());
    }

    private void mockRefineSearch(List<Component> results) throws TException {
        Mockito.doReturn(paginationMapOf(results)).when(componentServiceMock)
                .refineSearch(any(), any(), any());
    }

    private static Map<PaginationData, List<Component>> paginationMapOf(List<Component> results) {
        return Collections.singletonMap(
                new PaginationData().setRowsPerPage(10).setDisplayStart(0).setTotalRowCount(results.size()),
                results);
    }

    private ResponseEntity<String> luceneGet(String path) throws IOException {
        // Re-apply auth mock defensively to avoid cross-test mock contamination in CI.
        setupMockerUser();
        HttpHeaders headers = getHeaders(port);
        return new TestRestTemplate().exchange(
                "http://localhost:" + port + path, HttpMethod.GET,
                new HttpEntity<>(null, headers), String.class);
    }
}
