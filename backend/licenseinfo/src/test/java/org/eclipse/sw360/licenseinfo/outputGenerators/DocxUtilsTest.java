/*
 * Copyright Bavith Babu, 2026.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.licenseinfo.outputGenerators;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.junit.jupiter.api.Test;

class DocxUtilsTest {

    @Test
    void shouldRemoveWhitespace_whenGeneratingBookmarkName() {
        // given
        String input = "My License\tName\n";

        // when
        String result = DocxUtils.generateValidBookmarkName(input);

        // then
        assertThat(result).isEqualTo("bookmark_MyLicenseName");
    }

    @Test
    void shouldTruncateBookmarkName_whenLongerThan40Characters() {
        // given
        String input = "A".repeat(50);

        // when
        String result = DocxUtils.generateValidBookmarkName(input);

        // then
        assertThat(result).isEqualTo("bookmark_" + "A".repeat(31));
    }

    @Test
    void shouldReturnBookmarkPrefix_whenInputIsEmpty() {
        // given
        String input = "";

        // when
        String result = DocxUtils.generateValidBookmarkName(input);

        // then
        assertThat(result).isEqualTo("bookmark_");
    }

    @Test
    void shouldSetEmptyText_whenInputIsNullOrBlank() throws IOException {
        // given
        try (XWPFDocument document = new XWPFDocument()) {
            XWPFRun nullRun = document.createParagraph().createRun();
            XWPFRun blankRun = document.createParagraph().createRun();

            // when
            DocxUtils.setText(nullRun, null);
            DocxUtils.setText(blankRun, " \t\n");

            // then
            assertThat(nullRun.getText(0)).isEmpty();
            assertThat(blankRun.getText(0)).isEmpty();
        }
    }

    @Test
    void shouldAddTextAndBreaks_whenInputHasMultipleLines() throws IOException {
        // given
        try (XWPFDocument document = new XWPFDocument()) {
            XWPFRun run = document.createParagraph().createRun();

            // when
            DocxUtils.setText(run, "line1\nline2\nline3");

            // then
            assertThat(run.getText(0)).isEqualTo("line1");
            assertThat(run.getText(1)).isEqualTo("line2");
            assertThat(run.getText(2)).isEqualTo("line3");
            assertThat(run.getCTR().sizeOfTArray()).isEqualTo(3);
            assertThat(run.getCTR().sizeOfBrArray()).isEqualTo(2);
        }
    }

    @Test
    void shouldRemoveMatchingParagraph_whenTextDiffersInCase() throws IOException {
        // given
        try (XWPFDocument document = new XWPFDocument()) {
            document.createParagraph().createRun().setText("Keep me");
            document.createParagraph().createRun().setText("Delete me");

            // when
            DocxUtils.removeParagraph(document, "DELETE ME");

            // then
            assertThat(document.getParagraphs())
                    .extracting(paragraph -> paragraph.getText())
                    .containsExactly("Keep me");
        }
    }

    @Test
    void shouldKeepParagraphs_whenTextDoesNotMatch() throws IOException {
        // given
        try (XWPFDocument document = new XWPFDocument()) {
            document.createParagraph().createRun().setText("Keep me");

            // when
            DocxUtils.removeParagraph(document, "Missing");

            // then
            assertThat(document.getParagraphs())
                    .extracting(paragraph -> paragraph.getText())
                    .containsExactly("Keep me");
        }
    }
}
