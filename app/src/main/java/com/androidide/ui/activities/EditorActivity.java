package com.androidide.ui.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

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
import com.androidide.ui.fragments.BottomSheetFragment;
import com.androidide.ui.fragments.EditorSidebarFragment;
import com.itsaky.androidide.handlers.FileTreeActionHandler;
import com.itsaky.androidide.handlers.FileTreeHost;
import org.greenrobot.eventbus.EventBus;
import com.androidide.util.BuildLog;
import com.androidide.util.FileIO;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.tabs.TabLayout;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Main IDE editor screen: reference-style rounded drawer shell, icon toolbar, file tabs, Sora
 * editor, search/replace panel and a draggable bottom output sheet.
 */
public final class EditorActivity extends BaseIdeActivity
        implements FileTreeHost, EditorSidebarFragment.Host {

    public static final String EXTRA_PROJECT_DIR = "project_dir";

    private DrawerLayout drawerLayout;
    private MaterialCardView contentCard;
    private MaterialToolbar toolbar;
    private TabLayout fileTabs;
    private IdeCodeEditor codeEditor;
    private EditorTabManager tabManager;
    private BottomSheetFragment bottomSheet;
    private BottomSheetBehavior<View> sheetBehavior;
    private View bottomSheetHeader;
    private FloatingActionButton clearFab;
    private FloatingActionButton shareOutputFab;
    private TextView statusBar;
    private TextView bottomStatus;
    private View noEditorState;
    private LinearProgressIndicator progressIndicator;
    private View searchBar;
    private EditText searchInput;
    private EditText replaceInput;
    private ImageButton searchCase;
    private ImageButton searchRegex;
    private final BuildLog buildLog = new BuildLog();
    private EditorDocument lastActive;
    private boolean syncingTabs;
    private boolean caseSensitive;
    private boolean regexSearch;
    private FileTreeActionHandler fileTreeActionHandler;

    private final Runnable preferencesListener = () -> {
        if (codeEditor != null) {
            codeEditor.applyPreferences();
            codeEditor.onLanguagePreferencesChanged();
            updateStatus();
        }
    };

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
        drawerLayout = findViewById(R.id.editor_drawer);
        contentCard = findViewById(R.id.content_card);
        toolbar = findViewById(R.id.editor_toolbar);
        fileTabs = findViewById(R.id.editor_tabs);
        codeEditor = findViewById(R.id.code_editor);
        statusBar = findViewById(R.id.editor_status);
        noEditorState = findViewById(R.id.no_editor_state);
        progressIndicator = findViewById(R.id.progress_indicator);
        searchBar = findViewById(R.id.search_bar);
        searchInput = findViewById(R.id.search_input);
        replaceInput = findViewById(R.id.replace_input);
        searchCase = findViewById(R.id.search_case);
        searchRegex = findViewById(R.id.search_regex);

        setSupportActionBar(toolbar);
        toolbar.setNavigationIcon(R.drawable.ic_menu);
        toolbar.getNavigationIcon().setTint(ContextCompat.getColor(this, R.color.text_primary));
        toolbar.setNavigationOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));
        toolbar.post(() -> setToolbarTitle(null));

        fileTreeActionHandler = new FileTreeActionHandler(this);
        EventBus.getDefault().register(fileTreeActionHandler);

        setupDrawer();
        setupBottomSheet();
        setupSearchBar();

        tabManager = new EditorTabManager();
        tabManager.addListener(new EditorTabManager.Listener() {
            @Override
            public void onTabsChanged() {
                syncTabs();
            }

            @Override
            public void onSelectionChanged(EditorDocument document) {
                if (IdePreferences.isAutoSaveEnabled() && lastActive != null
                        && lastActive != document && lastActive.isModified()) {
                    saveDocument(lastActive, codeEditor.getDocumentText());
                }
                lastActive = document;
                if (document != null) {
                    displayDocument(document);
                }
                noEditorState.setVisibility(document == null ? View.VISIBLE : View.GONE);
                updateStatus();
            }
        });

        fileTabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                if (!syncingTabs && tab.getTag() instanceof EditorDocument) {
                    tabManager.select((EditorDocument) tab.getTag());
                }
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) { }
            @Override public void onTabReselected(TabLayout.Tab tab) { }
        });

        bottomSheet = (BottomSheetFragment) getSupportFragmentManager()
                .findFragmentById(R.id.bottom_sheet_fragment);

        codeEditor.setDocumentListener((text, modified) -> {
            EditorDocument active = tabManager.getActive();
            if (active != null) {
                active.setContent(text);
                updateStatus();
            }
        });
        codeEditor.getDiagnosticRegistry().addListener(this::refreshDiagnostics);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                } else if (sheetBehavior != null
                        && sheetBehavior.getState() != BottomSheetBehavior.STATE_COLLAPSED) {
                    sheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
                } else if (searchBar.getVisibility() == View.VISIBLE) {
                    searchBar.setVisibility(View.GONE);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                    setEnabled(true);
                }
            }
        });

        IdeApplication.addPreferencesListener(preferencesListener);
        indexWorkspace();
        updateStatus();
        if (savedInstanceState == null) {
            openInitialFiles();
        }
    }

    private void setupDrawer() {
        drawerLayout.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            @Override
            public void onDrawerSlide(@NonNull View drawerView, float slideOffset) {
                contentCard.setAlpha(1f - slideOffset * 0.12f);
                contentCard.setTranslationX(slideOffset * 12f);
            }
        });
    }

    private void setupBottomSheet() {
        View sheetView = findViewById(R.id.bottom_sheet);
        bottomSheetHeader = findViewById(R.id.bottom_sheet_header);
        bottomStatus = findViewById(R.id.bottom_status);
        clearFab = findViewById(R.id.clear_fab);
        shareOutputFab = findViewById(R.id.share_output_fab);
        if (sheetView == null) {
            return;
        }
        sheetBehavior = BottomSheetBehavior.from(sheetView);
        sheetBehavior.setFitToContents(false);
        sheetBehavior.setHideable(false);
        sheetBehavior.setPeekHeight(
                getResources().getDimensionPixelSize(R.dimen.editor_sheet_peek_height));
        toolbar.post(() -> sheetBehavior.setExpandedOffset(toolbar.getHeight()));

        bottomSheetHeader.setOnClickListener(v -> {
            sheetBehavior.setState(sheetBehavior.getState() == BottomSheetBehavior.STATE_EXPANDED
                    ? BottomSheetBehavior.STATE_COLLAPSED : BottomSheetBehavior.STATE_EXPANDED);
        });
        sheetBehavior.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @Override public void onStateChanged(@NonNull View bottomSheet, int newState) { }
            @Override public void onSlide(@NonNull View bottomSheet, float slideOffset) {
                boolean visible = slideOffset > 0.5f;
                int visibility = visible ? View.VISIBLE : View.GONE;
                clearFab.setVisibility(visibility);
                shareOutputFab.setVisibility(visibility);
            }
        });
        clearFab.setVisibility(View.GONE);
        shareOutputFab.setVisibility(View.GONE);
        clearFab.setOnClickListener(v -> {
            if (bottomSheet != null) {
                bottomSheet.clearOutput();
            }
        });
        shareOutputFab.setOnClickListener(v -> shareOutput());
    }

    private void setupSearchBar() {
        findViewById(R.id.search_close).setOnClickListener(v -> searchBar.setVisibility(View.GONE));
        findViewById(R.id.search_next).setOnClickListener(v -> runSearch(false));
        findViewById(R.id.replace_one).setOnClickListener(v -> runSearch(true));
        searchCase.setOnClickListener(v -> {
            caseSensitive = !caseSensitive;
            searchCase.setSelected(caseSensitive);
            runSearch(false);
        });
        searchRegex.setOnClickListener(v -> {
            regexSearch = !regexSearch;
            searchRegex.setSelected(regexSearch);
            runSearch(false);
        });
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { runSearch(false); }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (codeEditor != null) {
            codeEditor.applyPreferences();
            codeEditor.onLanguagePreferencesChanged();
        }
    }

    @Override
    protected void onUiModeChanged(boolean dark) {
        if (codeEditor != null) {
            codeEditor.applyPreferences();
        }
        if (toolbar != null && toolbar.getNavigationIcon() != null) {
            toolbar.getNavigationIcon()
                    .setTint(ContextCompat.getColor(this, R.color.text_primary));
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
    public void openTreeFile(File file) {
        try {
            openFile(file);
        } catch (IOException e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void closeTreeFile(File file) {
        EditorDocument doc = findTab(file);
        if (doc != null) {
            closeTab(doc);
        }
    }

    @Override
    public void closeTreeDrawer() {
        drawerLayout.closeDrawer(GravityCompat.START);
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
        tabManager.open(new EditorDocument(file));
    }

    private EditorDocument findTab(File file) {
        for (EditorDocument doc : tabManager.getTabs()) {
            if (doc.getFile().equals(file)) {
                return doc;
            }
        }
        return null;
    }

    private void syncTabs() {
        syncingTabs = true;
        try {
            fileTabs.removeAllTabs();
            for (EditorDocument doc : tabManager.getTabs()) {
                TabLayout.Tab tab = fileTabs.newTab().setTag(doc)
                        .setCustomView(R.layout.item_editor_tab);
                View custom = tab.getCustomView();
                if (custom != null) {
                    ((TextView) custom.findViewById(R.id.tab_name)).setText(doc.getName());
                    ImageButton close = custom.findViewById(R.id.tab_close);
                    close.setOnClickListener(v -> closeTab(doc));
                    int iconRes = doc.getName().endsWith(".xml") ? R.drawable.ic_file_xml
                            : doc.getName().endsWith(".java") ? R.drawable.ic_file_java
                            : R.drawable.ic_file_generic;
                    ((android.widget.ImageView) custom.findViewById(R.id.tab_icon))
                            .setImageResource(iconRes);
                }
                fileTabs.addTab(tab, false);
                if (doc == tabManager.getActive()) {
                    tab.select();
                }
            }
            setToolbarTitle(tabManager.getActive() == null ? null : tabManager.getActive().getName());
        } finally {
            syncingTabs = false;
        }
    }

    private void closeTab(EditorDocument doc) {
        if (IdePreferences.isAutoSaveEnabled() && doc.isModified()) {
            if (doc == tabManager.getActive()) {
                saveDocument(doc, codeEditor.getDocumentText());
            } else {
                try {
                    doc.save();
                } catch (IOException ignored) {
                    // Keep the tab open if saving failed.
                    return;
                }
            }
        }
        tabManager.close(doc);
    }

    private void displayDocument(EditorDocument document) {
        codeEditor.openDocument(document.getFile(), document.getContent());
    }

    private void setToolbarTitle(String fileName) {
        ProjectInfo info = IdeApplication.getWorkspace().getInfo();
        String project = info == null ? getString(R.string.app_name) : info.name;
        toolbar.setTitle(fileName == null ? project : fileName + " — " + project);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_editor, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_undo) {
            if (codeEditor.canUndo()) {
                codeEditor.undo();
            }
            return true;
        }
        if (id == R.id.action_redo) {
            if (codeEditor.canRedo()) {
                codeEditor.redo();
            }
            return true;
        }
        if (id == R.id.action_search) {
            searchBar.setVisibility(View.VISIBLE);
            searchInput.requestFocus();
            return true;
        }
        if (id == R.id.action_format) {
            codeEditor.formatCodeAsync();
            Toast.makeText(this, R.string.msg_formatted, Toast.LENGTH_SHORT).show();
            return true;
        }
        if (id == R.id.action_save) {
            saveActive();
            return true;
        }
        if (id == R.id.action_build) {
            startBuild();
            return true;
        }
        if (id == R.id.action_close_others) {
            EditorDocument active = tabManager.getActive();
            for (EditorDocument doc : new ArrayList<>(tabManager.getTabs())) {
                if (doc != active) {
                    closeTab(doc);
                }
            }
            return true;
        }
        if (id == R.id.action_close_all) {
            for (EditorDocument doc : new ArrayList<>(tabManager.getTabs())) {
                closeTab(doc);
            }
            tabManager.closeAll();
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
        if (id == R.id.action_reload_scheme) {
            codeEditor.applyPreferences();
            Toast.makeText(this, R.string.menu_reload_scheme, Toast.LENGTH_SHORT).show();
            return true;
        }
        if (id == R.id.action_preferences) {
            openPreferences();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void saveActive() {
        EditorDocument active = tabManager.getActive();
        if (active == null) {
            return;
        }
        saveDocument(active, codeEditor.getDocumentText());
        Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show();
    }

    private void saveDocument(EditorDocument document, String text) {
        try {
            document.setContent(text);
            document.save();
            updateStatus();
        } catch (IOException e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void runSearch(boolean replace) {
        String query = searchInput.getText().toString();
        EditorDocument active = tabManager.getActive();
        if (active == null || query.isEmpty()) {
            bottomStatus.setText(R.string.msg_swipe_up);
            return;
        }
        String text = codeEditor.getDocumentText();
        List<SearchReplaceController.Match> matches = SearchReplaceController.searchInText(
                text, query, caseSensitive, false, regexSearch, active.getFile());
        if (replace && !matches.isEmpty()) {
            StringBuilder out = new StringBuilder();
            SearchReplaceController.replaceInText(text, query,
                    replaceInput.getText().toString(), caseSensitive, false, regexSearch, out);
            codeEditor.setText(out.toString());
            active.setContent(out.toString());
            updateStatus();
        }
        bottomStatus.setText(matches.isEmpty() ? getString(R.string.search_no_matches)
                : matches.size() == 1 ? getString(R.string.search_one_match)
                : getString(R.string.search_matches_count, matches.size()));
    }

    private void startBuild() {
        saveActive();
        if (bottomSheet != null) {
            bottomSheet.selectTab(BottomSheetFragment.Tab.BUILD);
        }
        progressIndicator.setVisibility(View.VISIBLE);
        bottomStatus.setText(R.string.build_started);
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
                        bottomStatus.setText(line);
                    }

                    @Override
                    public void onFinished(boolean success, BuildLog log) {
                        progressIndicator.setVisibility(View.GONE);
                        buildLog.clear();
                        for (BuildLog.Entry entry : log.getEntries()) {
                            buildLog.append(entry.level, entry.message, entry.file,
                                    entry.line, entry.column);
                        }
                        if (bottomSheet != null) {
                            bottomSheet.setBuildLog(buildLog);
                        }
                        codeEditor.getDiagnosticRegistry().addAll(log,
                                IdeApplication.getWorkspace().getRootDir());
                        bottomStatus.setText(success ? R.string.build_success
                                : R.string.build_failed);
                        updateStatus();
                    }
                });
    }

    private void refreshDiagnostics() {
        if (bottomSheet == null) {
            return;
        }
        List<BuildLog.Entry> entries = new ArrayList<>();
        for (com.androidide.editor.diagnostic.DiagnosticRegistry.Item item
                : codeEditor.getDiagnosticRegistry().getItems()) {
            entries.add(new BuildLog.Entry(item.level, item.message,
                    item.file == null ? null : item.file.getAbsolutePath(),
                    item.line, item.column));
        }
        bottomSheet.setDiagnostics(entries);
        updateStatus();
    }

    private void shareOutput() {
        if (bottomSheet == null) {
            return;
        }
        String text = bottomSheet.getOutputText();
        if (text.trim().isEmpty()) {
            Toast.makeText(this, R.string.msg_output_empty, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(intent, getString(R.string.title_share_output)));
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
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.project_settings)
                .setMessage(details)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private void updateStatus() {
        ProjectInfo info = IdeApplication.getWorkspace().getInfo();
        EditorDocument active = tabManager == null ? null : tabManager.getActive();
        StringBuilder sb = new StringBuilder();
        if (info != null) {
            sb.append(info.getEffectiveApplicationId())
                    .append(" · SDK ").append(info.compileSdk)
                    .append(" · ").append(IdeApplication.getWorkspace().getSelectedVariant());
        }
        if (active != null) {
            sb.append(" · ").append(active.isModified() ? "● " : "").append(active.getName());
            sb.append(" · ").append(getString(R.string.title_line_column,
                    codeEditor.getCursorLine() + 1, codeEditor.getCursorColumn() + 1));
        }
        if (IdePreferences.isDiagnosticsEnabled()) {
            int errors = codeEditor.getDiagnosticRegistry().getErrorCount();
            int warnings = codeEditor.getDiagnosticRegistry().getWarningCount();
            if (errors > 0 || warnings > 0) {
                sb.append(" · ").append(getString(R.string.msg_diagnostics_summary,
                        errors, warnings));
            }
        }
        statusBar.setText(sb.toString());
    }

    @Override
    public void onOpenPreferences() {
        drawerLayout.closeDrawer(GravityCompat.START);
        openPreferences();
    }

    private void openPreferences() {
        startActivity(new Intent(this, PreferencesActivity.class));
    }

    @Override
    public void onCloseProject() {
        drawerLayout.closeDrawer(GravityCompat.START);
        boolean unsaved = false;
        for (EditorDocument doc : tabManager.getTabs()) {
            if (doc.isModified()) {
                unsaved = true;
                break;
            }
        }
        if (unsaved) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.msg_unsaved_changes)
                    .setMessage(R.string.msg_close_project_unsaved)
                    .setPositiveButton(android.R.string.ok, (d, w) -> finish())
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
        } else {
            finish();
        }
    }

    @Override
    public void onTerminalLine(String line) {
        if (bottomSheet != null) {
            bottomSheet.appendTerminal(line);
        }
    }

    @Override
    public void onVariantSelected(String variant) {
        updateStatus();
        Toast.makeText(this, getString(R.string.msg_variant_selected, variant),
                Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        if (fileTreeActionHandler != null) {
            EventBus.getDefault().unregister(fileTreeActionHandler);
        }
        IdeApplication.removePreferencesListener(preferencesListener);
        super.onDestroy();
        codeEditor.release();
    }
}
