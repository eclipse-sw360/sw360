/*
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.licenseinfo.reportscenarios.support;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Read-only view on a rendered plain-text README OSS ({@code textLicenseInfoFile.vm}).
 * Section markers are the literal headings of the template.
 */
public final class TextReport {

    public static final String LICENSES_SECTION = "Open Source Software Licenses";
    private static final Pattern LICENSE_TEXT_HEADING = Pattern.compile("(?m)^\\((\\d+)\\) (.*)$");
    private static final Pattern LICENSE_ENTRY = Pattern.compile("(?m)^\\* (.*) \\((\\d+)\\)\\s*$");

    private final String text;

    public TextReport(String text) {
        this.text = text.replace("\r\n", "\n");
    }

    public String raw() {
        return text;
    }

    public int occurrences(String needle) {
        int count = 0;
        int from = 0;
        while ((from = text.indexOf(needle, from)) >= 0) {
            count++;
            from += needle.length();
        }
        return count;
    }

    /** Everything after the "Open Source Software Licenses" heading. */
    public String licenseTextSection() {
        int idx = text.lastIndexOf(LICENSES_SECTION);
        return idx < 0 ? "" : text.substring(idx + LICENSES_SECTION.length());
    }

    /** Everything before the "Open Source Software Licenses" heading (overview and details). */
    public String detailsSection() {
        int idx = text.lastIndexOf(LICENSES_SECTION);
        return idx < 0 ? text : text.substring(0, idx);
    }

    /** Headings "(n) name" of the license text section, in document order. */
    public List<LicenseHeading> licenseTextHeadings() {
        List<LicenseHeading> headings = new ArrayList<>();
        Matcher m = LICENSE_TEXT_HEADING.matcher(licenseTextSection());
        while (m.find()) {
            headings.add(new LicenseHeading(Integer.parseInt(m.group(1)), m.group(2).trim()));
        }
        return headings;
    }

    public List<String> licenseTextNames() {
        return licenseTextHeadings().stream().map(LicenseHeading::name).toList();
    }

    /** Body of the "Licenses for &lt;release&gt;" block. */
    public String licensesBlockOf(String releaseLongName) {
        return blockAfter("Licenses for " + releaseLongName);
    }

    public String acknowledgementsBlockOf(String releaseLongName) {
        return blockAfter("Acknowledgements for " + releaseLongName);
    }

    public String copyrightsBlockOf(String releaseLongName) {
        return blockAfter("Copyright Notices for " + releaseLongName);
    }

    /** "* name (refId)" entries listed for a release. */
    public List<LicenseHeading> licenseEntriesOf(String releaseLongName) {
        List<LicenseHeading> entries = new ArrayList<>();
        Matcher m = LICENSE_ENTRY.matcher(licensesBlockOf(releaseLongName));
        while (m.find()) {
            entries.add(new LicenseHeading(Integer.parseInt(m.group(2)), m.group(1).trim()));
        }
        return entries;
    }

    /** Text of license "(refId) ..." up to the next heading or the footer. */
    public String licenseTextOf(int refId) {
        String section = licenseTextSection();
        Matcher m = LICENSE_TEXT_HEADING.matcher(section);
        int start = -1;
        while (m.find()) {
            if (start >= 0) {
                return section.substring(start, m.start()).trim();
            }
            if (Integer.parseInt(m.group(1)) == refId) {
                start = m.end();
            }
        }
        if (start < 0) {
            return null;
        }
        String rest = section.substring(start);
        int footer = rest.indexOf("Definition of Open Source Software");
        return (footer < 0 ? rest : rest.substring(0, footer)).trim();
    }

    private String blockAfter(String heading) {
        String details = detailsSection();
        int idx = details.indexOf(heading + "\n");
        if (idx < 0) {
            idx = details.indexOf(heading);
            if (idx < 0) {
                return null;
            }
        }
        String rest = details.substring(idx + heading.length());
        int end = nextHeading(rest);
        return end < 0 ? rest : rest.substring(0, end);
    }

    private static int nextHeading(String rest) {
        int best = -1;
        for (String marker : List.of("\nAcknowledgements for ", "\nLicenses for ", "\nCopyright Notices for ", "\n" + LICENSES_SECTION)) {
            int i = rest.indexOf(marker);
            if (i >= 0 && (best < 0 || i < best)) {
                best = i;
            }
        }
        return best;
    }

    public record LicenseHeading(int refId, String name) {
    }
}
