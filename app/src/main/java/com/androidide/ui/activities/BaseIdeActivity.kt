package com.androidide.ui.activities

import android.content.res.Configuration
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.androidide.core.UiTheme

/** Base for XML activities: keeps system bars and editor colors in sync with night mode in place. */
abstract class BaseIdeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UiTheme.applySystemBars(this)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        UiTheme.applySystemBars(this)
        onUiModeChanged(UiTheme.isDark(this))
    }

    /** Called when the active light/dark mode changes without recreating this activity. */
    protected open fun onUiModeChanged(dark: Boolean) {
        // Subclasses override when they hold theme-sensitive custom views.
    }
}
