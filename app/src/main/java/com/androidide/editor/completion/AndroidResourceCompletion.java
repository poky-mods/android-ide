package com.androidide.editor.completion;

import com.androidide.core.ProjectInfo;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilderFactory;

/** Extracts Android resource names from res/values XML for XML completion. */
public final class AndroidResourceCompletion {

    private static final Pattern RES_REF = Pattern.compile("@\\+?(\\w+)/([\\w.]+)");
    private static final String[] COMMON_ANDROID_ATTRS = {
            "android:id", "android:layout_width", "android:layout_height",
            "android:layout_gravity", "android:gravity", "android:orientation",
            "android:padding", "android:paddingStart", "android:paddingEnd",
            "android:paddingTop", "android:paddingBottom", "android:layout_margin",
            "android:layout_marginStart", "android:layout_marginEnd",
            "android:background", "android:text", "android:textSize", "android:textColor",
            "android:textStyle", "android:hint", "android:src", "android:contentDescription",
            "android:visibility", "android:enabled", "android:clickable",
            "android:layout_weight", "android:weightSum", "android:maxLines",
            "android:inputType", "android:fontFamily", "android:alpha",
            "android:importantForAccessibility", "app:layout_constraintTop_toTopOf",
            "app:layout_constraintStart_toStartOf", "app:layout_constraintEnd_toEndOf"
    };

    private AndroidResourceCompletion() {
    }

    public static List<String> getAttributeCompletions() {
        List<String> result = new ArrayList<>();
        Collections.addAll(result, COMMON_ANDROID_ATTRS);
        return result;
    }

    public static Set<String> collectResourceNames(File rootDir, ProjectInfo info) {
        Set<String> names = new LinkedHashSet<>();
        File resDir = new File(rootDir, info != null ? info.resDir : "src/main/res");
        File values = new File(resDir, "values");
        File[] files = values.listFiles((dir, name) -> name.endsWith(".xml"));
        if (files == null) {
            return names;
        }
        for (File file : files) {
            try {
                DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
                factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
                Document doc = factory.newDocumentBuilder().parse(file);
                NodeList elements = doc.getElementsByTagName("*");
                for (int i = 0; i < elements.getLength(); i++) {
                    Element el = (Element) elements.item(i);
                    String tag = el.getTagName();
                    if ("string".equals(tag) || "color".equals(tag) || "dimen".equals(tag)
                            || "style".equals(tag) || "string-array".equals(tag)
                            || "item".equals(tag) || "bool".equals(tag) || "integer".equals(tag)) {
                        String name = el.getAttribute("name");
                        if (!name.isEmpty()) {
                            names.add("@" + resourceType(tag) + "/" + name);
                            names.add(name);
                        }
                    }
                }
            } catch (Exception ignored) {
                // Skip malformed resource files during completion indexing.
            }
        }
        return names;
    }

    public static List<String> getCompletionsForPrefix(String source, int line, int column,
                                                       File rootDir, ProjectInfo info) {
        String[] lines = source.split("\\R", -1);
        if (line < 0 || line >= lines.length) {
            return Collections.emptyList();
        }
        String text = lines[line];
        int end = Math.min(column, text.length());
        int start = end;
        while (start > 0 && (Character.isLetterOrDigit(text.charAt(start - 1))
                || text.charAt(start - 1) == ':' || text.charAt(start - 1) == '_'
                || text.charAt(start - 1) == '.' || text.charAt(start - 1) == '@'
                || text.charAt(start - 1) == '/')) {
            start--;
        }
        String prefix = text.substring(start, end).toLowerCase(java.util.Locale.US);
        List<String> result = new ArrayList<>();
        if (prefix.startsWith("@")) {
            for (String name : collectResourceNames(rootDir, info)) {
                if (name.toLowerCase(java.util.Locale.US).startsWith(prefix)) {
                    result.add(name);
                }
            }
        } else {
            for (String attr : COMMON_ANDROID_ATTRS) {
                if (attr.toLowerCase(java.util.Locale.US).startsWith(prefix)) {
                    result.add(attr);
                }
            }
            for (String name : collectResourceNames(rootDir, info)) {
                if (name.toLowerCase(java.util.Locale.US).startsWith(prefix)) {
                    result.add(name);
                }
            }
        }
        return result;
    }

    private static String resourceType(String tag) {
        switch (tag) {
            case "string":
            case "string-array":
                return "string";
            case "color":
                return "color";
            case "dimen":
                return "dimen";
            case "style":
                return "style";
            case "bool":
                return "bool";
            case "integer":
                return "integer";
            default:
                return tag;
        }
    }

    /** Returns all resource references found in the given XML text. */
    public static List<String> findReferences(String xml) {
        List<String> result = new ArrayList<>();
        Matcher m = RES_REF.matcher(xml);
        while (m.find()) {
            result.add("@" + m.group(1) + "/" + m.group(2));
        }
        return result;
    }
}
