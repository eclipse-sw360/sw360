/*
SPDX-FileCopyrightText: © 2023-2024 Siemens AG
SPDX-License-Identifier: EPL-2.0
*/

package org.eclipse.sw360.rest.resourceserver.report;

import org.eclipse.sw360.rest.resourceserver.configuration.UiActionAccess;
import static com.google.common.base.Strings.isNullOrEmpty;
import static org.eclipse.sw360.datahandler.common.SW360ConfigKeys.MAIL_REQUEST_FOR_REPORT;
import static org.eclipse.sw360.datahandler.common.SW360Constants.CONTENT_TYPE_OPENXML_SPREADSHEET;
import static org.eclipse.sw360.datahandler.common.SW360Constants.JSON_FILE_EXTENSION;
import static org.eclipse.sw360.datahandler.common.SW360Constants.XML_FILE_EXTENSION;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

import org.eclipse.sw360.datahandler.thrift.ReportFormat;
import org.eclipse.sw360.datahandler.thrift.projects.ProjectClearingState;
import org.eclipse.sw360.datahandler.thrift.projects.ProjectRelationship;
import org.eclipse.sw360.datahandler.thrift.projects.ProjectState;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.thrift.TException;
import org.eclipse.sw360.datahandler.common.SW360Constants;
import org.eclipse.sw360.datahandler.common.SW360Utils;
import org.eclipse.sw360.datahandler.thrift.ReleaseRelationship;
import org.eclipse.sw360.datahandler.thrift.SW360Exception;
import org.eclipse.sw360.datahandler.thrift.licenseinfo.OutputFormatVariant;
import org.eclipse.sw360.datahandler.thrift.projects.SW360ReportBean;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.rest.resourceserver.core.BadRequestClientException;
import org.eclipse.sw360.rest.resourceserver.core.RestControllerHelper;
import org.jetbrains.annotations.Contract;
import org.springframework.data.rest.webmvc.BasePathAwareController;
import org.springframework.data.rest.webmvc.RepositoryLinksResource;
import org.springframework.data.rest.webmvc.ResourceNotFoundException;
import org.springframework.hateoas.server.RepresentationModelProcessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;

@BasePathAwareController
@RequiredArgsConstructor
@RestController
@SecurityRequirement(name = "tokenAuth")
@SecurityRequirement(name = "basic")
public class SW360ReportController implements RepresentationModelProcessor<RepositoryLinksResource> {
    private final UiActionAccess uiActionAccess;
    public static final String REPORTS_URL = "/reports";
    public static final String CONTENT_DISPOSITION = "Content-Disposition";
    private static final Logger log = LogManager.getLogger(SW360ReportController.class);
    private static final String LICENSE_INFO = "licenseInfo";
    private static final String LICENSES_RESOURCE_BUNDLE = "licenseResourceBundle";
    private static final String ZIP_CONTENT_TYPE = "application/zip";
    private static final String EXPORT_CREATE_PROJ_CLEARING_REPORT = "exportCreateProjectClearingReport";
    private static final List<String> GENERATOR_MODULES = List.of(LICENSE_INFO, EXPORT_CREATE_PROJ_CLEARING_REPORT);
    public static final String ATTACHMENT_FILENAME_S = "attachment; filename=\"%s\"";
    @NonNull
    private final RestControllerHelper restControllerHelper;
    @NonNull
    private final SW360ReportService sw360ReportService;
    @NonNull
    private final ObjectMapper objectMapper;
    private final ByteBuffer defaultByteBufferVal = ByteBuffer.wrap(new byte[0]);

    @Override
    public RepositoryLinksResource process(RepositoryLinksResource resource) {
        resource.add(linkTo(SW360ReportController.class).slash("api/" + REPORTS_URL).withRel("reports"));
        return resource;
    }

