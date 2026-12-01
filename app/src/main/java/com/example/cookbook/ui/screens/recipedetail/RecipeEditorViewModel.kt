package com.example.cookbook.ui.screens.recipedetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.cookbook.domain.model.Recipe
import com.example.cookbook.domain.model.RecipeCategory
import com.example.cookbook.domain.repository.RecipeRepository
import com.example.cookbook.ui.common.cookbookContainer
import com.example.cookbook.util.IngredientDraft
import com.example.cookbook.util.RecipeFormValidationResult
import com.example.cookbook.util.RecipeValidator
import com.example.cookbook.util.formatAmount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class RecipeEditorUiState(
    val isEditMode: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val savedSuccessfully: Boolean = false,
    val title: String = "",
    val description: String = "",
    val category: RecipeCategory = RecipeCategory.LUNCH,
    val prepTimeText: String = "30",
    val servingsText: String = "2",
    val difficulty: String = "Średni",
    val ingredients: List<IngredientDraft> = listOf(IngredientDraft(id = "init-1")),
    val instructions: List<String> = listOf(""),
    val validation: RecipeFormValidationResult = RecipeFormValidationResult(),
    val errorMessage: String? = null
)

class RecipeEditorViewModel(
    private val recipeId: String?,
    private val recipeRepository: RecipeRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        RecipeEditorUiState(
            isEditMode = recipeId != null,
            isLoading = recipeId != null
        )
    )
    val uiState: StateFlow<RecipeEditorUiState> = _uiState.asStateFlow()

    private var existingRecipe: Recipe? = null

    init {
        if (recipeId != null) {
            loadRecipe(recipeId)
        }
    }

    private fun loadRecipe(id: String) {
        viewModelScope.launch {
            try {
                val recipe = recipeRepository.getRecipeById(id)
                if (recipe == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Nie znaleziono przepisu do edycji"
                        )
                    }
                    return@launch
                }
                existingRecipe = recipe
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        title = recipe.title,
                        description = recipe.description,
                        category = recipe.category,
                        prepTimeText = recipe.prepTimeMinutes.toString(),
                        servingsText = recipe.servings.toString(),
                        difficulty = recipe.difficulty,
                        ingredients = recipe.ingredients.mapIndexed { idx, ing ->
                            IngredientDraft(
                                id = "ing-$idx-${UUID.randomUUID()}",
                                name = ing.name,
                                amountText = formatAmount(ing.amount),
                                unit = ing.unit
                            )
                        }.ifEmpty { listOf(IngredientDraft(id = UUID.randomUUID().toString())) },
                        instructions = recipe.instructions.ifEmpty { listOf("") }
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Błąd podczas wczytywania przepisu"
                    )
                }
            }
        }
    }

    fun onTitleChange(value: String) {
        _uiState.update {
            it.copy(title = value, validation = it.validation.copy(titleError = null))
        }
    }

    fun onDescriptionChange(value: String) {
        _uiState.update { it.copy(description = value) }
    }

    fun onCategoryChange(category: RecipeCategory) {
        _uiState.update { it.copy(category = category) }
    }

    fun onPrepTimeChange(value: String) {
        _uiState.update {
            it.copy(prepTimeText = value, validation = it.validation.copy(prepTimeError = null))
        }
    }

    fun onServingsChange(value: String) {
        _uiState.update {
            it.copy(servingsText = value, validation = it.validation.copy(servingsError = null))
        }
    }

    fun onDifficultyChange(difficulty: String) {
        _uiState.update { it.copy(difficulty = difficulty) }
    }

    fun addIngredientRow() {
        _uiState.update {
            it.copy(
                ingredients = it.ingredients + IngredientDraft(id = UUID.randomUUID().toString()),
                validation = it.validation.copy(ingredientsError = null)
            )
        }
    }

    fun updateIngredient(id: String, name: String? = null, amountText: String? = null, unit: String? = null) {
        _uiState.update { state ->
            val updated = state.ingredients.map { draft ->
                if (draft.id == id) {
                    draft.copy(
                        name = name ?: draft.name,
                        amountText = amountText ?: draft.amountText,
                        unit = unit ?: draft.unit
                    )
                } else {
                    draft
                }
            }
            state.copy(
                ingredients = updated,
                validation = state.validation.copy(ingredientsError = null)
            )
        }
    }

    fun removeIngredientRow(id: String) {
        _uiState.update { state ->
            val remaining = state.ingredients.filterNot { it.id == id }
            state.copy(
                ingredients = remaining.ifEmpty { listOf(IngredientDraft(id = UUID.randomUUID().toString())) },
                validation = state.validation.copy(ingredientsError = null)
            )
        }
    }

    fun addInstructionStep() {
        _uiState.update {
            it.copy(
                instructions = it.instructions + "",
                validation = it.validation.copy(instructionsError = null)
            )
        }
    }

    fun updateInstructionStep(index: Int, value: String) {
        _uiState.update { state ->
            if (index !in state.instructions.indices) return@update state
            val updated = state.instructions.toMutableList().apply { set(index, value) }
            state.copy(
                instructions = updated,
                validation = state.validation.copy(instructionsError = null)
            )
        }
    }

    fun removeInstructionStep(index: Int) {
        _uiState.update { state ->
            if (index !in state.instructions.indices) return@update state
            val updated = state.instructions.toMutableList().apply { removeAt(index) }
            state.copy(
                instructions = updated.ifEmpty { listOf("") },
                validation = state.validation.copy(instructionsError = null)
            )
        }
    }

    fun saveRecipe() {
        val state = _uiState.value
        val validation = RecipeValidator.validate(
            title = state.title,
            prepTimeText = state.prepTimeText,
            servingsText = state.servingsText,
            ingredients = state.ingredients,
            instructions = state.instructions
        )

        if (!validation.isValid) {
            _uiState.update { it.copy(validation = validation) }
            return
        }

        val parsedIngredients = RecipeValidator.toIngredients(state.ingredients)
        val cleanInstructions = state.instructions.map { it.trim() }.filter { it.isNotEmpty() }
        val prepTime = state.prepTimeText.trim().toInt()
        val servings = state.servingsText.trim().toInt()

        val base = existingRecipe
        val recipe = Recipe(
            id = base?.id ?: UUID.randomUUID().toString(),
            title = state.title.trim(),
            description = state.description.trim(),
            category = state.category,
            prepTimeMinutes = prepTime,
            servings = servings,
            difficulty = state.difficulty,
            ingredients = parsedIngredients,
            instructions = cleanInstructions,
            isFavorite = base?.isFavorite ?: false,
            isUserCreated = base?.isUserCreated ?: true,
            updatedAt = System.currentTimeMillis()
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                recipeRepository.upsertRecipe(recipe)
                _uiState.update { it.copy(isSaving = false, savedSuccessfully = true) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = e.localizedMessage ?: "Nie udało się zapisać przepisu"
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    companion object {
        fun provideFactory(recipeId: String?): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                RecipeEditorViewModel(
                    recipeId = recipeId,
                    recipeRepository = cookbookContainer().recipeRepository
                )
            }
        }
    }
}
