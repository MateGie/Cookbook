package com.example.cookbook.ui.screens.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.cookbook.domain.model.MealPlan
import com.example.cookbook.domain.model.MealType
import com.example.cookbook.domain.model.Recipe
import com.example.cookbook.domain.repository.MealPlanRepository
import com.example.cookbook.domain.repository.RecipeRepository
import com.example.cookbook.domain.repository.ShoppingListRepository
import com.example.cookbook.ui.common.cookbookContainer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

data class DayPlanUiModel(
    val date: LocalDate,
    val isoDate: String,
    val dayName: String,
    val shortDayName: String,
    val dayNumber: String,
    val formattedDate: String,
    val isToday: Boolean,
    val mealsByType: Map<MealType, MealPlan>
)

data class MealPlannerUiState(
    val weekStartDate: LocalDate = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
    val weekRangeLabel: String = "",
    val isCurrentWeek: Boolean = true,
    val days: List<DayPlanUiModel> = emptyList(),
    val selectedDate: LocalDate = LocalDate.now(),
    val availableRecipes: List<Recipe> = emptyList(),
    val plannedMealsCount: Int = 0,
    val isLoading: Boolean = true,
    val isGeneratingShoppingList: Boolean = false,
    val snackbarMessage: String? = null,
    val showGoToShoppingAction: Boolean = false,
    val errorMessage: String? = null
) {
    val selectedDayPlan: DayPlanUiModel?
        get() = days.firstOrNull { it.date == selectedDate } ?: days.firstOrNull()
}

