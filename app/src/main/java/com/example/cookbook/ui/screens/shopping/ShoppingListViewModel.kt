package com.example.cookbook.ui.screens.shopping

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.cookbook.domain.model.ShoppingItem
import com.example.cookbook.domain.repository.ShoppingListRepository
import com.example.cookbook.ui.common.cookbookContainer
import com.example.cookbook.util.ShoppingItemValidationResult
import com.example.cookbook.util.ShoppingItemValidator
import com.example.cookbook.util.formatAmount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddShoppingItemFormState(
    val isVisible: Boolean = false,
    val name: String = "",
    val amountText: String = "1",
    val unit: String = "szt.",
    val validation: ShoppingItemValidationResult = ShoppingItemValidationResult()
)

data class ShoppingListUiState(
    val unpurchasedItems: List<ShoppingItem> = emptyList(),
    val purchasedItems: List<ShoppingItem> = emptyList(),
    val isLoading: Boolean = true,
    val addItemForm: AddShoppingItemFormState = AddShoppingItemFormState(),
    val snackbarMessage: String? = null,
    val errorMessage: String? = null
) {
    val totalCount: Int
        get() = unpurchasedItems.size + purchasedItems.size

    val purchasedCount: Int
        get() = purchasedItems.size

    val unpurchasedCount: Int
        get() = unpurchasedItems.size

    val isEmpty: Boolean
        get() = totalCount == 0

    val progress: Float
        get() = if (totalCount == 0) 0f else purchasedCount.toFloat() / totalCount.toFloat()
}

private data class ShoppingTransientState(
    val addItemForm: AddShoppingItemFormState = AddShoppingItemFormState(),
    val snackbarMessage: String? = null,
    val errorMessage: String? = null
)

class ShoppingListViewModel(
    private val shoppingListRepository: ShoppingListRepository
) : ViewModel() {

    private val transientState = MutableStateFlow(ShoppingTransientState())

    val uiState: StateFlow<ShoppingListUiState> = combine(
        shoppingListRepository.observeShoppingItems(),
        transientState
    ) { items, local ->
        val (purchased, unpurchased) = items.partition { it.isPurchased }
        ShoppingListUiState(
            unpurchasedItems = unpurchased,
            purchasedItems = purchased,
            isLoading = false,
            addItemForm = local.addItemForm,
            snackbarMessage = local.snackbarMessage,
            errorMessage = local.errorMessage
        )
    }.catch { throwable ->
        emit(
            ShoppingListUiState(
                isLoading = false,
                errorMessage = throwable.localizedMessage ?: "Nie udało się wczytać listy zakupów"
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ShoppingListUiState(isLoading = true)
    )

    fun openAddDialog() {
        transientState.update {
            it.copy(addItemForm = AddShoppingItemFormState(isVisible = true))
        }
    }

    fun dismissAddDialog() {
        transientState.update {
            it.copy(addItemForm = AddShoppingItemFormState(isVisible = false))
        }
    }

    fun onNewItemNameChange(value: String) {
        transientState.update { state ->
            state.copy(
                addItemForm = state.addItemForm.copy(
                    name = value,
                    validation = state.addItemForm.validation.copy(nameError = null)
                )
            )
        }
    }

    fun onNewItemAmountChange(value: String) {
        transientState.update { state ->
            state.copy(
                addItemForm = state.addItemForm.copy(
                    amountText = value,
                    validation = state.addItemForm.validation.copy(amountError = null)
                )
            )
        }
    }

    fun onNewItemUnitChange(value: String) {
        transientState.update { state ->
            state.copy(
                addItemForm = state.addItemForm.copy(
                    unit = value,
                    validation = state.addItemForm.validation.copy(unitError = null)
                )
            )
        }
    }

    fun submitNewItem() {
        val form = transientState.value.addItemForm
        val validation = ShoppingItemValidator.validate(
            name = form.name,
            amountText = form.amountText,
            unit = form.unit
        )

        if (!validation.isValid) {
            transientState.update { state ->
                state.copy(addItemForm = state.addItemForm.copy(validation = validation))
            }
            return
        }

        val amount = ShoppingItemValidator.parseAmount(form.amountText) ?: return
        val cleanName = form.name.trim()
        val cleanUnit = form.unit.trim()

        viewModelScope.launch {
            try {
                shoppingListRepository.addOrMergeItem(
                    name = cleanName,
                    amount = amount,
                    unit = cleanUnit,
                    recipeSourceId = null
                )
                transientState.update {
                    it.copy(
                        addItemForm = AddShoppingItemFormState(isVisible = false),
                        snackbarMessage = "Dodano „$cleanName” do listy zakupów"
                    )
                }
            } catch (e: Exception) {
                transientState.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Nie udało się dodać produktu")
                }
            }
        }
    }

    fun togglePurchased(item: ShoppingItem) {
        viewModelScope.launch {
            try {
                shoppingListRepository.togglePurchased(item.id, !item.isPurchased)
            } catch (e: Exception) {
                transientState.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Nie udało się zaktualizować produktu")
                }
            }
        }
    }

    fun deleteItem(item: ShoppingItem) {
        viewModelScope.launch {
            try {
                shoppingListRepository.deleteItem(item.id)
                transientState.update {
                    it.copy(snackbarMessage = "Usunięto „${item.name}”")
                }
            } catch (e: Exception) {
                transientState.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Nie udało się usunąć produktu")
                }
            }
        }
    }

    fun clearPurchased() {
        if (uiState.value.purchasedCount == 0) return
        viewModelScope.launch {
            try {
                shoppingListRepository.clearPurchased()
                transientState.update {
                    it.copy(snackbarMessage = "Wyczyszczono kupione produkty")
                }
            } catch (e: Exception) {
                transientState.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Nie udało się wyczyścić kupionych")
                }
            }
        }
    }

    fun clearAll() {
        if (uiState.value.isEmpty) return
        viewModelScope.launch {
            try {
                shoppingListRepository.clearAll()
                transientState.update {
                    it.copy(snackbarMessage = "Wyczyszczono całą listę zakupów")
                }
            } catch (e: Exception) {
                transientState.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Nie udało się wyczyścić listy")
                }
            }
        }
    }

    fun buildShareText(): String {
        val state = uiState.value
        val builder = StringBuilder()
        builder.appendLine("Lista zakupów (Cookbook):")
        if (state.unpurchasedItems.isNotEmpty()) {
            builder.appendLine()
            builder.appendLine("Do kupienia:")
            state.unpurchasedItems.forEach { item ->
                builder.appendLine("☐ ${item.name} – ${formatAmount(item.amount)} ${item.unit}")
            }
        }
        if (state.purchasedItems.isNotEmpty()) {
            builder.appendLine()
            builder.appendLine("Kupione:")
            state.purchasedItems.forEach { item ->
                builder.appendLine("☑ ${item.name} – ${formatAmount(item.amount)} ${item.unit}")
            }
        }
        return builder.toString().trim()
    }

    fun clearMessage() {
        transientState.update { it.copy(snackbarMessage = null, errorMessage = null) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ShoppingListViewModel(cookbookContainer().shoppingListRepository)
            }
        }
    }
}