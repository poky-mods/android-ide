package com.androidide.ui.activities

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.androidide.R
import com.androidide.core.IdePreferences
import com.androidide.core.SdkManager
import com.androidide.ui.compose.AndroidIdeTheme
import com.androidide.util.TaskRunner
import com.itsaky.androidide.app.BaseApplication

/** Compose onboarding: 4 slides + Android SDK 30 android.jar download. */
class OnboardingActivity : ComponentActivity() {

    private var page by mutableIntStateOf(0)
    private var setupRunning by mutableStateOf(false)
    private var setupSucceeded by mutableStateOf(false)
    private var setupStatus by mutableStateOf("")
    private var setupPercent by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BaseApplication.setInstance(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setupStatus = getString(
            if (SdkManager.isPlatformInstalled(IdePreferences.DEFAULT_SDK))
                R.string.setup_complete else R.string.setup_ready
        )
        setContent {
            AndroidIdeTheme {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(64.dp))
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_main),
                        contentDescription = null,
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(Modifier.height(32.dp))
                    AnimatedContent(targetState = page, label = "onboarding") { current ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(titleFor(current)),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = stringResource(bodyFor(current)),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            if (current == 2) {
                                Spacer(Modifier.height(24.dp))
                                if (setupRunning) {
                                    if (setupPercent > 0) {
                                        androidx.compose.material3.LinearProgressIndicator(
                                            progress = { setupPercent / 100f },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    } else {
                                        CircularProgressIndicator()
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(setupStatus, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (i in 0 until 4) {
                            Text(
                                text = if (i == page) "●" else "○",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Button(
                        onClick = { onNext() },
                        enabled = !setupRunning,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            stringResource(
                                when {
                                    page == 1 -> R.string.action_continue
                                    page == 2 && setupStatus.startsWith(getString(R.string.setup_failed).substringBefore(":"))
                                        && !setupSucceeded -> R.string.action_retry
                                    page == 3 -> R.string.action_finish
                                    else -> R.string.action_continue
                                }
                            )
                        )
                    }
                }
            }
        }
    }

    private fun titleFor(page: Int) = when (page) {
        0 -> R.string.onboarding_welcome_title
        1 -> R.string.onboarding_permissions_title
        2 -> R.string.onboarding_setup_title
        else -> R.string.onboarding_finish_title
    }

    private fun bodyFor(page: Int) = when (page) {
        0 -> R.string.onboarding_welcome_body
        1 -> R.string.onboarding_permissions_body
        2 -> R.string.onboarding_setup_body
        else -> R.string.onboarding_finish_body
    }

    private fun onNext() {
        when (page) {
            1 -> {
                requestPermissionsIfNeeded()
                page = 2
            }
            2 -> {
                if (setupSucceeded || SdkManager.isPlatformInstalled(IdePreferences.DEFAULT_SDK)) {
                    IdePreferences.setSetupComplete(true)
                    openMain()
                } else {
                    startSetup()
                }
            }
            3 -> {
                IdePreferences.setSetupComplete(true)
                openMain()
            }
            else -> page++
        }
    }

    private fun requestPermissionsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permission = Manifest.permission.POST_NOTIFICATIONS
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(permission), 42)
            }
        }
    }

    private fun startSetup() {
        setupRunning = true
        setupStatus = getString(R.string.setup_downloading_sdk)
        TaskRunner.run({
            SdkManager.ensurePlatform(IdePreferences.DEFAULT_SDK) { message, percent ->
                TaskRunner.onMain {
                    setupStatus = message
                    setupPercent = percent
                }
            }
            true
        }, object : TaskRunner.ResultCallback<Boolean>() {
            override fun onSuccess(result: Boolean) {
                setupRunning = false
                setupSucceeded = true
                setupStatus = getString(R.string.setup_complete)
                page = 3
            }

            override fun onError(error: Throwable) {
                setupRunning = false
                setupStatus = getString(R.string.setup_failed,
                    error.message ?: error.toString())
                Toast.makeText(this@OnboardingActivity, setupStatus, Toast.LENGTH_LONG).show()
            }
        })
    }

    private fun openMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
