package com.tecsup.viora.ui.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tecsup.viora.domain.model.DeadlineType
import com.tecsup.viora.ui.auth.AuthViewModel
import com.tecsup.viora.ui.components.*
import com.tecsup.viora.ui.theme.*
import com.tecsup.viora.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onNavigateBack: () -> Unit,
    nutritionViewModel: NutritionViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val authUser by authViewModel.user.collectAsState()
    val profile by nutritionViewModel.profile.collectAsState()

    var age by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    var targetWeight by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("Masculino") }
    var activityLevel by remember { mutableStateOf("Sedentario") }
    var goal by remember { mutableStateOf("Mantenimiento") }
    var deadlineType by remember { mutableStateOf(DeadlineType.MONTHS) }
    var targetMonths by remember { mutableIntStateOf(4) }
    var targetDateMillis by remember { mutableLongStateOf(DateUtils.addMonths(DateUtils.today(), 4)) }
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(authUser) {
        authUser?.let { nutritionViewModel.loadProfile(it.id) }
    }

    LaunchedEffect(profile) {
        profile?.let {
            age = it.age.toString()
            weight = it.weight.toString()
            height = it.height.toString()
            targetWeight = it.targetWeightKg.toString().takeIf { w -> w != "0.0" } ?: it.weight.toString()
            gender = it.gender
            activityLevel = it.activityLevel
            goal = it.goal
            deadlineType = runCatching {
                DeadlineType.valueOf(it.deadlineType)
            }.getOrDefault(DeadlineType.MONTHS)
            targetMonths = it.targetMonths.coerceAtLeast(1)
            targetDateMillis = it.targetDateMillis.takeIf { d -> d > 0 }
                ?: DateUtils.addMonths(DateUtils.today(), targetMonths)
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = targetDateMillis)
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

    Scaffold(
        containerColor = VioraGray,
        topBar = { VioraTopBar(title = "Mi perfil", onNavigateBack = onNavigateBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            VioraTextField(value = age, onValueChange = { age = it }, label = "Edad")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                VioraTextField(value = weight, onValueChange = { weight = it }, label = "Peso actual (kg)", modifier = Modifier.weight(1f))
                VioraTextField(value = height, onValueChange = { height = it }, label = "Altura (cm)", modifier = Modifier.weight(1f))
            }

            if (goal != "Mantenimiento") {
                VioraTextField(value = targetWeight, onValueChange = { targetWeight = it }, label = "Peso objetivo (kg)")
            }

            VioraSectionTitle(title = "Género")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Masculino", "Femenino").forEach { item ->
                    FilterChip(
                        selected = gender == item,
                        onClick = { gender = item },
                        label = { Text(item) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VioraGreen,
                            selectedLabelColor = VioraBlack
                        )
                    )
                }
            }

            VioraSectionTitle(title = "Nivel de actividad")
            val activities = listOf("Sedentario", "Ligero", "Moderado", "Intenso")
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                activities.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        RadioButton(
                            selected = activityLevel == item,
                            onClick = { activityLevel = item },
                            colors = RadioButtonDefaults.colors(selectedColor = VioraGreenDark)
                        )
                        Text(item, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            VioraSectionTitle(title = "Objetivo")
            val goals = listOf("Bajar peso", "Mantenimiento", "Ganar masa muscular")
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                goals.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = goal == item,
                            onClick = { goal = item },
                            colors = RadioButtonDefaults.colors(selectedColor = VioraGreenDark)
                        )
                        Text(item, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            VioraSectionTitle(title = "Plazo de la meta")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = deadlineType == DeadlineType.MONTHS,
                    onClick = { deadlineType = DeadlineType.MONTHS },
                    label = { Text("Por meses") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VioraGreen,
                        selectedLabelColor = VioraBlack
                    )
                )
                FilterChip(
                    selected = deadlineType == DeadlineType.DATE,
                    onClick = { deadlineType = DeadlineType.DATE },
                    label = { Text("Por fecha") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VioraGreen,
                        selectedLabelColor = VioraBlack
                    )
                )
            }

            when (deadlineType) {
                DeadlineType.MONTHS -> {
                    Text("$targetMonths meses", fontWeight = FontWeight.Bold)
                    Slider(
                        value = targetMonths.toFloat(),
                        onValueChange = { targetMonths = it.toInt() },
                        valueRange = 1f..24f,
                        steps = 22,
                        colors = SliderDefaults.colors(thumbColor = VioraGreenDark, activeTrackColor = VioraGreen)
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

            VioraPrimaryButton(
                text = "Guardar perfil",
                onClick = {
                    authUser?.let {
                        nutritionViewModel.saveProfile(
                            userId = it.id,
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
                        onNavigateBack()
                    }
                }
            )

            profile?.let { current ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = VioraGreenMuted),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Tus objetivos calculados",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        NutritionRow("Meta diaria", "${current.targetCalories} kcal")
                        NutritionRow("Proteínas", "${current.targetProteins} g")
                        NutritionRow("Grasas", "${current.targetFats} g")
                        NutritionRow("Carbohidratos", "${current.targetCarbs} g")
                        if (current.targetWeightKg > 0f) {
                            NutritionRow("Peso objetivo", "${current.targetWeightKg} kg")
                        }
                        if (current.weeklyWeightChangeKg != 0f) {
                            NutritionRow(
                                "Ritmo semanal",
                                "${"%.2f".format(kotlin.math.abs(current.weeklyWeightChangeKg))} kg/sem"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NutritionRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = VioraTextGray)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
    }
}
