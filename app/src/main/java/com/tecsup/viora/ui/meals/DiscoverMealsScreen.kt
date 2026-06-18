package com.tecsup.viora.ui.meals

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.tecsup.viora.domain.model.RecommendedMeal
import com.tecsup.viora.ui.components.VioraEmbeddedHeader
import com.tecsup.viora.ui.components.VioraEmptyState
import com.tecsup.viora.ui.components.VioraErrorBanner
import com.tecsup.viora.ui.components.VioraTextField
import com.tecsup.viora.ui.components.VioraTopBar
import com.tecsup.viora.ui.components.vioraFilterChipColors
import com.tecsup.viora.ui.theme.*

@Composable
fun DiscoverMealsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToMealDetail: (Int) -> Unit,
    embedded: Boolean = false,
    viewModel: DiscoverMealsViewModel = hiltViewModel()
) {
    val meals by viewModel.meals.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("Para ti") }

    Scaffold(
        containerColor = VioraGray,
        topBar = {
            if (!embedded) {
                VioraTopBar(title = "Explorar recetas", onNavigateBack = onNavigateBack)
            } else {
                VioraEmbeddedHeader(
                    title = "Explorar",
                    subtitle = "Recetas en español · TheMealDB"
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                VioraTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = "Buscar platillos",
                    leadingIcon = Icons.Default.Search,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            selectedFilter = "Búsqueda"
                            viewModel.search(searchQuery)
                        }
                    )
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(viewModel.quickFilters) { filter ->
                        FilterChip(
                            selected = selectedFilter == filter.label,
                            onClick = {
                                selectedFilter = filter.label
                                if (filter.label == "Para ti") viewModel.loadForYou()
                                else viewModel.applyFilter(filter.filter)
                            },
                            label = { Text(filter.label) },
                            colors = vioraFilterChipColors()
                        )
                    }
                }

                error?.let {
                    VioraErrorBanner(message = it)
                }
            }

            when {
                isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = VioraGreen)
                    }
                }
                meals.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        VioraEmptyState(
                            emoji = "🍽️",
                            title = "Sin platillos",
                            subtitle = "Prueba otra búsqueda o el filtro Para ti."
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(meals, key = { it.id ?: it.title.hashCode() }) { meal ->
                            MealCard(meal = meal,                             onClick = {
                                meal.id?.takeIf { it > 0 }?.let(onNavigateToMealDetail)
                            })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MealCard(meal: RecommendedMeal, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = (meal.id ?: 0) > 0, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VioraWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, VioraBorder.copy(alpha = 0.55f))
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = meal.imageUrl,
                contentDescription = meal.title,
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(VioraGreenMuted),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = meal.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = VioraBlack,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                meal.readyInMinutes?.let { minutes ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.AccessTime,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = VioraTextGray
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("$minutes min", style = MaterialTheme.typography.bodySmall, color = VioraTextGray)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Ver receta y preparar",
                    style = MaterialTheme.typography.labelMedium,
                    color = VioraGreenDark,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
