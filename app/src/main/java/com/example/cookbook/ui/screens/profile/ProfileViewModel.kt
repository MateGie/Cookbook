package com.example.cookbook.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.cookbook.data.local.PreferencesStorage
import com.example.cookbook.domain.model.AuthUser
import com.example.cookbook.domain.model.RecipeHistoryEntry
import com.example.cookbook.domain.model.ThemeMode
import com.example.cookbook.domain.repository.AuthRepository
import com.example.cookbook.domain.repository.RecipeRepository
import com.example.cookbook.domain.repository.SyncRepository
import com.example.cookbook.ui.common.cookbookContainer
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ProfileUiState(
    val user: AuthUser? = null,
    val totalRecipesCount: Int = 0,
    val favoriteRecipesCount: Int = 0,
    val customRecipesCount: Int = 0,
    val history: List<RecipeHistoryEntry> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val lastSyncTimestamp: Long? = null,
    val isSyncing: Boolean = false,
    val snackbarMessage: String? = null,
    val errorMessage: String? = null
) {
    val isLoggedIn: Boolean
        get() = user != null
}

private data class ProfileTransientState(
    val isSyncing: Boolean = false,
    val snackbarMessage: String? = null,
    val errorMessage: String? = null
)

class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val recipeRepository: RecipeRepository,
    private val syncRepository: SyncRepository,
    private val preferences: PreferencesStorage,
    private val resetLocalData: (suspend () -> Unit)? = null
) : ViewModel() {

    private val transientState = MutableStateFlow(ProfileTransientState())

    private val prefsFlow = combine(
        preferences.themeMode,
        preferences.lastSyncTimestamp
    ) { mode, lastSync -> mode to lastSync }

    val uiState: StateFlow<ProfileUiState> = combine(
        authRepository.currentUser,
        recipeRepository.observeAllRecipes(),
        recipeRepository.observeHistory(),
        prefsFlow,
        transientState
    ) { user, recipes, history, prefsPair, local ->
        ProfileUiState(
            user = user,
            totalRecipesCount = recipes.size,
            favoriteRecipesCount = recipes.count { it.isFavorite },
            customRecipesCount = recipes.count { it.isUserCreated },
            history = history,
            themeMode = prefsPair.first,
            lastSyncTimestamp = prefsPair.second,
            isSyncing = local.isSyncing,
            snackbarMessage = local.snackbarMessage,
            errorMessage = local.errorMessage
        )
    }.catch { throwable ->
        emit(
            ProfileUiState(
                errorMessage = throwable.localizedMessage ?: "Błąd wczytywania profilu"
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState(
            user = authRepository.currentUser.value,
            themeMode = preferences.themeMode.value,
            lastSyncTimestamp = preferences.lastSyncTimestamp.value
        )
    )

    fun syncNow() {
        if (transientState.value.isSyncing) return
        viewModelScope.launch {
            transientState.update { it.copy(isSyncing = true, errorMessage = null) }
            val result = syncRepository.syncAll()
            result.fold(
                onSuccess = { summary ->
                    transientState.update {
                        it.copy(
                            isSyncing = false,
                            snackbarMessage = "Zsynchronizowano: ${summary.recipesSynced} przep., ${summary.mealPlansSynced} posił., ${summary.shoppingItemsSynced} zakup."
                        )
                    }
                },
                onFailure = { error ->
                    transientState.update {
                        it.copy(
                            isSyncing = false,
                            errorMessage = error.message ?: "Synchronizacja nie powiodła się"
                        )
                    }
                }
            )
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        preferences.setThemeMode(mode)
    }

    fun clearHistory() {
        if (uiState.value.history.isEmpty()) return
        viewModelScope.launch {
            try {
                recipeRepository.clearHistory()
                transientState.update {
                    it.copy(snackbarMessage = "Wyczyszczono historię przeglądania")
                }
            } catch (e: Exception) {
                transientState.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Nie udało się wyczyścić historii")
                }
            }
        }
    }

    fun signOut(onComplete: () -> Unit = {}) {
        if (transientState.value.isSyncing) return
        authRepository.signOut()
        preferences.setLastSyncTimestamp(null)
        val reset = resetLocalData
        if (reset == null) {
            onComplete()
            return
        }
        viewModelScope.launch {
            transientState.update { it.copy(isSyncing = true, errorMessage = null) }
            withContext(NonCancellable) {
                runCatching { reset() }
            }
            transientState.update { it.copy(isSyncing = false) }
            onComplete()
        }
    }

    fun clearMessage() {
        transientState.update { it.copy(snackbarMessage = null, errorMessage = null) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = cookbookContainer()
                ProfileViewModel(
                    authRepository = container.authRepository,
                    recipeRepository = container.recipeRepository,
                    syncRepository = container.syncRepository,
                    preferences = container.userPreferences,
                    resetLocalData = container::resetLocalDataForSignOut
                )
            }
        }
    }
}