package com.androidide.editor.language;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.androidide.core.IdePreferences;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMCDATASection;
import org.eclipse.lemminx.dom.DOMComment;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMElement;
import org.eclipse.lemminx.dom.DOMNode;
import org.eclipse.lemminx.dom.DOMParser;
import org.eclipse.lemminx.dom.DOMProcessingInstruction;
import org.eclipse.lemminx.dom.builder.BaseXmlFormattingOptions;
import org.eclipse.lemminx.dom.builder.XmlBuilder;
import org.eclipse.lemminx.uriresolver.URIResolverExtensionManager;
import org.w3c.dom.Node;

import io.github.rosemoe.sora.lang.format.Formatter;
import io.github.rosemoe.sora.text.Content;
import io.github.rosemoe.sora.text.ContentReference;
import io.github.rosemoe.sora.text.TextRange;

/**
 * XML formatter driven by the centralized XML formatting preferences. Uses the ported LemMinX DOM
 * parser and {@link XmlBuilder} so every XML preference in Settings actually changes formatting.
 */
public final class IdeXmlFormatter implements Formatter {

    private FormatResultReceiver receiver;
    private volatile boolean running;

    @Override
    public void format(@NonNull Content text, @NonNull TextRange cursorRange) {
        formatDocument(text, cursorRange);
    }

    @Override
    public void formatRegion(@NonNull Content text, @NonNull TextRange rangeToFormat,
                             @NonNull TextRange cursorRange) {
        formatDocument(text, cursorRange);
    }

    private void formatDocument(Content text, TextRange cursorRange) {
        running = true;
        try {
            ContentReference reference = new ContentReference(text);
            StringBuilder source = new StringBuilder();
            for (int i = 0; i < text.getLineCount(); i++) {
                source.append(text.getLine(i).toString());
                if (i < text.getLineCount() - 1) {
                    source.append(reference.getLineSeparator(i));
                }
            }
            String formatted = formatXml(source.toString());
            if (receiver != null) {
                receiver.onFormatSucceed(formatted, cursorRange);
            }
        } catch (Throwable t) {
            if (receiver != null) {
                receiver.onFormatFail(t);
            }
        } finally {
            running = false;
        }
    }

    /** Formats an XML string using the current XML preferences. */
    public static String formatXml(String source) {
        if (source == null || source.trim().isEmpty()) {
            return source;
        }
        try {
            Options options = new Options();
            DOMDocument document = DOMParser.getInstance()
                    .parse(source, "", new URIResolverExtensionManager());
            Builder builder = new Builder(options);
            writeNodes(document.getChildren(), builder, 0, options);
            String result = builder.toString();
            if (options.isTrimTrailingWhitespace()) {
                result = trimTrailingSpaces(result);
            }
            if (options.isTrimFinalNewLine()) {
                while (result.endsWith("\n") || result.endsWith("\r")) {
                    result = result.substring(0, result.length() - 1);
                }
            }
            if (options.isInsertFinalNewLine() && !result.endsWith("\n")) {
                result += "\n";
            }
            return capBlankLines(result, options.getPreservedNewLines());
        } catch (Throwable ignored) {
            // Malformed XML: leave the user's text untouched rather than corrupting it.
            return source;
        }
    }

