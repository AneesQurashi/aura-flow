package com.auraflow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryFlow
import com.auraflow.ui.theme.AuroraCyan
import com.auraflow.ui.theme.CanvasTop
import com.auraflow.ui.theme.GlassSurface
import com.auraflow.ui.theme.LocalAccentPalette
import com.auraflow.ui.theme.TextPrimary
import com.auraflow.ui.theme.TextSecondary

object AuraRoutes {
    const val AUTH = "auth"
    const val MAIN = "main"
    const val TODAY = "today"
    const val PLANNER = "planner"
    const val TRACKER = "tracker"
    const val AI_HUB = "ai_hub"
    const val SETTINGS = "settings"
}

private data class NavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val navTabs = listOf(
    NavTab(AuraRoutes.TODAY, "Today", Icons.Rounded.CalendarMonth),
    NavTab(AuraRoutes.PLANNER, "Plan", Icons.Rounded.Checklist),
    NavTab(AuraRoutes.TRACKER, "Track", Icons.Rounded.Wallet),
    NavTab(AuraRoutes.AI_HUB, "AI Hub", Icons.Rounded.AutoAwesome)
)

@Composable
fun MainScaffold(
    navController: NavController,
    viewModel: AuraViewModel,
    onQuickAdd: () -> Unit,
    content: @Composable (PaddingValues) -> Unit
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = androidx.compose.runtime.remember { SnackbarHostState() }

    LaunchedEffect(ui.snackbar?.id) {
        ui.snackbar?.let { notice ->
            snackbarHostState.showSnackbar(notice.message)
            viewModel.consumeSnackbar()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = TextPrimary,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .background(Brush.verticalGradient(listOf(Color.White.copy(0.08f), Color.Transparent)))
                        .padding(horizontal = 16.dp, vertical = 13.dp)
                ) {
                    Text(data.visuals.message, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                }
            }
        },
        bottomBar = {
            FloatingGlassNavBar(
                navController = navController,
                onQuickAdd = onQuickAdd
            )
        }
    ) { padding ->
        Box {
            content(padding)
        }
    }
}

@Composable
private fun FloatingGlassNavBar(
    navController: NavController,
    onQuickAdd: () -> Unit
) {
    val backStackEntry by navController.currentBackStackEntryFlow.collectAsStateWithLifecycle(initialValue = null)
    val currentRoute = backStackEntry?.destination?.route
    val palette = LocalAccentPalette.current

    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(30.dp),
            alpha = 0.14f,
            borderTopAlpha = 0.32f
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                navTabs.take(2).forEach { tab ->
                    GlassNavTab(tab, currentRoute == tab.route, Modifier.weight(1f)) {
                        navigateToTab(navController, tab.route)
                    }
                }
                Box(
                    Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(palette.glow.copy(alpha = 0.45f), Color.Transparent))),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(palette.primary, palette.secondary)))
                            .clickable(role = Role.Button, onClick = onQuickAdd),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Quick add", tint = CanvasTop, modifier = Modifier.size(28.dp))
                    }
                }
                navTabs.drop(2).forEach { tab ->
                    GlassNavTab(tab, currentRoute == tab.route, Modifier.weight(1f)) {
                        navigateToTab(navController, tab.route)
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassNavTab(
    tab: NavTab,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val palette = LocalAccentPalette.current
    Column(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier
                .size(if (selected) 38.dp else 34.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(if (selected) palette.primary.copy(alpha = 0.22f) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                tab.icon,
                contentDescription = tab.label,
                tint = if (selected) palette.primary else TextSecondary,
                modifier = Modifier.size(if (selected) 21.dp else 19.dp)
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            tab.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) TextPrimary else TextSecondary,
            maxLines = 1
        )
    }
}

private fun navigateToTab(navController: NavController, route: String) {
    navController.navigate(route) {
        popUpTo(AuraRoutes.TODAY) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
