/*
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.rest.resourceserver.integration;

import org.eclipse.sw360.datahandler.common.SW360Constants;
import org.eclipse.sw360.datahandler.thrift.ReportFormat;
import org.eclipse.sw360.rest.resourceserver.TestHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.io.ByteArrayInputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;

public class ReportTest extends TestIntegrationBase {

    @LocalServerPort
    private int port;

    @BeforeEach
    public void before() throws Exception {
        given(this.userServiceMock.getUserByEmailOrExternalId("admin@sw360.org"))
                .willReturn(TestHelper.getTestUser());

        ByteBuffer dummyBuffer = ByteBuffer.wrap("dummy content".getBytes());

        given(sw360ReportServiceMock.getLicenseInfoBuffer(any(), eq("project123"), any()))
                .willReturn(dummyBuffer);

        // Return a filename with non-ASCII characters (™ symbol)
        given(sw360ReportServiceMock.getGenericLicInfoFileName(any(), eq("project123"), any(), any()))
                .willReturn("LicenseInfo-Gridscale X\u2122 Protection-1.2.1-2026-05-16_16_09_30.docx");
    }

    @Test
    public void should_return_report_with_valid_content_disposition_for_unicode_project_name() throws Exception {
        HttpHeaders headers = getHeaders(port);
        String url = "http://localhost:" + port + "/api/reports"
                + "?module=licenseInfo"
                + "&projectId=project123"
                + "&generatorClassName=DocxGenerator"
                + "&variant=REPORT";

        ResponseEntity<byte[]> response = new TestRestTemplate().exchange(
                url,
                HttpMethod.GET,
                new HttpEntity<>(null, headers),
                byte[].class);

        assertEquals(HttpStatus.OK, response.getStatusCode());

        String contentDisposition = response.getHeaders().getFirst("Content-Disposition");
        assertNotNull("Content-Disposition header should be present", contentDisposition);
        // ASCII fallback should have non-ASCII replaced with underscore
        assertTrue(contentDisposition.contains("filename=\"LicenseInfo-Gridscale X_ Protection-1.2.1-2026-05-16_16_09_30.docx\""), "Should contain ASCII fallback filename");
        // RFC 5987 encoded filename should be present
        assertTrue(contentDisposition.contains("filename*=UTF-8''"), "Should contain RFC 5987 filename*");
        // Should contain URL-encoded trademark symbol
        assertTrue(contentDisposition.contains("%E2%84%A2"), "Should contain encoded TM symbol");
    }

    @Test
    public void should_return_report_with_ascii_only_project_name() throws Exception {
        given(sw360ReportServiceMock.getGenericLicInfoFileName(any(), eq("projectAscii"), any(), any()))
                .willReturn("LicenseInfo-SimpleProject-1.0-2026-05-16.docx");

        ByteBuffer dummyBuffer = ByteBuffer.wrap("dummy content".getBytes());
        given(sw360ReportServiceMock.getLicenseInfoBuffer(any(), eq("projectAscii"), any()))
                .willReturn(dummyBuffer);

        HttpHeaders headers = getHeaders(port);
        String url = "http://localhost:" + port + "/api/reports"
                + "?module=licenseInfo"
                + "&projectId=projectAscii"
                + "&generatorClassName=DocxGenerator"
                + "&variant=REPORT";

        ResponseEntity<byte[]> response = new TestRestTemplate().exchange(
                url,
                HttpMethod.GET,
                new HttpEntity<>(null, headers),
                byte[].class);

        assertEquals(HttpStatus.OK, response.getStatusCode());

        String contentDisposition = response.getHeaders().getFirst("Content-Disposition");
        assertNotNull(contentDisposition, "Content-Disposition header should be present");
        assertTrue(contentDisposition.contains("filename=\"LicenseInfo-SimpleProject-1.0-2026-05-16.docx\""), "Should contain the original filename");
        assertTrue(contentDisposition.contains("filename*=UTF-8''"), "Should contain RFC 5987 filename*");
    }

    @Test
    public void should_download_license_info_report_when_generator_class_name_is_omitted() throws Exception {
        byte[] payload = "license info fallback content".getBytes(StandardCharsets.UTF_8);
        given(sw360ReportServiceMock.getLicenseInfoReportStreamFromUrl("tokenNoGen"))
                .willReturn(new ByteArrayInputStream(payload));
        given(sw360ReportServiceMock.getGenericLicInfoFileName(any(), eq("projNoGen"), isNull(), isNull()))
                .willReturn("LicenseInfo-Fallback-1.0.xlsx");

        String url = "http://localhost:" + port + "/api/reports/download"
                + "?module=licenseInfo"
                + "&projectId=projNoGen"
                + "&token=tokenNoGen";

        ResponseEntity<byte[]> response = new TestRestTemplate().exchange(
                url,
                HttpMethod.GET,
                new HttpEntity<>(null, getHeaders(port)),
                byte[].class);

        assertDownloadResponse(
                response,
                SW360Constants.CONTENT_TYPE_OPENXML_SPREADSHEET,
                "filename=\"LicenseInfo-Fallback-1.0.xlsx\"",
                payload);
    }

    @Test
    public void should_download_license_info_report_when_generator_class_name_is_unrecognized() throws Exception {
        byte[] payload = "custom generator bytes".getBytes(StandardCharsets.UTF_8);
        given(sw360ReportServiceMock.getLicenseInfoReportStreamFromUrl("tokenCustomGen"))
                .willReturn(new ByteArrayInputStream(payload));

        String url = "http://localhost:" + port + "/api/reports/download"
                + "?module=licenseInfo"
                + "&projectId=project123"
                + "&generatorClassName=CustomGenerator"
                + "&variant=REPORT"
                + "&token=tokenCustomGen";

        ResponseEntity<byte[]> response = new TestRestTemplate().exchange(
                url,
                HttpMethod.GET,
                new HttpEntity<>(null, getHeaders(port)),
                byte[].class);

        assertDownloadResponse(response, SW360Constants.CONTENT_TYPE_OPENXML_SPREADSHEET, null, payload);
    }

    @Test
    public void should_download_license_info_report_as_docx() throws Exception {
        byte[] payload = "payload-DocxGenerator".getBytes(StandardCharsets.UTF_8);
        given(sw360ReportServiceMock.getLicenseInfoReportStreamFromUrl("tokDocx"))
                .willReturn(new ByteArrayInputStream(payload));
        given(sw360ReportServiceMock.getGenericLicInfoFileName(
                any(), eq("projGen"), eq("DocxGenerator"), eq("DISCLOSURE")))
                .willReturn("LicenseInfo-Docx.docx");

        String url = "http://localhost:" + port + "/api/reports/download"
                + "?module=licenseInfo"
                + "&projectId=projGen"
                + "&generatorClassName=DocxGenerator"
                + "&variant=DISCLOSURE"
                + "&token=tokDocx";

        ResponseEntity<byte[]> response = new TestRestTemplate().exchange(
                url, HttpMethod.GET, new HttpEntity<>(null, getHeaders(port)), byte[].class);

        assertDownloadResponse(
                response,
                SW360Constants.CONTENT_TYPE_DOCX,
                "filename=\"LicenseInfo-Docx.docx\"",
                payload);
    }

    @Test
    public void should_download_license_info_report_as_xhtml() throws Exception {
        byte[] payload = "payload-XhtmlGenerator".getBytes(StandardCharsets.UTF_8);
        given(sw360ReportServiceMock.getLicenseInfoReportStreamFromUrl("tokXhtml"))
                .willReturn(new ByteArrayInputStream(payload));
        given(sw360ReportServiceMock.getGenericLicInfoFileName(
                any(), eq("projGen"), eq("XhtmlGenerator"), eq("DISCLOSURE")))
                .willReturn("LicenseInfo-Xhtml.html");

        String url = "http://localhost:" + port + "/api/reports/download"
                + "?module=licenseInfo"
                + "&projectId=projGen"
                + "&generatorClassName=XhtmlGenerator"
                + "&variant=DISCLOSURE"
                + "&token=tokXhtml";

        ResponseEntity<byte[]> response = new TestRestTemplate().exchange(
                url, HttpMethod.GET, new HttpEntity<>(null, getHeaders(port)), byte[].class);

        assertDownloadResponse(
                response,
                SW360Constants.CONTENT_TYPE_XHTML,
                "filename=\"LicenseInfo-Xhtml.html\"",
                payload);
    }

    @Test
    public void should_download_license_info_report_as_text() throws Exception {
        byte[] payload = "payload-TextGenerator".getBytes(StandardCharsets.UTF_8);
        given(sw360ReportServiceMock.getLicenseInfoReportStreamFromUrl("tokText"))
                .willReturn(new ByteArrayInputStream(payload));
        given(sw360ReportServiceMock.getGenericLicInfoFileName(
                any(), eq("projGen"), eq("TextGenerator"), eq("DISCLOSURE")))
                .willReturn("LicenseInfo-Text.txt");

        String url = "http://localhost:" + port + "/api/reports/download"
                + "?module=licenseInfo"
                + "&projectId=projGen"
                + "&generatorClassName=TextGenerator"
                + "&variant=DISCLOSURE"
                + "&token=tokText";

        ResponseEntity<byte[]> response = new TestRestTemplate().exchange(
                url, HttpMethod.GET, new HttpEntity<>(null, getHeaders(port)), byte[].class);

        assertDownloadResponse(
                response,
                SW360Constants.CONTENT_TYPE_TEXT,
                "filename=\"LicenseInfo-Text.txt\"",
                payload);
    }

    @Test
    public void should_return_server_error_when_license_info_download_stream_is_null() throws Exception {
        given(sw360ReportServiceMock.getLicenseInfoReportStreamFromUrl("tokenNullStream"))
                .willReturn(null);

        String url = "http://localhost:" + port + "/api/reports/download"
                + "?module=licenseInfo"
                + "&token=tokenNullStream";

        ResponseEntity<byte[]> response = new TestRestTemplate().exchange(
                url,
                HttpMethod.GET,
                new HttpEntity<>(null, getHeaders(port)),
                byte[].class);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
    }

    @Test
    public void should_download_projects_report_in_requested_format() throws Exception {
        byte[] csvPayload = "name,version\nDemo,1.0".getBytes(StandardCharsets.UTF_8);
        given(sw360ReportServiceMock.getReportStreamFromURl(any(), anyBoolean(), eq("tokenProjCsv")))
                .willReturn(ByteBuffer.wrap(csvPayload));
        given(sw360ReportServiceMock.getDocumentName(any(), eq("projCsv"), eq(SW360Constants.PROJECTS),
                eq(ReportFormat.CSV)))
                .willReturn("project-Demo-1.0.csv");

        String url = "http://localhost:" + port + "/api/reports/download"
                + "?module=projects"
                + "&projectId=projCsv"
                + "&format=csv"
                + "&token=tokenProjCsv";

        ResponseEntity<byte[]> response = new TestRestTemplate().exchange(
                url,
                HttpMethod.GET,
                new HttpEntity<>(null, getHeaders(port)),
                byte[].class);

        assertDownloadResponse(
                response,
                SW360Constants.CONTENT_TYPE_CSV,
                "filename=\"project-Demo-1.0.csv\"",
                csvPayload);
    }

    @Test
    public void should_download_components_report_as_json() throws Exception {
        byte[] jsonPayload = "[{\"name\":\"Comp\"}]".getBytes(StandardCharsets.UTF_8);
        given(sw360ReportServiceMock.getComponentReportStreamFromURl(any(), anyBoolean(), eq("tokenCompJson")))
                .willReturn(ByteBuffer.wrap(jsonPayload));
        given(sw360ReportServiceMock.getDocumentName(any(), isNull(), eq(SW360Constants.COMPONENTS),
                eq(ReportFormat.JSON)))
                .willReturn("components-2026.json");

        String compUrl = "http://localhost:" + port + "/api/reports/download"
                + "?module=components&format=json&token=tokenCompJson";
        ResponseEntity<byte[]> compResponse = new TestRestTemplate().exchange(
                compUrl, HttpMethod.GET, new HttpEntity<>(null, getHeaders(port)), byte[].class);

        assertDownloadResponse(
                compResponse,
                SW360Constants.CONTENT_TYPE_JSON,
                "filename=\"components-2026.json\"",
                jsonPayload);
    }

    @Test
    public void should_download_components_report_as_xml() throws Exception {
        byte[] xmlPayload = "<components/>".getBytes(StandardCharsets.UTF_8);
        given(sw360ReportServiceMock.getComponentReportStreamFromURl(any(), anyBoolean(), eq("tokenCompXml")))
                .willReturn(ByteBuffer.wrap(xmlPayload));
        given(sw360ReportServiceMock.getDocumentName(any(), isNull(), eq(SW360Constants.COMPONENTS),
                eq(ReportFormat.XML)))
                .willReturn("components-2026.xml");

        String compXmlUrl = "http://localhost:" + port + "/api/reports/download"
                + "?module=components&format=xml&token=tokenCompXml";
        ResponseEntity<byte[]> compXmlResponse = new TestRestTemplate().exchange(
                compXmlUrl, HttpMethod.GET, new HttpEntity<>(null, getHeaders(port)), byte[].class);

        assertDownloadResponse(
                compXmlResponse,
                SW360Constants.CONTENT_TYPE_XML,
                "filename=\"components-2026.xml\"",
                xmlPayload);
    }

    @Test
    public void should_download_licenses_report_as_spreadsheet() throws Exception {
        byte[] licPayload = "licenses-xlsx-bytes".getBytes(StandardCharsets.UTF_8);
        given(sw360ReportServiceMock.getLicenseReportStreamFromURl("tokenLic"))
                .willReturn(ByteBuffer.wrap(licPayload));

        String licUrl = "http://localhost:" + port + "/api/reports/download"
                + "?module=licenses&token=tokenLic";
        ResponseEntity<byte[]> licResponse = new TestRestTemplate().exchange(
                licUrl, HttpMethod.GET, new HttpEntity<>(null, getHeaders(port)), byte[].class);

        assertDownloadResponse(
                licResponse,
                SW360Constants.CONTENT_TYPE_OPENXML_SPREADSHEET,
                "licenses-",
                licPayload);
    }

    @Test
    public void should_return_bad_request_when_license_info_generator_or_variant_missing() throws Exception {
        String url = "http://localhost:" + port + "/api/reports?module=licenseInfo";

        ResponseEntity<byte[]> response = new TestRestTemplate().exchange(
                url,
                HttpMethod.GET,
                new HttpEntity<>(null, getHeaders(port)),
                byte[].class);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    private void assertDownloadResponse(
            ResponseEntity<byte[]> response,
            String expectedContentType,
            String expectedContentDispositionPart,
            byte[] expectedPayload
    ) {
        assertEquals(HttpStatus.OK, response.getStatusCode());
        String contentType = response.getHeaders().getFirst(HttpHeaders.CONTENT_TYPE);
        assertNotNull(contentType, "Content-Type header should be present");
        assertTrue(contentType.startsWith(expectedContentType));
        if (expectedContentDispositionPart != null) {
            String contentDisposition = response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION);
            assertNotNull(contentDisposition, "Content-Disposition header should be present");
            assertTrue(contentDisposition.contains(expectedContentDispositionPart));
        }
        assertArrayEquals(expectedPayload, response.getBody());
    }
}
