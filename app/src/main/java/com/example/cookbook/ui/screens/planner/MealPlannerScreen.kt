package com.example.cookbook.ui.screens.planner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cookbook.data.local.SeedData
import com.example.cookbook.data.mapper.toDomain
import com.example.cookbook.domain.model.MealPlan
import com.example.cookbook.domain.model.MealType
import com.example.cookbook.domain.model.Recipe
import com.example.cookbook.domain.model.RecipeCategory
import com.example.cookbook.ui.theme.CookbookTheme
import java.time.LocalDate

@Composable
fun MealPlannerScreen(
    onRecipeClick: (String) -> Unit,
    onNavigateToShoppingList: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MealPlannerViewModel = viewModel(factory = MealPlannerViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    MealPlannerScreenContent(
        uiState = uiState,
        onSelectDate = viewModel::selectDate,
        onPreviousWeek = viewModel::previousWeek,
        onNextWeek = viewModel::nextWeek,
        onGoToCurrentWeek = viewModel::goToCurrentWeek,
        onAssignMeal = viewModel::assignMeal,
        onRemoveMeal = viewModel::removeMeal,
        onClearWeekConfirm = viewModel::clearCurrentWeek,
        onGenerateShoppingList = viewModel::generateShoppingListForWeek,
        onRecipeClick = onRecipeClick,
        onNavigateToShoppingList = onNavigateToShoppingList,
        onMessageShown = viewModel::clearMessage,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealPlannerScreenContent(
    uiState: MealPlannerUiState,
    onSelectDate: (LocalDate) -> Unit,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onGoToCurrentWeek: () -> Unit,
    onAssignMeal: (dateIso: String, mealType: MealType, recipe: Recipe) -> Unit,
    onRemoveMeal: (mealPlanId: String) -> Unit,
    onClearWeekConfirm: () -> Unit,
    onGenerateShoppingList: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onNavigateToShoppingList: () -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var activePickerSlot by remember { mutableStateOf<Pair<String, MealType>?>(null) }
    var showClearWeekDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.snackbarMessage, uiState.errorMessage) {
        val message = uiState.snackbarMessage ?: uiState.errorMessage
        if (message != null) {
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = if (uiState.showGoToShoppingAction) "Zakupy" else null,
                duration = SnackbarDuration.Short
            )
            onMessageShown()
            if (result == SnackbarResult.ActionPerformed) {
                onNavigateToShoppingList()
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Planer posiłków") },
                actions = {
                    if (!uiState.isCurrentWeek) {
                        TextButton(onClick = onGoToCurrentWeek) {
                            Text("Dzisiaj")
                        }
                    }
                    IconButton(
                        onClick = { showClearWeekDialog = true },
                        enabled = uiState.plannedMealsCount > 0
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = "Wyczyść plan tygodnia"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            val selectedDay = uiState.selectedDayPlan

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "week_header") {
                    WeekSelectorCard(
                        weekRangeLabel = uiState.weekRangeLabel,
                        plannedMealsCount = uiState.plannedMealsCount,
                        onPreviousWeek = onPreviousWeek,
                        onNextWeek = onNextWeek
                    )
                }

                item(key = "days_strip") {
                    WeekDaysStrip(
                        days = uiState.days,
                        selectedDate = uiState.selectedDate,
                        onSelectDate = onSelectDate
                    )
                }

                if (selectedDay != null) {
                    item(key = "selected_day_title") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${selectedDay.dayName}, ${selectedDay.formattedDate}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${selectedDay.mealsByType.size}/${MealType.entries.size} posiłków",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    items(
                        items = MealType.entries,
                        key = { "${selectedDay.isoDate}-${it.name}" }
                    ) { mealType ->
                        val assignedPlan = selectedDay.mealsByType[mealType]
                        MealSlotCard(
                            mealType = mealType,
                            assignedPlan = assignedPlan,
                            onAssignClick = { activePickerSlot = selectedDay.isoDate to mealType },
                            onOpenRecipeClick = { recipeId -> onRecipeClick(recipeId) },
                            onRemoveClick = { planId -> onRemoveMeal(planId) }
                        )
                    }
                }

                item(key = "generate_shopping_list") {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onGenerateShoppingList,
                        enabled = !uiState.isGeneratingShoppingList,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        if (uiState.isGeneratingShoppingList) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.AddShoppingCart,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Wygeneruj listę zakupów z tego tygodnia")
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    activePickerSlot?.let { (dateIso, mealType) ->
        RecipePickerBottomSheet(
            mealType = mealType,
            recipes = uiState.availableRecipes,
            onSelectRecipe = { recipe ->
                onAssignMeal(dateIso, mealType, recipe)
                activePickerSlot = null
            },
            onDismiss = { activePickerSlot = null }
        )
    }

    if (showClearWeekDialog) {
        AlertDialog(
            onDismissRequest = { showClearWeekDialog = false },
            title = { Text("Wyczyść plan tygodnia") },
            text = {
                Text("Czy na pewno chcesz usunąć wszystkie zaplanowane posiłki z tygodnia ${uiState.weekRangeLabel}?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearWeekDialog = false
                        onClearWeekConfirm()
                    }
                ) {
                    Text("Wyczyść", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearWeekDialog = false }) {
                    Text("Anuluj")
                }
            }
        )
    }
}

@Composable
private fun WeekSelectorCard(
    weekRangeLabel: String,
    plannedMealsCount: Int,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPreviousWeek) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Poprzedni tydzień"
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = weekRangeLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Zaplanowane w tygodniu: $plannedMealsCount",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onNextWeek) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Następny tydzień"
                )
            }
        }
    }
}

