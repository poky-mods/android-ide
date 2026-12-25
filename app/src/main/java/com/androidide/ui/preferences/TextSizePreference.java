package com.androidide.ui.preferences;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import androidx.preference.DialogPreference;

import com.androidide.R;
import com.androidide.core.IdePreferences;
import com.google.android.material.slider.Slider;

/** Dialog preference with a Material slider for the editor's floating-point font size. */
public final class TextSizePreference extends DialogPreference {

    private static final float DEFAULT_SIZE = 14f;

    private float size = DEFAULT_SIZE;
    private Slider slider;
    private TextView valueLabel;

    public TextSizePreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public TextSizePreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected Object onGetDefaultValue(TypedArray a, int index) {
        return a.getFloat(index, DEFAULT_SIZE);
    }

    @Override
    protected void onSetInitialValue(@Nullable Object defaultValue) {
        float initial = defaultValue instanceof Float ? (Float) defaultValue : DEFAULT_SIZE;
        size = getPersistedFloat(initial);
        setSummary(format(size));
    }

    @Override
    protected View onCreateDialogView(Context context) {
        View root = View.inflate(context, R.layout.layout_text_size_slider, null);
        slider = root.findViewById(R.id.slider);
        valueLabel = root.findViewById(R.id.text_size_value);
        slider.setValue(size);
        slider.setLabelFormatter(value -> String.valueOf((int) value));
        slider.addOnChangeListener((s, value, fromUser) -> {
            if (fromUser) {
                size = value;
                valueLabel.setText(format(size));
            }
        });
        valueLabel.setText(format(size));
        return root;
    }

    @Override
    protected void onPrepareDialogBuilder(AlertDialog.Builder builder) {
        super.onPrepareDialogBuilder(builder);
        builder.setNeutralButton(R.string.reset, (dialog, which) -> {
            size = DEFAULT_SIZE;
            if (slider != null) {
                slider.setValue(size);
            }
            if (valueLabel != null) {
                valueLabel.setText(format(size));
            }
        });
    }

    @Override
    protected void onDialogClosed(boolean positiveResult) {
        slider = null;
        valueLabel = null;
        if (positiveResult) {
            size = Math.max(6f, Math.min(32f, size));
            persistFloat(size);
            IdePreferences.setEditorFontSize(size);
            setSummary(format(size));
            notifyChanged();
        }
    }

    private static String format(float value) {
        return (value == Math.floor(value) ? String.valueOf((int) value)
                : String.valueOf(value)) + " sp";
    }
}
