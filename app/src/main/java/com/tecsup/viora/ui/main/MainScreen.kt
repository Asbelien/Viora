package com.tecsup.viora.ui.main

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tecsup.viora.ui.dashboard.DashboardScreen
import com.tecsup.viora.ui.meals.DiscoverMealsScreen
import com.tecsup.viora.ui.progress.ProgressScreen
import com.tecsup.viora.ui.theme.*

@Composable
fun MainScreen(
    onNavigateToAiChef: () -> Unit,
    onNavigateToMealDetail: (Int) -> Unit,
    onNavigateToSettings: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = VioraGray,
        floatingActionButton = {
            CompactCameraFab(onClick = onNavigateToAiChef)
        },
        floatingActionButtonPosition = FabPosition.End,
        bottomBar = {
            MainBottomNavigation(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (selectedTab) {
                0 -> DashboardScreen(
                    onNavigateToSettings = onNavigateToSettings,
                    onNavigateToAiChef = onNavigateToAiChef,
                    onNavigateToMealDetail = onNavigateToMealDetail,
                    onNavigateToDiscover = { selectedTab = 1 },
                    onNavigateToProgress = { selectedTab = 2 }
                )
                1 -> DiscoverMealsScreen(
                    embedded = true,
                    onNavigateBack = {},
                    onNavigateToMealDetail = onNavigateToMealDetail
                )
                else -> ProgressScreen(
                    onNavigateToAiChef = onNavigateToAiChef
                )
            }
        }
    }
}

@Composable
private fun CompactCameraFab(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(end = 4.dp, bottom = 4.dp)
            .size(52.dp)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(VioraWhite.copy(alpha = 0.55f))
            .border(1.dp, VioraWhite.copy(alpha = 0.8f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.CameraAlt,
            contentDescription = "Escanear plato",
            modifier = Modifier.size(28.dp),
            tint = VioraGreenDark
        )
    }
}

@Composable
private fun MainBottomNavigation(selectedTab: Int, onTabSelected: (Int) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(12.dp, RoundedCornerShape(28.dp)),
            shape = RoundedCornerShape(28.dp),
            color = VioraWhite,
            border = androidx.compose.foundation.BorderStroke(1.dp, VioraBorder.copy(alpha = 0.6f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainNavItem(Icons.Default.Home, "Inicio", selectedTab == 0) { onTabSelected(0) }
                MainNavItem(Icons.Default.Restaurant, "Explorar", selectedTab == 1) { onTabSelected(1) }
                MainNavItem(Icons.Default.TrendingUp, "Progreso", selectedTab == 2) { onTabSelected(2) }
            }
        }
    }
}

@Composable
private fun MainNavItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .background(if (selected) VioraGreenMuted else Color.Transparent)
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (selected) VioraBlack else VioraTextMuted,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) VioraBlack else VioraTextMuted,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
