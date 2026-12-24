package com.androidide.editor;

import com.androidide.editor.completion.AndroidResourceCompletion;
import com.androidide.editor.completion.SymbolIndex;
import com.androidide.editor.language.JavaAnalyzeManager;
import com.androidide.editor.language.TokenAnalyzer;
import com.androidide.editor.language.XmlAnalyzeManager;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import io.github.rosemoe.sora.lang.analysis.AnalyzeManager;
import io.github.rosemoe.sora.lang.analysis.StyleReceiver;
import io.github.rosemoe.sora.lang.brackets.BracketsProvider;
import io.github.rosemoe.sora.lang.diagnostic.DiagnosticRegion;
import io.github.rosemoe.sora.lang.diagnostic.DiagnosticsContainer;
import io.github.rosemoe.sora.lang.styling.Styles;
import io.github.rosemoe.sora.text.CharPosition;
import io.github.rosemoe.sora.text.Content;
import io.github.rosemoe.sora.text.ContentReference;

import static org.junit.Assert.*;

public class EditorLogicTest {

    /** Pure-Java fake receiver; avoids any Android or Mockito dependency. */
    private static final class RecordingReceiver implements StyleReceiver {
        Styles styles;
        DiagnosticsContainer diagnostics;

        @Override
        public void setStyles(AnalyzeManager source, Styles styles) {
            this.styles = styles;
        }

        @Override
        public void setStyles(AnalyzeManager source, Styles styles, Runnable action) {
            this.styles = styles;
        }

        @Override
        public void setDiagnostics(AnalyzeManager source, DiagnosticsContainer diagnostics) {
            this.diagnostics = diagnostics;
        }

        @Override
        public void updateBracketProvider(AnalyzeManager source, BracketsProvider provider) {
        }
    }

    private static RecordingReceiver analyze(TokenAnalyzer analyzer, String source) {
        RecordingReceiver receiver = new RecordingReceiver();
        analyzer.setReceiver(receiver);
        Content content = new Content(source);
        analyzer.reset(new ContentReference(content), new android.os.Bundle());
        return receiver;
    }

    @Test
    public void javaAnalyzerReportsUnbalancedBraces() {
        RecordingReceiver result = analyze(new JavaAnalyzeManager(),
                "public class A { void f() { ");
        List<DiagnosticRegion> problems = new ArrayList<>();
        result.diagnostics.queryInRegion(problems, 0, 100);
        assertEquals(2, problems.size());
    }

    @Test
    public void javaAnalyzerAcceptsBalancedCode() {
        RecordingReceiver result = analyze(new JavaAnalyzeManager(),
                "package com.example;\n" +
                "public class A {\n" +
                "    // a comment\n" +
                "    void f(String s) {\n" +
                "        System.out.println(\"hi\");\n" +
                "    }\n" +
                "}\n");
        List<DiagnosticRegion> problems = new ArrayList<>();
        result.diagnostics.queryInRegion(problems, 0, 1000);
        assertEquals(0, problems.size());
        assertNotNull(result.styles);
        assertNotNull(result.styles.spans);
        assertEquals(7, result.styles.spans.getLineCount());
    }

    @Test
    public void xmlAnalyzerReportsUnclosedTag() {
        RecordingReceiver result = analyze(new XmlAnalyzeManager(),
                "<LinearLayout>\n  <TextView />\n");
        List<DiagnosticRegion> problems = new ArrayList<>();
        result.diagnostics.queryInRegion(problems, 0, 1000);
        assertEquals(1, problems.size());
    }

    @Test
    public void xmlAnalyzerAcceptsBalancedDocument() {
        RecordingReceiver result = analyze(new XmlAnalyzeManager(),
                "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n" +
                "<LinearLayout xmlns:android=\"http://schemas.android.com/apk/res/android\">\n" +
                "    <TextView android:text=\"@string/app_name\" />\n" +
                "</LinearLayout>\n");
        List<DiagnosticRegion> problems = new ArrayList<>();
        result.diagnostics.queryInRegion(problems, 0, 1000);
        assertEquals(0, problems.size());
    }

    @Test
    public void searchAndReplaceWorks() {
        String text = "Hello world\nhello again\n";
        List<SearchReplaceController.Match> matches =
                SearchReplaceController.searchInText(text, "hello", false, false, null);
        assertEquals(2, matches.size());
        assertEquals(0, matches.get(0).line);
        assertEquals(1, matches.get(1).line);

        StringBuilder out = new StringBuilder();
        int replaced = SearchReplaceController.replaceInText(
                text, "hello", "Hi", false, false, out);
        assertEquals(2, replaced);
        assertEquals("Hi world\nHi again\n", out.toString());
    }

    @Test
    public void symbolIndexExtractsPrefix() {
        assertEquals("Text", SymbolIndex.prefixBefore("TextView t", 0, 4));
        assertEquals("onCreate", SymbolIndex.prefixBefore("    onCreate(", 0, 12));
        assertEquals("", SymbolIndex.prefixBefore("foo.bar", 0, 0));
    }

    @Test
    public void resourceCompletionReadsValuesXml() throws Exception {
        File root = Files.createTempDirectory("androidide-res-test").toFile();
        try {
            File values = new File(root, "src/main/res/values");
            assertTrue(values.mkdirs());
            Files.write(new File(values, "strings.xml").toPath(),
                    ("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n" +
                     "<resources><string name=\"app_name\">Demo</string></resources>")
                            .getBytes(StandardCharsets.UTF_8));
            List<String> suggestions = AndroidResourceCompletion.getCompletionsForPrefix(
                    "android:text=\"@string/app", 0, 24, root, null);
            assertTrue(suggestions.contains("@string/app_name"));
        } finally {
            com.androidide.core.SdkManager.deleteRecursively(root);
        }
    }
}
