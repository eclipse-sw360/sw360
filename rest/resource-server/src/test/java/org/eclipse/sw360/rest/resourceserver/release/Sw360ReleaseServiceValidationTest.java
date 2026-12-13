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
package org.eclipse.sw360.rest.resourceserver.release;

import org.apache.thrift.TException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class Sw360ReleaseServiceValidationTest {

    @Test
    void parsePositiveIntOrDefault_handlesValidZeroNegativeAndNonNumeric() {
        assertEquals(15, Sw360ReleaseService.parsePositiveIntOrDefault("15", 5));
        assertEquals(15, Sw360ReleaseService.parsePositiveIntOrDefault(" 15 ", 5));
        assertEquals(5, Sw360ReleaseService.parsePositiveIntOrDefault(null, 5));
        assertEquals(5, Sw360ReleaseService.parsePositiveIntOrDefault("", 5));
        assertEquals(5, Sw360ReleaseService.parsePositiveIntOrDefault("0", 5));
        assertEquals(5, Sw360ReleaseService.parsePositiveIntOrDefault("-3", 5));
        assertEquals(5, Sw360ReleaseService.parsePositiveIntOrDefault("not-a-number", 5));
    }

    @Test
    void parseFossologyJobId_acceptsTrimmedIntsAndRejectsInvalidValues() throws TException {
        assertEquals(42, Sw360ReleaseService.parseFossologyJobId(" 42 ", "uploadId"));
        assertThrows(TException.class, () -> Sw360ReleaseService.parseFossologyJobId(null, "uploadId"));
        assertThrows(TException.class, () -> Sw360ReleaseService.parseFossologyJobId("  ", "uploadId"));
        assertThrows(TException.class, () -> Sw360ReleaseService.parseFossologyJobId("abc", "scanJobId"));
    }
}