    private static void writeNodes(java.util.List<DOMNode> nodes, Builder builder, int depth,
                                   Options options) {
        for (int i = 0; i < nodes.size(); i++) {
            DOMNode node = nodes.get(i);
            boolean hasSiblings = nodes.size() > 1;
            switch (node.getNodeType()) {
                case Node.ELEMENT_NODE:
                    writeElement((DOMElement) node, builder, depth, options);
                    break;
                case Node.TEXT_NODE: {
                    String data = node.getNodeValue();
                    if (data == null) {
                        break;
                    }
                    boolean whitespace = data.trim().isEmpty();
                    if (whitespace) {
                        // Indentation is produced by linefeed(); skip whitespace-only text nodes.
                        break;
                    }
                    builder.addContent(data, false, hasSiblings, "\n");
                    break;
                }
                case Node.COMMENT_NODE: {
                    DOMComment comment = (DOMComment) node;
                    builder.linefeed();
                    builder.startComment(comment);
                    String data = comment.getData() == null ? "" : comment.getData().trim();
                    builder.addContentComment(options.isJoinCommentLines()
                            ? data.replaceAll("\\s+", " ") : data);
                    builder.endComment();
                    break;
                }
                case Node.CDATA_SECTION_NODE: {
                    DOMCDATASection cdata = (DOMCDATASection) node;
                    String data = cdata.getData() == null ? "" : cdata.getData();
                    builder.startCDATA();
                    builder.addContentCDATA(options.isJoinCDataLines()
                            ? data.replaceAll("\\s+", " ") : data);
                    builder.endCDATA();
                    break;
                }
                case Node.PROCESSING_INSTRUCTION_NODE: {
                    DOMProcessingInstruction pi = (DOMProcessingInstruction) node;
                    builder.linefeed();
                    builder.startPrologOrPI(pi.getTarget());
                    builder.addContentPI(pi.getData());
                    builder.endPrologOrPI();
                    break;
                }
                default:
                    break;
            }
        }
    }

    private static void writeElement(DOMElement element, Builder builder, int depth,
                                     Options options) {
        if (depth > 0) {
            builder.linefeed();
        }
        boolean split = options.isSplitAttributes();
        int lineLength = depth * options.getTabSize() + element.getTagName().length() + 2;
        if (!split && options.getMaxLineWidth() > 0) {
            for (DOMAttr attr : element.getAttributeNodes()) {
                lineLength += attr.getName().length() + 3
                        + (attr.getOriginalValue() == null ? 0 : attr.getOriginalValue().length());
            }
            split = lineLength > options.getMaxLineWidth();
        }
        builder.setSplitAttributes(split);
        builder.setClosingBracketNewLine(options.isClosingBracketNewLine()
                && !element.getAttributeNodes().isEmpty());
        builder.startElement(element.getPrefix(), element.getTagName(), false);
        for (DOMAttr attr : element.getAttributeNodes()) {
            builder.addAttribute(attr, depth);
        }
        boolean selfClosed = element.isSelfClosed();
        org.eclipse.lemminx.dom.builder.EmptyElements behavior =
                options.getEmptyElementsBehavior();
        if (selfClosed && behavior == org.eclipse.lemminx.dom.builder.EmptyElements.Expand) {
            selfClosed = false;
        }
        if (selfClosed) {
            builder.selfCloseElement();
            return;
        }
        builder.closeStartElement();
        builder.setDepth(depth + 1);
        writeNodes(element.getChildren(), builder, depth + 1, options);
        builder.setDepth(depth);
        builder.linefeed();
        builder.endElement(element.getPrefix(), element.getTagName(), element.isEndTagClosed());
    }

