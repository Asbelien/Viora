package com.tecsup.viora.ui.meals

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.tecsup.viora.ui.components.VioraErrorBanner
import com.tecsup.viora.ui.components.VioraPrimaryButton
import com.tecsup.viora.ui.components.VioraTopBar
import com.tecsup.viora.ui.theme.*
import com.tecsup.viora.util.ParsedIngredient
import com.tecsup.viora.util.RecipeTextFormatter

@Composable
fun MealDetailScreen(
    spoonacularId: Int,
    onNavigateBack: () -> Unit,
    viewModel: MealDetailViewModel = hiltViewModel()
) {
    val recipe by viewModel.recipe.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val actionMessage by viewModel.actionMessage.collectAsState()
    val isEnriching by viewModel.isEnriching.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()

    var servings by remember(recipe?.id) { mutableIntStateOf(recipe?.servings ?: 2) }
    var showCookingMode by remember { mutableStateOf(false) }
    var showMealTypeDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val scaled = remember(recipe, servings) { viewModel.scaledRecipe(servings) }
    val cookingSteps = remember(scaled?.instructions) {
        RecipeTextFormatter.parseCookingSteps(scaled?.instructions.orEmpty())
    }

    LaunchedEffect(spoonacularId) {
        viewModel.loadRecipe(spoonacularId)
    }

    LaunchedEffect(recipe?.servings) {
        recipe?.servings?.let { servings = it }
    }

    LaunchedEffect(actionMessage) {
        actionMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearActionMessage()
        }
    }

    if (showCookingMode && scaled != null) {
        CookingModeDialog(
            title = scaled.title,
            steps = cookingSteps,
            onDismiss = { showCookingMode = false }
        )
    }

    if (showMealTypeDialog) {
        AlertDialog(
            onDismissRequest = { showMealTypeDialog = false },
            title = { Text("¿Para qué comida?", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    listOf("Desayuno", "Almuerzo", "Cena").forEach { type ->
                        TextButton(onClick = {
                            viewModel.addToPlanner(type, servings = servings)
                            showMealTypeDialog = false
                        }) { Text(type) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showMealTypeDialog = false }) { Text("Cancelar") }
            }
        )
    }

    Scaffold(
        containerColor = VioraGray,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            VioraTopBar(title = "Receta", onNavigateBack = onNavigateBack)
        }
    ) { padding ->
        when {
            isLoading && recipe == null -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = VioraGreen)
                    Spacer(Modifier.height(12.dp))
                    Text("Cargando receta...", color = VioraTextGray)
                }
            }
            error != null -> Column(Modifier.padding(padding).padding(16.dp)) {
                VioraErrorBanner(message = error ?: "Error")
            }
            scaled != null -> {
                val current = scaled
                val parsedIngredients = remember(current.ingredients) {
                    current.ingredients.map { RecipeTextFormatter.parseIngredient(it) }
                }
                val imageHeight = (LocalConfiguration.current.screenHeightDp * 0.28f).dp.coerceIn(160.dp, 220.dp)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(imageHeight)
                            .background(VioraWhite),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = current.imageUrl,
                            contentDescription = current.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(imageHeight)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentScale = ContentScale.Fit
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = current.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = VioraBlack,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (isEnriching) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = VioraGreenMuted
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = VioraGreenDark
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        "Mejorando traducción al español...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VioraBlack
                                    )
                                }
                            }
                        }

                        if (current.summary.isNotBlank()) {
                            Text(
                                text = current.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = VioraTextGray,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            InfoChip(Icons.Default.AccessTime, "${current.readyInMinutes} min")
                            InfoChip(Icons.Default.Restaurant, "$servings porciones")
                        }

                        ServingsCard(servings = servings, onDecrease = {
                            if (servings > 1) servings--
                        }, onIncrease = {
                            if (servings < 12) servings++
                        })

                        NutritionCard(
                            calories = current.calories,
                            proteins = current.proteins,
                            fats = current.fats,
                            carbs = current.carbs
                        )

                        IngredientsSection(ingredients = parsedIngredients)

                        PreparationSection(steps = cookingSteps)

                        if (cookingSteps.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { showCookingMode = true },
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                shape = RoundedCornerShape(26.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = VioraBlack)
                            ) {
                                Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Modo cocina paso a paso", fontWeight = FontWeight.SemiBold)
                            }
                        }

                        VioraPrimaryButton(
                            text = "Añadir al plan de hoy",
                            onClick = { showMealTypeDialog = true },
                            isLoading = isSaving
                        )

                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ServingsCard(servings: Int, onDecrease: () -> Unit, onIncrease: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VioraWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Porciones", fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledIconButton(
                    onClick = onDecrease,
                    modifier = Modifier.size(36.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = VioraGreenMuted,
                        contentColor = VioraBlack
                    )
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Menos", modifier = Modifier.size(18.dp))
                }
                Text(
                    "$servings",
                    modifier = Modifier.padding(horizontal = 16.dp),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                FilledIconButton(
                    onClick = onIncrease,
                    modifier = Modifier.size(36.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = VioraGreen,
                        contentColor = VioraBlack
                    )
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Más", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun NutritionCard(calories: Int, proteins: Int, fats: Int, carbs: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VioraGreenMuted),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Información nutricional (estimada)", fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NutrientPill("Calorías", "$calories", "kcal", Modifier.weight(1f))
                NutrientPill("Proteínas", "$proteins", "g", Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NutrientPill("Grasas", "$fats", "g", Modifier.weight(1f))
                NutrientPill("Carbos", "$carbs", "g", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun NutrientPill(label: String, value: String, unit: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = VioraWhite.copy(alpha = 0.85f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = VioraTextGray)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.width(2.dp))
                Text(unit, style = MaterialTheme.typography.labelSmall, color = VioraTextGray)
            }
        }
    }
}

