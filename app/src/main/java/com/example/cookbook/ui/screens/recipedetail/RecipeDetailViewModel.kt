package com.example.cookbook.ui.screens.recipedetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.cookbook.domain.model.MealType
import com.example.cookbook.domain.model.Recipe
import com.example.cookbook.domain.repository.MealPlanRepository
import com.example.cookbook.domain.repository.RecipeRepository
import com.example.cookbook.domain.repository.ShoppingListRepository
import com.example.cookbook.ui.common.cookbookContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecipeDetailUiState(
    val recipe: Recipe? = null,
    val isLoading: Boolean = true,
    val isDeleted: Boolean = false,
    val snackbarMessage: String? = null,
    val errorMessage: String? = null
)

class RecipeDetailViewModel(
    private val recipeId: String,
    private val recipeRepository: RecipeRepository,
    private val shoppingListRepository: ShoppingListRepository,
    private val mealPlanRepository: MealPlanRepository? = null
) : ViewModel() {

    private var historyRecorded = false
    private val transientState = MutableStateFlow(RecipeDetailUiState(isLoading = false))

    val uiState: StateFlow<RecipeDetailUiState> = combine(
        recipeRepository.observeRecipeById(recipeId).onEach { recipe ->
            if (recipe != null && !historyRecorded) {
                historyRecorded = true
                try {
                    recipeRepository.recordHistory(recipe)
                } catch (_: Exception) {
                    // Non-critical history logging should not break viewing
                }
            }
        },
        transientState
    ) { recipe, local ->
        RecipeDetailUiState(
            recipe = recipe,
            isLoading = false,
            isDeleted = local.isDeleted,
            snackbarMessage = local.snackbarMessage,
            errorMessage = local.errorMessage
        )
    }.catch { throwable ->
        emit(
            RecipeDetailUiState(
                isLoading = false,
                errorMessage = throwable.localizedMessage ?: "Nie udało się wczytać przepisu"
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecipeDetailUiState(isLoading = true)
    )

    fun toggleFavorite() {
        val current = uiState.value.recipe ?: return
        viewModelScope.launch {
            try {
                recipeRepository.setFavorite(current.id, !current.isFavorite)
            } catch (e: Exception) {
                transientState.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Nie udało się zmienić statusu ulubionego")
                }
            }
        }
    }

    fun addIngredientsToShoppingList() {
        val current = uiState.value.recipe ?: return
        viewModelScope.launch {
            try {
                shoppingListRepository.addIngredientsFromRecipes(listOf(current))
                transientState.update {
                    it.copy(snackbarMessage = "Dodano składniki (${current.ingredients.size}) do listy zakupów")
                }
            } catch (e: Exception) {
                transientState.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Nie udało się dodać składników do listy")
                }
            }
        }
    }

    fun assignToMealPlan(dateIso: String, mealType: MealType) {
        val current = uiState.value.recipe ?: return
        val repo = mealPlanRepository ?: return
        viewModelScope.launch {
            try {
                repo.assignMeal(dateIso, mealType, current)
                transientState.update {
                    it.copy(snackbarMessage = "Dodano do planu: $dateIso (${mealType.displayName})")
                }
            } catch (e: Exception) {
                transientState.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Nie udało się dodać do planu posiłków")
                }
            }
        }
    }

    fun deleteRecipe() {
        val current = uiState.value.recipe ?: return
        viewModelScope.launch {
            try {
                recipeRepository.deleteRecipe(current.id)
                transientState.update { it.copy(isDeleted = true) }
            } catch (e: Exception) {
                transientState.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Nie udało się usunąć przepisu")
                }
            }
        }
    }

    fun clearSnackbar() {
        transientState.update { it.copy(snackbarMessage = null, errorMessage = null) }
    }

    companion object {
        fun provideFactory(recipeId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = cookbookContainer()
                RecipeDetailViewModel(
                    recipeId = recipeId,
                    recipeRepository = container.recipeRepository,
                    shoppingListRepository = container.shoppingListRepository,
                    mealPlanRepository = container.mealPlanRepository
                )
            }
        }
    }
}