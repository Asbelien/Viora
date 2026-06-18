package com.tecsup.viora.ui.ai

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.tecsup.viora.domain.model.DailyNutritionStats
import com.tecsup.viora.domain.model.MealFitLevel
import com.tecsup.viora.domain.model.MealPlan
import com.tecsup.viora.domain.model.MealScanEvaluation
import com.tecsup.viora.ui.auth.AuthViewModel
import com.tecsup.viora.ui.components.VioraAccentCard
import com.tecsup.viora.ui.components.VioraErrorBanner
import com.tecsup.viora.ui.components.VioraSectionTitle
import com.tecsup.viora.ui.components.VioraTopBar
import com.tecsup.viora.ui.theme.*

@Composable
fun AiChefScreen(
    onNavigateBack: () -> Unit,
    viewModel: AiHubViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val authUser by authViewModel.user.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val todayPlan by viewModel.todayPlan.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val motivation by viewModel.motivation.collectAsState()
    val isGeneratingPlan by viewModel.isGeneratingPlan.collectAsState()
    val context = LocalContext.current

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        authUser?.let { user ->
            bitmap?.let { viewModel.scanMealPlate(user.id, it) }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) cameraLauncher.launch(null) }

    fun openCamera() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (granted) cameraLauncher.launch(null)
        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    LaunchedEffect(authUser) {
        authUser?.let { viewModel.load(it.id) }
    }

    Scaffold(
        containerColor = VioraGray,
        topBar = { VioraTopBar(title = "Escanear mi plato", onNavigateBack = onNavigateBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StatsCard(stats = stats, motivation = motivation)

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = VioraBlack),
                elevation = CardDefaults.cardElevation(6.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        "Fotografía tu plato",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center,
                        color = VioraWhite
                    )
                    Text(
                        "La IA detecta lo que comiste y evalúa si encaja con tu meta nutricional.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VioraWhite.copy(alpha = 0.75f),
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { openCamera() },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        enabled = uiState !is AiHubUiState.Scanning && !isGeneratingPlan,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VioraGreen,
                            contentColor = VioraBlack
                        ),
                        elevation = ButtonDefaults.buttonElevation(2.dp)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            when {
                                uiState is AiHubUiState.Scanning -> "Analizando tu plato..."
                                isGeneratingPlan -> "Preparando tu plan..."
                                else -> "Escanear plato de comida"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            when (val state = uiState) {
                is AiHubUiState.Error -> VioraErrorBanner(message = state.message)
                is AiHubUiState.PlateScanned -> {
                    ScanResultCard(
                        evaluation = state.evaluation,
                        mealType = state.mealType,
                        onDismiss = { viewModel.resetState() }
                    )
                }
                is AiHubUiState.Message -> {
                    Card(colors = CardDefaults.cardColors(containerColor = VioraGreenMuted)) {
                        Text(state.text, modifier = Modifier.padding(16.dp), fontWeight = FontWeight.SemiBold)
                    }
                }
                is AiHubUiState.LoadingPlan -> {
                    Card(colors = CardDefaults.cardColors(containerColor = VioraWhite)) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = VioraGreen)
                            Text("Generando tu plan del día con IA...", fontWeight = FontWeight.Medium)
                        }
                    }
                }
                else -> Unit
            }

            if (todayPlan.isNotEmpty()) {
                VioraSectionTitle(title = "Tu plan automático de hoy")
                todayPlan.forEach { meal ->
                    PlanMealCard(meal = meal)
                }
            }
        }
    }
}

@Composable
private fun StatsCard(stats: DailyNutritionStats, motivation: String?) {
    VioraAccentCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Tu progreso hoy", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            LinearProgressIndicator(
                progress = { stats.progressPercent },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = VioraGreenDark,
                trackColor = VioraWhite
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatLabel("Calorías", "${stats.caloriesConsumed}/${stats.targetCalories}")
                StatLabel("Grasas", "${stats.fatsConsumed}/${stats.targetFats}g")
                StatLabel("Racha", "${stats.streakDays} días")
            }
            motivation?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = VioraTextGray)
            }
        }
    }
}

@Composable
private fun StatLabel(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = VioraTextGray)
        Text(value, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ScanResultCard(
    evaluation: MealScanEvaluation,
    mealType: String,
    onDismiss: () -> Unit
) {
    val containerColor = when (evaluation.level) {
        MealFitLevel.GOOD -> VioraGreenMuted
        MealFitLevel.CAUTION -> VioraGreen.copy(alpha = 0.45f)
        MealFitLevel.OVER -> VioraGray
    }
    val indicatorColor = when (evaluation.level) {
        MealFitLevel.GOOD -> VioraGreenDark
        MealFitLevel.CAUTION -> VioraBlack.copy(alpha = 0.7f)
        MealFitLevel.OVER -> MaterialTheme.colorScheme.error
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(indicatorColor)
                )
                Spacer(Modifier.width(8.dp))
                Text(evaluation.title, fontWeight = FontWeight.Bold)
            }
            Text("$mealType · ${evaluation.mealName}", fontWeight = FontWeight.SemiBold)
            Text(
                "${evaluation.mealCalories} kcal · ${evaluation.mealFats} g grasa",
                style = MaterialTheme.typography.bodySmall,
                color = VioraTextGray
            )
            Text(evaluation.message, style = MaterialTheme.typography.bodyMedium)
            evaluation.suggestion?.let {
                Surface(shape = RoundedCornerShape(12.dp), color = VioraWhite.copy(alpha = 0.7f)) {
                    Text(it, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
            TextButton(onClick = onDismiss) {
                Text("Entendido", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun PlanMealCard(meal: MealPlan) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = VioraWhite),
            elevation = CardDefaults.cardElevation(1.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, VioraBorder.copy(alpha = 0.55f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(meal.mealType, style = MaterialTheme.typography.labelLarge, color = VioraTextGray)
            Text(meal.recipeName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            if (meal.calories > 0) {
                Text(
                    "${meal.calories} kcal · P:${meal.proteins}g",
                    style = MaterialTheme.typography.bodySmall,
                    color = VioraTextGray
                )
            }
            if (meal.instructions.isNotBlank() && !meal.completed) {
                Text(meal.instructions, style = MaterialTheme.typography.bodySmall, color = VioraTextGray, maxLines = 3)
            }
            if (meal.completed) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VioraGreenDark)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Registrado por escaneo", color = VioraGreenDark, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Text(
                    "Escanea tu plato cuando comas",
                    style = MaterialTheme.typography.bodySmall,
                    color = VioraTextGray,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
