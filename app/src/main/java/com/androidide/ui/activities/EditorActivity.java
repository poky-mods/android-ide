package com.androidide.ui.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.androidide.R;
import com.androidide.compiler.BuildService;
import com.androidide.core.IdeApplication;
import com.androidide.core.IdePreferences;
import com.androidide.core.ProjectInfo;
import com.androidide.editor.EditorDocument;
import com.androidide.editor.EditorTabManager;
import com.androidide.editor.IdeCodeEditor;
import com.androidide.editor.SearchReplaceController;
import com.androidide.project.GradleConfigParser;
import com.androidide.project.ProjectWorkspace;
import com.androidide.ui.adapters.EditorTabsAdapter;
import com.androidide.ui.fragments.BottomSheetFragment;
import com.androidide.ui.fragments.ProjectExplorerFragment;
import com.androidide.util.BuildLog;
import com.androidide.util.FileIO;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Main IDE editor screen: drawer, file tabs, Sora editor, find/replace, bottom panel. */
public final class EditorActivity extends BaseIdeActivity
        implements ProjectExplorerFragment.OnFileSelected {

    public static final String EXTRA_PROJECT_DIR = "project_dir";

    private DrawerLayout drawerLayout;
    private IdeCodeEditor codeEditor;
    private EditorTabManager tabManager;
    private EditorTabsAdapter tabsAdapter;
    private BottomSheetFragment bottomSheet;
    private ProjectExplorerFragment explorerFragment;
    private TextView statusBar;
    private View searchBar;
    private EditText searchInput;
    private EditText replaceInput;
    private BuildLog buildLog = new BuildLog();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String path = getIntent().getStringExtra(EXTRA_PROJECT_DIR);
        ProjectWorkspace workspace = IdeApplication.getWorkspace();
        if (path == null || !workspace.isOpen()
                || !workspace.getRootDir().getAbsolutePath().equals(path)) {
            try {
                workspace.open(new File(path == null ? "" : path));
            } catch (IOException e) {
                Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
                finish();
                return;
            }
        }
        IdePreferences.addRecentProject(workspace.getRootDir().getAbsolutePath());

        setContentView(R.layout.activity_editor);
        Toolbar toolbar = findViewById(R.id.editor_toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationIcon(R.drawable.ic_menu);
        toolbar.setNavigationOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));

        drawerLayout = findViewById(R.id.editor_drawer);
        codeEditor = findViewById(R.id.code_editor);
        statusBar = findViewById(R.id.editor_status);
        searchBar = findViewById(R.id.search_bar);
        searchInput = findViewById(R.id.search_input);
        replaceInput = findViewById(R.id.replace_input);

        tabManager = new EditorTabManager();
        tabManager.addListener(new EditorTabManager.Listener() {
            @Override
            public void onTabsChanged() {
                tabsAdapter.refresh();
            }

            @Override
            public void onSelectionChanged(EditorDocument document) {
                if (document != null) {
                    displayDocument(document);
                }
                updateStatus();
            }
        });

        RecyclerView tabsList = findViewById(R.id.editor_tabs);
        tabsList.setLayoutManager(new LinearLayoutManager(this,
                LinearLayoutManager.HORIZONTAL, false));
        tabsAdapter = new EditorTabsAdapter(tabManager, new EditorTabsAdapter.OnTabAction() {
            @Override
            public void onSelect(EditorDocument document) {
                tabManager.select(document);
            }

            @Override
            public void onClose(EditorDocument document) {
                tabManager.close(document);
            }
        });
        tabsList.setAdapter(tabsAdapter);

        explorerFragment = (ProjectExplorerFragment) getSupportFragmentManager()
                .findFragmentById(R.id.explorer_fragment);
        bottomSheet = (BottomSheetFragment) getSupportFragmentManager()
                .findFragmentById(R.id.bottom_sheet_fragment);

        codeEditor.setDocumentListener((text, modified) -> {
            EditorDocument active = tabManager.getActive();
            if (active != null) {
                active.setContent(text);
                tabsAdapter.refresh();
                updateStatus();
            }
        });

        findViewById(R.id.search_close).setOnClickListener(v -> searchBar.setVisibility(View.GONE));
        findViewById(R.id.search_next).setOnClickListener(v -> runSearch(false));
        findViewById(R.id.replace_one).setOnClickListener(v -> runSearch(true));
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { runSearch(false); }
        });

        indexWorkspace();
        updateStatus();
        if (savedInstanceState == null) {
            openInitialFiles();
        }
    }

    @Override
    protected void onUiModeChanged(boolean dark) {
        if (codeEditor != null) {
            codeEditor.applyPreferences();
        }
    }

    private void indexWorkspace() {
        ProjectWorkspace workspace = IdeApplication.getWorkspace();
        codeEditor.getSymbolIndex().indexProjectSources(workspace.getJavaSources());
        ProjectInfo info = workspace.getInfo();
        if (info != null) {
            int api = info.resolveCompileSdk();
            if (com.androidide.core.SdkManager.isPlatformInstalled(api)) {
                codeEditor.getSymbolIndex().indexSdk(api);
            }
        }
    }

    private void openInitialFiles() {
        ProjectWorkspace workspace = IdeApplication.getWorkspace();
        List<File> preferred = new ArrayList<>();
        File manifest = new File(workspace.getRootDir(), "src/main/AndroidManifest.xml");
        File appManifest = new File(workspace.getRootDir(), "app/src/main/AndroidManifest.xml");
        if (manifest.isFile()) {
            preferred.add(manifest);
        } else if (appManifest.isFile()) {
            preferred.add(appManifest);
        }
        for (File javaFile : workspace.getJavaSources()) {
            preferred.add(javaFile);
            if (preferred.size() >= 3) {
                break;
            }
        }
        for (File file : preferred) {
            try {
                openFile(file);
            } catch (IOException ignored) {
                // Skip unreadable files.
            }
        }
    }

    @Override
    public void onFileSelected(File file) {
        drawerLayout.closeDrawer(GravityCompat.START);
        try {
            openFile(file);
        } catch (IOException e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void openFile(File file) throws IOException {
        if (!FileIO.isTextFile(file)) {
            Toast.makeText(this, R.string.error_binary_file, Toast.LENGTH_SHORT).show();
            return;
        }
        EditorDocument existing = findTab(file);
        if (existing != null) {
            tabManager.select(existing);
            return;
        }
        EditorDocument document = new EditorDocument(file);
        tabManager.open(document);
    }

    private EditorDocument findTab(File file) {
        for (EditorDocument doc : tabManager.getTabs()) {
            if (doc.getFile().equals(file)) {
                return doc;
            }
        }
        return null;
    }

    private void displayDocument(EditorDocument document) {
        codeEditor.openDocument(document.getFile(), document.getContent());
        setTitle(document.getName() + " — " + IdeApplication.getWorkspace().getInfo().name);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_editor, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_save) {
            saveActive();
            return true;
        }
        if (id == R.id.action_search) {
            searchBar.setVisibility(View.VISIBLE);
            searchInput.requestFocus();
            return true;
        }
        if (id == R.id.action_build) {
            startBuild();
            return true;
        }
        if (id == R.id.action_sdk_manager) {
            startActivity(new Intent(this, SdkManagerActivity.class));
            return true;
        }
        if (id == R.id.action_project_settings) {
            showProjectSettings();
            return true;
        }
        if (id == R.id.action_preferences) {
            startActivity(new Intent(this, PreferencesActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void saveActive() {
        EditorDocument active = tabManager.getActive();
        if (active == null) {
            return;
        }
        try {
            active.setContent(codeEditor.getDocumentText());
            active.save();
            tabsAdapter.refresh();
            updateStatus();
            Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show();
        } catch (IOException e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void runSearch(boolean replace) {
        String query = searchInput.getText().toString();
        EditorDocument active = tabManager.getActive();
        if (active == null || query.isEmpty()) {
            return;
        }
        String text = codeEditor.getDocumentText();
        List<SearchReplaceController.Match> matches = SearchReplaceController.searchInText(
                text, query, false, false, active.getFile());
        if (replace && !matches.isEmpty()) {
            StringBuilder out = new StringBuilder();
            SearchReplaceController.replaceInText(text, query,
                    replaceInput.getText().toString(), false, false, out);
            codeEditor.setText(out.toString());
            active.setContent(out.toString());
            tabsAdapter.refresh();
        }
        statusBar.setText(matches.size() + " " + getString(R.string.search_matches));
    }

    private void startBuild() {
        saveActive();
        bottomSheet.selectTab(BottomSheetFragment.Tab.BUILD);
        BuildService.build(IdeApplication.getWorkspace().getRootDir(),
                IdeApplication.getWorkspace().getSelectedVariant(),
                new BuildService.BuildCallback() {
                    @Override
                    public void onStarted() {
                        Toast.makeText(EditorActivity.this, R.string.build_started,
                                Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onLog(String line) {
                        bottomSheet.appendTerminal(line);
                    }

                    @Override
                    public void onFinished(boolean success, BuildLog log) {
                        buildLog = log;
                        bottomSheet.setBuildLog(log);
                        statusBar.setText(success ? R.string.build_success : R.string.build_failed);
                    }
                });
    }

    private void showProjectSettings() {
        ProjectInfo info = IdeApplication.getWorkspace().getInfo();
        if (info == null) {
            return;
        }
        String details = GradleConfigParser.formatSummary(info)
                + "\n\n" + getString(R.string.gradle_unsupported_header) + "\n"
                + (info.unsupportedFeatures.isEmpty() ? "None"
                : String.join("\n• ", info.unsupportedFeatures));
        new AlertDialog.Builder(this)
                .setTitle(R.string.project_settings)
                .setMessage(details)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private void updateStatus() {
        ProjectInfo info = IdeApplication.getWorkspace().getInfo();
        EditorDocument active = tabManager.getActive();
        StringBuilder sb = new StringBuilder();
        if (info != null) {
            sb.append(info.getEffectiveApplicationId())
                    .append(" · SDK ").append(info.compileSdk)
                    .append(" · ").append(IdeApplication.getWorkspace().getSelectedVariant());
        }
        if (active != null) {
            sb.append(" · ").append(active.isModified() ? "● " : "")
                    .append(active.getName());
        }
        statusBar.setText(sb.toString());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        codeEditor.release();
    }
}
