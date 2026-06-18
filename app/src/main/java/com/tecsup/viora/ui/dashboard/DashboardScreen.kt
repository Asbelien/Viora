package com.tecsup.viora.ui.dashboard

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.launch
import coil.compose.rememberAsyncImagePainter
import com.tecsup.viora.ui.auth.AuthViewModel
import com.tecsup.viora.ui.components.VioraAccentCard
import com.tecsup.viora.ui.components.VioraAvatar
import com.tecsup.viora.ui.components.VioraSectionTitle
import com.tecsup.viora.ui.components.VioraStatusBadge
import com.tecsup.viora.ui.components.VioraDimens
import com.tecsup.viora.domain.model.GoalProgress
import com.tecsup.viora.ui.planner.SelectRecipeDialog
import com.tecsup.viora.util.CalendarDay
import com.tecsup.viora.util.DateUtils
import com.tecsup.viora.ui.theme.*

@Composable
fun DashboardScreen(
    onNavigateToSettings: () -> Unit,
    onNavigateToAiChef: () -> Unit,
    onNavigateToMealDetail: (Int) -> Unit,
    onNavigateToDiscover: () -> Unit,
    onNavigateToProgress: () -> Unit,
    authViewModel: AuthViewModel = hiltViewModel(),
    dashboardViewModel: DashboardViewModel = hiltViewModel()
) {
    val user by authViewModel.user.collectAsState()
    val profile by dashboardViewModel.profile.collectAsState()
    val weekDays by dashboardViewModel.weekDays.collectAsState()
    val selectedDate by dashboardViewModel.selectedDate.collectAsState()
    val todayMeals by dashboardViewModel.todayMeals.collectAsState()
    val stats by dashboardViewModel.stats.collectAsState()
    val goalProgress by dashboardViewModel.goalProgress.collectAsState()
    val isLoadingMeals by dashboardViewModel.isLoadingMeals.collectAsState()
    val availableRecipes by dashboardViewModel.availableRecipes.collectAsState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var showAddDialog by remember { mutableStateOf(false) }
    var selectedMealType by remember { mutableStateOf("Almuerzo") }

    Scaffold(
        containerColor = VioraGray
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                DashboardHeader(
                    userName = user?.name?.takeIf { it.isNotBlank() } ?: "Usuario",
                    userEmail = user?.email.orEmpty(),
                    photoUrl = user?.photoUrl,
                    greeting = DateUtils.greeting(),
                    onProfileClick = onNavigateToSettings,
                    onSettingsClick = onNavigateToSettings,
                    onTodayClick = {
                        dashboardViewModel.goToToday()
                        scope.launch {
                            listState.animateScrollToItem(2)
                        }
                    }
                )
            }
            item {
                Spacer(modifier = Modifier.height(20.dp))
                WeeklyProgressCard(
                    targetCalories = stats.targetCalories,
                    caloriesConsumed = stats.caloriesConsumed,
                    plannedCount = stats.mealsCompleted,
                    mealsTotal = stats.mealsTotal,
                    streakDays = stats.streakDays,
                    goal = profile?.goal ?: "Completa tu perfil"
                )
            }
            goalProgress?.let { progress ->
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    WeightGoalProgressCard(progress = progress)
                }
            }
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        title = "Calorías\nconsumidas",
                        value = stats.caloriesConsumed.toString(),
                        unit = "kcal",
                        icon = Icons.Default.Whatshot,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Racha\nnutricional",
                        value = stats.streakDays.toString(),
                        unit = "días",
                        icon = Icons.Default.Restaurant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onNavigateToAiChef),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = VioraBlack),
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Escanea tu plato",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = VioraWhite
                            )
                            Text(
                                "Fotografía lo que comiste y registramos tu progreso automáticamente",
                                style = MaterialTheme.typography.bodySmall,
                                color = VioraWhite.copy(alpha = 0.75f)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(VioraGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = VioraBlack)
                        }
                    }
                }
            }
            item {
                Spacer(modifier = Modifier.height(24.dp))
                VioraSectionTitle(title = "Tu semana")
                Spacer(modifier = Modifier.height(12.dp))
                CalendarSection(
                    monthLabel = DateUtils.formatMonthYear(selectedDate),
                    weekDays = weekDays,
                    onPreviousWeek = { dashboardViewModel.shiftWeek(-7) },
                    onNextWeek = { dashboardViewModel.shiftWeek(7) },
                    onSelectDate = dashboardViewModel::selectDate
                )
            }
            item {
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VioraSectionTitle(title = if (DateUtils.isSameDay(selectedDate, DateUtils.today())) {
                        "Comidas de hoy"
                    } else {
                        "Comidas del ${DateUtils.formatFullDate(selectedDate)}"
                    })
                    TextButton(onClick = onNavigateToProgress) {
                        Text("Ver progreso", color = VioraGreenDark, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            if (isLoadingMeals && todayMeals.all { it.title == "Preparando tu plan..." }) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = VioraGreen)
                    }
                }
            } else {
                items(todayMeals.size) { index ->
                    val meal = todayMeals[index]
                    TodayMealCard(
                        meal = meal,
                        onClick = {
                            when {
                                meal.completed -> Unit
                                meal.spoonacularId != null -> onNavigateToMealDetail(meal.spoonacularId)
                                !meal.completed -> onNavigateToAiChef()
                            }
                        },
                        onAdd = {
                            selectedMealType = meal.mealType
                            showAddDialog = true
                        },
                        onRemove = { dashboardViewModel.removeMeal(meal.mealType) }
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showAddDialog) {
        SelectRecipeDialog(
            recipes = availableRecipes,
            onDismiss = { showAddDialog = false },
            onSelect = { recipe ->
                dashboardViewModel.addMealFromRecipe(selectedMealType, recipe)
                showAddDialog = false
            },
            onExploreApi = {
                showAddDialog = false
                onNavigateToDiscover()
            }
        )
    }
}

@Composable
fun DashboardHeader(
    userName: String,
    userEmail: String,
    photoUrl: String?,
    greeting: String,
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onTodayClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onProfileClick),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VioraAvatar(
                name = userName,
                email = userEmail,
                photoUrl = photoUrl,
                size = 52.dp,
                onClick = onProfileClick
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.bodySmall,
                    color = VioraTextGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = userName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = VioraBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        HeaderIconButton(Icons.Default.Today, "Ir a hoy", onTodayClick)
        Spacer(modifier = Modifier.width(6.dp))
        HeaderIconButton(Icons.Default.Settings, "Configuración", onSettingsClick)
    }
}

