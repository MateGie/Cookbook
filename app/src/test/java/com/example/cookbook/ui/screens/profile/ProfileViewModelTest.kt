package com.example.cookbook.ui.screens.profile

import com.example.cookbook.domain.model.AuthUser
import com.example.cookbook.domain.model.Ingredient
import com.example.cookbook.domain.model.Recipe
import com.example.cookbook.domain.model.RecipeCategory
import com.example.cookbook.domain.model.ThemeMode
import com.example.cookbook.testing.FakeAuthRepository
import com.example.cookbook.testing.FakePreferencesStorage
import com.example.cookbook.testing.FakeRecipeRepository
import com.example.cookbook.testing.FakeSyncRepository
import com.example.cookbook.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val sampleRecipe = Recipe(
        id = "r-1",
        title = "Zupa pomidorowa",
        description = "",
        category = RecipeCategory.LUNCH,
        prepTimeMinutes = 25,
        servings = 4,
        ingredients = listOf(Ingredient("Pomidory", 500.0, "g")),
        instructions = listOf("Ugotuj"),
        isFavorite = true,
        isUserCreated = true
    )

    @Test
    fun `profile displays stats, syncs with cloud, changes theme and clears history`() = runTest {
        val authRepo = FakeAuthRepository(AuthUser("uid-1", "dawid@example.com", "Dawid"))
        val recipeRepo = FakeRecipeRepository(listOf(sampleRecipe))
        recipeRepo.recordHistory(sampleRecipe)
        val syncRepo = FakeSyncRepository()
        val prefs = FakePreferencesStorage()

        val viewModel = ProfileViewModel(authRepo, recipeRepo, syncRepo, prefs)
        val job = backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertTrue(viewModel.uiState.value.isLoggedIn)
        assertEquals(1, viewModel.uiState.value.totalRecipesCount)
        assertEquals(1, viewModel.uiState.value.favoriteRecipesCount)
        assertEquals(1, viewModel.uiState.value.history.size)

        viewModel.setThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, viewModel.uiState.value.themeMode)

        viewModel.syncNow()
        assertEquals(1, syncRepo.syncCallsCount)
        assertNotNull(viewModel.uiState.value.snackbarMessage)

        viewModel.clearHistory()
        assertTrue(viewModel.uiState.value.history.isEmpty())

        viewModel.signOut()
        assertFalse(viewModel.uiState.value.isLoggedIn)
        assertNull(prefs.lastSyncTimestamp.value)
        job.cancel()
    }
}