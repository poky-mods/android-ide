package com.androidide.ui.preferences;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;

import androidx.annotation.Nullable;
import androidx.preference.DialogPreference;

import com.androidide.R;
import com.androidide.core.IdePreferences;

/** Dialog preference for the editor's floating-point font size. */
public final class TextSizePreference extends DialogPreference {

    public static final float DEFAULT_SIZE = 14f;
    public static final float MIN_SIZE = 6f;
    public static final float MAX_SIZE = 32f;

    private float size = DEFAULT_SIZE;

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
    public int getDialogLayoutResource() {
        return R.layout.layout_text_size_slider;
    }

    public float getSize() {
        return size;
    }

    void applySize(float value, boolean persist) {
        size = Math.max(MIN_SIZE, Math.min(MAX_SIZE, value));
        setSummary(format(size));
        if (persist) {
            persistFloat(size);
            IdePreferences.setEditorFontSize(size);
            notifyChanged();
        }
    }

    static String format(float value) {
        return (value == Math.floor(value) ? String.valueOf((int) value)
                : String.valueOf(value)) + " sp";
    }
}
