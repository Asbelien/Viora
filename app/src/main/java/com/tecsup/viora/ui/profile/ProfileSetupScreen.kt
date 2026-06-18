package com.tecsup.viora.ui.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tecsup.viora.domain.model.DeadlineType
import com.tecsup.viora.ui.components.*
import com.tecsup.viora.ui.components.vioraFilterChipColors
import com.tecsup.viora.ui.theme.*
import com.tecsup.viora.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSetupScreen(
    onComplete: () -> Unit,
    viewModel: ProfileSetupViewModel = hiltViewModel()
) {
    val step by viewModel.step.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val setupComplete by viewModel.setupComplete.collectAsState()
    val error by viewModel.error.collectAsState()
    val goalPreview by viewModel.goalPreview.collectAsState()

    var age by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("Masculino") }
    var weight by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    var activityLevel by remember { mutableStateOf("Moderado") }
    var goal by remember { mutableStateOf("Mantenimiento") }
    var targetWeight by remember { mutableStateOf("") }
    var deadlineType by remember { mutableStateOf(DeadlineType.MONTHS) }
    var targetMonths by remember { mutableIntStateOf(4) }
    var showDatePicker by remember { mutableStateOf(false) }
    var targetDateMillis by remember { mutableLongStateOf(DateUtils.addMonths(DateUtils.today(), 4)) }

    val stepTitles = listOf("Sobre ti", "Tu cuerpo", "Tu objetivo", "Tu meta")

    LaunchedEffect(setupComplete) {
        if (setupComplete) onComplete()
    }

    LaunchedEffect(goal, weight) {
        if (goal == "Mantenimiento") {
            weight.toFloatOrNull()?.let { targetWeight = it.toString() }
        }
    }

    LaunchedEffect(step, age, gender, weight, height, activityLevel, goal, targetWeight, deadlineType, targetMonths, targetDateMillis) {
        if (step == 3) {
            viewModel.previewGoal(
                age = age.toIntOrNull() ?: 0,
                gender = gender,
                currentWeight = weight.toFloatOrNull() ?: 0f,
                height = height.toFloatOrNull() ?: 0f,
                activityLevel = activityLevel,
                goal = goal,
                targetWeight = targetWeight.toFloatOrNull() ?: weight.toFloatOrNull() ?: 0f,
                deadlineType = deadlineType,
                targetMonths = targetMonths,
                targetDateMillis = targetDateMillis
            )
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = targetDateMillis
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { targetDateMillis = it }
                    showDatePicker = false
                }) { Text("Confirmar") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Scaffold(containerColor = VioraGray) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            VioraLogoBadge()
            Spacer(modifier = Modifier.height(20.dp))
            VioraScreenHeader(
                title = "Personaliza Viora",
                subtitle = "4 pasos para crear tu plan con meta de peso personalizada"
            )
            Spacer(modifier = Modifier.height(20.dp))

            VioraStepIndicator(
                currentStep = step,
                totalSteps = 4,
                stepLabels = stepTitles
            )
            Spacer(modifier = Modifier.height(20.dp))

            Card(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = VioraWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (step) {
                        0 -> {
                            VioraTextField(
                                value = age,
                                onValueChange = { age = it.filter { ch -> ch.isDigit() } },
                                label = "Edad",
                                leadingIcon = Icons.Default.Person,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            VioraSectionTitle(title = "Género")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Masculino", "Femenino").forEach { item ->
                                    VioraOptionCard(
                                        title = item,
                                        selected = gender == item,
                                        onClick = { gender = item },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        1 -> {
                            VioraTextField(
                                value = weight,
                                onValueChange = { weight = it },
                                label = "Peso actual (kg)",
                                leadingIcon = Icons.Default.MonitorWeight,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                            )
                            VioraTextField(
                                value = height,
                                onValueChange = { height = it },
                                label = "Altura (cm)",
                                leadingIcon = Icons.Default.FitnessCenter,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                        }
                        2 -> {
                            VioraSectionTitle(title = "Nivel de actividad")
                            listOf(
                                "Sedentario" to "Poco o nulo ejercicio",
                                "Ligero" to "1-3 días por semana",
                                "Moderado" to "3-5 días por semana",
                                "Intenso" to "6-7 días por semana"
                            ).forEach { (item, subtitle) ->
                                VioraOptionCard(
                                    title = item,
                                    subtitle = subtitle,
                                    selected = activityLevel == item,
                                    onClick = { activityLevel = item }
                                )
                            }
                            VioraSectionTitle(title = "Objetivo")
                            listOf(
                                "Bajar peso" to "Déficit calórico calculado",
                                "Mantenimiento" to "Mantener tu peso actual",
                                "Ganar masa muscular" to "Superávit controlado"
                            ).forEach { (item, subtitle) ->
                                VioraOptionCard(
                                    title = item,
                                    subtitle = subtitle,
                                    selected = goal == item,
                                    onClick = { goal = item },
                                    icon = Icons.Default.TrackChanges
                                )
                            }
                        }
                        else -> {
                            if (goal != "Mantenimiento") {
                                VioraTextField(
                                    value = targetWeight,
                                    onValueChange = { targetWeight = it },
                                    label = "Peso objetivo (kg)",
                                    leadingIcon = Icons.Default.MonitorWeight,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = VioraGreenMuted
                                ) {
                                    Text(
                                        "Mantendrás tu peso actual: ${weight.ifBlank { "—" }} kg",
                                        modifier = Modifier.padding(16.dp),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            VioraSectionTitle(title = "Plazo de tu meta")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = deadlineType == DeadlineType.MONTHS,
                                    onClick = { deadlineType = DeadlineType.MONTHS },
                                    label = { Text("Por meses") },
                                    colors = vioraFilterChipColors()
                                )
                                FilterChip(
                                    selected = deadlineType == DeadlineType.DATE,
                                    onClick = { deadlineType = DeadlineType.DATE },
                                    label = { Text("Por fecha") },
                                    colors = vioraFilterChipColors()
                                )
                            }

                            when (deadlineType) {
                                DeadlineType.MONTHS -> {
                                    Text(
                                        "$targetMonths meses",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Slider(
                                        value = targetMonths.toFloat(),
                                        onValueChange = { targetMonths = it.toInt() },
                                        valueRange = 1f..24f,
                                        steps = 22,
                                        colors = SliderDefaults.colors(
                                            thumbColor = VioraGreenDark,
                                            activeTrackColor = VioraGreen
                                        )
                                    )
                                }
                                DeadlineType.DATE -> {
                                    OutlinedButton(
                                        onClick = { showDatePicker = true },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Icon(Icons.Default.CalendarMonth, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(DateUtils.formatShortDate(targetDateMillis))
                                    }
                                }
                            }

                            goalPreview?.let { preview ->
                                GoalPreviewCard(preview = preview, goal = goal)
                            }
                        }
                    }

                    if (isSaving) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = VioraGreen)
                            Text("Guardando tu perfil...", color = VioraTextGray)
                        }
                    }

                    error?.let { VioraErrorBanner(it) }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (step in 1..3) {
                    OutlinedButton(
                        onClick = { viewModel.previousStep() },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(26.dp),
                        enabled = !isSaving
                    ) {
                        Text("Atrás", color = VioraBlack)
                    }
                }
                when (step) {
                    0, 1, 2 -> VioraPrimaryButton(
                        text = "Siguiente",
                        onClick = { viewModel.nextStep() },
                        modifier = Modifier.weight(1f),
                        enabled = when (step) {
                            0 -> age.isNotBlank()
                            1 -> weight.isNotBlank() && height.isNotBlank()
                            else -> true
                        }
                    )
                    else -> VioraPrimaryButton(
                        text = "Crear mi plan automático",
                        onClick = {
                            viewModel.saveProfileAndRecommend(
                                age = age.toIntOrNull() ?: 0,
                                gender = gender,
                                weight = weight.toFloatOrNull() ?: 0f,
                                height = height.toFloatOrNull() ?: 0f,
                                activityLevel = activityLevel,
                                goal = goal,
                                targetWeight = targetWeight.toFloatOrNull() ?: weight.toFloatOrNull() ?: 0f,
                                deadlineType = deadlineType,
                                targetMonths = targetMonths,
                                targetDateMillis = targetDateMillis
                            )
                        },
                        modifier = Modifier.weight(1f),
                        isLoading = isSaving,
                        enabled = !isSaving && when (goal) {
                            "Mantenimiento" -> true
                            else -> targetWeight.isNotBlank()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalPreviewCard(
    preview: com.tecsup.viora.domain.model.WeightGoalPlan,
    goal: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = VioraGreenMuted
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Tu plan calculado", fontWeight = FontWeight.Bold)
            Text("${preview.currentWeightKg} kg → ${preview.targetWeightKg} kg", fontWeight = FontWeight.SemiBold)
            Text("Meta diaria: ${preview.targetCalories} kcal", color = VioraTextGray)
            Text(
                "Macros: P ${preview.macros.proteins}g · G ${preview.macros.fats}g · C ${preview.macros.carbs}g",
                style = MaterialTheme.typography.bodySmall,
                color = VioraTextGray
            )
            if (goal != "Mantenimiento") {
                val changeLabel = when {
                    preview.weeklyWeightChangeKg < 0 -> "${"%.2f".format(kotlin.math.abs(preview.weeklyWeightChangeKg))} kg/sem a perder"
                    preview.weeklyWeightChangeKg > 0 -> "${"%.2f".format(preview.weeklyWeightChangeKg)} kg/sem a ganar"
                    else -> "Sin cambio de peso"
                }
                Text(changeLabel, style = MaterialTheme.typography.bodySmall)
            }
            preview.paceWarning?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
