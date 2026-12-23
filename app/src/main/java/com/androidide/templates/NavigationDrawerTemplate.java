package com.androidide.templates;

import com.androidide.storage.VirtualFile;

import java.io.IOException;

/** Java-first Navigation Drawer Activity template with three Fragment destinations. */
public final class NavigationDrawerTemplate extends ProjectTemplate {

    @Override
    public String getId() { return "navigation_drawer"; }

    @Override
    public String getTitle() { return "Navigation Drawer Activity"; }

    @Override
    public String getDescription() {
        return "DrawerLayout, NavigationView, Toolbar and three Java Fragment destinations.";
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
        String layoutDir = "app/src/main/res/layout/";
        writeFile(root, javaDir + "HomeFragment.java", apply(HOME_FRAGMENT, spec));
        writeFile(root, javaDir + "GalleryFragment.java", apply(GALLERY_FRAGMENT, spec));
        writeFile(root, javaDir + "SlideshowFragment.java", apply(SLIDESHOW_FRAGMENT, spec));
        writeFile(root, layoutDir + "fragment_home.xml", apply(FRAGMENT_LAYOUT, spec)
                .replace("{{TITLE}}", "@string/nav_home"));
        writeFile(root, layoutDir + "fragment_gallery.xml", apply(FRAGMENT_LAYOUT, spec)
                .replace("{{TITLE}}", "@string/nav_gallery"));
        writeFile(root, layoutDir + "fragment_slideshow.xml", apply(FRAGMENT_LAYOUT, spec)
                .replace("{{TITLE}}", "@string/nav_slideshow"));
        writeFile(root, "app/src/main/res/menu/drawer_menu.xml", DRAWER_MENU);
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
            + "import android.view.MenuItem;\n"
            + "\n"
            + "import androidx.annotation.NonNull;\n"
            + "import androidx.appcompat.app.ActionBarDrawerToggle;\n"
            + "import androidx.appcompat.app.AppCompatActivity;\n"
            + "import androidx.appcompat.widget.Toolbar;\n"
            + "import androidx.drawerlayout.widget.DrawerLayout;\n"
            + "import androidx.fragment.app.Fragment;\n"
            + "\n"
            + "import com.google.android.material.navigation.NavigationView;\n"
            + "\n"
            + "public class MainActivity extends AppCompatActivity\n"
            + "        implements NavigationView.OnNavigationItemSelectedListener {\n"
            + "\n"
            + "    private DrawerLayout drawerLayout;\n"
            + "\n"
            + "    @Override\n"
            + "    protected void onCreate(Bundle savedInstanceState) {\n"
            + "        super.onCreate(savedInstanceState);\n"
            + "        setContentView(R.layout.activity_main);\n"
            + "\n"
            + "        Toolbar toolbar = findViewById(R.id.toolbar);\n"
            + "        setSupportActionBar(toolbar);\n"
            + "\n"
            + "        drawerLayout = findViewById(R.id.drawer_layout);\n"
            + "        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(\n"
            + "                this, drawerLayout, toolbar,\n"
            + "                R.string.nav_drawer_open, R.string.nav_drawer_close);\n"
            + "        drawerLayout.addDrawerListener(toggle);\n"
            + "        toggle.syncState();\n"
            + "\n"
            + "        NavigationView navigationView = findViewById(R.id.nav_view);\n"
            + "        navigationView.setNavigationItemSelectedListener(this);\n"
            + "\n"
            + "        if (savedInstanceState == null) {\n"
            + "            selectFragment(new HomeFragment(), R.id.nav_home);\n"
            + "        }\n"
            + "    }\n"
            + "\n"
            + "    @Override\n"
            + "    public boolean onNavigationItemSelected(@NonNull MenuItem item) {\n"
            + "        Fragment fragment;\n"
            + "        if (item.getItemId() == R.id.nav_gallery) {\n"
            + "            fragment = new GalleryFragment();\n"
            + "        } else if (item.getItemId() == R.id.nav_slideshow) {\n"
            + "            fragment = new SlideshowFragment();\n"
            + "        } else {\n"
            + "            fragment = new HomeFragment();\n"
            + "        }\n"
            + "        selectFragment(fragment, item.getItemId());\n"
            + "        drawerLayout.close();\n"
            + "        return true;\n"
            + "    }\n"
            + "\n"
            + "    private void selectFragment(Fragment fragment, int menuId) {\n"
            + "        getSupportFragmentManager().beginTransaction()\n"
            + "                .replace(R.id.content_frame, fragment)\n"
            + "                .commit();\n"
            + "        NavigationView nav = findViewById(R.id.nav_view);\n"
            + "        nav.setCheckedItem(menuId);\n"
            + "        setTitle(nav.getMenu().findItem(menuId).getTitle());\n"
            + "    }\n"
            + "}\n";

    private static final String MAIN_LAYOUT =
            "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
            + "<androidx.drawerlayout.widget.DrawerLayout\n"
            + "    xmlns:android=\"http://schemas.android.com/apk/res/android\"\n"
            + "    xmlns:app=\"http://schemas.android.com/apk/res-auto\"\n"
            + "    android:id=\"@+id/drawer_layout\"\n"
            + "    android:layout_width=\"match_parent\"\n"
            + "    android:layout_height=\"match_parent\">\n"
            + "\n"
            + "    <LinearLayout\n"
            + "        android:layout_width=\"match_parent\"\n"
            + "        android:layout_height=\"match_parent\"\n"
            + "        android:orientation=\"vertical\">\n"
            + "\n"
            + "        <com.google.android.material.appbar.MaterialToolbar\n"
            + "            android:id=\"@+id/toolbar\"\n"
            + "            android:layout_width=\"match_parent\"\n"
            + "            android:layout_height=\"?attr/actionBarSize\"\n"
            + "            android:background=\"?attr/colorPrimary\" />\n"
            + "\n"
            + "        <FrameLayout\n"
            + "            android:id=\"@+id/content_frame\"\n"
            + "            android:layout_width=\"match_parent\"\n"
            + "            android:layout_height=\"0dp\"\n"
            + "            android:layout_weight=\"1\" />\n"
            + "    </LinearLayout>\n"
            + "\n"
            + "    <com.google.android.material.navigation.NavigationView\n"
            + "        android:id=\"@+id/nav_view\"\n"
            + "        android:layout_width=\"wrap_content\"\n"
            + "        android:layout_height=\"match_parent\"\n"
            + "        android:layout_gravity=\"start\"\n"
            + "        app:menu=\"@menu/drawer_menu\" />\n"
            + "</androidx.drawerlayout.widget.DrawerLayout>\n";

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

    private static final String HOME_FRAGMENT = fragment("HomeFragment", "fragment_home");
    private static final String GALLERY_FRAGMENT = fragment("GalleryFragment", "fragment_gallery");
    private static final String SLIDESHOW_FRAGMENT = fragment("SlideshowFragment", "fragment_slideshow");

    private static final String FRAGMENT_LAYOUT =
            "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
            + "<FrameLayout xmlns:android=\"http://schemas.android.com/apk/res/android\"\n"
            + "    android:layout_width=\"match_parent\"\n"
            + "    android:layout_height=\"match_parent\"\n"
            + "    android:gravity=\"center\">\n"
            + "\n"
            + "    <TextView\n"
            + "        android:layout_width=\"wrap_content\"\n"
            + "        android:layout_height=\"wrap_content\"\n"
            + "        android:layout_gravity=\"center\"\n"
            + "        android:text=\"{{TITLE}}\"\n"
            + "        android:textAppearance=\"?attr/textAppearanceHeadlineMedium\" />\n"
            + "</FrameLayout>\n";

    private static final String DRAWER_MENU =
            "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
            + "<menu xmlns:android=\"http://schemas.android.com/apk/res/android\">\n"
            + "    <group android:checkableBehavior=\"single\">\n"
            + "        <item android:id=\"@+id/nav_home\" android:title=\"@string/nav_home\" />\n"
            + "        <item android:id=\"@+id/nav_gallery\" android:title=\"@string/nav_gallery\" />\n"
            + "        <item android:id=\"@+id/nav_slideshow\" android:title=\"@string/nav_slideshow\" />\n"
            + "    </group>\n"
            + "</menu>\n";

    private static final String STRINGS_XML =
            "<resources>\n"
            + "    <string name=\"app_name\">{{APP_NAME_XML}}</string>\n"
            + "    <string name=\"nav_home\">Home</string>\n"
            + "    <string name=\"nav_gallery\">Gallery</string>\n"
            + "    <string name=\"nav_slideshow\">Slideshow</string>\n"
            + "    <string name=\"nav_drawer_open\">Open navigation drawer</string>\n"
            + "    <string name=\"nav_drawer_close\">Close navigation drawer</string>\n"
            + "</resources>\n";
}
