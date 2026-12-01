package com.example.cookbook.ui.screens.recipedetail

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cookbook.domain.model.RecipeCategory
import com.example.cookbook.ui.theme.CookbookTheme
import com.example.cookbook.util.IngredientDraft

private val DIFFICULTY_LEVELS = listOf("Łatwy", "Średni", "Trudny")

@Composable
fun RecipeEditorScreen(
    recipeId: String?,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecipeEditorViewModel = viewModel(
        key = "editor-${recipeId ?: "new"}",
        factory = RecipeEditorViewModel.provideFactory(recipeId)
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.savedSuccessfully) {
        if (uiState.savedSuccessfully) {
            onNavigateBack()
        }
    }

    RecipeEditorScreenContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onTitleChange = viewModel::onTitleChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onCategoryChange = viewModel::onCategoryChange,
        onPrepTimeChange = viewModel::onPrepTimeChange,
        onServingsChange = viewModel::onServingsChange,
        onDifficultyChange = viewModel::onDifficultyChange,
        onAddIngredientRow = viewModel::addIngredientRow,
        onUpdateIngredient = viewModel::updateIngredient,
        onRemoveIngredientRow = viewModel::removeIngredientRow,
        onAddInstructionStep = viewModel::addInstructionStep,
        onUpdateInstructionStep = viewModel::updateInstructionStep,
        onRemoveInstructionStep = viewModel::removeInstructionStep,
        onSaveClick = viewModel::saveRecipe,
        onErrorShown = viewModel::clearError,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeEditorScreenContent(
    uiState: RecipeEditorUiState,
    onNavigateBack: () -> Unit,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onCategoryChange: (RecipeCategory) -> Unit,
    onPrepTimeChange: (String) -> Unit,
    onServingsChange: (String) -> Unit,
    onDifficultyChange: (String) -> Unit,
    onAddIngredientRow: () -> Unit,
    onUpdateIngredient: (id: String, name: String?, amountText: String?, unit: String?) -> Unit,
    onRemoveIngredientRow: (String) -> Unit,
    onAddInstructionStep: () -> Unit,
    onUpdateInstructionStep: (Int, String) -> Unit,
    onRemoveInstructionStep: (Int) -> Unit,
    onSaveClick: () -> Unit,
    onErrorShown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onErrorShown()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(if (uiState.isEditMode) "Edytuj przepis" else "Nowy przepis") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Anuluj i wróć"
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = uiState.title,
                    onValueChange = onTitleChange,
                    label = { Text("Nazwa przepisu *") },
                    isError = uiState.validation.titleError != null,
                    supportingText = uiState.validation.titleError?.let { err -> { Text(err) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = uiState.description,
                    onValueChange = onDescriptionChange,
                    label = { Text("Krótki opis") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Kategoria",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RecipeCategory.entries.forEach { category ->
                            FilterChip(
                                selected = uiState.category == category,
                                onClick = { onCategoryChange(category) },
                                label = { Text(category.displayName) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.prepTimeText,
                        onValueChange = onPrepTimeChange,
                        label = { Text("Czas (min) *") },
                        isError = uiState.validation.prepTimeError != null,
                        supportingText = uiState.validation.prepTimeError?.let { err -> { Text(err) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = uiState.servingsText,
                        onValueChange = onServingsChange,
                        label = { Text("Porcje *") },
                        isError = uiState.validation.servingsError != null,
                        supportingText = uiState.validation.servingsError?.let { err -> { Text(err) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Poziom trudności",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DIFFICULTY_LEVELS.forEach { level ->
                            FilterChip(
                                selected = uiState.difficulty == level,
                                onClick = { onDifficultyChange(level) },
                                label = { Text(level) }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Składniki *",
                        style = MaterialTheme.typography.titleMedium
                    )
                    uiState.validation.ingredientsError?.let { error ->
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    uiState.ingredients.forEach { draft ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = draft.name,
                                onValueChange = { onUpdateIngredient(draft.id, it, null, null) },
                                label = { Text("Składnik") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                modifier = Modifier.weight(2f)
                            )
                            OutlinedTextField(
                                value = draft.amountText,
                                onValueChange = { onUpdateIngredient(draft.id, null, it, null) },
                                label = { Text("Ilość") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = draft.unit,
                                onValueChange = { onUpdateIngredient(draft.id, null, null, it) },
                                label = { Text("Jedn.") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onRemoveIngredientRow(draft.id) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Usuń składnik"
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onAddIngredientRow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Dodaj składnik")
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Kroki przygotowania *",
                        style = MaterialTheme.typography.titleMedium
                    )
                    uiState.validation.instructionsError?.let { error ->
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    uiState.instructions.forEachIndexed { index, step ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = step,
                                onValueChange = { onUpdateInstructionStep(index, it) },
                                label = { Text("Krok ${index + 1}") },
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onRemoveInstructionStep(index) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Usuń krok ${index + 1}"
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onAddInstructionStep,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Dodaj krok")
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onSaveClick,
                    enabled = !uiState.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(if (uiState.isEditMode) "Zapisz zmiany" else "Zapisz przepis")
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RecipeEditorScreenPreview() {
    CookbookTheme {
        RecipeEditorScreenContent(
            uiState = RecipeEditorUiState(
                ingredients = listOf(IngredientDraft(id = "1", name = "Mąka", amountText = "200", unit = "g")),
                instructions = listOf("Wymieszaj wszystkie składniki.")
            ),
            onNavigateBack = {},
            onTitleChange = {},
            onDescriptionChange = {},
            onCategoryChange = {},
            onPrepTimeChange = {},
            onServingsChange = {},
            onDifficultyChange = {},
            onAddIngredientRow = {},
            onUpdateIngredient = { _, _, _, _ -> },
            onRemoveIngredientRow = {},
            onAddInstructionStep = {},
            onUpdateInstructionStep = { _, _ -> },
            onRemoveInstructionStep = {},
            onSaveClick = {},
            onErrorShown = {}
        )
    }
}
