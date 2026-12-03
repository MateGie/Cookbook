package com.example.cookbook.ui.screens.auth

import com.example.cookbook.testing.FakeAuthRepository
import com.example.cookbook.testing.FakeSyncRepository
import com.example.cookbook.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `signIn succeeds, triggers cloud sync and sets authSucceeded`() = runTest {
        val authRepo = FakeAuthRepository()
        val syncRepo = FakeSyncRepository()
        val viewModel = AuthViewModel(authRepo, syncRepo)

        viewModel.signIn("jan@example.com", "haslo123")

        assertTrue(viewModel.uiState.value.authSucceeded)
        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.errorMessage)
        assertEquals(1, syncRepo.syncCallsCount)
    }

    @Test
    fun `register handles repository error cleanly`() = runTest {
        val authRepo = FakeAuthRepository().apply {
            nextError = "Konto z tym adresem e-mail już istnieje"
        }
        val syncRepo = FakeSyncRepository()
        val viewModel = AuthViewModel(authRepo, syncRepo)

        viewModel.register("Jan", "jan@example.com", "haslo123")

        assertFalse(viewModel.uiState.value.authSucceeded)
        assertEquals("Konto z tym adresem e-mail już istnieje", viewModel.uiState.value.errorMessage)
        assertEquals(0, syncRepo.syncCallsCount)
    }
}