package com.tecsup.viora.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tecsup.viora.domain.model.NutritionLog
import com.tecsup.viora.ui.components.VioraAccentCard
import com.tecsup.viora.ui.components.VioraEmbeddedHeader
import com.tecsup.viora.ui.components.VioraSectionTitle
import com.tecsup.viora.ui.components.VioraStatusBadge
import com.tecsup.viora.ui.dashboard.WeightGoalProgressCard
import com.tecsup.viora.ui.theme.*
import com.tecsup.viora.util.DateUtils

@Composable
fun ProgressScreen(
    onNavigateToAiChef: () -> Unit,
    viewModel: ProgressViewModel = hiltViewModel()
) {
    val profile by viewModel.profile.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val goalProgress by viewModel.goalProgress.collectAsState()
    val weekBars by viewModel.weekBars.collectAsState()
    val macros by viewModel.macros.collectAsState()
    val recentLogs by viewModel.recentLogs.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    LaunchedEffect(Unit) { viewModel.refresh() }

    Scaffold(containerColor = VioraGray) { padding ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = VioraGreen)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    VioraEmbeddedHeader(
                        title = "Progreso",
                        subtitle = "Tu evolución nutricional y metas"
                    )
                }

                item {
                    TodaySummaryCard(
                        caloriesConsumed = stats.caloriesConsumed,
                        targetCalories = stats.targetCalories,
                        progressPercent = stats.progressPercent,
                        streakDays = stats.streakDays,
                        mealsCompleted = stats.mealsCompleted,
                        goal = profile?.goal ?: "Completa tu perfil"
                    )
                }

                if (macros.any { it.target > 0 }) {
                    item {
                        MacrosCard(macros = macros)
                    }
                }

                goalProgress?.let { progress ->
                    item {
                        WeightGoalProgressCard(progress = progress)
                    }
                }

                item {
                    WeeklyCaloriesCard(weekBars = weekBars)
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = VioraBlack),
                        elevation = CardDefaults.cardElevation(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Registra lo que comes",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = VioraWhite
                                )
                                Text(
                                    "Escanea tu plato para actualizar calorías y macros al instante",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VioraWhite.copy(alpha = 0.75f)
                                )
                            }
                            IconButton(
                                onClick = onNavigateToAiChef,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(VioraGreen)
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = VioraBlack)
                            }
                        }
                    }
                }

                item {
                    VioraSectionTitle(title = "Historial reciente")
                }

                if (recentLogs.isEmpty()) {
                    item {
                        EmptyHistoryCard(onScan = onNavigateToAiChef)
                    }
                } else {
                    items(recentLogs) { log ->
                        LogHistoryCard(log = log)
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun TodaySummaryCard(
    caloriesConsumed: Int,
    targetCalories: Int,
    progressPercent: Float,
    streakDays: Int,
    mealsCompleted: Int,
    goal: String
) {
    VioraAccentCard {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Hoy",
                        style = MaterialTheme.typography.labelLarge,
                        color = VioraTextGray
                    )
                    Text(
                        if (targetCalories > 0) "$caloriesConsumed / $targetCalories kcal"
                        else "$caloriesConsumed kcal",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
                VioraStatusBadge(text = goal, positive = true)
            }

            LinearProgressIndicator(
                progress = { progressPercent.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = VioraGreenDark,
                trackColor = VioraWhite
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                MiniStat(Icons.Default.LocalFireDepartment, streakDays.toString(), "días racha")
                MiniStat(Icons.Default.Restaurant, mealsCompleted.toString(), "comidas hoy")
                MiniStat(Icons.Default.TrendingUp, "${(progressPercent * 100).toInt()}%", "de meta")
            }
        }
    }
}

@Composable
private fun MiniStat(icon: ImageVector, value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = VioraGreenDark, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text(label, style = MaterialTheme.typography.labelSmall, color = VioraTextGray)
    }
}

@Composable
private fun MacrosCard(macros: List<MacroUi>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VioraWhite),
        elevation = CardDefaults.cardElevation(1.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, VioraBorder.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "Macros de hoy",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            macros.forEach { macro ->
                MacroRow(macro = macro)
            }
        }
    }
}

@Composable
private fun MacroRow(macro: MacroUi) {
    val progress = if (macro.target > 0) {
        (macro.consumed.toFloat() / macro.target).coerceIn(0f, 1f)
    } else 0f

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(macro.label, fontWeight = FontWeight.Medium)
            Text(
                "${macro.consumed}/${macro.target} ${macro.unit}",
                style = MaterialTheme.typography.bodySmall,
                color = VioraTextGray
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = VioraGreen,
            trackColor = VioraGray
        )
    }
}

@Composable
private fun WeeklyCaloriesCard(weekBars: List<WeekDayBar>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VioraWhite),
        elevation = CardDefaults.cardElevation(1.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, VioraBorder.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Calorías esta semana",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )

            val maxCalories = weekBars.maxOfOrNull { it.calories }?.coerceAtLeast(1) ?: 1

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                weekBars.forEach { day ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        val barHeight = if (day.calories > 0) {
                            (day.calories.toFloat() / maxCalories * 80f).coerceAtLeast(8f)
                        } else 4f

                        Box(
                            modifier = Modifier
                                .width(24.dp)
                                .height(barHeight.dp)
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(
                                    when {
                                        day.isToday -> VioraGreenDark
                                        day.onTarget && day.calories > 0 -> VioraGreen
                                        day.calories > 0 -> VioraGreen.copy(alpha = 0.45f)
                                        else -> VioraGray
                                    }
                                )
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            day.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (day.isToday) VioraBlack else VioraTextMuted,
                            fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal
                        )
                        if (day.calories > 0) {
                            Text(
                                day.calories.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = VioraTextGray,
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogHistoryCard(log: NutritionLog) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = VioraWhite),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(VioraGreenMuted),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VioraGreenDark, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    log.mealName.ifBlank { log.mealType },
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${log.mealType} · ${DateUtils.formatShortDate(log.date)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = VioraTextGray
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${log.calories} kcal", fontWeight = FontWeight.Bold)
                Text(
                    "P ${log.proteins}g · G ${log.fats}g",
                    style = MaterialTheme.typography.labelSmall,
                    color = VioraTextMuted
                )
            }
        }
    }
}

@Composable
private fun EmptyHistoryCard(onScan: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VioraWhite)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Aún no hay registros",
                fontWeight = FontWeight.SemiBold,
                color = VioraTextGray
            )
            Text(
                "Escanea tu primera comida para ver tu historial aquí",
                style = MaterialTheme.typography.bodySmall,
                color = VioraTextMuted
            )
            TextButton(onClick = onScan) {
                Text("Escanear ahora", color = VioraGreenDark, fontWeight = FontWeight.Bold)
            }
        }
    }
}
