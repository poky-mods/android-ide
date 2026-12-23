package com.androidide.ui.base;

import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.androidide.IdeApplication;

/** Base activity that applies the user's theme before view creation. */
public abstract class BaseActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        if (IdeApplication.getPreferences() != null) {
            IdeApplication.getPreferences().applyTheme();
        }
        super.onCreate(savedInstanceState);
    }
}