    @Operation(
            summary = "Generate the reports.",
            description = """
                    Generate the reports.

                    Combination of `generatorClassName` and `variant` possible are:

                    When `variant` is `DISCLOSURE`, `generatorClassName` can be one of: \
                    `TextGenerator`, `XhtmlGenerator` or `DISCLOSURE`.
                    When `variant` is `REPORT`, `generatorClassName` can be one of: \
                    `DocxGenerator`.""",
            tags = {"Reports"}
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Report successfully generated."),
            @ApiResponse(responseCode = "400", description = "Invalid report parameters."),
            @ApiResponse(responseCode = "500", description = "Report generation failed.")
    })
    @GetMapping(value = REPORTS_URL)
    public void getProjectReport(
            @Parameter(description = "Projects with linked releases.")
            @RequestParam(value = "withlinkedreleases", required = false, defaultValue = "false") boolean withLinkedReleases,
            @Parameter(description = "Project id.")
            @RequestParam(value = "projectId", required = false) String projectId,
            @Parameter(description = "Module name.", schema = @Schema(allowableValues = {
                    SW360Constants.PROJECTS, SW360Constants.COMPONENTS, SW360Constants.LICENSES,
                    LICENSE_INFO, LICENSES_RESOURCE_BUNDLE, SW360Constants.PROJECT_RELEASE_SPREADSHEET_WITH_ECCINFO,
                    EXPORT_CREATE_PROJ_CLEARING_REPORT, SW360Constants.SBOM, SW360Constants.OBLIGATIONS
            }))
            @RequestParam(value = "module", required = true) String module,
            @Parameter(description = "Exclude release version from the license info file")
            @RequestParam(value = "excludeReleaseVersion", required = false, defaultValue = "false") boolean excludeReleaseVersion,
            @Parameter(description = "Output generator class. Required for modules [" + LICENSE_INFO + ", " + EXPORT_CREATE_PROJ_CLEARING_REPORT + "]",
                    schema = @Schema(type = "string", allowableValues = {"DocxGenerator", "XhtmlGenerator", "TextGenerator"}))
            @RequestParam(value = "generatorClassName", required = false) String generatorClassName,
            @Parameter(description = "Variant of the report. Required for modules [" + LICENSE_INFO + ", " + EXPORT_CREATE_PROJ_CLEARING_REPORT + "]",
                    schema = @Schema(implementation = OutputFormatVariant.class))
            @RequestParam(value = "variant", required = false) String variant,
            @Parameter(description = "Template for generating report. Can be supplied with modules [" + LICENSE_INFO + ", " + EXPORT_CREATE_PROJ_CLEARING_REPORT + "]")
            @RequestParam(value = "template", required = false, defaultValue = "") String template,
            @Parameter(description = "The external Ids of the project. External Ids can be supplied multiple with comma separated. " +
                    "Can be supplied with modules [" + LICENSE_INFO + ", " + EXPORT_CREATE_PROJ_CLEARING_REPORT + "]", example = "376577,12345")
            @RequestParam(value = "externalIds", required = false, defaultValue = "") String externalIds,
            @Parameter(description = "Generate report for only current project or with Sub projects. Can be supplied with modules [" + LICENSE_INFO + ", " + EXPORT_CREATE_PROJ_CLEARING_REPORT + "]")
            @RequestParam(value = "withSubProject", required = false, defaultValue = "false") boolean withSubProject,
            @Parameter(description = "Type of SBOM file", schema = @Schema(allowableValues = {XML_FILE_EXTENSION, JSON_FILE_EXTENSION}))
            @RequestParam(value = "bomType", required = false) String bomType,
            @Parameter(description = "Selected Release Relationships. Can be supplied with modules [" + LICENSE_INFO + "]", example = "CONTAINED,UNKNOWN")
            @RequestParam(value = "selectedRelRelationship", required = false) List<ReleaseRelationship> selectedRelRelationship,
            @Parameter(description = "Selected Project Relationships. Can be supplied with modules [" + LICENSE_INFO + "]", example = "UNKNOWN,CONTAINED")
            @RequestParam(value = "selectedProjectRelationship", required = false) List<ProjectRelationship> selectedProjectRelationship,
            @Parameter(description = "Export format for projects and components modules. Supported values: xlsx, csv, json, xml. Default is xlsx.",
                    schema = @Schema(allowableValues = {"xlsx", "csv", "json", "xml"}))
            @RequestParam(value = "format", required = false, defaultValue = "xlsx") String format,
            @Parameter(description = "Filter projects by name. Applies to module=projects export.")
            @RequestParam(value = "name", required = false) String name,
            @Parameter(description = "Filter projects by type. Applies to module=projects export.")
            @RequestParam(value = "type", required = false) String type,
            @Parameter(description = "Filter projects by group (business unit). Applies to module=projects export.")
            @RequestParam(value = "group", required = false) String group,
            @Parameter(description = "Filter projects by tag. Applies to module=projects export.")
            @RequestParam(value = "tag", required = false) String tag,
            @Parameter(description = "Filter projects by version. Applies to module=projects export.")
            @RequestParam(value = "version", required = false) String version,
            @Parameter(description = "Filter projects by project responsible. Applies to module=projects export.")
            @RequestParam(value = "projectResponsible", required = false) String projectResponsible,
            @Parameter(description = "Filter projects by state. Applies to module=projects export.")
            @RequestParam(value = "state", required = false) ProjectState projectState,
            @Parameter(description = "Filter projects by clearing status. Applies to module=projects export.")
            @RequestParam(value = "clearingStatus", required = false) ProjectClearingState projectClearingState,
            @Parameter(description = "Filter projects by additional data. Applies to module=projects export.")
            @RequestParam(value = "additionalData", required = false) String additionalData,
            @Parameter(description = "Use Lucene search for filtering. Applies to module=projects export.")
            @RequestParam(value = "luceneSearch", required = false, defaultValue = "false") boolean luceneSearch,
            HttpServletResponse response
    ) throws TException {
        if (SW360Constants.PROJECTS.equalsIgnoreCase(module) && (projectId == null || projectId.isBlank())) {
            uiActionAccess.requireEnabled("projects.list.export-spreadsheet", "projects.list.export-projects-only",
                    "projects.list.export-projects-with-releases");
        } else if (SW360Constants.SBOM.equalsIgnoreCase(module)) {
            uiActionAccess.requireEnabled("projects.detail.export-sbom", "projects.detail.export-cyclonedx");
        }
        final User sw360User = restControllerHelper.getSw360UserFromAuthentication();
        restControllerHelper.throwIfSecurityUser(sw360User);
        if (GENERATOR_MODULES.contains(module) && (isNullOrEmpty(generatorClassName) || isNullOrEmpty(variant))) {
            throw new BadRequestClientException("Error : GeneratorClassName and Variant is required for module " + module);
        }
        ReportFormat fmt = convertToReportFormat(format.toLowerCase(Locale.ROOT));
        SW360ReportBean reportBean = createReportBeanObject(withLinkedReleases, excludeReleaseVersion, generatorClassName, variant,
                template, externalIds, withSubProject, bomType, selectedRelRelationship, fmt,
                name, type, group, tag, version, projectResponsible, projectState, projectClearingState,
                additionalData, luceneSearch, selectedProjectRelationship);
        if (SW360Constants.PROJECTS.equalsIgnoreCase(module)) {
            getProjectReports(response, sw360User, module, projectId, reportBean);
        } else if (SW360Constants.COMPONENTS.equalsIgnoreCase(module)) {
            getComponentsReports(response, sw360User, module, reportBean);
        } else if (SW360Constants.LICENSES.equalsIgnoreCase(module)) {
            getLicensesReports(response, sw360User, module, reportBean);
        } else if (LICENSE_INFO.equals(module)) {
            getLicensesInfoReports(response, sw360User, module, projectId, reportBean);
        } else if (LICENSES_RESOURCE_BUNDLE.equals(module)) {
            getLicenseResourceBundleReports(projectId, response, sw360User, module, reportBean);
        } else if (SW360Constants.PROJECT_RELEASE_SPREADSHEET_WITH_ECCINFO.equals(module)) {
            getProjectReleaseWithEccSpreadSheet(response, sw360User, module, projectId, reportBean);
        } else if (EXPORT_CREATE_PROJ_CLEARING_REPORT.equals(module)) {
            exportProjectCreateClearingRequest(response, sw360User, module, projectId, reportBean);
        } else if (SW360Constants.SBOM.equalsIgnoreCase(module)) {
            exportSBOM(response, sw360User, module, projectId, reportBean);
        } else if (SW360Constants.OBLIGATIONS.equalsIgnoreCase(module)) {
            getObligationsReports(response, sw360User, module, projectId, reportBean);
        }
    }

    /**
     * Creates a SW360ReportBean object with the given parameters.
     *
     * @param withLinkedReleases      whether to include linked releases
     * @param excludeReleaseVersion   whether to exclude release version
     * @param generatorClassName      the generator class name
     * @param variant                 the variant of the report
     * @param template                the template for generating the report
     * @param externalIds             the external IDs of the project
     * @param withSubProject          whether to include sub-projects
     * @param bomType                 the type of SBOM file
     * @param selectedRelRelationship selected release relationships
     * @param format                  export format (xlsx, csv, json, xml)
     * @param name                    filter by project name
     * @param type                    filter by project type
     * @param group                   filter by project group (business unit)
     * @param tag                     filter by project tag
     * @param version                 filter by project version
     * @param projectResponsible      filter by project responsible
     * @param projectState            filter by project state
     * @param projectClearingState    filter by project clearing status
     * @param additionalData          filter by additional data
     * @param luceneSearch            use Lucene search for filtering
     * @param selectedProjectRelationship selected Project relationships
     * @return a SW360ReportBean object with the specified parameters
     */
    private SW360ReportBean createReportBeanObject(
            boolean withLinkedReleases, boolean excludeReleaseVersion, String generatorClassName,
            String variant, String template, String externalIds, boolean withSubProject, String bomType,
            List<ReleaseRelationship> selectedRelRelationship, ReportFormat format,
            String name, String type, String group, String tag, String version,
            String projectResponsible, ProjectState projectState,
            ProjectClearingState projectClearingState, String additionalData,
            boolean luceneSearch, List<ProjectRelationship> selectedProjectRelationship
    ) {
        SW360ReportBean reportBean = new SW360ReportBean();
        reportBean.setWithLinkedReleases(withLinkedReleases);
        reportBean.setExcludeReleaseVersion(excludeReleaseVersion);
        reportBean.setGeneratorClassName(generatorClassName);
        reportBean.setVariant(variant);
        reportBean.setTemplate(template);
        reportBean.setExternalIds(externalIds);
        reportBean.setWithSubProject(withSubProject);
        reportBean.setBomType(bomType);
        reportBean.setSelectedRelRelationship(selectedRelRelationship);
        reportBean.setSelectedProjectRelationship(selectedProjectRelationship);
        reportBean.setFormat(format);
        reportBean.setName(name);
        reportBean.setType(type);
        reportBean.setGroup(group);
        reportBean.setTag(tag);
        reportBean.setVersion(version);
        reportBean.setProjectResponsible(projectResponsible);
        reportBean.setProjectState(projectState);
        reportBean.setProjectClearingState(projectClearingState);
        reportBean.setAdditionalData(additionalData);
        reportBean.setLuceneSearch(luceneSearch);
        return reportBean;
    }

    private void getProjectReports(
            HttpServletResponse response, User sw360User, String module, String projectId,
            SW360ReportBean reportBean
    ) throws SW360Exception {
        try {
            if (SW360Utils.readConfig(MAIL_REQUEST_FOR_REPORT, false)) {
                sw360ReportService.getUploadedProjectPath(sw360User, reportBean, projectId);
                ObjectNode responseJson = objectMapper.createObjectNode();
                responseJson.put("response", "The downloaded report link will be send to the end user.");
                response.getWriter().write(responseJson.toString());
            } else {
                downloadExcelReport(response, sw360User, module, projectId, reportBean);
            }
        } catch (ResourceNotFoundException | AccessDeniedException | BadRequestClientException | SW360Exception e) {
            throw e;
        } catch (Exception e) {
            log.error(e);
            throw new SW360Exception(e.getMessage());
        }
    }

    private void getComponentsReports(
            HttpServletResponse response, User sw360User, String module, SW360ReportBean reportBean
    ) throws SW360Exception {
        try {
            if (SW360Utils.readConfig(MAIL_REQUEST_FOR_REPORT, false)) {
                sw360ReportService.getUploadedComponentPath(sw360User, reportBean);
                ObjectNode responseJson = objectMapper.createObjectNode();
                responseJson.put("response", "Component report download link will get send to the end user.");
                response.getWriter().write(responseJson.toString());
            } else {
                downloadExcelReport(response, sw360User, module, null, reportBean);
            }
        } catch (ResourceNotFoundException | AccessDeniedException | BadRequestClientException e) {
            throw e;
        } catch (Exception e) {
            log.error(e);
            throw new SW360Exception(e.getMessage());
        }
    }

    private void getLicensesReports(
            HttpServletResponse response, User sw360User, String module, SW360ReportBean reportBean
    ) throws SW360Exception {
        try {
            downloadExcelReport(response, sw360User, module, null, reportBean);
        } catch (ResourceNotFoundException | AccessDeniedException | BadRequestClientException e) {
            throw e;
        } catch (Exception e) {
            log.error(e);
            throw new SW360Exception(e.getMessage());
        }
    }

    private void getLicensesInfoReports(
            HttpServletResponse response, User sw360User, String module, String projectId, SW360ReportBean reportBean
    ) throws SW360Exception {
        try {
            if (SW360Utils.readConfig(MAIL_REQUEST_FOR_REPORT, false)) {
                sw360ReportService.getUploadedLicenseInfoPath(sw360User, reportBean.isWithSubProject(),
                        null, projectId, reportBean);
                ObjectNode responseJson = objectMapper.createObjectNode();
                responseJson.put("response", "The license info report link will be sent to the end user.");
                response.getWriter().write(responseJson.toString());
            } else {
                downloadExcelReport(response, sw360User, module, projectId, reportBean);
            }
        } catch (ResourceNotFoundException | AccessDeniedException | BadRequestClientException e) {
            throw e;
        } catch (Exception e) {
            log.error(e);
            throw new SW360Exception(e.getMessage());
        }
    }

    private void getProjectReleaseWithEccSpreadSheet(
            HttpServletResponse response, User sw360User, String module, String projectId, SW360ReportBean reportBean
    ) throws SW360Exception {
        try {
            downloadExcelReport(response, sw360User, module, projectId, reportBean);
        } catch (ResourceNotFoundException | AccessDeniedException | BadRequestClientException e) {
            throw e;
        } catch (Exception e) {
            throw new SW360Exception(e.getMessage());
        }
    }

    private void exportProjectCreateClearingRequest(
            HttpServletResponse response, User sw360User, String module, String projectId, SW360ReportBean reportBean
    ) throws SW360Exception {
        try {
            downloadExcelReport(response, sw360User, module, projectId, reportBean);
        } catch (ResourceNotFoundException | AccessDeniedException | BadRequestClientException e) {
            throw e;
        } catch (Exception e) {
            log.error(e);
            throw new SW360Exception(e.getMessage());
        }
    }

    private void downloadExcelReport(
            HttpServletResponse response, User user, String module,
            String projectId, SW360ReportBean reportBean
    ) throws SW360Exception {
        try {
            ByteBuffer buff = null;
            String fileName = sw360ReportService.getDocumentName(user, null, module);
            response.setContentType(CONTENT_TYPE_OPENXML_SPREADSHEET);

            if (SW360Constants.PROJECTS.equalsIgnoreCase(module)) {
                buff = sw360ReportService.getProjectReportBuffer(user, projectId, reportBean);
                fileName = sw360ReportService.getDocumentName(user, projectId, module, reportBean.getFormat());
                setContentTypeForFormat(response, reportBean.getFormat());
            } else if (SW360Constants.COMPONENTS.equalsIgnoreCase(module)) {
                buff = sw360ReportService.getComponentBuffer(user, reportBean.isWithLinkedReleases(), reportBean.getFormat());
                fileName = sw360ReportService.getDocumentName(user, null, module, reportBean.getFormat());
                setContentTypeForFormat(response, reportBean.getFormat());
            } else if (SW360Constants.LICENSES.equalsIgnoreCase(module)) {
                buff = sw360ReportService.getLicenseBuffer();
                fileName = String.format("licenses-%s.xlsx", SW360Utils.getCreatedOn());
            } else if (LICENSES_RESOURCE_BUNDLE.equals(module)) {
                response.setContentType(ZIP_CONTENT_TYPE);
                fileName = sw360ReportService.getSourceCodeBundleName(projectId, user);
                setContentDisposition(response, fileName);
                try (var sourceBundleStream = sw360ReportService.downloadSourceCodeBundle(projectId, user, reportBean.isWithSubProject())) {
                    sourceBundleStream.transferTo(response.getOutputStream());
                }
                return;
            } else if (LICENSE_INFO.equals(module) || EXPORT_CREATE_PROJ_CLEARING_REPORT.equals(module)) {
                buff = sw360ReportService.getLicenseInfoBuffer(user, projectId, reportBean);
                fileName = sw360ReportService.getGenericLicInfoFileName(user, projectId, reportBean.getGeneratorClassName(),
                        reportBean.getVariant());
            } else if (SW360Constants.PROJECT_RELEASE_SPREADSHEET_WITH_ECCINFO.equals(module)) {
                buff = sw360ReportService.getProjectReleaseSpreadSheetWithEcc(user, projectId);
                fileName = sw360ReportService.getDocumentName(user, projectId, module);
            } else if (SW360Constants.OBLIGATIONS.equalsIgnoreCase(module)) {
                buff = sw360ReportService.getObligationsReportBuffer(user, projectId, reportBean.getFormat());
                fileName = sw360ReportService.getObligationsFileName(user, projectId, reportBean.getFormat());
                setContentTypeForFormat(response, reportBean.getFormat());
            }
            if (null == buff) {
                throw new TException("No data available for the user " + user.getEmail());
            }
            setContentDisposition(response, fileName);
            copyDataStreamToResponse(response, buff);
        } catch (ResourceNotFoundException | AccessDeniedException | BadRequestClientException e) {
            throw e;
        } catch (Exception e) {
            log.error(e);
            throw new SW360Exception(e.getMessage());
        }
    }

    private void getLicenseResourceBundleReports(
            String projectId, HttpServletResponse response, User sw360User, String module, SW360ReportBean reportBean
    ) throws SW360Exception {
        try {
            downloadExcelReport(response, sw360User, module, projectId,
                    reportBean);
        } catch (ResourceNotFoundException | AccessDeniedException | BadRequestClientException e) {
            throw e;
        } catch (Exception e) {
            throw new SW360Exception(e.getMessage());
        }
    }

    /**
     * Writes only the buffer's valid bytes to the response, since some exporters return a
     * {@link ByteBuffer} whose backing array can be larger than the actual data written.
     */
    public static void writeByteBufferToOutputStream(ByteBuffer buffer, OutputStream outputStream) throws IOException {
        if (buffer == null) {
            return;
        }
        byte[] chunk = new byte[Math.min(8192, Math.max(buffer.remaining(), 1))];
        while (buffer.hasRemaining()) {
            int bytesToWrite = Math.min(chunk.length, buffer.remaining());
            buffer.get(chunk, 0, bytesToWrite);
            outputStream.write(chunk, 0, bytesToWrite);
        }
    }

    private void copyDataStreamToResponse(HttpServletResponse response, ByteBuffer buffer) throws IOException {
        writeByteBufferToOutputStream(buffer, response.getOutputStream());
    }

    private void setContentDisposition(HttpServletResponse response, String fileName) {
        if (fileName == null || fileName.isEmpty()) {
            response.setHeader(CONTENT_DISPOSITION, "attachment");
            return;
        }
        String asciiName = fileName.replaceAll("[^\\x20-\\x7E]", "_");
        String encodedName = URLEncoder.encode(fileName, StandardCharsets.UTF_8)
                .replace("+", "%20");
        response.setHeader(CONTENT_DISPOSITION,
                "attachment; filename=\"" + asciiName + "\"; filename*=UTF-8''" + encodedName);
    }

    private void setContentTypeForFormat(HttpServletResponse response, ReportFormat format) {
        setContentTypeForDownload(response, format, null);
    }

    private void setContentTypeForDownload(HttpServletResponse response, ReportFormat format, String generatorClassName) {
        if (generatorClassName != null) {
            switch (generatorClassName) {
                case "DocxGenerator":
                    response.setContentType(SW360Constants.CONTENT_TYPE_DOCX);
                    return;
                case "XhtmlGenerator":
                    response.setContentType(SW360Constants.CONTENT_TYPE_XHTML);
                    return;
                case "TextGenerator":
                    response.setContentType(SW360Constants.CONTENT_TYPE_TEXT);
                    return;
                default:
                    break;
            }
        }
        switch (format) {
            case CSV:
                response.setContentType(SW360Constants.CONTENT_TYPE_CSV);
                break;
            case JSON:
                response.setContentType(SW360Constants.CONTENT_TYPE_JSON);
                break;
            case XML:
                response.setContentType(SW360Constants.CONTENT_TYPE_XML);
                break;
            default:
                response.setContentType(CONTENT_TYPE_OPENXML_SPREADSHEET);
                break;
        }
    }

    @Operation(
            summary = "Download reports.",
            description = "Download reports.",
            tags = {"Reports"},
            responses = {@ApiResponse(
                    responseCode = "200",
                    description = "Generated report.",
                    content = @Content(mediaType = CONTENT_TYPE_OPENXML_SPREADSHEET,
                            schema = @Schema(type = "string", format = "binary"))
            )}
    )
    @GetMapping(value = REPORTS_URL + "/download")
    public void downloadExcel(
            HttpServletRequest request,
            HttpServletResponse response,
            @Parameter(description = "Module name.", schema = @Schema(allowableValues = {SW360Constants.PROJECTS, SW360Constants.COMPONENTS, SW360Constants.LICENSES, LICENSE_INFO}))
            @RequestParam(value = "module", required = true) String module,
            @Parameter(description = "Token to download report.")
            @RequestParam(value = "token", required = true) String token,
            @Parameter(description = "Extended by releases.")
            @RequestParam(value = "extendedByReleases", required = false, defaultValue = "false") boolean extendedByReleases,
            @Parameter(description = "Output generator class name. Required for module [" + LICENSE_INFO + "]",
                    schema = @Schema(type = "string", allowableValues = {"DocxGenerator", "XhtmlGenerator", "TextGenerator"}))
            @RequestParam(value = "generatorClassName", required = false) String generatorClassName,
            @Parameter(description = "Variant of the license info report. Required for module [" + LICENSE_INFO + "]",
                    schema = @Schema(implementation = OutputFormatVariant.class))
            @RequestParam(value = "variant", required = false) String variant,
                @Parameter(description = "Export format for projects and components modules. Supported values: xlsx, csv, json, xml. Default is xlsx.",
                    schema = @Schema(allowableValues = {"xlsx", "csv", "json", "xml"}))
            @RequestParam(value = "format", required = false, defaultValue = "xlsx") String format
    ) throws SW360Exception {
        final User user = restControllerHelper.getSw360UserFromAuthentication();
        try {
            ByteBuffer buffer = null;
            String fileName = sw360ReportService.getDocumentName(user, null, module);
                ReportFormat requestedFormat = convertToReportFormat(format.toLowerCase(Locale.ROOT));
            switch (module) {
                case SW360Constants.PROJECTS:
                    buffer = sw360ReportService.getReportStreamFromURl(user, extendedByReleases, token);
                    fileName = sw360ReportService.getDocumentName(user, request.getParameter("projectId"), module,
                        requestedFormat);
                    setContentTypeForFormat(response, requestedFormat);
                    break;
                case SW360Constants.COMPONENTS:
                    buffer = sw360ReportService.getComponentReportStreamFromURl(user, extendedByReleases, token);
                    fileName = sw360ReportService.getDocumentName(user, null, module, requestedFormat);
                    setContentTypeForFormat(response, requestedFormat);
                    break;
                case SW360Constants.LICENSES:
                    buffer = sw360ReportService.getLicenseReportStreamFromURl(token);
                    fileName = String.format("licenses-%s.xlsx", SW360Utils.getCreatedOn());
                    break;
                case LICENSE_INFO:
                    try (var licenseInfoStream = sw360ReportService.getLicenseInfoReportStreamFromUrl(token)) {
                        String projectId = request.getParameter("projectId");
                        if (projectId != null) {
                            fileName = sw360ReportService.getGenericLicInfoFileName(user, projectId,
                                    generatorClassName, variant);
                        }
                        setContentTypeForDownload(response, null, generatorClassName);
                        setContentDisposition(response, fileName);
                        licenseInfoStream.transferTo(response.getOutputStream());
                        return;
                    }
                default:
                    break;
            }
            if (null == buffer) {
                throw new TException("No data available for the user " + user.getEmail());
            }
            if (!LICENSE_INFO.equals(module)
                    && !SW360Constants.COMPONENTS.equals(module)
                    && !SW360Constants.PROJECTS.equals(module)) {
                response.setContentType(CONTENT_TYPE_OPENXML_SPREADSHEET);
            }
            setContentDisposition(response, fileName);
            copyDataStreamToResponse(response, buffer);
        } catch (ResourceNotFoundException | AccessDeniedException | BadRequestClientException e) {
            throw e;
        } catch (Exception e) {
            throw new SW360Exception(e.getMessage());
        }
    }

    private void exportSBOM(
            HttpServletResponse response, User sw360User, String module, String projectId, SW360ReportBean reportBean
    ) throws TException {
        try {
            String buff = sw360ReportService.getProjectSBOMBuffer(sw360User, projectId, reportBean.getBomType(),
                    reportBean.isWithSubProject());
            response.setContentType(SW360Constants.CONTENT_TYPE_JSON);
            String fileName = sw360ReportService.getSBOMFileName(sw360User, projectId, module, reportBean.getBomType());
            if (null == buff) {
                throw new SW360Exception("No data available for the user " + sw360User.getEmail());
            }
            if (SW360Constants.XML_FILE_EXTENSION.equalsIgnoreCase(reportBean.getBomType())) {
                response.setContentType(SW360Constants.CONTENT_TYPE_XML);
            }
            setContentDisposition(response, fileName);
            copyDataStreamToResponse(response, ByteBuffer.wrap(buff.getBytes()));
        }
        catch (AccessDeniedException e) {
            log.error(e);
            throw e;
        } catch (IOException e) {
            log.error(e);
            throw new SW360Exception("Unable to generate SBOM report.");
        }
    }

    /**
     * Exports the license, project, organisation and component level obligations of a project
     * as a downloadable report (xlsx), following the same flow as the other report modules.
     */
    private void getObligationsReports(
            HttpServletResponse response, User sw360User, String module, String projectId, SW360ReportBean reportBean
    ) throws SW360Exception {
        try {
            downloadExcelReport(response, sw360User, module, projectId, reportBean);
        } catch (ResourceNotFoundException | AccessDeniedException | BadRequestClientException e) {
            throw e;
        } catch (Exception e) {
            log.error(e);
            throw new SW360Exception(e.getMessage());
        }
    }

    @Contract(pure = true)
    private ReportFormat convertToReportFormat(@NonNull String format) {
        return switch (format) {
            case "csv" -> ReportFormat.CSV;
            case "json" -> ReportFormat.JSON;
            case "xml" -> ReportFormat.XML;
            default -> ReportFormat.EXCEL;
        };
    }
}
