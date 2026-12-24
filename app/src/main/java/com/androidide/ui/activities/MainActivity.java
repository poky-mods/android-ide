package com.androidide.ui.activities;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.androidide.R;
import com.androidide.core.IdePreferences;
import com.androidide.project.ProjectScanner;
import com.androidide.project.ProjectTemplateGenerator;
import com.androidide.ui.adapters.ProjectListAdapter;
import com.androidide.util.TaskRunner;

import org.eclipse.jgit.api.Git;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Welcome / project launcher screen modeled after the reference MainActivity. */
public final class MainActivity extends AppCompatActivity {

    private ProjectListAdapter adapter;
    private ActivityResultLauncher<Uri> openFolderLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!IdePreferences.isSetupComplete()) {
            startActivity(new Intent(this, OnboardingActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);
        Toolbar toolbar = findViewById(R.id.main_toolbar);
        setSupportActionBar(toolbar);

        RecyclerView list = findViewById(R.id.recent_projects);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ProjectListAdapter(this::openProject);
        list.setAdapter(adapter);
        refreshProjects();

        findViewById(R.id.button_new_project).setOnClickListener(v -> showNewProjectDialog());
        findViewById(R.id.button_open_project).setOnClickListener(v -> openFolderLauncher.launch(null));
        findViewById(R.id.button_clone_project).setOnClickListener(v -> showCloneDialog());

        openFolderLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocumentTree(), uri -> {
                    if (uri != null) {
                        File dir = fromTreeUri(uri);
                        if (dir != null) {
                            openProject(dir);
                        }
                    }
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshProjects();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.menu_sdk_manager) {
            startActivity(new Intent(this, SdkManagerActivity.class));
            return true;
        }
        if (id == R.id.menu_preferences) {
            startActivity(new Intent(this, PreferencesActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void refreshProjects() {
        List<File> projects = new ArrayList<>();
        for (String path : IdePreferences.getRecentProjects()) {
            File dir = new File(path);
            if (dir.isDirectory()) {
                projects.add(dir);
            }
        }
        adapter.setProjects(projects);
    }

    private void openProject(File dir) {
        if (!ProjectScanner.isAndroidProject(dir)) {
            Toast.makeText(this, R.string.error_not_android_project, Toast.LENGTH_LONG).show();
            return;
        }
        IdePreferences.addRecentProject(dir.getAbsolutePath());
        Intent intent = new Intent(this, EditorActivity.class);
        intent.putExtra(EditorActivity.EXTRA_PROJECT_DIR, dir.getAbsolutePath());
        startActivity(intent);
    }

    private void showNewProjectDialog() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        form.setPadding(pad, pad / 2, pad, pad / 2);

        EditText nameInput = new EditText(this);
        nameInput.setHint(R.string.hint_project_name);
        nameInput.setInputType(InputType.TYPE_CLASS_TEXT);
        EditText packageInput = new EditText(this);
        packageInput.setHint(R.string.hint_package_name);
        packageInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        form.addView(nameInput);
        form.addView(packageInput);

        new AlertDialog.Builder(this)
                .setTitle(R.string.new_project)
                .setView(form)
                .setPositiveButton(R.string.action_create, (dialog, which) -> {
                    String name = nameInput.getText().toString().trim();
                    String pkg = packageInput.getText().toString().trim();
                    if (pkg.isEmpty()) {
                        pkg = ProjectTemplateGenerator.suggestPackage(name);
                    }
                    try {
                        File created = ProjectTemplateGenerator.createProject(
                                com.androidide.core.Environment.getProjectsDir(), name, pkg,
                                26, IdePreferences.getDefaultSdk());
                        openProject(created);
                    } catch (Exception e) {
                        Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showCloneDialog() {
        EditText urlInput = new EditText(this);
        urlInput.setHint(R.string.hint_git_url);
        urlInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        new AlertDialog.Builder(this)
                .setTitle(R.string.clone_project)
                .setView(urlInput)
                .setPositiveButton(R.string.action_clone, (dialog, which) -> {
                    String url = urlInput.getText().toString().trim();
                    if (url.isEmpty()) {
                        return;
                    }
                    Toast.makeText(this, R.string.cloning, Toast.LENGTH_SHORT).show();
                    TaskRunner.run(() -> {
                        File dir = new File(com.androidide.core.Environment.getProjectsDir(),
                                repoNameFromUrl(url));
                        if (dir.exists()) {
                            throw new IllegalStateException("Directory already exists: " + dir.getName());
                        }
                        try (Git git = Git.cloneRepository().setURI(url)
                                .setDirectory(dir).call()) {
                            return dir;
                        }
                    }, new TaskRunner.ResultCallback<File>() {
                        @Override
                        public void onSuccess(File dir) {
                            IdePreferences.addRecentProject(dir.getAbsolutePath());
                            openProject(dir);
                        }

                        @Override
                        public void onError(Throwable error) {
                            Toast.makeText(MainActivity.this, error.getMessage(),
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static String repoNameFromUrl(String url) {
        String clean = url.replaceAll("/+$", "");
        int slash = clean.lastIndexOf('/');
        String name = slash >= 0 ? clean.substring(slash + 1) : clean;
        name = name.replaceAll("\\.git$", "").replaceAll("[^A-Za-z0-9_.-]", "_");
        return name.isEmpty() ? "cloned_project" : name;
    }

    private File fromTreeUri(Uri uri) {
        try {
            String path = uri.getPath();
            if (path != null) {
                int index = path.indexOf("/document/primary:");
                if (index >= 0) {
                    return new File("/storage/emulated/0",
                            path.substring(index + "/document/primary:".length()));
                }
                int raw = path.indexOf("/tree/primary:");
                if (raw >= 0) {
                    return new File("/storage/emulated/0",
                            path.substring(raw + "/tree/primary:".length()));
                }
                if (path.startsWith("/")) {
                    return new File(path);
                }
            }
        } catch (Exception ignored) {
            // Fall back to SAF document file resolution below.
        }
        androidx.documentfile.provider.DocumentFile doc =
                androidx.documentfile.provider.DocumentFile.fromTreeUri(this, uri);
        return doc == null ? null : new File(doc.getName() == null ? "" : doc.getName());
    }
}