@Composable
private fun IngredientsSection(ingredients: List<ParsedIngredient>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VioraWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader(
                icon = Icons.Default.ListAlt,
                title = "Ingredientes",
                badge = "${ingredients.size}"
            )
            ingredients.forEachIndexed { index, ingredient ->
                if (index > 0) {
                    HorizontalDivider(color = VioraGreenMuted, thickness = 1.dp)
                }
                IngredientRow(ingredient = ingredient)
            }
        }
    }
}

@Composable
private fun IngredientRow(ingredient: ParsedIngredient) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(VioraGreen)
        )
        Spacer(Modifier.width(12.dp))
        if (!ingredient.quantity.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = VioraGreenMuted
            ) {
                Text(
                    text = ingredient.quantity,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = VioraBlack
                )
            }
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = ingredient.name,
            style = MaterialTheme.typography.bodyLarge,
            color = VioraBlack,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PreparationSection(steps: List<String>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VioraWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader(
                icon = Icons.Default.MenuBook,
                title = "Preparación",
                badge = if (steps.isNotEmpty()) "${steps.size} pasos" else null
            )
            if (steps.isEmpty()) {
                Text(
                    "No hay instrucciones disponibles para esta receta.",
                    color = VioraTextGray,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                steps.forEachIndexed { index, step ->
                    PreparationStepCard(stepNumber = index + 1, step = step)
                    if (index < steps.lastIndex) Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
private fun PreparationStepCard(stepNumber: Int, step: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(VioraGray, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(VioraGreen),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$stepNumber",
                fontWeight = FontWeight.Bold,
                color = VioraBlack,
                style = MaterialTheme.typography.labelLarge
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = step,
            style = MaterialTheme.typography.bodyLarge,
            color = VioraBlack,
            lineHeight = 24.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    badge: String?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = VioraGreenDark, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        badge?.let {
            Surface(shape = RoundedCornerShape(12.dp), color = VioraGreenMuted) {
                Text(
                    text = it,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = VioraBlack
                )
            }
        }
    }
}

@Composable
private fun CookingModeDialog(title: String, steps: List<String>, onDismiss: () -> Unit) {
    if (steps.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Sin pasos") },
            text = { Text("Esta receta no tiene instrucciones de preparación.") },
            confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
        )
        return
    }

    var stepIndex by remember { mutableIntStateOf(0) }
    val progress = (stepIndex + 1).toFloat() / steps.size

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(28.dp),
            color = VioraWhite
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(VioraGreen)
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Modo cocina",
                                style = MaterialTheme.typography.labelLarge,
                                color = VioraBlack.copy(alpha = 0.7f)
                            )
                            Text(
                                title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = VioraBlack,
                                maxLines = 2
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = VioraBlack)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = VioraBlack.copy(alpha = 0.25f),
                        trackColor = VioraWhite.copy(alpha = 0.4f)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Paso ${stepIndex + 1} de ${steps.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = VioraBlack.copy(alpha = 0.75f)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    steps.forEachIndexed { index, _ ->
                        val active = index == stepIndex
                        val done = index < stepIndex
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(if (active) 12.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        active -> VioraGreen
                                        done -> VioraGreenDark
                                        else -> VioraGreenMuted
                                    }
                                )
                                .clickable { stepIndex = index }
                        )
                    }
                }

                AnimatedContent(
                    targetState = stepIndex,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    transitionSpec = {
                        (slideInHorizontally { it } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it } + fadeOut())
                    },
                    label = "cooking_step"
                ) { index ->
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = String.format("%02d", index + 1),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = VioraGreenDark
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = steps[index],
                            style = MaterialTheme.typography.bodyLarge,
                            lineHeight = 28.sp,
                            color = VioraBlack
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VioraPrimaryButton(
                        text = if (stepIndex < steps.lastIndex) "Siguiente paso" else "¡Listo!",
                        onClick = {
                            if (stepIndex < steps.lastIndex) stepIndex++ else onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (stepIndex > 0) {
                        OutlinedButton(
                            onClick = { stepIndex-- },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Icon(Icons.Default.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Paso anterior", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Surface(shape = RoundedCornerShape(12.dp), color = VioraWhite) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = VioraTextGray)
            Spacer(Modifier.width(6.dp))
            Text(text, style = MaterialTheme.typography.bodySmall)
        }
    }
}
