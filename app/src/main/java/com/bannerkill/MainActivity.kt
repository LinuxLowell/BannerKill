package com.bannerkill

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.bannerkill.ui.theme.BannerKillTheme
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.bannerkill.ui.allowlist.AllowlistScreen
import com.bannerkill.ui.allowlist.AllowlistViewModel
import com.bannerkill.ui.debug.DebugLogScreen
import com.bannerkill.ui.home.HomeScreen
import com.bannerkill.ui.home.HomeViewModel
import com.bannerkill.ui.keywords.KeywordsScreen
import com.bannerkill.ui.keywords.KeywordsViewModel
import com.bannerkill.ui.logs.LogViewModel
import com.bannerkill.ui.logs.LogViewerScreen
import com.bannerkill.ui.review.ManualReviewScreen
import com.bannerkill.ui.review.ReviewViewModel
import com.bannerkill.ui.settings.SettingsScreen
import com.bannerkill.ui.settings.SettingsViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BannerKillTheme {
                val navController = rememberNavController()
                NavHost(
                    navController = navController,
                    startDestination = "home"
                ) {
                    composable("home") {
                        val homeViewModel: HomeViewModel = viewModel()
                        HomeScreen(
                            viewModel = homeViewModel,
                            onNavigateToSettings = { navController.navigate("settings") }
                        )
                    }
                    composable("settings") {
                        val context = LocalContext.current
                        val settingsViewModel: SettingsViewModel = viewModel()
                        SettingsScreen(
                            viewModel = settingsViewModel,
                            onBack = { navController.popBackStack() },
                            onNavigateToAccessibilitySettings = {
                                context.startActivity(
                                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                )
                            },
                            onNavigateToKeywords = { navController.navigate("keywords") },
                            onNavigateToLogs = { navController.navigate("logs") },
                            onNavigateToReview = { navController.navigate("review") },
                            onNavigateToAllowlist = { navController.navigate("allowlist") },
                            onNavigateToDebugLog = { navController.navigate("debug_log") }
                        )
                    }
                    composable("keywords") {
                        val keywordsViewModel: KeywordsViewModel = viewModel()
                        KeywordsScreen(
                            viewModel = keywordsViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("logs") {
                        val logViewModel: LogViewModel = viewModel()
                        LogViewerScreen(
                            viewModel = logViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("review") {
                        val reviewViewModel: ReviewViewModel = viewModel()
                        ManualReviewScreen(
                            viewModel = reviewViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("allowlist") {
                        val allowlistViewModel: AllowlistViewModel = viewModel()
                        AllowlistScreen(
                            viewModel = allowlistViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("debug_log") {
                        DebugLogScreen(onBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}