@Composable
private fun WeekDaysStrip(
    days: List<DayPlanUiModel>,
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        days.forEach { day ->
            val isSelected = day.date == selectedDate
            val containerColor = when {
                isSelected -> MaterialTheme.colorScheme.primary
                day.isToday -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surface
            }
            val contentColor = when {
                isSelected -> MaterialTheme.colorScheme.onPrimary
                day.isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> MaterialTheme.colorScheme.onSurface
            }
            val border = if (!isSelected) {
                BorderStroke(
                    width = 1.dp,
                    color = if (day.isToday) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                )
            } else {
                null
            }

            Surface(
                onClick = { onSelectDate(day.date) },
                shape = MaterialTheme.shapes.medium,
                color = containerColor,
                contentColor = contentColor,
                border = border,
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = day.shortDayName,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                    Text(
                        text = day.dayNumber,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (day.mealsByType.isNotEmpty()) "${day.mealsByType.size}•" else "—",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                        } else if (day.mealsByType.isNotEmpty()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MealSlotCard(
    mealType: MealType,
    assignedPlan: MealPlan?,
    onAssignClick: () -> Unit,
    onOpenRecipeClick: (String) -> Unit,
    onRemoveClick: (String) -> Unit
) {
    if (assignedPlan != null) {
        ElevatedCard(
            onClick = { onOpenRecipeClick(assignedPlan.recipeId) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = mealType.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = assignedPlan.recipeTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onAssignClick) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Zmień przepis dla: ${mealType.displayName}"
                    )
                }
                IconButton(onClick = { onRemoveClick(assignedPlan.id) }) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Usuń z planu: ${mealType.displayName}"
                    )
                }
            }
        }
    } else {
        OutlinedCard(
            onClick = onAssignClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mealType.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Brak zaplanowanego posiłku",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Dodaj",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecipePickerBottomSheet(
    mealType: MealType,
    recipes: List<Recipe>,
    onSelectRecipe: (Recipe) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<RecipeCategory?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val filteredRecipes = remember(recipes, searchQuery, selectedCategory) {
        val query = searchQuery.trim().lowercase()
        recipes.filter { recipe ->
            val matchesCategory = selectedCategory == null || recipe.category == selectedCategory
            val matchesQuery = query.isEmpty() ||
                    recipe.title.lowercase().contains(query) ||
                    recipe.ingredients.any { it.name.lowercase().contains(query) }
            matchesCategory && matchesQuery
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Wybierz przepis: ${mealType.displayName}",
                style = MaterialTheme.typography.titleLarge
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Szukaj przepisu...") },
                leadingIcon = {
                    Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(imageVector = Icons.Filled.Close, contentDescription = "Wyczyść")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("Wszystkie") }
                )
                RecipeCategory.entries.forEach { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = {
                            selectedCategory = if (selectedCategory == category) null else category
                        },
                        label = { Text(category.displayName) }
                    )
                }
            }

            if (filteredRecipes.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestaurantMenu,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Brak pasujących przepisów",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items = filteredRecipes, key = { it.id }) { recipe ->
                        OutlinedCard(
                            onClick = { onSelectRecipe(recipe) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = recipe.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = recipe.category.displayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Outlined.Schedule,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text(
                                                text = "${recipe.prepTimeMinutes} min",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Wybierz ${recipe.title}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MealPlannerScreenPreview() {
    val today = LocalDate.of(2026, 12, 2)
    val monday = LocalDate.of(2026, 11, 30)
    val sampleRecipes = SeedData.initialRecipes().map { it.toDomain() }
    val days = (0L..6L).map { offset ->
        val date = monday.plusDays(offset)
        DayPlanUiModel(
            date = date,
            isoDate = date.toString(),
            dayName = date.dayOfWeek.polishFullName(),
            shortDayName = date.dayOfWeek.polishShortName(),
            dayNumber = date.dayOfMonth.toString(),
            formattedDate = "%02d.%02d".format(date.dayOfMonth, date.monthValue),
            isToday = date == today,
            mealsByType = if (date == today) {
                mapOf(
                    MealType.BREAKFAST to MealPlan(
                        id = "mp-1",
                        date = date.toString(),
                        mealType = MealType.BREAKFAST,
                        recipeId = sampleRecipes.first().id,
                        recipeTitle = sampleRecipes.first().title
                    )
                )
            } else {
                emptyMap()
            }
        )
    }

    CookbookTheme {
        MealPlannerScreenContent(
            uiState = MealPlannerUiState(
                weekStartDate = monday,
                weekRangeLabel = "30.11 – 06.12.2026",
                isCurrentWeek = true,
                days = days,
                selectedDate = today,
                availableRecipes = sampleRecipes,
                plannedMealsCount = 1,
                isLoading = false
            ),
            onSelectDate = {},
            onPreviousWeek = {},
            onNextWeek = {},
            onGoToCurrentWeek = {},
            onAssignMeal = { _, _, _ -> },
            onRemoveMeal = {},
            onClearWeekConfirm = {},
            onGenerateShoppingList = {},
            onRecipeClick = {},
            onNavigateToShoppingList = {},
            onMessageShown = {}
        )
    }
}