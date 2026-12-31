/*
 * Copyright Siemens AG, 2013-2017. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.moderation.db;

import org.apache.thrift.protocol.TType;
import org.eclipse.sw360.datahandler.thrift.moderation.ModerationRequest;
import org.eclipse.sw360.datahandler.thrift.projects.Project;
import org.eclipse.sw360.datahandler.thrift.projects.ProjectRelationship;

/**
 * Class for comparing a document with its counterpart in the database
 * Writes the difference (= additions and deletions) to the moderation request
 *
 * @author birgit.heydenreicht@tngtech.com
 */
public class ProjectModerationRequestGenerator extends ModerationRequestGenerator<Project._Fields, Project> {

    @Override
    public ModerationRequest setAdditionsAndDeletions(ModerationRequest request, Project updateProject, Project actualProject){
        updateDocument = updateProject;
        actualDocument = actualProject;

        if (request.getProjectAdditions()!=null) {
            documentAdditions = request.getProjectAdditions();
        } else {
            documentAdditions = new Project();
            unsetFieldsWithThriftDefaults(documentAdditions);
        }
        if (request.getProjectDeletions()!=null) {
            documentDeletions = request.getProjectDeletions();
        } else {
            documentDeletions = new Project();
            unsetFieldsWithThriftDefaults(documentDeletions);
        }
        //required fields:
        documentAdditions.setName(updateProject.getName());
        documentAdditions.setId(actualProject.getId());
        documentDeletions.setName(actualProject.getName());
        documentDeletions.setId(actualProject.getId());

        for (Project._Fields field : Project._Fields.values()) {

            if(Project.metaDataMap.get(field).valueMetaData.type == TType.BOOL ||
                    Project.metaDataMap.get(field).valueMetaData.type == TType.I32){
                if(actualDocument.getFieldValue(field) != updateDocument.getFieldValue(field)){
                    documentAdditions.setFieldValue(field, updateDocument.getFieldValue(field));
                    documentDeletions.setFieldValue(field, actualDocument.getFieldValue(field));
                }
            } else if(actualProject.getFieldValue(field) == null){
                // Skip phantom additions: an unset field (null) and an empty string
                // both mean "no value", so an unset actual field combined with an
                // empty-string update (e.g. a form field always submitted as "")
                // must not be recorded as a genuine change.
                if (!isEffectivelyUnset(updateProject.getFieldValue(field))) {
                    documentAdditions.setFieldValue(field, updateProject.getFieldValue(field));
                }

            } else if (updateProject.getFieldValue(field) == null){
                documentDeletions.setFieldValue(field,actualProject.getFieldValue(field));

            } else if(!actualProject.getFieldValue(field).equals(updateProject.getFieldValue(field))) {
                switch (field) {
                    //ignored fields and concluded fields
                    case PERMISSIONS:
                    case DOCUMENT_STATE:
                    case RELEASE_CLEARING_STATE_SUMMARY:
                        break;
                    case ATTACHMENTS:
                        dealWithAttachments(Project._Fields.ATTACHMENTS);
                        break;
                    case LINKED_PROJECTS:
                        dealWithEnumMap(Project._Fields.LINKED_PROJECTS, ProjectRelationship.class);
                        break;
                    case RELEASE_ID_TO_USAGE:
                        dealWithStringKeyedMap(Project._Fields.RELEASE_ID_TO_USAGE);
                        break;
                    case EXTERNAL_IDS:
                        dealWithStringtoStringMap(Project._Fields.EXTERNAL_IDS);
                        break;
                    case ADDITIONAL_DATA:
                        dealWithStringKeyedMap(Project._Fields.ADDITIONAL_DATA);
                        break;
                    case EXTERNAL_URLS:
                        dealWithStringtoStringMap(Project._Fields.EXTERNAL_URLS);
                        break;
                    case ROLES:
                        dealWithCustomMap(Project._Fields.ROLES);
                        break;
                    default:
                        dealWithBaseTypes(field, Project.metaDataMap.get(field));
                }
            }
        }

        request.setProjectAdditions(documentAdditions);
        request.setProjectDeletions(documentDeletions);
        return request;
    }

    /**
     * Clears fields with a Thrift default value so only genuine diffs get recorded as set.
     * A freshly constructed {@link Project} always reports these fields as "set" to their
     * default, even when untouched; without this, the diff loop below would leave phantom
     * default values on the stored additions/deletions documents.
     */
    private void unsetFieldsWithThriftDefaults(Project project) {
        project.unsetProjectType();
        project.unsetState();
        project.unsetVisbility();
    }

    /**
     * Returns {@code true} if the value represents "no value", i.e. {@code null}
     * or an empty {@link String}. Used to avoid recording a phantom addition
     * when the actual document's field is unset ({@code null}) but the update
     * document's field was submitted as an empty string instead of being left
     * unset, which otherwise represents the same "no value" state.
     */
    private boolean isEffectivelyUnset(Object value) {
        return value == null || (value instanceof String && ((String) value).isEmpty());
    }
}
