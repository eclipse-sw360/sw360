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

import java.io.StringReader;
import java.util.List;
import java.util.Map;

import org.dom4j.Document;
import org.dom4j.DocumentException;
import org.dom4j.Node;
import org.dom4j.XPath;
import org.dom4j.io.SAXReader;
import org.xml.sax.InputSource;

/**
 * Parses a rendered XHTML README OSS with the bundled XHTML 1.0 strict DTD (no network
 * access) and offers namespace-aware XPath helpers for the template ids/classes.
 */
public final class XhtmlReport {

    private static final Map<String, String> NS = Map.of("x", "http://www.w3.org/1999/xhtml");
    private static final Map<String, String> LOCAL_ENTITIES = Map.of(
            "-//W3C//DTD XHTML 1.0 Strict//EN", "/xhtml1-strict.dtd",
            "-//W3C//ENTITIES Latin 1 for XHTML//EN", "/xhtml-lat1.ent",
            "-//W3C//ENTITIES Symbols for XHTML//EN", "/xhtml-symbol.ent",
            "-//W3C//ENTITIES Special for XHTML//EN", "/xhtml-special.ent");

    private final String raw;
    private final Document document;

    public XhtmlReport(String xhtml) {
        this.raw = xhtml;
        SAXReader reader = new SAXReader();
        reader.setEntityResolver((publicId, systemId) -> {
            String local = LOCAL_ENTITIES.get(publicId);
            return local == null ? null : new InputSource(ScenarioFixtures.open(local));
        });
        try {
            this.document = reader.read(new StringReader(xhtml));
        } catch (DocumentException e) {
            throw new AssertionError("Generated XHTML is not well-formed: " + e.getMessage(), e);
        }
    }

    public String raw() {
        return raw;
    }

    public Document document() {
        return document;
    }

    public List<Node> nodes(String xpath) {
        XPath xp = document.createXPath(xpath);
        xp.setNamespaceURIs(NS);
        return xp.selectNodes(document);
    }

    public List<String> texts(String xpath) {
        return nodes(xpath).stream().map(Node::getText).map(String::trim).toList();
    }

    public List<String> releaseOverview() {
        return nodes("//x:ul[@id='releaseOverview']/x:li").stream()
                .map(Node::getStringValue).map(s -> s.trim().replaceAll("\\s+", " ")).toList();
    }

    /** Heading texts "refId: name" of the license text list (without the "back to top" arrow). */
    public List<String> licenseTextHeadings() {
        return nodes("//x:ul[@id='licenseTexts']/x:li/x:h3").stream()
                .map(Node::getStringValue).map(s -> s.replace("\u21E7", "").trim()).toList();
    }

    /** Release ids of the per-release list items, in document order. */
    public List<String> releaseTitles() {
        return nodes("//x:ul[@id='releases']/x:li").stream()
                .map(n -> ((org.dom4j.Element) n).attributeValue("title")).toList();
    }

    /** Text of all error boxes ({@code div.error}). */
    public List<String> errors() {
        return nodes("//x:div[contains(@class,'error')]").stream()
                .map(Node::getStringValue).map(String::trim).toList();
    }

    public List<String> licenseTexts() {
        return nodes("//x:ul[@id='licenseTexts']/x:li//x:pre[contains(@class,'licenseText')]").stream()
                .map(Node::getStringValue).map(String::trim).toList();
    }

    public List<String> licenseEntries() {
        return nodes("//x:li[contains(@class,'licenseEntry')]").stream()
                .map(Node::getStringValue).map(s -> s.trim().replaceAll("\\s+", " ")).toList();
    }

    public List<String> acknowledgements() {
        return nodes("//x:pre[contains(@class,'acknowledgements')]").stream()
                .map(Node::getStringValue).map(String::trim).toList();
    }

    public List<String> copyrights() {
        return nodes("//x:pre[contains(@class,'copyrights')]").stream()
                .map(Node::getStringValue).map(String::trim).toList();
    }

    /** License entries ("name (refId)") of the release section with the given title. */
    public List<String> licenseEntriesOf(String releaseTitle) {
        return nodes("//x:ul[@id='releases']/x:li[@title='" + releaseTitle + "']//x:li[contains(@class,'licenseEntry')]")
                .stream().map(Node::getStringValue).map(s -> s.trim().replaceAll("\\s+", " ")).toList();
    }

    /** Acknowledgement block of the release section, or null when the release has none. */
    public String acknowledgementsOf(String releaseTitle) {
        List<Node> pre = nodes("//x:ul[@id='releases']/x:li[@title='" + releaseTitle
                + "']//x:pre[contains(@class,'acknowledgements')]");
        return pre.isEmpty() ? null : pre.get(0).getStringValue().trim();
    }

    /** Copyright block of the release section, or null when the release has none. */
    public String copyrightsOf(String releaseTitle) {
        List<Node> pre = nodes("//x:ul[@id='releases']/x:li[@title='" + releaseTitle
                + "']//x:pre[contains(@class,'copyrights')]");
        return pre.isEmpty() ? null : pre.get(0).getStringValue().trim();
    }

    /** Body of license text item {@code #licenseTextItem<refId>}, or null when absent. */
    public String licenseTextOf(int refId) {
        List<Node> pre = nodes("//x:li[@id='licenseTextItem" + refId + "']//x:pre[contains(@class,'licenseText')]");
        return pre.isEmpty() ? null : pre.get(0).getStringValue().trim();
    }

    /** Targets of all {@code href="#licenseTextItemN"} links in the release sections. */
    public List<String> licenseEntryLinks() {
        return nodes("//x:li[contains(@class,'licenseEntry')]/x:a").stream()
                .map(n -> ((org.dom4j.Element) n).attributeValue("href")).toList();
    }

    /** Ids of all license text items ({@code licenseTextItemN}). */
    public List<String> licenseTextItemIds() {
        return nodes("//x:ul[@id='licenseTexts']/x:li").stream()
                .map(n -> ((org.dom4j.Element) n).attributeValue("id")).toList();
    }

    public int elementCount(String localName) {
        return nodes("//x:" + localName).size();
    }
}
