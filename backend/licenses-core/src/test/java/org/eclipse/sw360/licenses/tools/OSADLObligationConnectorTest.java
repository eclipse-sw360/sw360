/*
 * Copyright Siemens Healthineers GmBH, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.licenses.tools;

import org.json.JSONObject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Tests that an obligation sentence is parsed even when the word OR only appears inside another word.
 */
class OSADLObligationConnectorTest {

    @Test
    void parsesSentenceWhoseOnlyOrIsInsideAnotherWord() {
        JSONObject tree = new OSADLObligationConnector().parseText("YOU MUST USE THE FORMAT PROVIDED");

        assertNotNull(tree, "a sentence containing a word such as FORMAT must still be parsed");
        assertEquals("Obligation", tree.getJSONArray("children").getJSONObject(0).getJSONArray("val").getString(0));
        assertEquals("USE", tree.getJSONArray("children").getJSONObject(0).getJSONArray("val").getString(2));
    }

    @Test
    void parsesSentenceWithStandaloneOr() {
        JSONObject tree = new OSADLObligationConnector().parseText("YOU MUST PROVIDE THE SOURCE OR OBJECT FORM");

        assertNotNull(tree);
        assertEquals("PROVIDE", tree.getJSONArray("children").getJSONObject(0).getJSONArray("val").getString(2));
        assertEquals("THE SOURCE OR OBJECT FORM",
                tree.getJSONArray("children").getJSONObject(0).getJSONArray("val").getString(3));
    }

    @Test
    void parsesSentenceWithoutOr() {
        JSONObject tree = new OSADLObligationConnector().parseText("YOU MUST PROVIDE THE SOURCE");

        assertNotNull(tree);
        assertEquals("PROVIDE", tree.getJSONArray("children").getJSONObject(0).getJSONArray("val").getString(2));
    }
}
