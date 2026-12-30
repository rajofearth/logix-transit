package com.logix.transit

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.logix.transit.ui.ApiKeyDialog
import com.logix.transit.ui.AppPage
import com.logix.transit.ui.ExternalRideLauncher
import com.logix.transit.ui.HomeScreen
import com.logix.transit.ui.LocalContentVisible
import com.logix.transit.ui.LoginScreen
import com.logix.transit.ui.ProfileScreen
import com.logix.transit.ui.RouteSplash
import com.logix.transit.ui.Strings
import com.logix.transit.ui.TransitViewModel
import com.logix.transit.ui.theme.LogixTransitTheme

class MainActivity : ComponentActivity() {
    private val viewModel: TransitViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            LogixTransitTheme {
                val st by viewModel.state.collectAsState()
                val cur = LocalDensity.current
                val scaledDensity = Density(
                    density = cur.density,
                    fontScale = if (st.accessibilityPrefs.largeText) cur.fontScale * 1.15f else cur.fontScale
                )
                var splashDone by rememberSaveable { mutableStateOf(false) }
                var splashDrawn by rememberSaveable { mutableStateOf(false) }
                var revealed by rememberSaveable { mutableStateOf(false) }
                CompositionLocalProvider(
                    LocalDensity provides scaledDensity,
                    LocalContentVisible provides revealed
                ) {
                    val lang = st.request.language
                    val s = remember(lang) { Strings(lang) }
                    val context = LocalContext.current
                    var showProfileKeyDialog by remember { mutableStateOf(false) }

                    if (splashDrawn && st.sessionReady) {
                        AnimatedContent(
                            targetState = st.page,
                            modifier = Modifier.fillMaxSize(),
                            transitionSpec = {
                                when {
                                    targetState == AppPage.PROFILE -> {
                                        (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                            slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 4 }) togetherWith
                                            (fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                                                slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { it / 12 })
                                    }

                                    initialState == AppPage.PROFILE -> {
                                        (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                            slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 12 }) togetherWith
                                            (fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                                                slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it / 4 })
                                    }

                                    else -> {
                                        fadeIn(tween(220, easing = FastOutSlowInEasing)) togetherWith
                                            fadeOut(tween(180, easing = FastOutSlowInEasing))
                                    }
                                }
                            },
                            label = "appPageTransition"
                        ) { page ->
                            when (page) {
                                AppPage.LOGIN -> LoginScreen(
                                    strings = s,
                                    lang = lang,
                                    onLang = viewModel::setLanguage,
                                    onLogin = viewModel::login,
                                    initialVehicle = st.userVehicle.preset,
                                    onSelectVehicle = { preset ->
                                        viewModel.setUserVehicle(
                                            st.userVehicle.copy(
                                                preset = preset,
                                                kmPerLitre = preset.defaultKmPerLitre
                                            )
                                        )
                                    }
                                )

                                AppPage.HOME -> HomeScreen(viewModel)

                                AppPage.PROFILE -> {
                                    BackHandler(enabled = st.page == AppPage.PROFILE) {
                                        showProfileKeyDialog = false
                                        viewModel.closeProfile()
                                    }
                                    ProfileScreen(
                                        profile = st.userProfile,
                                        strings = s,
                                        lang = lang,
                                        places = st.dataset?.places.orEmpty(),
                                        hasApiKey = st.hasApiKey,
                                        studentConcession = st.request.studentConcession,
                                        stepFree = st.request.wheelchairRequired,
                                        onLang = viewModel::setLanguage,
                                        onToggleAutoRead = viewModel::setAutoReadAloud,
                                        onToggleStudent = viewModel::setStudent,
                                        onToggleStepFree = viewModel::setStepFree,
                                        onChangeDefaultOrigin = viewModel::setDefaultOrigin,
                                        onSelectSavedDestination = { query ->
                                            showProfileKeyDialog = false
                                            viewModel.openDestinationFromQuickPick(query)
                                        },
                                        onOpenApiKey = { showProfileKeyDialog = true },
                                        onCallHelpline = {
                                            ExternalRideLauncher.callHelpline(context, s.helplineNumber)
                                        },
                                        onLogout = {
                                            showProfileKeyDialog = false
                                            viewModel.logout()
                                        },
                                        onBack = {
                                            showProfileKeyDialog = false
                                            viewModel.closeProfile()
                                        },
                                        userVehicle = st.userVehicle,
                                        accessibilityPrefs = st.accessibilityPrefs,
                                        onChangeVehicle = viewModel::setUserVehicle,
                                        onChangeAccessibility = viewModel::setAccessibilityPrefs,
                                        onLaunchDemoScenario = { scenario ->
                                            showProfileKeyDialog = false
                                            viewModel.launchPresentationScenario(scenario)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (showProfileKeyDialog && st.page == AppPage.PROFILE) {
                        ApiKeyDialog(
                            strings = s,
                            hasKey = st.hasApiKey,
                            onSave = viewModel::saveApiKey,
                            onClear = viewModel::clearApiKey,
                            onDismiss = { showProfileKeyDialog = false }
                        )
                    }

                    if (!splashDone) {
                        RouteSplash(
                            name = s.appName,
                            tagline = s.splashTagline,
                            ready = st.sessionReady,
                            onDrawn = { splashDrawn = true },
                            onReveal = { revealed = true },
                            onDone = { splashDone = true }
                        )
                    }
                }
            }
        }
    }
}
