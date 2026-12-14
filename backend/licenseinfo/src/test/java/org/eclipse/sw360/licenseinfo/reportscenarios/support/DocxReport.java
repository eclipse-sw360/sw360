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

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;

/**
 * Read-only view on a generated DOCX README OSS using Apache POI.
 */
public final class DocxReport {

    private final String fullText;
    private final List<String> paragraphs;
    private final List<Paragraph> structure;

    private record Paragraph(String text, List<String> bookmarks, List<Link> links) {}
    public record Link(String target, String text) {}
    public record LicenseText(int reference, String name, String bookmark, String body) {}

    private static final Pattern LICENSE_HEADING = Pattern.compile("^(\\d+): (.+)$");

    public DocxReport(byte[] docx) {
        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(docx));
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            this.fullText = extractor.getText().replace("\r\n", "\n");
            this.paragraphs = document.getParagraphs().stream().map(XWPFParagraph::getText).toList();
            this.structure = document.getParagraphs().stream().map(paragraph -> new Paragraph(
                    paragraph.getText(),
                    paragraph.getCTP().getBookmarkStartList().stream().map(bookmark -> bookmark.getName()).toList(),
                    paragraph.getCTP().getHyperlinkList().stream().map(link -> new Link(link.getAnchor(),
                            link.getRList().stream().flatMap(run -> run.getTList().stream())
                                    .map(text -> text.getStringValue()).reduce("", String::concat))).toList())).toList();
        } catch (IOException e) {
            throw new AssertionError("Generated DOCX cannot be opened: " + e.getMessage(), e);
        }
    }

    public String text() {
        return fullText;
    }

    public List<String> paragraphs() {
        return paragraphs;
    }

    public List<LicenseText> licenseTexts() {
        List<LicenseText> result = new ArrayList<>();
        int start = paragraphs.lastIndexOf("License texts");
        for (int i = start + 1; start >= 0 && i < structure.size(); i++) {
            Paragraph paragraph = structure.get(i);
            var heading = LICENSE_HEADING.matcher(paragraph.text());
            if (!heading.matches()) {
                continue;
            }
            if (paragraph.bookmarks().size() != 1) {
                throw new AssertionError("License heading must have exactly one bookmark: " + paragraph.text());
            }
            StringBuilder body = new StringBuilder();
            int next = i + 1;
            while (next < structure.size() && structure.get(next).bookmarks().isEmpty()) {
                body.append(structure.get(next++).text()).append('\n');
            }
            result.add(new LicenseText(Integer.parseInt(heading.group(1)), heading.group(2),
                    paragraph.bookmarks().getFirst(), body.toString().trim()));
        }
        return result;
    }

    public List<String> releaseTitles() {
        return releaseParagraphs().stream().filter(paragraph -> !paragraph.bookmarks().isEmpty())
                .map(Paragraph::text).toList();
    }

    public List<Link> licenseLinksOf(String releaseTitle) {
        return detailsOf(releaseTitle).stream().flatMap(paragraph -> paragraph.links().stream()).toList();
    }

    public String detailsTextOf(String releaseTitle) {
        return detailsOf(releaseTitle).stream().map(Paragraph::text).reduce("", (a, b) -> a + "\n" + b);
    }

    private List<Paragraph> detailsOf(String releaseTitle) {
        List<Paragraph> details = new ArrayList<>();
        boolean matches = false;
        for (Paragraph paragraph : releaseParagraphs()) {
            if (!paragraph.bookmarks().isEmpty()) {
                matches = paragraph.text().equals(releaseTitle);
            } else if (matches) {
                details.add(paragraph);
            }
        }
        return details;
    }

    private List<Paragraph> releaseParagraphs() {
        int start = paragraphs.indexOf("Detailed Releases Information");
        int end = paragraphs.lastIndexOf("License texts");
        return start < 0 || end < start ? List.of() : structure.subList(start + 1, end);
    }

    public int occurrences(String needle) {
        int count = 0;
        int from = 0;
        while ((from = fullText.indexOf(needle, from)) >= 0) {
            count++;
            from += needle.length();
        }
        return count;
    }

    /** Text after the last "License texts" heading. */
    public String licenseTextSection() {
        int idx = fullText.lastIndexOf("License texts");
        return idx < 0 ? "" : fullText.substring(idx);
    }
}
