package com.androidide.templates;

import com.androidide.storage.VirtualFile;

import java.io.IOException;

/** Java-first Bottom Navigation Activity template with three Fragment destinations. */
public final class BottomNavigationTemplate extends ProjectTemplate {

    @Override
    public String getId() { return "bottom_navigation"; }

    @Override
    public String getTitle() { return "Bottom Navigation Activity"; }

    @Override
    public String getDescription() {
        return "BottomNavigationView with three Java Fragments and a compact Material layout.";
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
    protected void writeExtra(VirtualFile root, ProjectSpec spec) throws IOException {
        String javaDir = "app/src/main/java/" + javaPackage(spec.getPackageName()) + "/";
        writeFile(root, javaDir + "HomeFragment.java", fragment("HomeFragment", "fragment_home"));
        writeFile(root, javaDir + "DashboardFragment.java",
                fragment("DashboardFragment", "fragment_dashboard"));
        writeFile(root, javaDir + "NotificationsFragment.java",
                fragment("NotificationsFragment", "fragment_notifications"));
        writeFile(root, "app/src/main/res/layout/fragment_home.xml",
                fragmentLayout("@string/nav_home"));
        writeFile(root, "app/src/main/res/layout/fragment_dashboard.xml",
                fragmentLayout("@string/nav_dashboard"));
        writeFile(root, "app/src/main/res/layout/fragment_notifications.xml",
                fragmentLayout("@string/nav_notifications"));
        writeFile(root, "app/src/main/res/menu/bottom_menu.xml", BOTTOM_MENU);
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
            + "\n"
            + "import androidx.appcompat.app.AppCompatActivity;\n"
            + "import androidx.fragment.app.Fragment;\n"
            + "\n"
            + "import com.google.android.material.bottomnavigation.BottomNavigationView;\n"
            + "\n"
            + "public class MainActivity extends AppCompatActivity {\n"
            + "\n"
            + "    @Override\n"
            + "    protected void onCreate(Bundle savedInstanceState) {\n"
            + "        super.onCreate(savedInstanceState);\n"
            + "        setContentView(R.layout.activity_main);\n"
            + "\n"
            + "        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);\n"
            + "        bottomNav.setOnItemSelectedListener(item -> {\n"
            + "            Fragment fragment;\n"
            + "            if (item.getItemId() == R.id.nav_dashboard) {\n"
            + "                fragment = new DashboardFragment();\n"
            + "            } else if (item.getItemId() == R.id.nav_notifications) {\n"
            + "                fragment = new NotificationsFragment();\n"
            + "            } else {\n"
            + "                fragment = new HomeFragment();\n"
            + "            }\n"
            + "            getSupportFragmentManager().beginTransaction()\n"
            + "                    .replace(R.id.content_frame, fragment)\n"
            + "                    .commit();\n"
            + "            return true;\n"
            + "        });\n"
            + "\n"
            + "        if (savedInstanceState == null) {\n"
            + "            bottomNav.setSelectedItemId(R.id.nav_home);\n"
            + "        }\n"
            + "    }\n"
            + "}\n";

    private static final String MAIN_LAYOUT =
            "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
            + "<LinearLayout xmlns:android=\"http://schemas.android.com/apk/res/android\"\n"
            + "    xmlns:app=\"http://schemas.android.com/apk/res-auto\"\n"
            + "    android:layout_width=\"match_parent\"\n"
            + "    android:layout_height=\"match_parent\"\n"
            + "    android:orientation=\"vertical\">\n"
            + "\n"
            + "    <FrameLayout\n"
            + "        android:id=\"@+id/content_frame\"\n"
            + "        android:layout_width=\"match_parent\"\n"
            + "        android:layout_height=\"0dp\"\n"
            + "        android:layout_weight=\"1\" />\n"
            + "\n"
            + "    <com.google.android.material.bottomnavigation.BottomNavigationView\n"
            + "        android:id=\"@+id/bottom_nav\"\n"
            + "        android:layout_width=\"match_parent\"\n"
            + "        android:layout_height=\"wrap_content\"\n"
            + "        app:menu=\"@menu/bottom_menu\" />\n"
            + "</LinearLayout>\n";

    private static String fragment(String name, String layout) {
        return "package {{PACKAGE}};\n"
                + "\n"
                + "import android.os.Bundle;\n"
                + "import android.view.LayoutInflater;\n"
                + "import android.view.View;\n"
                + "import android.view.ViewGroup;\n"
                + "\n"
                + "import androidx.annotation.NonNull;\n"
                + "import androidx.fragment.app.Fragment;\n"
                + "\n"
                + "public class " + name + " extends Fragment {\n"
                + "\n"
                + "    public " + name + "() {\n"
                + "        // Required empty public constructor\n"
                + "    }\n"
                + "\n"
                + "    @Override\n"
                + "    public View onCreateView(@NonNull LayoutInflater inflater,\n"
                + "                             ViewGroup container, Bundle savedInstanceState) {\n"
                + "        return inflater.inflate(R.layout." + layout + ", container, false);\n"
                + "    }\n"
                + "}\n";
    }

    private static String fragmentLayout(String title) {
        return "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
                + "<FrameLayout xmlns:android=\"http://schemas.android.com/apk/res/android\"\n"
                + "    android:layout_width=\"match_parent\"\n"
                + "    android:layout_height=\"match_parent\">\n"
                + "\n"
                + "    <TextView\n"
                + "        android:layout_width=\"wrap_content\"\n"
                + "        android:layout_height=\"wrap_content\"\n"
                + "        android:layout_gravity=\"center\"\n"
                + "        android:text=\"" + title + "\"\n"
                + "        android:textAppearance=\"?attr/textAppearanceHeadlineMedium\" />\n"
                + "</FrameLayout>\n";
    }

    private static final String BOTTOM_MENU =
            "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
            + "<menu xmlns:android=\"http://schemas.android.com/apk/res/android\">\n"
            + "    <item android:id=\"@+id/nav_home\" android:title=\"@string/nav_home\" />\n"
            + "    <item android:id=\"@+id/nav_dashboard\" android:title=\"@string/nav_dashboard\" />\n"
            + "    <item android:id=\"@+id/nav_notifications\" android:title=\"@string/nav_notifications\" />\n"
            + "</menu>\n";

    private static final String STRINGS_XML =
            "<resources>\n"
            + "    <string name=\"app_name\">{{APP_NAME_XML}}</string>\n"
            + "    <string name=\"nav_home\">Home</string>\n"
            + "    <string name=\"nav_dashboard\">Dashboard</string>\n"
            + "    <string name=\"nav_notifications\">Notifications</string>\n"
            + "</resources>\n";
}
