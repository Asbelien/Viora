package com.tecsup.viora.ui.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tecsup.viora.domain.model.MealPlan
import com.tecsup.viora.domain.model.Recipe
import com.tecsup.viora.ui.auth.AuthViewModel
import com.tecsup.viora.ui.components.VioraEmbeddedHeader
import com.tecsup.viora.ui.components.VioraTopBar
import com.tecsup.viora.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun PlannerScreen(
    onNavigateBack: () -> Unit,
    onNavigateToDiscoverMeals: () -> Unit,
    onNavigateToMealDetail: (Int) -> Unit,
    embedded: Boolean = false,
    viewModel: PlannerViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val authUser by authViewModel.user.collectAsState()
    val meals by viewModel.meals.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val availableRecipes by viewModel.availableRecipes.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var selectedMealType by remember { mutableStateOf("Almuerzo") }

    val dateFormatter = remember { SimpleDateFormat("EEEE, dd MMMM", Locale("es", "ES")) }
    val mealTypes = listOf("Desayuno", "Almuerzo", "Cena")

    LaunchedEffect(authUser, selectedDate) {
        authUser?.let { viewModel.loadMealsForDate(it.id, selectedDate) }
    }

    Scaffold(
        containerColor = VioraGray,
        topBar = {
            if (!embedded) {
                VioraTopBar(title = "Mi plan", onNavigateBack = onNavigateBack)
            } else {
                VioraEmbeddedHeader(
                    title = "Mi plan",
                    subtitle = "Organiza desayuno, almuerzo y cena"
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = VioraWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, VioraBorder.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { viewModel.shiftDate(-1) }) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Día anterior")
                    }
                    Text(
                        text = dateFormatter.format(Date(selectedDate)).replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    IconButton(onClick = { viewModel.shiftDate(1) }) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Día siguiente")
                    }
                }
            }

            if (!embedded) {
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(
                    onClick = onNavigateToDiscoverMeals,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Explorar recetas para asignar", color = VioraGreenDark, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(mealTypes) { type ->
                    val meal = meals.find { it.mealType == type }
                    MealTypeCard(
                        type = type,
                        meal = meal,
                        onAdd = {
                            selectedMealType = type
                            showAddDialog = true
                        },
                        onRemove = {
                            authUser?.let { viewModel.removeMeal(it.id, selectedDate, type) }
                        },
                        onOpen = {
                            meal?.spoonacularId?.let(onNavigateToMealDetail)
                        }
                    )
                }
            }
        }

        if (showAddDialog) {
            SelectRecipeDialog(
                recipes = availableRecipes,
                onDismiss = { showAddDialog = false },
                onSelect = { recipe ->
                    authUser?.let { viewModel.addMeal(it.id, selectedDate, selectedMealType, recipe) }
                    showAddDialog = false
                },
                onExploreApi = {
                    showAddDialog = false
                    onNavigateToDiscoverMeals()
                }
            )
        }
    }
}

@Composable
fun MealTypeCard(
    type: String,
    meal: MealPlan?,
    onAdd: () -> Unit,
    onRemove: () -> Unit,
    onOpen: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (meal?.spoonacularId != null) Modifier.clickable(onClick = onOpen) else Modifier),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (meal != null) VioraGreenMuted else VioraWhite
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = type,
                    style = MaterialTheme.typography.labelLarge,
                    color = VioraTextGray
                )
                Text(
                    text = meal?.recipeName ?: "Sin asignar",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (meal != null) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = if (meal != null) VioraBlack else VioraTextMuted
                )
                if (meal?.spoonacularId != null) {
                    Text(
                        "Toca para ver cómo prepararlo",
                        style = MaterialTheme.typography.bodySmall,
                        color = VioraGreenDark
                    )
                }
            }
            if (meal == null) {
                IconButton(
                    onClick = onAdd,
                    modifier = Modifier.background(VioraGreen, RoundedCornerShape(12.dp))
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Asignar", tint = VioraBlack)
                }
            } else {
                IconButton(onClick = onRemove) {
                    Icon(Icons.Default.Delete, contentDescription = "Quitar", tint = VioraErrorText)
                }
            }
        }
    }
}

@Composable
fun SelectRecipeDialog(
    recipes: List<Recipe>,
    onDismiss: () -> Unit,
    onSelect: (Recipe) -> Unit,
    onExploreApi: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = VioraWhite,
        title = {
            Text("Seleccionar receta", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onExploreApi, modifier = Modifier.fillMaxWidth()) {
                    Text("Explorar recetas", color = VioraGreenDark, fontWeight = FontWeight.Bold)
                }
                if (recipes.isEmpty()) {
                    Text("No tienes recetas guardadas. Explora y añade platillos a tu plan.", color = VioraTextGray)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                        items(recipes) { recipe ->
                            ListItem(
                                headlineContent = { Text(recipe.name) },
                                supportingContent = { Text("${recipe.calories} kcal", color = VioraTextGray) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(recipe) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = VioraTextGray) }
        }
    )
}
