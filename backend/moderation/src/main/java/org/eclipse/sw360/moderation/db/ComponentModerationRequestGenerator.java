/*
 * Copyright Siemens AG, 2013-2016. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.moderation.db;

import org.eclipse.sw360.datahandler.thrift.components.Component;
import org.eclipse.sw360.datahandler.thrift.moderation.ModerationRequest;

/**
 * Class for comparing a document with its counterpart in the database
 * Writes the difference (= additions and deletions) to the moderation request
 *
 * @author birgit.heydenreicht@tngtech.com
 */
public class ComponentModerationRequestGenerator extends ModerationRequestGenerator<Component._Fields, Component> {

    @Override
    public ModerationRequest setAdditionsAndDeletions(ModerationRequest request, Component updateComponent, Component actualComponent){
        updateDocument = updateComponent;
        actualDocument = actualComponent;

        // Reuse existing additions/deletions so diffs from multiple pending
        // moderation requests are merged, not overwritten.
        documentAdditions = request.isSetComponentAdditions() ? request.getComponentAdditions() : new Component();
        documentDeletions = request.isSetComponentDeletions() ? request.getComponentDeletions() : new Component();
        //required fields:
        documentAdditions.setName(updateComponent.getName());
        documentAdditions.setId(actualComponent.getId());
        documentDeletions.setName(actualComponent.getName());
        documentDeletions.setId(actualComponent.getId());

        for (Component._Fields field : Component._Fields.values()) {

            //ignored fields - skipped before null-based checks below, so derived
            //fields absent from a plain field edit aren't wrongly treated as deletions.
            switch (field) {
                case PERMISSIONS:
                case DOCUMENT_STATE:
                //releases and related fields are not updated via moderation requests
                case RELEASES:
                case RELEASE_IDS:
                case MAIN_LICENSE_IDS:
                case LANGUAGES:
                case OPERATING_SYSTEMS:
                case VENDOR_NAMES:
                    continue;
                default:
                    break;
            }

            // Skip if both actual and update values are empty (null, empty string,
            // empty collection, or empty map). This preserves pending additions from
            // earlier moderation requests when a field was originally null and the
            // user makes no change to it.
            if (isEmptyValue(actualComponent.getFieldValue(field))
                    && isEmptyValue(updateComponent.getFieldValue(field))) {
                continue;
            }

            if(actualComponent.getFieldValue(field) == null){
                documentAdditions.setFieldValue(field, updateComponent.getFieldValue(field));

            } else if (updateComponent.getFieldValue(field) == null){
                documentDeletions.setFieldValue(field, actualComponent.getFieldValue(field));

            } else if(!actualComponent.getFieldValue(field).equals(updateComponent.getFieldValue(field))) {
                switch (field) {
                    case ATTACHMENTS:
                        dealWithAttachments(Component._Fields.ATTACHMENTS);
                        break;
                    case ROLES:
                        dealWithCustomMap(Component._Fields.ROLES);
                        break;
                    case EXTERNAL_IDS:
                        dealWithStringtoStringMap(Component._Fields.EXTERNAL_IDS);
                        break;
                    case ADDITIONAL_DATA:
                        dealWithStringKeyedMap(Component._Fields.ADDITIONAL_DATA);
                        break;
                    default:
                        dealWithBaseTypes(field, Component.metaDataMap.get(field));
                }
            }
        }

        request.setComponentAdditions(documentAdditions);
        request.setComponentDeletions(documentDeletions);
        return request;
    }

    /***
     * A value carries no change information if it is {@code null} or the empty
     * instance of its type. Such values must not overwrite the diff accumulated by
     * an earlier, still pending moderation request: a field the user did not touch
     * comes back from the UI as {@code null} or empty, which is not an edit.
     */
    private static boolean isEmptyValue(Object value) {
        return switch (value) {
            case null -> true;
            case CharSequence s -> s.isEmpty();
            case Collection<?> c -> c.isEmpty();
            case Map<?, ?> m -> m.isEmpty();
            default -> false;
        };
    }
}
