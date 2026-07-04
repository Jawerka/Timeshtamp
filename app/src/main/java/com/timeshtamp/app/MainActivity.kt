package com.timeshtamp.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.timeshtamp.core.domain.AppThemeMode
import com.timeshtamp.app.navigation.TimeshtampNavHost
import com.timeshtamp.app.ui.theme.TimeshtampTheme
import com.timeshtamp.core.ui.TimeshtampDimens
import com.timeshtamp.core.ui.components.TimeshtampScreenScaffold
import com.timeshtamp.core.storage.StorageVisibilityManager
import com.timeshtamp.core.storage.prefs.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var visibilityManager: StorageVisibilityManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch { visibilityManager.ensureOriginalsHidden() }
        enableEdgeToEdge()
        setContent {
            val onboardingDone by settingsRepository.onboardingDone.collectAsStateWithLifecycle(false)
            val themeMode by settingsRepository.themeMode.collectAsStateWithLifecycle(AppThemeMode.SYSTEM)
            TimeshtampTheme(themeMode = themeMode) {
                if (onboardingDone) {
                    TimeshtampNavHost()
                } else {
                    OnboardingScreen(
                        onContinue = {
                            lifecycleScope.launch { settingsRepository.setOnboardingDone() }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingScreen(onContinue: () -> Unit) {
    TimeshtampScreenScaffold(title = stringResource(R.string.onboarding_title)) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(TimeshtampDimens.screenHorizontal)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(
                space = TimeshtampDimens.sectionSpacing,
                alignment = Alignment.CenterVertically,
            ),
        ) {
            Text(stringResource(R.string.onboarding_body))
            Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.onboarding_continue))
            }
        }
    }
}
