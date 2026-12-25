package com.androidide.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.androidide.R;
import com.androidide.ui.adapters.BuildLogAdapter;
import com.androidide.util.BuildLog;

import java.util.ArrayList;
import java.util.List;

/** Bottom panel hosting build output, diagnostics, app log, and terminal output. */
public final class BottomSheetFragment extends Fragment {

    public enum Tab {
        BUILD, DIAGNOSTICS, APP_LOG, TERMINAL
    }

    private final BuildLogAdapter adapter = new BuildLogAdapter();
    private final BuildLog buildLog = new BuildLog();
    private final StringBuilder terminalOutput = new StringBuilder();
    private final List<BuildLog.Entry> diagnostics = new ArrayList<>();
    private Tab currentTab = Tab.BUILD;
    private TextView emptyView;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_bottom_sheet, container, false);
        RecyclerView list = view.findViewById(R.id.bottom_list);
        emptyView = view.findViewById(R.id.bottom_empty);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);

        view.findViewById(R.id.tab_build).setOnClickListener(v -> selectTab(Tab.BUILD));
        view.findViewById(R.id.tab_diagnostics).setOnClickListener(v -> selectTab(Tab.DIAGNOSTICS));
        view.findViewById(R.id.tab_app_log).setOnClickListener(v -> selectTab(Tab.APP_LOG));
        view.findViewById(R.id.tab_terminal).setOnClickListener(v -> selectTab(Tab.TERMINAL));
        selectTab(currentTab);
        return view;
    }

    public void selectTab(Tab tab) {
        currentTab = tab;
        View view = getView();
        if (view == null) {
            return;
        }
        int[] ids = {R.id.tab_build, R.id.tab_diagnostics, R.id.tab_app_log, R.id.tab_terminal};
        for (int id : ids) {
            view.findViewById(id).setSelected(id == tabId(tab));
        }
        refresh();
    }

    public Tab getCurrentTab() {
        return currentTab;
    }

    private static int tabId(Tab tab) {
        switch (tab) {
            case DIAGNOSTICS: return R.id.tab_diagnostics;
            case APP_LOG: return R.id.tab_app_log;
            case TERMINAL: return R.id.tab_terminal;
            default: return R.id.tab_build;
        }
    }

    public void setBuildLog(BuildLog log) {
        buildLog.clear();
        for (BuildLog.Entry entry : log.getEntries()) {
            buildLog.append(entry.level, entry.message, entry.file, entry.line, entry.column);
        }
        if (currentTab == Tab.BUILD) {
            refresh();
        }
    }

    public void setDiagnostics(List<BuildLog.Entry> entries) {
        diagnostics.clear();
        diagnostics.addAll(entries);
        if (currentTab == Tab.DIAGNOSTICS) {
            refresh();
        }
    }

    public void appendTerminal(String line) {
        terminalOutput.append(line).append('\n');
        if (currentTab == Tab.TERMINAL) {
            refresh();
        }
    }

    public BuildLog getBuildLog() {
        return buildLog;
    }

    /** Clears the output of the currently visible tab. */
    public void clearOutput() {
        switch (currentTab) {
            case BUILD:
                buildLog.clear();
                break;
            case DIAGNOSTICS:
                diagnostics.clear();
                break;
            case TERMINAL:
                terminalOutput.setLength(0);
                break;
            case APP_LOG:
            default:
                break;
        }
        refresh();
    }

    /** Returns the currently visible output as shareable text. */
    public String getOutputText() {
        StringBuilder out = new StringBuilder();
        List<BuildLog.Entry> entries = visibleEntries();
        for (BuildLog.Entry entry : entries) {
            out.append(entry.message).append('\n');
        }
        return out.toString();
    }

    private List<BuildLog.Entry> visibleEntries() {
        switch (currentTab) {
            case BUILD:
                return buildLog.getEntries();
            case DIAGNOSTICS:
                return diagnostics;
            case TERMINAL: {
                BuildLog log = new BuildLog();
                for (String line : terminalOutput.toString().split("\\R")) {
                    if (!line.isEmpty()) {
                        log.info(line);
                    }
                }
                return log.getEntries();
            }
            case APP_LOG:
            default:
                return new ArrayList<>();
        }
    }

    private void refresh() {
        List<BuildLog.Entry> entries = visibleEntries();
        adapter.setEntries(entries);
        updateEmpty(entries.isEmpty());
    }

    private void updateEmpty(boolean empty) {
        if (emptyView != null) {
            emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        }
    }
}
