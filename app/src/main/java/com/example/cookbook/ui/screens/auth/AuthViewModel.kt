package com.example.cookbook.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.cookbook.domain.repository.AuthRepository
import com.example.cookbook.domain.repository.SyncRepository
import com.example.cookbook.ui.common.cookbookContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val authSucceeded: Boolean = false
)

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val syncRepository: SyncRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.signIn(email, password)
            result.fold(
                onSuccess = {
                    runCatching { syncRepository.syncAll() }
                    _uiState.update { it.copy(isLoading = false, authSucceeded = true) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Nie udało się zalogować"
                        )
                    }
                }
            )
        }
    }

    fun register(displayName: String, email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.register(displayName, email, password)
            result.fold(
                onSuccess = {
                    runCatching { syncRepository.syncAll() }
                    _uiState.update { it.copy(isLoading = false, authSucceeded = true) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Nie udało się utworzyć konta"
                        )
                    }
                }
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun consumeAuthSuccess() {
        _uiState.update { it.copy(authSucceeded = false) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = cookbookContainer()
                AuthViewModel(
                    authRepository = container.authRepository,
                    syncRepository = container.syncRepository
                )
            }
        }
    }
}