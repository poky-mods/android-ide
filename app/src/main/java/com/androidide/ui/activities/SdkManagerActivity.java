package com.androidide.ui.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.skydoves.progressview.ProgressView;

import com.androidide.R;
import com.androidide.core.IdePreferences;
import com.androidide.core.SdkManager;
import com.androidide.util.TaskRunner;

import java.util.ArrayList;
import java.util.List;

/** View, download, and remove Android platform android.jar files. */
public final class SdkManagerActivity extends BaseIdeActivity {

    private ListView platformList;
    private ProgressView progressView;
    private TextView statusText;
    private ArrayAdapter<String> adapter;
    private final List<Integer> apis = new ArrayList<>();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sdk_manager);
        Toolbar toolbar = findViewById(R.id.sdk_toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        toolbar.setNavigationOnClickListener(v -> finish());

        platformList = findViewById(R.id.platform_list);
        progressView = findViewById(R.id.sdk_progress);
        statusText = findViewById(R.id.sdk_status);
        adapter = new ArrayAdapter<>(this, R.layout.item_platform, R.id.text1, new ArrayList<>());
        platformList.setAdapter(adapter);
        refresh();

        platformList.setOnItemClickListener((parent, view, position, id) -> {
            int api = apis.get(position);
            if (SdkManager.isPlatformInstalled(api)) {
                confirmDelete(api);
            } else {
                download(api);
            }
        });
    }

    private void refresh() {
        apis.clear();
        List<String> labels = new ArrayList<>();
        for (int api : SdkManager.getAvailablePlatforms()) {
            apis.add(api);
            boolean installed = SdkManager.isPlatformInstalled(api);
            String marker = installed ? "✓ " : "↓ ";
            String defaultTag = api == IdePreferences.getDefaultSdk() ? " (default)" : "";
            labels.add(marker + "Android API " + api + defaultTag);
        }
        adapter.clear();
        adapter.addAll(labels);
        adapter.notifyDataSetChanged();
        statusText.setText(getString(R.string.sdk_installed_count,
                SdkManager.getInstalledPlatforms().size()));
    }

    private void download(int api) {
        progressView.setVisibility(View.VISIBLE);
        progressView.setProgress(0f);
        progressView.setLabelText("0%");
        statusText.setText(getString(R.string.sdk_downloading, api));
        TaskRunner.run(() -> {
            SdkManager.ensurePlatform(api, new SdkManager.ProgressListener() {
                @Override
                public void onProgress(String message, int percent) {
                    TaskRunner.onMain(() -> {
                        statusText.setText(message);
                        float value = Math.max(0f, Math.min(100f, percent));
                        progressView.setProgress(value);
                        progressView.setLabelText(String.format(java.util.Locale.US,
                                "%.0f%%", value));
                    });
                }

                @Override
                public void onDownloadProgress(long downloadedBytes, long totalBytes) {
                    if (totalBytes > 0) {
                        TaskRunner.onMain(() -> {
                            float value = Math.max(0f, Math.min(100f,
                                    downloadedBytes * 80f / totalBytes));
                            statusText.setText(getString(
                                    R.string.sdk_download_progress,
                                    downloadedBytes / 1048576.0,
                                    totalBytes / 1048576.0));
                            progressView.setProgress(value);
                            progressView.setLabelText(String.format(java.util.Locale.US,
                                    "%.0f%%", value));
                        });
                    }
                }
            });
            return api;
        }, new TaskRunner.ResultCallback<Integer>() {
            @Override
            public void onSuccess(Integer result) {
                progressView.setVisibility(View.GONE);
                Toast.makeText(SdkManagerActivity.this,
                        getString(R.string.sdk_ready, result), Toast.LENGTH_SHORT).show();
                refresh();
            }

            @Override
            public void onError(Throwable error) {
                progressView.setVisibility(View.GONE);
                Toast.makeText(SdkManagerActivity.this, error.getMessage(),
                        Toast.LENGTH_LONG).show();
                refresh();
            }
        });
    }

    private void confirmDelete(int api) {
        if (api == IdePreferences.getDefaultSdk()) {
            Toast.makeText(this, R.string.sdk_default_locked, Toast.LENGTH_SHORT).show();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.sdk_remove_title)
                .setMessage(getString(R.string.sdk_remove_body, api))
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    try {
                        SdkManager.deletePlatform(api);
                    } catch (IllegalStateException e) {
                        Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                    refresh();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
