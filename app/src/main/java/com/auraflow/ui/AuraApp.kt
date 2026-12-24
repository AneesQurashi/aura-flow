package com.auraflow.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import com.auraflow.data.ai.AiRepository
import com.auraflow.data.auth.AuthRepository
import com.auraflow.data.repository.AuraRepository
import com.auraflow.ui.components.QuickAddSheet
import com.auraflow.ui.components.QuickAddType
import com.auraflow.ui.screens.AiHubScreen
import com.auraflow.ui.screens.AuthScreen
import com.auraflow.ui.screens.HomeScreen
import com.auraflow.ui.screens.PlannerScreen
import com.auraflow.ui.screens.SettingsScreen
import com.auraflow.ui.screens.TrackerScreen
import com.auraflow.ui.theme.AmbientBackdrop
import com.auraflow.ui.theme.AuraFlowTheme
import com.auraflow.ui.theme.LocalAccentPalette

@Composable
fun AuraApp(
    auraRepository: AuraRepository,
    authRepository: AuthRepository,
    aiRepository: AiRepository
) {
    val auraViewModel: AuraViewModel = viewModel(
        factory = AuraViewModelFactory(auraRepository, aiRepository)
    )
    val authViewModel: AuthViewModel = viewModel(
        factory = AuthViewModelFactory(authRepository)
    )
    val ui by auraViewModel.uiState.collectAsStateWithLifecycle()
    val authUi by authViewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    var quickAddType by remember { mutableStateOf<QuickAddType?>(null) }

    LaunchedEffect(ui.isHydrated, ui.briefing.isEmpty()) {
        if (ui.isHydrated && ui.briefing.isEmpty()) auraViewModel.refreshBriefing()
    }

    AuraFlowTheme(settings = ui.settings) {
        AmbientBackdrop {
            if (!authUi.isInitialized) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = LocalAccentPalette.current.primary)
                }
            } else {
                NavHost(
                    navController = navController,
                    startDestination = if (authUi.isAuthenticated) AuraRoutes.MAIN else AuraRoutes.AUTH
                ) {
                    composable(AuraRoutes.AUTH) {
                        AuthScreen(
                            viewModel = authViewModel,
                            onAuthenticated = {
                                navController.navigate(AuraRoutes.MAIN) {
                                    popUpTo(AuraRoutes.AUTH) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(AuraRoutes.SETTINGS) {
                        SettingsScreen(
                            ui = ui,
                            authUi = authUi,
                            viewModel = auraViewModel,
                            authViewModel = authViewModel,
                            onBack = { navController.popBackStack() },
                            onSignedOut = {
                                navController.navigate(AuraRoutes.AUTH) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        )
                    }

                    navigation(startDestination = AuraRoutes.TODAY, route = AuraRoutes.MAIN) {
                        composable(AuraRoutes.TODAY) {
                            MainScaffold(
                                navController = navController,
                                viewModel = auraViewModel,
                                onQuickAdd = { quickAddType = QuickAddType.TASK }
                            ) { padding ->
                                HomeScreen(
                                    ui = ui,
                                    viewModel = auraViewModel,
                                    contentPadding = padding,
                                    onOpenSettings = { navController.navigate(AuraRoutes.SETTINGS) },
                                    onOpenQuickAdd = { quickAddType = QuickAddType.TASK },
                                    onOpenPlanner = { navController.navigate(AuraRoutes.PLANNER) }
                                )
                            }
                        }

                        composable(AuraRoutes.PLANNER) {
                            MainScaffold(
                                navController = navController,
                                viewModel = auraViewModel,
                                onQuickAdd = { quickAddType = QuickAddType.TASK }
                            ) { padding ->
                                PlannerScreen(
                                    ui = ui,
                                    viewModel = auraViewModel,
                                    contentPadding = padding,
                                    onOpenQuickAdd = { quickAddType = it }
                                )
                            }
                        }

                        composable(AuraRoutes.TRACKER) {
                            MainScaffold(
                                navController = navController,
                                viewModel = auraViewModel,
                                onQuickAdd = { quickAddType = QuickAddType.EXPENSE }
                            ) { padding ->
                                TrackerScreen(
                                    ui = ui,
                                    viewModel = auraViewModel,
                                    contentPadding = padding,
                                    onOpenQuickAdd = { quickAddType = it }
                                )
                            }
                        }

                        composable(AuraRoutes.AI_HUB) {
                            MainScaffold(
                                navController = navController,
                                viewModel = auraViewModel,
                                onQuickAdd = { quickAddType = QuickAddType.AI }
                            ) { padding ->
                                AiHubScreen(
                                    ui = ui,
                                    viewModel = auraViewModel,
                                    contentPadding = padding
                                )
                            }
                        }
                    }
                }
            }

            quickAddType?.let { type ->
                QuickAddSheet(
                    viewModel = auraViewModel,
                    onDismiss = { quickAddType = null },
                    initialType = type
                )
            }
        }
    }
}
