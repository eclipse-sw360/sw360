/*
 * Copyright Sahil Sahney, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.datahandler.common;

import org.junit.jupiter.api.Test;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.eclipse.sw360.datahandler.common.SearchUtils.EMIT_EDGE_N_GRAM_INDEX;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchUtilsTest {

    private static final Pattern JS_SPLIT_REGEX = Pattern.compile("\\.split\\(/(.+?)/\\)");

    @Test
    void emitEdgeNGrams_shouldSplitTextIntoWordsOnWhitespace() {
        Matcher matcher = JS_SPLIT_REGEX.matcher(EMIT_EDGE_N_GRAM_INDEX);
        assertTrue(matcher.find(), "emitEdgeNGrams should split the text with a regex literal");

        // The regex literal as CouchDB's JavaScript engine sees it must split on whitespace,
        // otherwise words starting after the first maxGram characters never get n-grams.
        Pattern wordSeparator = Pattern.compile(matcher.group(1));
        assertArrayEquals(new String[]{"apache", "commons", "lang"},
                wordSeparator.split("apache commons\tlang"));
    }
}
