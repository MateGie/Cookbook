package com.example.cookbook.ui.screens.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.cookbook.domain.model.Recipe
import com.example.cookbook.domain.model.RecipeCategory
import com.example.cookbook.domain.repository.RecipeRepository
import com.example.cookbook.ui.common.cookbookContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RecipeFilterTab(val label: String) {
    ALL("Wszystkie"),
    FAVORITES("Ulubione"),
    MY_RECIPES("Moje")
}

data class RecipesUiState(
    val recipes: List<Recipe> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: RecipeCategory? = null,
    val filterTab: RecipeFilterTab = RecipeFilterTab.ALL,
    val selectedIngredients: Set<String> = emptySet(),
    val availableIngredients: List<String> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null
) {
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() ||
            selectedCategory != null ||
            filterTab != RecipeFilterTab.ALL ||
            selectedIngredients.isNotEmpty()
}

private data class RecipesFilterState(
    val searchQuery: String = "",
    val selectedCategory: RecipeCategory? = null,
    val filterTab: RecipeFilterTab = RecipeFilterTab.ALL,
    val selectedIngredients: Set<String> = emptySet(),
    val errorMessage: String? = null
)

class RecipesViewModel(
    private val recipeRepository: RecipeRepository
) : ViewModel() {

    private val filterState = MutableStateFlow(RecipesFilterState())

    val uiState: StateFlow<RecipesUiState> = combine(
        recipeRepository.observeAllRecipes(),
        filterState
    ) { allRecipes, filters ->
        val availableIngredients = allRecipes
            .flatMap { it.ingredients }
            .map { it.name.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .sorted()

        val filtered = filterRecipes(allRecipes, filters)

        RecipesUiState(
            recipes = filtered,
            searchQuery = filters.searchQuery,
            selectedCategory = filters.selectedCategory,
            filterTab = filters.filterTab,
            selectedIngredients = filters.selectedIngredients,
            availableIngredients = availableIngredients,
            isLoading = false,
            errorMessage = filters.errorMessage
        )
    }.catch { throwable ->
        emit(
            RecipesUiState(
                isLoading = false,
                errorMessage = throwable.localizedMessage ?: "Nie udało się wczytać przepisów"
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecipesUiState(isLoading = true)
    )

    fun onSearchQueryChange(query: String) {
        filterState.update { it.copy(searchQuery = query) }
    }

    fun onCategorySelected(category: RecipeCategory?) {
        filterState.update { current ->
            val next = if (current.selectedCategory == category) null else category
            current.copy(selectedCategory = next)
        }
    }

    fun onFilterTabSelected(tab: RecipeFilterTab) {
        filterState.update { it.copy(filterTab = tab) }
    }

    fun onToggleIngredientFilter(ingredientName: String) {
        val normalized = ingredientName.trim()
        if (normalized.isEmpty()) return
        filterState.update { current ->
            val existing = current.selectedIngredients.firstOrNull {
                it.equals(normalized, ignoreCase = true)
            }
            val nextSet = if (existing != null) {
                current.selectedIngredients - existing
            } else {
                current.selectedIngredients + normalized
            }
            current.copy(selectedIngredients = nextSet)
        }
    }

    fun clearAllFilters() {
        filterState.update {
            it.copy(
                searchQuery = "",
                selectedCategory = null,
                filterTab = RecipeFilterTab.ALL,
                selectedIngredients = emptySet()
            )
        }
    }

    fun toggleFavorite(recipe: Recipe) {
        viewModelScope.launch {
            try {
                recipeRepository.setFavorite(recipe.id, !recipe.isFavorite)
            } catch (e: Exception) {
                filterState.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Błąd aktualizacji ulubionych")
                }
            }
        }
    }

    fun clearError() {
        filterState.update { it.copy(errorMessage = null) }
    }

    private fun filterRecipes(
        recipes: List<Recipe>,
        filters: RecipesFilterState
    ): List<Recipe> {
        val query = filters.searchQuery.trim().lowercase()
        val requiredIngredients = filters.selectedIngredients.map { it.trim().lowercase() }

        return recipes.filter { recipe ->
            val matchesTab = when (filters.filterTab) {
                RecipeFilterTab.ALL -> true
                RecipeFilterTab.FAVORITES -> recipe.isFavorite
                RecipeFilterTab.MY_RECIPES -> recipe.isUserCreated
            }

            val matchesCategory = filters.selectedCategory == null ||
                recipe.category == filters.selectedCategory

            val matchesQuery = query.isEmpty() ||
                recipe.title.lowercase().contains(query) ||
                recipe.description.lowercase().contains(query) ||
                recipe.ingredients.any { it.name.lowercase().contains(query) }

            val matchesIngredients = requiredIngredients.isEmpty() ||
                requiredIngredients.all { req ->
                    recipe.ingredients.any { ing -> ing.name.lowercase().contains(req) }
                }

            matchesTab && matchesCategory && matchesQuery && matchesIngredients
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                RecipesViewModel(cookbookContainer().recipeRepository)
            }
        }
    }
}
