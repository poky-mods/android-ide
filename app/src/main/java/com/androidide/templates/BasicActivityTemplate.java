package com.androidide.templates;

/** Java-first Basic Activity template with an interactive button and counter. */
public final class BasicActivityTemplate extends ProjectTemplate {

    @Override
    public String getId() { return "basic"; }

    @Override
    public String getTitle() { return "Basic Activity"; }

    @Override
    public String getDescription() {
        return "A single Java Activity with a Material button, counter state and a responsive layout.";
    }

    @Override
    protected String manifest(ProjectSpec spec) {
        return apply(MANIFEST, spec);
    }

    @Override
    protected String mainActivity(ProjectSpec spec) {
        return apply(MAIN_ACTIVITY, spec);
    }

    @Override
    protected String mainLayout(ProjectSpec spec) {
        return MAIN_LAYOUT;
    }

    @Override
    protected void writeExtra(VirtualFile root, ProjectSpec spec) throws java.io.IOException {
        writeFile(root, "app/src/main/res/values/strings.xml", apply(STRINGS_XML, spec));
    }

    private static final String MANIFEST =
            "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
            + "<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\">\n"
            + "\n"
            + "    <application\n"
            + "        android:allowBackup=\"true\"\n"
            + "        android:icon=\"@mipmap/ic_launcher\"\n"
            + "        android:label=\"@string/app_name\"\n"
            + "        android:roundIcon=\"@mipmap/ic_launcher_round\"\n"
            + "        android:supportsRtl=\"true\"\n"
            + "        android:theme=\"@style/Theme.{{THEME_NAME}}\">\n"
            + "\n"
            + "        <activity\n"
            + "            android:name=\".MainActivity\"\n"
            + "            android:exported=\"true\">\n"
            + "            <intent-filter>\n"
            + "                <action android:name=\"android.intent.action.MAIN\" />\n"
            + "                <category android:name=\"android.intent.category.LAUNCHER\" />\n"
            + "            </intent-filter>\n"
            + "        </activity>\n"
            + "    </application>\n"
            + "</manifest>\n";

    private static final String MAIN_ACTIVITY =
            "package {{PACKAGE}};\n"
            + "\n"
            + "import android.os.Bundle;\n"
            + "import android.widget.TextView;\n"
            + "\n"
            + "import com.google.android.material.button.MaterialButton;\n"
            + "\n"
            + "import androidx.appcompat.app.AppCompatActivity;\n"
            + "\n"
            + "public class MainActivity extends AppCompatActivity {\n"
            + "\n"
            + "    private int tapCount = 0;\n"
            + "    private TextView statusTextView;\n"
            + "\n"
            + "    @Override\n"
            + "    protected void onCreate(Bundle savedInstanceState) {\n"
            + "        super.onCreate(savedInstanceState);\n"
            + "        setContentView(R.layout.activity_main);\n"
            + "\n"
            + "        statusTextView = findViewById(R.id.statusTextView);\n"
            + "        MaterialButton actionButton = findViewById(R.id.actionButton);\n"
            + "        if (savedInstanceState != null) {\n"
            + "            tapCount = savedInstanceState.getInt(\"tap_count\", 0);\n"
            + "        }\n"
            + "        renderCount();\n"
            + "        actionButton.setOnClickListener(v -> {\n"
            + "            tapCount++;\n"
            + "            renderCount();\n"
            + "        });\n"
            + "    }\n"
            + "\n"
            + "    @Override\n"
            + "    protected void onSaveInstanceState(Bundle outState) {\n"
            + "        super.onSaveInstanceState(outState);\n"
            + "        outState.putInt(\"tap_count\", tapCount);\n"
            + "    }\n"
            + "\n"
            + "    private void renderCount() {\n"
            + "        statusTextView.setText(getString(R.string.tap_count, tapCount));\n"
            + "    }\n"
            + "}\n";

    private static final String MAIN_LAYOUT =
            "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
            + "<LinearLayout xmlns:android=\"http://schemas.android.com/apk/res/android\"\n"
            + "    android:layout_width=\"match_parent\"\n"
            + "    android:layout_height=\"match_parent\"\n"
            + "    android:gravity=\"center\"\n"
            + "    android:orientation=\"vertical\"\n"
            + "    android:padding=\"24dp\">\n"
            + "\n"
            + "    <TextView\n"
            + "        android:id=\"@+id/statusTextView\"\n"
            + "        android:layout_width=\"wrap_content\"\n"
            + "        android:layout_height=\"wrap_content\"\n"
            + "        android:text=\"@string/tap_count_initial\"\n"
            + "        android:textAppearance=\"?attr/textAppearanceHeadlineSmall\" />\n"
            + "\n"
            + "    <com.google.android.material.button.MaterialButton\n"
            + "        android:id=\"@+id/actionButton\"\n"
            + "        android:layout_width=\"wrap_content\"\n"
            + "        android:layout_height=\"wrap_content\"\n"
            + "        android:layout_marginTop=\"24dp\"\n"
            + "        android:text=\"@string/action_tap\" />\n"
            + "</LinearLayout>\n";

    private static final String STRINGS_XML =
            "<resources>\n"
            + "    <string name=\"app_name\">{{APP_NAME_XML}}</string>\n"
            + "    <string name=\"action_tap\">Tap me</string>\n"
            + "    <string name=\"tap_count\">Tapped %1$d times</string>\n"
            + "    <string name=\"tap_count_initial\">Tapped 0 times</string>\n"
            + "</resources>\n";
}
