package com.androidide.ui.workspace;

import android.app.Activity;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import com.androidide.IdeApplication;
import com.androidide.R;
import com.androidide.core.IdePreferences;
import com.androidide.core.ProjectInfo;
import com.androidide.storage.FileSystemWorkspace;
import com.androidide.storage.ProjectScanner;
import com.androidide.storage.SafFile;
import com.androidide.storage.StoragePermissions;
import com.androidide.storage.VirtualFile;
import com.androidide.storage.WorkspaceFactory;
import com.androidide.storage.WorkspaceManager;
import com.androidide.ui.base.BaseActivity;
import com.androidide.ui.create.CreateProjectActivity;
import com.androidide.ui.editor.EditorActivity;
import com.androidide.ui.settings.SettingsActivity;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Launch screen of Android-Ide. Lists projects in the active workspace and provides
 * project creation, import, management, and workspace switching.
 */
public class WorkspaceActivity extends BaseActivity implements ProjectAdapter.Listener {

    public static final String EXTRA_PROJECT_NAME = "extra_project_name";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private RecyclerView recyclerView;
    private View emptyState;
    private ProgressBar loadingIndicator;
    private TextView locationLabel;
    private TextView countLabel;
    private ProjectAdapter adapter;
    private WorkspaceManager workspace;
    private boolean permissionPromptShown = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_workspace);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> showWorkspaceChooser());

        recyclerView = findViewById(R.id.projectRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ProjectAdapter(this);
        recyclerView.setAdapter(adapter);

        emptyState = findViewById(R.id.emptyState);
        loadingIndicator = findViewById(R.id.loadingIndicator);
        locationLabel = findViewById(R.id.workspaceLocationLabel);
        countLabel = findViewById(R.id.projectCountLabel);

        findViewById(R.id.changeWorkspaceButton).setOnClickListener(v -> showWorkspaceChooser());
        findViewById(R.id.createProjectFab).setOnClickListener(v ->
                startActivity(new Intent(this, CreateProjectActivity.class)));

        loadWorkspace();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (workspace != null) {
            loadWorkspace();
        }
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }

    private void loadWorkspace() {
        loadingIndicator.setVisibility(View.VISIBLE);
        emptyState.setVisibility(View.GONE);
        executor.execute(() -> {
            WorkspaceManager loaded;
            List<ProjectInfo> projects;
            try {
                loaded = WorkspaceFactory.open(this);
                projects = loaded.listProjects();
            } catch (IOException e) {
                loaded = null;
                projects = Collections.emptyList();
                String message = e.getMessage();
                mainHandler.post(() -> {
                    loadingIndicator.setVisibility(View.GONE);
                    Toast.makeText(this, getString(R.string.operation_failed, message),
                            Toast.LENGTH_LONG).show();
                    showWorkspaceChooser();
                });
                return;
            }
            final WorkspaceManager resultWorkspace = loaded;
            final List<ProjectInfo> resultProjects = projects;
            mainHandler.post(() -> {
                workspace = resultWorkspace;
                loadingIndicator.setVisibility(View.GONE);
                if (workspace != null) {
                    locationLabel.setText(getString(R.string.workspace_path_label,
                            workspace.getLocation()));
                    countLabel.setText(getString(R.string.workspace_subtitle) + " · "
                            + resultProjects.size() + " project"
                            + (resultProjects.size() == 1 ? "" : "s"));
                }
                adapter.submit(resultProjects);
                emptyState.setVisibility(resultProjects.isEmpty() ? View.VISIBLE : View.GONE);
                maybePromptForStorageAccess();
            });
        });
    }

    private void maybePromptForStorageAccess() {
        IdePreferences prefs = IdeApplication.getPreferences();
        if (permissionPromptShown || workspace == null || workspace.isSaf()
                || !IdePreferences.DEFAULT_WORKSPACE.equals(prefs.getCustomDiskPath())
                || StoragePermissions.canAccessDefaultWorkspace(this)) {
            return;
        }
        permissionPromptShown = true;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.storage_permission_title)
                .setMessage(R.string.storage_permission_message)
                .setPositiveButton(R.string.storage_permission_grant, (d, w) ->
                        StoragePermissions.requestDefaultWorkspaceAccess(this))
                .setNeutralButton(R.string.storage_permission_saf, (d, w) ->
                        StoragePermissions.openSafFolderPicker(this,
                                StoragePermissions.REQUEST_SAF_WORKSPACE))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.menu_refresh) {
            loadWorkspace();
            return true;
        }
        if (id == R.id.menu_import) {
            StoragePermissions.openSafFolderPicker(this, StoragePermissions.REQUEST_SAF_IMPORT);
            return true;
        }
        if (id == R.id.menu_default_workspace) {
            selectDefaultWorkspace();
            return true;
        }
        if (id == R.id.menu_saf_workspace) {
            StoragePermissions.openSafFolderPicker(this, StoragePermissions.REQUEST_SAF_WORKSPACE);
            return true;
        }
        if (id == R.id.menu_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showWorkspaceChooser() {
        String[] options = {
                getString(R.string.action_default_workspace),
                getString(R.string.action_saf_workspace),
                "Choose custom folder path"
        };
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.action_switch_workspace)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) selectDefaultWorkspace();
                    else if (which == 1) StoragePermissions.openSafFolderPicker(
                            this, StoragePermissions.REQUEST_SAF_WORKSPACE);
                    else promptCustomDiskPath();
                })
                .show();
    }

    private void selectDefaultWorkspace() {
        IdePreferences prefs = IdeApplication.getPreferences();
        prefs.setCustomDiskPath(IdePreferences.DEFAULT_WORKSPACE);
        if (!StoragePermissions.canAccessDefaultWorkspace(this)) {
            StoragePermissions.requestDefaultWorkspaceAccess(this);
        }
        loadWorkspace();
    }

    private void promptCustomDiskPath() {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("/storage/emulated/0/MyProjects");
        input.setText(IdeApplication.getPreferences().getCustomDiskPath());
        new MaterialAlertDialogBuilder(this)
                .setTitle("Custom workspace folder")
                .setMessage("Enter an accessible directory path on device storage.")
                .setView(input)
                .setPositiveButton(R.string.ok, (d, w) -> {
                    String path = input.getText().toString().trim();
                    if (path.isEmpty()) return;
                    executor.execute(() -> {
                        try {
                            new FileSystemWorkspace(path);
                            IdeApplication.getPreferences().setCustomDiskPath(path);
                            mainHandler.post(this::loadWorkspace);
                        } catch (IOException e) {
                            mainHandler.post(() -> Toast.makeText(this,
                                    getString(R.string.operation_failed, e.getMessage()),
                                    Toast.LENGTH_LONG).show());
                        }
                    });
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == StoragePermissions.REQUEST_SAF_WORKSPACE) {
            if (StoragePermissions.persistSafPermission(this, uri)) {
                IdeApplication.getPreferences().setWorkspaceModeSaf(uri);
                loadWorkspace();
            } else {
                Toast.makeText(this, "Could not persist folder permission", Toast.LENGTH_LONG).show();
            }
        } else if (requestCode == StoragePermissions.REQUEST_SAF_IMPORT) {
            StoragePermissions.persistSafPermission(this, uri);
            importFromSaf(uri);
        }
    }

    private void importFromSaf(Uri uri) {
        executor.execute(() -> {
            try {
                SafFile source = SafFile.fromTreeUri(this, uri);
                if (!ProjectScanner.isAndroidProject(source)) {
                    throw new IOException("Selected folder is not an Android project");
                }
                if (workspace == null) workspace = WorkspaceFactory.open(this);
                String name = source.getName();
                String candidate = name;
                int suffix = 2;
                while (workspace.findProject(candidate) != null) {
                    candidate = name + "_" + suffix++;
                }
                workspace.importProject(source, candidate);
                mainHandler.post(() -> {
                    Toast.makeText(this, R.string.import_success, Toast.LENGTH_SHORT).show();
                    loadWorkspace();
                });
            } catch (IOException e) {
                mainHandler.post(() -> Toast.makeText(this,
                        getString(R.string.import_failed, e.getMessage()),
                        Toast.LENGTH_LONG).show());
            }
        });
    }

    @Override
    public void onOpen(ProjectInfo project) {
        IdeApplication.getPreferences().addRecentProject(project.getName());
        Intent intent = new Intent(this, EditorActivity.class);
        intent.putExtra(EXTRA_PROJECT_NAME, project.getName());
        startActivity(intent);
    }

    @Override
    public void onMenu(ProjectInfo project, View anchor) {
        android.widget.PopupMenu popup = new android.widget.PopupMenu(this, anchor);
        popup.inflate(R.menu.menu_project);
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.menu_project_open) {
                onOpen(project);
                return true;
            }
            if (id == R.id.menu_project_settings) {
                Intent intent = new Intent(this,
                        com.androidide.ui.settings.ProjectSettingsActivity.class);
                intent.putExtra(EXTRA_PROJECT_NAME, project.getName());
                startActivity(intent);
                return true;
            }
            if (id == R.id.menu_project_rename) {
                promptRename(project);
                return true;
            }
            if (id == R.id.menu_project_delete) {
                promptDelete(project);
                return true;
            }
            return false;
        });
        popup.show();
    }

    private void promptRename(ProjectInfo project) {
        EditText input = new EditText(this);
        input.setText(project.getName());
        input.setSingleLine(true);
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.rename_project_title)
                .setView(input)
                .setPositiveButton(R.string.rename, (d, w) -> {
                    String newName = input.getText().toString().trim();
                    if (newName.isEmpty() || newName.contains("/")) {
                        Toast.makeText(this, R.string.error_invalid_name, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (workspace.findProject(newName) != null) {
                        Toast.makeText(this, R.string.error_already_exists, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    executor.execute(() -> {
                        try {
                            workspace.renameProject(project.getName(), newName);
                            mainHandler.post(() -> {
                                Toast.makeText(this, R.string.project_renamed,
                                        Toast.LENGTH_SHORT).show();
                                loadWorkspace();
                            });
                        } catch (IOException e) {
                            mainHandler.post(() -> Toast.makeText(this,
                                    getString(R.string.operation_failed, e.getMessage()),
                                    Toast.LENGTH_LONG).show());
                        }
                    });
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void promptDelete(ProjectInfo project) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_project_title)
                .setMessage(getString(R.string.delete_project_message, project.getName()))
                .setPositiveButton(R.string.delete, (d, w) -> executor.execute(() -> {
                    try {
                        workspace.deleteProject(project.getName());
                        mainHandler.post(() -> {
                            Toast.makeText(this, R.string.project_deleted,
                                    Toast.LENGTH_SHORT).show();
                            loadWorkspace();
                        });
                    } catch (IOException e) {
                        mainHandler.post(() -> Toast.makeText(this,
                                getString(R.string.operation_failed, e.getMessage()),
                                Toast.LENGTH_LONG).show());
                    }
                }))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == StoragePermissions.REQUEST_LEGACY_STORAGE) {
            loadWorkspace();
        }
    }
}
