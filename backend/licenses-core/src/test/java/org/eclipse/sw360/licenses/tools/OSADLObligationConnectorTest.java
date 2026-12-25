/*
 * Copyright Eclipse SW360 Contributors, 2026.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.licenses.tools;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

class OSADLObligationConnectorTest {

    private String invokeGetActions(String text) throws Exception {
        OSADLObligationConnector connector = new OSADLObligationConnector();
        Method method = OSADLObligationConnector.class.getDeclaredMethod("getActions", String.class);
        method.setAccessible(true);
        return (String) method.invoke(connector, text);
    }

    @Test
    void getActions_doesNotThrowWhenWordContainsORWithoutSeparateOR() throws Exception {
        assertThat(invokeGetActions("AUTHORS must be preserved")).isEqualTo("AUTHORS");
        assertThat(invokeGetActions("ORIGINAL license text")).isEqualTo("ORIGINAL");
    }

    @Test
    void getActions_parsesSeparateORActions() throws Exception {
        assertThat(invokeGetActions("INCLUDE OR EXCLUDE something")).isEqualTo("INCLUDE OR EXCLUDE");
    }
}
