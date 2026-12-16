/*
 * Copyright Parth Salunke, 2026.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.rest.resourceserver.user;

import org.eclipse.sw360.rest.resourceserver.core.BadRequestClientException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserControllerTokenValidationTest {

    @Test
    void parseValidTokenLength_acceptsTrimmedPositiveBoundedValues() {
        assertEquals(32, UserController.parseValidTokenLength("32"));
        assertEquals(20, UserController.parseValidTokenLength(" 20 "));
        assertEquals(1024, UserController.parseValidTokenLength("1024"));
    }

    @Test
    void parseValidTokenLength_rejectsBlankNonNumericZeroNegativeAndOversizedValues() {
        assertThrows(BadRequestClientException.class, () -> UserController.parseValidTokenLength(null));
        assertThrows(BadRequestClientException.class, () -> UserController.parseValidTokenLength("   "));
        assertThrows(BadRequestClientException.class, () -> UserController.parseValidTokenLength("abc"));
        assertThrows(BadRequestClientException.class, () -> UserController.parseValidTokenLength("0"));
        assertThrows(BadRequestClientException.class, () -> UserController.parseValidTokenLength("-10"));
        assertThrows(BadRequestClientException.class, () -> UserController.parseValidTokenLength("2048"));
    }
}
