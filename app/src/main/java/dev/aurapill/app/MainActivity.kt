package dev.aurapill.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.aurapill.app.ui.AppFilterScreen
import dev.aurapill.app.ui.MainViewModel
import dev.aurapill.app.ui.OnboardingScreen
import dev.aurapill.app.ui.SettingsScreen
import dev.aurapill.app.ui.theme.AuraPillTheme

internal enum class AppRoute {
    ONBOARDING,
    SETTINGS,
    APP_FILTER
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val permissions by viewModel.permissions.collectAsStateWithLifecycle()
            val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
            val languageTag by viewModel.currentLanguageTag.collectAsStateWithLifecycle()

            var route by rememberSaveable {
                mutableStateOf(
                    if (permissions.allRequiredGranted && settings.onboardingCompleted) {
                        AppRoute.SETTINGS
                    } else {
                        AppRoute.ONBOARDING
                    }
                )
            }

            LaunchedEffect(settings.onboardingCompleted, permissions.allRequiredGranted) {
                if (settings.onboardingCompleted && permissions.allRequiredGranted && route == AppRoute.ONBOARDING) {
                    route = AppRoute.SETTINGS
                }
            }

            AuraPillTheme(themeMode = settings.themeMode) {
                when (route) {
                    AppRoute.ONBOARDING -> OnboardingScreen(
                        permissions = permissions,
                        currentLanguageTag = languageTag,
                        onContinue = {
                            viewModel.setOnboardingCompleted(true)
                            route = AppRoute.SETTINGS
                        }
                    )
                    AppRoute.SETTINGS -> SettingsScreen(
                        settings = settings,
                        permissions = permissions,
                        currentLanguageTag = languageTag,
                        viewModel = viewModel,
                        onOpenAppFilter = { route = AppRoute.APP_FILTER },
                        onOpenOnboarding = { route = AppRoute.ONBOARDING }
                    )
                    AppRoute.APP_FILTER -> AppFilterScreen(
                        apps = installedApps,
                        disabledPackages = settings.disabledPackages,
                        onToggleApp = viewModel::setPackageEnabled,
                        onEnableAll = viewModel::enableAllApps,
                        onDisableAll = viewModel::disableAllApps,
                        onBack = { route = AppRoute.SETTINGS }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
    }
}