    private static String trimTrailingSpaces(String text) {
        String[] lines = text.split("\n", -1);
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            int end = line.length();
            while (end > 0 && (line.charAt(end - 1) == ' ' || line.charAt(end - 1) == '\t')) {
                end--;
            }
            out.append(line, 0, end);
            if (i < lines.length - 1) {
                out.append('\n');
            }
        }
        return out.toString();
    }

    private static String capBlankLines(String text, int max) {
        if (max < 0) {
            return text;
        }
        StringBuilder out = new StringBuilder(text.length());
        int consecutive = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\n') {
                consecutive++;
                if (consecutive <= max + 1) {
                    out.append(c);
                }
            } else if (c != '\r') {
                consecutive = 0;
                out.append(c);
            }
        }
        return out.toString();
    }

    @Override
    public void setReceiver(@Nullable FormatResultReceiver receiver) {
        this.receiver = receiver;
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public void destroy() {
        receiver = null;
    }

    /** Reads all 15 XML formatting preferences from {@link IdePreferences}. */
    private static final class Options extends BaseXmlFormattingOptions {
        @Override public boolean isTrimFinalNewLine() {
            return IdePreferences.isXmlTrimFinalNewLine();
        }
        @Override public boolean isInsertFinalNewLine() {
            return IdePreferences.isXmlInsertFinalNewLine();
        }
        @Override public boolean isSplitAttributes() {
            return IdePreferences.isXmlSplitAttributes();
        }
        @Override public boolean isJoinCDataLines() {
            return IdePreferences.isXmlJoinCDataLines();
        }
        @Override public boolean isJoinCommentLines() {
            return IdePreferences.isXmlJoinCommentLines();
        }
        @Override public boolean isJoinContentLines() {
            return IdePreferences.isXmlJoinContentLines();
        }
        @Override public boolean isSpaceBeforeEmptyCloseTag() {
            return IdePreferences.isXmlSpaceBeforeEmptyCloseTag();
        }
        @Override public boolean isPreserveEmptyContent() {
            return IdePreferences.isXmlPreserveEmptyContent();
        }
        @Override public boolean isPreserveAttributeLineBreaks() {
            return IdePreferences.isXmlPreserveAttributeLineBreaks();
        }
        @Override public boolean isClosingBracketNewLine() {
            return IdePreferences.isXmlClosingBracketNewLine();
        }
        @Override public boolean isTrimTrailingWhitespace() {
            return IdePreferences.isXmlTrimTrailingWhitespace();
        }
        @Override public boolean isUseSoftTab() {
            return IdePreferences.isUseSoftTab();
        }
        @Override public int getTabSize() {
            return IdePreferences.getTabSize();
        }
        @Override public int getMaxLineWidth() {
            return IdePreferences.getXmlMaxLineWidth();
        }
        @Override public int getPreservedNewLines() {
            return IdePreferences.getXmlPreservedNewLines();
        }
        @Override public int getSplitAttributesIndentSize() {
            return IdePreferences.getXmlSplitAttributesIndentSize();
        }
        @Override public org.eclipse.lemminx.dom.builder.EmptyElements getEmptyElementsBehavior() {
            String value = IdePreferences.getXmlEmptyElementsBehavior();
            for (org.eclipse.lemminx.dom.builder.EmptyElements behavior :
                    org.eclipse.lemminx.dom.builder.EmptyElements.values()) {
                if (behavior.toString().equalsIgnoreCase(value)) {
                    return behavior;
                }
            }
            return org.eclipse.lemminx.dom.builder.EmptyElements.Collapse;
        }
    }

    /** Depth-aware XmlBuilder: linefeed() writes a newline plus indentation for the current depth. */
    private static final class Builder extends XmlBuilder {
        private final Options options;
        private int depth;
        private boolean splitAttributes;
        private boolean closingBracketNewLine;

        Builder(Options options) {
            super("", "\n", options);
            this.options = options;
            this.splitAttributes = options.isSplitAttributes();
        }

        void setSplitAttributes(boolean split) {
            this.splitAttributes = split;
        }

        void setClosingBracketNewLine(boolean value) {
            this.closingBracketNewLine = value;
        }

        @Override
        public XmlBuilder linefeed() {
            append('\n');
            indent(depth);
            return this;
        }

        @Override
        public XmlBuilder addAttribute(DOMAttr attr, int level) {
            if (splitAttributes) {
                linefeed();
                indent(options.getSplitAttributesIndentSize());
            } else {
                appendSpace();
            }
            addAttributeContents(attr.getName(), attr.hasDelimiter(), attr.getOriginalValue(), false);
            return this;
        }

        @Override
        public XmlBuilder closeStartElement() {
            if (closingBracketNewLine) {
                linefeed();
            }
            return super.closeStartElement();
        }

        void setDepth(int value) {
            this.depth = Math.max(0, value);
        }
    }
}