@Composable
private fun HeaderIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .shadow(2.dp, CircleShape)
            .clip(CircleShape)
            .background(VioraWhite)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(20.dp), tint = VioraBlack)
    }
}

@Composable
fun WeightGoalProgressCard(progress: GoalProgress) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(VioraDimens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = VioraWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, VioraBorder.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Tu meta de peso",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                VioraStatusBadge(
                    text = if (progress.onTrack) "En camino" else "Ajustar",
                    positive = progress.onTrack
                )
            }
            Text(
                "${progress.currentWeightKg} kg → ${progress.targetWeightKg} kg",
                fontWeight = FontWeight.SemiBold
            )
            LinearProgressIndicator(
                progress = { progress.timeProgressPercent },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = VioraGreen,
                trackColor = VioraGray
            )
            Text(progress.statusMessage, style = MaterialTheme.typography.bodySmall, color = VioraTextGray)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "Plazo: ${progress.deadlineLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = VioraTextGray
                )
                Text(
                    "${(progress.caloriesAdherencePercent * 100).toInt()}% días en meta",
                    style = MaterialTheme.typography.labelSmall,
                    color = VioraTextGray
                )
            }
        }
    }
}

@Composable
fun WeeklyProgressCard(
    targetCalories: Int,
    caloriesConsumed: Int,
    plannedCount: Int,
    mealsTotal: Int,
    streakDays: Int,
    goal: String
) {
    val progress = if (targetCalories > 0) (caloriesConsumed.toFloat() / targetCalories).coerceIn(0f, 1f)
    else (plannedCount.coerceAtMost(mealsTotal).toFloat() / mealsTotal.coerceAtLeast(1))
    VioraAccentCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = VioraGreen.copy(alpha = 0.4f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.FlashOn,
                            contentDescription = null,
                            tint = VioraBlack,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = goal,
                            style = MaterialTheme.typography.labelSmall,
                            color = VioraBlack
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (targetCalories > 0) {
                        "$caloriesConsumed / $targetCalories kcal hoy"
                    } else {
                        "Completa tu\nperfil nutricional"
                    },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = VioraBlack,
                    lineHeight = 28.sp
                )
            }

            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.size(84.dp),
                    color = VioraGreenDark,
                    strokeWidth = 8.dp,
                    trackColor = VioraWhite
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = streakDays.toString(),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(text = "días racha", style = MaterialTheme.typography.labelSmall, color = VioraTextGray)
                }
            }
        }
    }
}

