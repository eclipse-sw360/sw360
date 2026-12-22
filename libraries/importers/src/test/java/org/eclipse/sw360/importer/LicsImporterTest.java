/*
 * Copyright (c) 2026 Eclipse SW360 Contributors.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.importer;

import org.eclipse.sw360.datahandler.thrift.SW360Exception;
import org.eclipse.sw360.datahandler.thrift.licenses.LicenseService;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.exporter.utils.LicsArchive;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

public class LicsImporterTest {

    private static InputStream csvStream(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    public void testImportLicsWithCustomPropertiesWithoutObligRelation() throws Exception {
        LicenseService.Iface licenseClient = mock(LicenseService.Iface.class);
        User user = new User().setEmail("test@example.com");
        LicsImporter importer = new LicsImporter(licenseClient, false, false);

        Map<String, InputStream> inputMap = new HashMap<>();
        inputMap.put(LicsArchive.TODO_FILE, csvStream("ID;Text\n"));
        inputMap.put(LicsArchive.LICENSETYPE_FILE, csvStream("ID;Type\n"));
        inputMap.put(LicsArchive.LICENSE_TODO_FILE, csvStream("Identifier;ID\n"));
        inputMap.put(LicsArchive.LICENSE_FILE, csvStream("Identifier;Fullname\n"));
        inputMap.put(LicsArchive.CUSTOM_PROPERTIES_FILE, csvStream("ID;Property;Value\n"));

        importer.importLics(user, inputMap);

        verify(licenseClient).updateCustomProperties(any(), eq(user));
        verify(licenseClient).addOrOverwriteLicenses(eq(Collections.emptyList()), eq(user));
    }

    @Test(expected = SW360Exception.class)
    public void testImportLicsWithInvalidArchiveThrowsException() throws Exception {
        LicenseService.Iface licenseClient = mock(LicenseService.Iface.class);
        LicsImporter importer = new LicsImporter(licenseClient, false, false);

        importer.importLics(new User().setEmail("test@example.com"), Collections.emptyMap());
    }
}
