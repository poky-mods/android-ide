package com.androidide.ui.preferences;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.preference.PreferenceDialogFragmentCompat;

import com.androidide.R;
import com.google.android.material.slider.Slider;

/** Material slider dialog for {@link TextSizePreference}. */
public final class TextSizePreferenceDialogFragment extends PreferenceDialogFragmentCompat {

    private static final String TAG = "androidx.preference.PreferenceDialogFragmentCompat";

    private Slider slider;
    private TextView valueLabel;
    private float pendingSize = TextSizePreference.DEFAULT_SIZE;

    public static TextSizePreferenceDialogFragment newInstance(String key) {
        TextSizePreferenceDialogFragment fragment = new TextSizePreferenceDialogFragment();
        Bundle args = new Bundle(1);
        args.putString(ARG_KEY, key);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    protected void onBindDialogView(View view) {
        super.onBindDialogView(view);
        TextSizePreference preference = (TextSizePreference) getPreference();
        pendingSize = preference.getSize();
        slider = view.findViewById(R.id.slider);
        valueLabel = view.findViewById(R.id.text_size_value);
        slider.setValue(pendingSize);
        slider.setLabelFormatter(value -> String.valueOf((int) value));
        slider.addOnChangeListener((s, value, fromUser) -> {
            if (fromUser) {
                pendingSize = value;
                valueLabel.setText(TextSizePreference.format(value));
            }
        });
        valueLabel.setText(TextSizePreference.format(pendingSize));
    }

    @Override
    public void onPrepareDialogBuilder(AlertDialog.Builder builder) {
        super.onPrepareDialogBuilder(builder);
        builder.setNeutralButton(R.string.reset, (dialog, which) -> {
            pendingSize = TextSizePreference.DEFAULT_SIZE;
            if (slider != null) {
                slider.setValue(pendingSize);
            }
            if (valueLabel != null) {
                valueLabel.setText(TextSizePreference.format(pendingSize));
            }
        });
    }

    @Override
    public void onDialogClosed(boolean positiveResult) {
        if (positiveResult) {
            ((TextSizePreference) getPreference()).applySize(pendingSize, true);
        }
        slider = null;
        valueLabel = null;
    }

    public static String getDialogTag() {
        return TAG;
    }
}
