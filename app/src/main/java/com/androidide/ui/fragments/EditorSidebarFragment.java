package com.androidide.ui.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.androidide.R;
import com.androidide.core.IdeApplication;
import com.androidide.ui.activities.PreferencesActivity;
import com.androidide.util.TaskRunner;
import com.google.android.material.navigationrail.NavigationRailView;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * Reference-style editor drawer sidebar: a NavigationRail with File tree, Build variants, Terminal,
 * Preferences and Close project destinations.
 */
public final class EditorSidebarFragment extends Fragment {

    public interface Host {
        void onOpenPreferences();
        void onCloseProject();
        void onTerminalLine(String line);
        void onVariantSelected(String variant);
    }

    private NavigationRailView navigation;
    private TextView title;
    private View searchRow;
    private EditText filterInput;
    private ImageButton filterClear;
    private ProjectExplorerFragment explorer;
    private View variantsPanel;
    private ListView variantsList;
    private TextView variantsEmpty;
    private View terminalPanel;
    private TextView terminalTitle;
    private TextView terminalOutput;
    private EditText terminalInput;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_editor_sidebar, container, false);
        navigation = requireActivity().findViewById(R.id.sidebar_navigation);
        title = requireActivity().findViewById(R.id.sidebar_title);

        searchRow = view.findViewById(R.id.sidebar_search_row);
        filterInput = view.findViewById(R.id.sidebar_filter);
        filterClear = view.findViewById(R.id.sidebar_filter_clear);
        variantsPanel = view.findViewById(R.id.variants_panel);
        variantsList = view.findViewById(R.id.variants_list);
        variantsEmpty = view.findViewById(R.id.variants_empty);
        terminalPanel = view.findViewById(R.id.terminal_panel);
        terminalTitle = view.findViewById(R.id.terminal_title);
        terminalOutput = view.findViewById(R.id.terminal_output);
        terminalInput = view.findViewById(R.id.terminal_input);

        explorer = (ProjectExplorerFragment) getChildFragmentManager()
                .findFragmentById(R.id.explorer_fragment);

        filterInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                if (explorer != null) {
                    explorer.filter(s.toString());
                }
                filterClear.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
            }
        });
        filterClear.setOnClickListener(v -> filterInput.setText(""));

        view.findViewById(R.id.terminal_send).setOnClickListener(v -> runCommand());
        terminalInput.setOnEditorActionListener((v, actionId, event) -> {
            boolean enter = event != null && event.getAction() == android.view.KeyEvent.ACTION_DOWN
                    && event.getKeyCode() == android.view.KeyEvent.KEYCODE_ENTER;
            if (enter || actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEND) {
                runCommand();
                return true;
            }
            return false;
        });

        if (navigation != null) {
            navigation.setOnItemSelectedListener(item -> {
                int id = item.getItemId();
                if (id == R.id.sidebar_preferences) {
                    Host host = host();
                    if (host != null) {
                        host.onOpenPreferences();
                    } else {
                        startActivity(new Intent(requireContext(), PreferencesActivity.class));
                    }
                    return false;
                }
                if (id == R.id.sidebar_close_project) {
                    Host host = host();
                    if (host != null) {
                        host.onCloseProject();
                    } else {
                        requireActivity().finish();
                    }
                    return false;
                }
                if (id == R.id.sidebar_file_tree) {
                    showPane(0, R.string.msg_file_tree);
                } else if (id == R.id.sidebar_build_variants) {
                    showPane(1, R.string.title_build_variants);
                    loadVariants();
                } else if (id == R.id.sidebar_terminal) {
                    showPane(2, R.string.title_terminal);
                }
                return true;
            });
            navigation.setSelectedItemId(R.id.sidebar_file_tree);
        }
        updateTerminalTitle();
        return view;
    }

    private void showPane(int index, int titleRes) {
        searchRow.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        if (explorer != null && explorer.getView() != null) {
            explorer.getView().setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        }
        variantsPanel.setVisibility(index == 1 ? View.VISIBLE : View.GONE);
        terminalPanel.setVisibility(index == 2 ? View.VISIBLE : View.GONE);
        if (title != null) {
            title.setText(titleRes);
        }
    }

    private void loadVariants() {
        List<String> variants = new ArrayList<>(IdeApplication.getWorkspace().getVariants());
        String selected = IdeApplication.getWorkspace().getSelectedVariant();
        variantsList.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_list_item_single_choice, variants));
        variantsList.setItemChecked(Math.max(0, variants.indexOf(selected)), true);
        variantsEmpty.setVisibility(variants.isEmpty() ? View.VISIBLE : View.GONE);
        variantsList.setOnItemClickListener((parent, view, position, id) -> {
            String variant = variants.get(position);
            IdeApplication.getWorkspace().setSelectedVariant(variant);
            Host host = host();
            if (host != null) {
                host.onVariantSelected(variant);
            }
        });
    }

    private void updateTerminalTitle() {
        File root = IdeApplication.getWorkspace().getRootDir();
        terminalTitle.setText(getString(R.string.msg_terminal_cwd,
                root == null ? "" : root.getAbsolutePath()));
    }

    private void runCommand() {
        String command = terminalInput.getText().toString().trim();
        if (command.isEmpty()) {
            return;
        }
        terminalInput.setText("");
        appendTerminal("$ " + command);
        File cwd = IdeApplication.getWorkspace().getRootDir();
        TaskRunner.run(() -> executeShell(command, cwd), new TaskRunner.ResultCallback<String>() {
            @Override
            public void onSuccess(String output) {
                appendTerminal(output);
            }

            @Override
            public void onError(Throwable error) {
                appendTerminal(error.getMessage() == null ? error.toString() : error.getMessage());
            }
        });
    }

    private static String executeShell(String command, File cwd) {
        StringBuilder out = new StringBuilder();
        try {
            String shell = com.androidide.core.IdePreferences.isUseSystemShell()
                    ? "/system/bin/sh" : "/system/bin/mksh";
            Process process = new ProcessBuilder(shell, "-c", command)
                    .directory(cwd != null && cwd.isDirectory() ? cwd : null)
                    .redirectErrorStream(true)
                    .start();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    out.append(line).append('\n');
                }
            }
            process.waitFor();
        } catch (Exception e) {
            out.append(e.getMessage() == null ? e.toString() : e.getMessage()).append('\n');
        }
        return out.toString();
    }

    private void appendTerminal(String text) {
        if (terminalOutput != null) {
            terminalOutput.append(text);
            ((android.widget.ScrollView) terminalOutput.getParent()).fullScroll(View.FOCUS_DOWN);
        }
        Host host = host();
        if (host != null && text != null) {
            for (String line : text.split("\\R")) {
                if (!line.isEmpty()) {
                    host.onTerminalLine(line);
                }
            }
        }
    }

    @Nullable
    private Host host() {
        return getActivity() instanceof Host ? (Host) getActivity() : null;
    }
}