private data class MealPlannerTransientState(
    val isGeneratingShoppingList: Boolean = false,
    val snackbarMessage: String? = null,
    val showGoToShoppingAction: Boolean = false,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class MealPlannerViewModel(
    private val mealPlanRepository: MealPlanRepository,
    private val recipeRepository: RecipeRepository,
    private val shoppingListRepository: ShoppingListRepository,
    private val todayProvider: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {

    private val initialToday = todayProvider()
    private val initialMonday = initialToday.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    private val weekStartFlow = MutableStateFlow(initialMonday)
    private val selectedDateFlow = MutableStateFlow(initialToday)
    private val transientState = MutableStateFlow(MealPlannerTransientState())

    private val weekPlansFlow = weekStartFlow.flatMapLatest { monday ->
        val startIso = monday.toString()
        val endIso = monday.plusDays(6).toString()
        mealPlanRepository.observeMealPlansInRange(startIso, endIso)
    }

    val uiState: StateFlow<MealPlannerUiState> = combine(
        weekStartFlow,
        selectedDateFlow,
        weekPlansFlow,
        recipeRepository.observeAllRecipes(),
        transientState
    ) { monday, selectedDate, plans, recipes, local ->
        val today = todayProvider()
        val currentWeekMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val plansByDate = plans.groupBy { it.date }

        val days = (0L..6L).map { offset ->
            val date = monday.plusDays(offset)
            val iso = date.toString()
            val dayMeals = plansByDate[iso].orEmpty().associateBy { it.mealType }
            DayPlanUiModel(
                date = date,
                isoDate = iso,
                dayName = date.dayOfWeek.polishFullName(),
                shortDayName = date.dayOfWeek.polishShortName(),
                dayNumber = date.dayOfMonth.toString(),
                formattedDate = date.format(DAY_MONTH_FORMATTER),
                isToday = date == today,
                mealsByType = dayMeals
            )
        }

        val sunday = monday.plusDays(6)
        val rangeLabel = "${monday.format(DAY_MONTH_FORMATTER)} – ${sunday.format(FULL_DATE_FORMATTER)}"

        MealPlannerUiState(
            weekStartDate = monday,
            weekRangeLabel = rangeLabel,
            isCurrentWeek = monday == currentWeekMonday,
            days = days,
            selectedDate = selectedDate,
            availableRecipes = recipes,
            plannedMealsCount = plans.size,
            isLoading = false,
            isGeneratingShoppingList = local.isGeneratingShoppingList,
            snackbarMessage = local.snackbarMessage,
            showGoToShoppingAction = local.showGoToShoppingAction,
            errorMessage = local.errorMessage
        )
    }.catch { throwable ->
        emit(
            MealPlannerUiState(
                isLoading = false,
                errorMessage = throwable.localizedMessage ?: "Nie udało się wczytać planu posiłków"
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MealPlannerUiState(
            weekStartDate = initialMonday,
            selectedDate = initialToday,
            isLoading = true
        )
    )

    fun selectDate(date: LocalDate) {
        selectedDateFlow.value = date
    }

    fun previousWeek() {
        val prevMonday = weekStartFlow.value.minusWeeks(1)
        weekStartFlow.value = prevMonday
        selectedDateFlow.value = prevMonday
    }

    fun nextWeek() {
        val nextMonday = weekStartFlow.value.plusWeeks(1)
        weekStartFlow.value = nextMonday
        selectedDateFlow.value = nextMonday
    }

    fun goToCurrentWeek() {
        val today = todayProvider()
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        weekStartFlow.value = monday
        selectedDateFlow.value = today
    }

    fun assignMeal(dateIso: String, mealType: MealType, recipe: Recipe) {
        viewModelScope.launch {
            try {
                mealPlanRepository.assignMeal(dateIso, mealType, recipe)
                transientState.update {
                    it.copy(
                        snackbarMessage = "Dodano „${recipe.title}” (${mealType.displayName})",
                        showGoToShoppingAction = false
                    )
                }
            } catch (e: Exception) {
                transientState.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Nie udało się zapisać posiłku")
                }
            }
        }
    }

    fun removeMeal(mealPlanId: String) {
        viewModelScope.launch {
            try {
                mealPlanRepository.removeMeal(mealPlanId)
            } catch (e: Exception) {
                transientState.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Nie udało się usunąć posiłku")
                }
            }
        }
    }

    fun clearCurrentWeek() {
        val monday = weekStartFlow.value
        val startIso = monday.toString()
        val endIso = monday.plusDays(6).toString()

        viewModelScope.launch {
            try {
                mealPlanRepository.clearWeek(startIso, endIso)
                transientState.update {
                    it.copy(
                        snackbarMessage = "Wyczyszczono plan na ten tydzień",
                        showGoToShoppingAction = false
                    )
                }
            } catch (e: Exception) {
                transientState.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Nie udało się wyczyścić tygodnia")
                }
            }
        }
    }

    fun generateShoppingListForWeek() {
        val monday = weekStartFlow.value
        val startIso = monday.toString()
        val endIso = monday.plusDays(6).toString()

        viewModelScope.launch {
            transientState.update { it.copy(isGeneratingShoppingList = true, errorMessage = null) }
            try {
                val weekPlans = mealPlanRepository.getMealPlansInRange(startIso, endIso)
                if (weekPlans.isEmpty()) {
                    transientState.update {
                        it.copy(
                            isGeneratingShoppingList = false,
                            snackbarMessage = "Najpierw zaplanuj co najmniej jeden posiłek w tym tygodniu",
                            showGoToShoppingAction = false
                        )
                    }
                    return@launch
                }

                val recipes = weekPlans.mapNotNull { plan ->
                    recipeRepository.getRecipeById(plan.recipeId)
                }

                if (recipes.isEmpty()) {
                    transientState.update {
                        it.copy(
                            isGeneratingShoppingList = false,
                            errorMessage = "Nie znaleziono przepisów powiązanych z planem"
                        )
                    }
                    return@launch
                }

                shoppingListRepository.addIngredientsFromRecipes(recipes)
                val ingredientsCount = recipes.sumOf { it.ingredients.size }
                transientState.update {
                    it.copy(
                        isGeneratingShoppingList = false,
                        snackbarMessage = "Dodano składniki ($ingredientsCount poz. z ${recipes.size} posiłków) do listy zakupów",
                        showGoToShoppingAction = true
                    )
                }
            } catch (e: Exception) {
                transientState.update {
                    it.copy(
                        isGeneratingShoppingList = false,
                        errorMessage = e.localizedMessage ?: "Błąd podczas generowania listy zakupów"
                    )
                }
            }
        }
    }

    fun clearMessage() {
        transientState.update {
            it.copy(
                snackbarMessage = null,
                showGoToShoppingAction = false,
                errorMessage = null
            )
        }
    }

    companion object {
        private val DAY_MONTH_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM")
        private val FULL_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = cookbookContainer()
                MealPlannerViewModel(
                    mealPlanRepository = container.mealPlanRepository,
                    recipeRepository = container.recipeRepository,
                    shoppingListRepository = container.shoppingListRepository
                )
            }
        }
    }
}

fun DayOfWeek.polishFullName(): String = when (this) {
    DayOfWeek.MONDAY -> "Poniedziałek"
    DayOfWeek.TUESDAY -> "Wtorek"
    DayOfWeek.WEDNESDAY -> "Środa"
    DayOfWeek.THURSDAY -> "Czwartek"
    DayOfWeek.FRIDAY -> "Piątek"
    DayOfWeek.SATURDAY -> "Sobota"
    DayOfWeek.SUNDAY -> "Niedziela"
}

fun DayOfWeek.polishShortName(): String = when (this) {
    DayOfWeek.MONDAY -> "Pn"
    DayOfWeek.TUESDAY -> "Wt"
    DayOfWeek.WEDNESDAY -> "Śr"
    DayOfWeek.THURSDAY -> "Cz"
    DayOfWeek.FRIDAY -> "Pt"
    DayOfWeek.SATURDAY -> "Sb"
    DayOfWeek.SUNDAY -> "Nd"
}