package com.androidide.ui.compose

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.androidide.R

@Composable
fun OnboardingScreen(
    page: Int,
    setupRunning: Boolean,
    setupSucceeded: Boolean,
    setupStatus: String,
    setupPercent: Int,
    retryLabel: Boolean,
    onNext: () -> Unit
) {
    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(88.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_main),
                    contentDescription = null,
                    modifier = Modifier.padding(14.dp)
                )
            }
            Spacer(Modifier.height(28.dp))
            AnimatedContent(targetState = page, label = "onboarding") { current ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(titleFor(current)),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(bodyFor(current)),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (current == 2) {
                        Spacer(Modifier.height(28.dp))
                        if (setupRunning) {
                            if (setupPercent > 0) {
                                LinearProgressIndicator(
                                    progress = { setupPercent / 100f },
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp))
                                )
                            } else {
                                CircularProgressIndicator()
                            }
                            Spacer(Modifier.height(12.dp))
                        }
                        Text(
                            setupStatus,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (i in 0 until 4) {
                    Surface(
                        modifier = Modifier.size(if (i == page) 10.dp else 8.dp),
                        shape = CircleShape,
                        color = if (i == page) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline
                    ) { }
                }
            }
            Spacer(Modifier.height(28.dp))
            Button(
                onClick = onNext,
                enabled = !setupRunning,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 20.dp)
            ) {
                Text(
                    stringResource(
                        when {
                            page == 1 -> R.string.action_continue
                            page == 2 && retryLabel && !setupSucceeded -> R.string.action_retry
                            page == 3 -> R.string.action_finish
                            else -> R.string.action_continue
                        }
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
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
