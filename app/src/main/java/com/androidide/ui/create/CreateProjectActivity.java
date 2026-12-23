package com.androidide.ui.create;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import com.androidide.R;
import com.androidide.storage.WorkspaceFactory;
import com.androidide.storage.WorkspaceManager;
import com.androidide.templates.ProjectSpec;
import com.androidide.templates.ProjectTemplate;
import com.androidide.templates.TemplateGenerator;
import com.androidide.templates.TemplateRegistry;
import com.androidide.ui.base.BaseActivity;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Form for creating a new Java-first Android project from a starter template. */
public class CreateProjectActivity extends BaseActivity {

    private static final String PACKAGE_PATTERN =
            "^[a-zA-Z_][a-zA-Z0-9_]*(\\.[a-zA-Z_][a-zA-Z0-9_]*)+$";
    private static final String NAME_PATTERN = "^[A-Za-z][A-Za-z0-9_ ]*$";
    private static final int[] SDK_LEVELS = {21, 23, 24, 26, 28, 29, 30, 31, 33, 34, 35};

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private TextInputEditText nameInput;
    private TextInputEditText appIdInput;
    private TextInputEditText packageInput;
    private Spinner minSdkSpinner;
    private RadioGroup templateGroup;
    private TextView templateDescription;
    private TextView locationLabel;
    private MaterialButton createButton;
    private ProgressBar progressBar;
    private boolean appIdEdited = false;
    private boolean packageEdited = false;
    private WorkspaceManager workspace;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_project);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        nameInput = findViewById(R.id.projectNameInput);
        appIdInput = findViewById(R.id.applicationIdInput);
        packageInput = findViewById(R.id.packageNameInput);
        minSdkSpinner = findViewById(R.id.minSdkSpinner);
        templateGroup = findViewById(R.id.templateGroup);
        templateDescription = findViewById(R.id.templateDescription);
        locationLabel = findViewById(R.id.locationLabel);
        createButton = findViewById(R.id.createButton);
        progressBar = findViewById(R.id.progressBar);

        ArrayAdapter<String> sdkAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item);
        for (int sdk : SDK_LEVELS) sdkAdapter.add("API " + sdk + " (Android " + sdkName(sdk) + ")");
        minSdkSpinner.setAdapter(sdkAdapter);
        minSdkSpinner.setSelection(indexOf(26));

        setupTemplates();
        setupAutoFill();

        createButton.setOnClickListener(v -> submit());

        executor.execute(() -> {
            try {
                WorkspaceManager loaded = WorkspaceFactory.open(this);
                mainHandler.post(() -> {
                    workspace = loaded;
                    locationLabel.setText(loaded.getLocation());
                });
            } catch (IOException e) {
                mainHandler.post(() -> locationLabel.setText(
                        getString(R.string.operation_failed, e.getMessage())));
            }
        });
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }

    private void setupTemplates() {
        List<ProjectTemplate> templates = TemplateRegistry.all();
        for (int i = 0; i < templates.size(); i++) {
            ProjectTemplate template = templates.get(i);
            RadioButton button = new RadioButton(this);
            button.setId(View.generateViewId());
            button.setTag(template.getId());
            button.setText(template.getTitle());
            button.setChecked(i == 0);
            templateGroup.addView(button);
        }
        updateTemplateDescription();
        templateGroup.setOnCheckedChangeListener((group, checkedId) -> updateTemplateDescription());
    }

    private void updateTemplateDescription() {
        RadioButton checked = templateGroup.findViewById(templateGroup.getCheckedRadioButtonId());
        if (checked == null || !(checked.getTag() instanceof String)) return;
        templateDescription.setText(TemplateRegistry.get((String) checked.getTag()).getDescription());
    }

    private void setupAutoFill() {
        nameInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(android.text.Editable s) {
                if (!appIdEdited && !packageEdited) {
                    String slug = s.toString().trim().toLowerCase()
                            .replaceAll("[^a-z0-9]+", "");
                    if (slug.isEmpty()) slug = "myapp";
                    if (Character.isDigit(slug.charAt(0))) slug = "app" + slug;
                    appIdInput.setText("com.example." + slug);
                    packageInput.setText("com.example." + slug);
                }
            }
        });
        appIdInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(android.text.Editable s) {
                appIdEdited = s.length() > 0;
            }
        });
        packageInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(android.text.Editable s) {
                packageEdited = s.length() > 0;
            }
        });
    }

    private void submit() {
        String name = text(nameInput).trim();
        String appId = text(appIdInput).trim();
        String pkg = text(packageInput).trim();

        if (!name.matches(NAME_PATTERN)) {
            nameInput.setError(getString(R.string.error_project_name));
            return;
        }
        if (!appId.matches(PACKAGE_PATTERN)) {
            appIdInput.setError(getString(R.string.error_application_id));
            return;
        }
        if (!pkg.matches(PACKAGE_PATTERN)) {
            packageInput.setError(getString(R.string.error_package_name));
            return;
        }
        if (workspace == null) {
            Toast.makeText(this, "Workspace is still loading", Toast.LENGTH_SHORT).show();
            return;
        }
        if (workspace.findProject(name) != null) {
            nameInput.setError(getString(R.string.error_project_exists));
            return;
        }

        RadioButton checked = templateGroup.findViewById(templateGroup.getCheckedRadioButtonId());
        String templateId = checked != null && checked.getTag() instanceof String
                ? (String) checked.getTag() : "basic";
        int minSdk = SDK_LEVELS[minSdkSpinner.getSelectedItemPosition()];
        ProjectSpec spec = new ProjectSpec(name, appId, pkg, minSdk, 35, 35, 1, "1.0");

        createButton.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);
        executor.execute(() -> {
            try {
                TemplateGenerator.create(workspace, spec, templateId);
                mainHandler.post(() -> {
                    Toast.makeText(this, R.string.project_created, Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK);
                    finish();
                });
            } catch (IOException | RuntimeException e) {
                mainHandler.post(() -> {
                    progressBar.setVisibility(View.GONE);
                    createButton.setEnabled(true);
                    Toast.makeText(this,
                            getString(R.string.project_create_failed, e.getMessage()),
                            Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private static String text(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString();
    }

    private static int indexOf(int sdk) {
        for (int i = 0; i < SDK_LEVELS.length; i++) {
            if (SDK_LEVELS[i] == sdk) return i;
        }
        return 0;
    }

    private static String sdkName(int sdk) {
        switch (sdk) {
            case 21: return "5.0";
            case 23: return "6.0";
            case 24: return "7.0";
            case 26: return "8.0";
            case 28: return "9";
            case 29: return "10";
            case 30: return "11";
            case 31: return "12";
            case 33: return "13";
            case 34: return "14";
            case 35: return "15";
            default: return String.valueOf(sdk);
        }
    }
}