@Composable
fun StatCard(title: String, value: String, unit: String, icon: ImageVector, modifier: Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VioraWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, VioraBorder.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = VioraTextGray,
                    lineHeight = 18.sp
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(VioraGray, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = VioraTextGray, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = VioraTextGray,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        }
    }
}

@Composable
fun CalendarSection(
    monthLabel: String,
    weekDays: List<CalendarDay>,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onSelectDate: (Long) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VioraWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Row {
                    IconButton(onClick = onPreviousWeek) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Semana anterior", tint = VioraTextGray)
                    }
                    IconButton(onClick = onNextWeek) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Semana siguiente", tint = VioraTextGray)
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(weekDays.size) { index ->
                    val day = weekDays[index]
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    day.isSelected -> VioraGreen
                                    day.isToday -> VioraGreenMuted
                                    else -> Color.Transparent
                                }
                            )
                            .clickable { onSelectDate(day.dateMillis) }
                            .padding(vertical = 10.dp, horizontal = 14.dp)
                    ) {
                        Text(
                            text = day.dayLetter,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (day.isSelected) VioraBlack else VioraTextMuted
                        )
                        Text(
                            text = day.dayNumber.toString().padStart(2, '0'),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (day.isSelected) VioraBlack else VioraTextGray
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TodayMealCard(
    meal: TodayMealUi,
    onClick: () -> Unit,
    onAdd: () -> Unit = {},
    onRemove: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .then(if (meal.isPlanned || meal.completed) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                meal.completed -> VioraGreen.copy(alpha = 0.35f)
                meal.isPlanned -> VioraGreenMuted
                else -> VioraWhite
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, VioraBorder.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (meal.imageUrl != null) {
                Image(
                    painter = rememberAsyncImagePainter(meal.imageUrl),
                    contentDescription = null,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = meal.mealType,
                    style = MaterialTheme.typography.labelLarge,
                    color = VioraTextGray
                )
                Text(
                    text = meal.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = VioraBlack,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = meal.subtitle, style = MaterialTheme.typography.bodySmall, color = VioraTextGray)
                if (meal.calories > 0 && meal.isPlanned) {
                    Text(
                        "${meal.calories} kcal",
                        style = MaterialTheme.typography.labelSmall,
                        color = VioraGreenDark,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            when {
                !meal.isPlanned && meal.title.contains("Preparando") -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.dp,
                        color = VioraGreen
                    )
                }
                !meal.isPlanned -> {
                    IconButton(
                        onClick = onAdd,
                        modifier = Modifier
                            .size(40.dp)
                            .background(VioraGreen, RoundedCornerShape(12.dp))
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Asignar", tint = VioraBlack, modifier = Modifier.size(20.dp))
                    }
                }
                meal.isPlanned && !meal.completed -> {
                    IconButton(onClick = onRemove) {
                        Icon(Icons.Default.Delete, contentDescription = "Quitar", tint = VioraErrorText, modifier = Modifier.size(22.dp))
                    }
                }
                meal.completed -> {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VioraGreenDark, modifier = Modifier.size(28.dp))
                }
            }
        }
    }
}
