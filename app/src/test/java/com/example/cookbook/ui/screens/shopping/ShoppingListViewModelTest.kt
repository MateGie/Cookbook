package com.example.cookbook.ui.screens.shopping

import com.example.cookbook.testing.FakeShoppingListRepository
import com.example.cookbook.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShoppingListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `submitNewItem validates form before saving`() = runTest {
        val repo = FakeShoppingListRepository()
        val viewModel = ShoppingListViewModel(repo)
        val job = backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.openAddDialog()
        assertTrue(viewModel.uiState.value.addItemForm.isVisible)

        viewModel.onNewItemNameChange("")
        viewModel.onNewItemAmountChange("0")
        viewModel.submitNewItem()

        val form = viewModel.uiState.value.addItemForm
        assertTrue(form.isVisible)
        assertNotNull(form.validation.nameError)
        assertNotNull(form.validation.amountError)
        assertTrue(viewModel.uiState.value.isEmpty)

        viewModel.onNewItemNameChange("Pomidory")
        viewModel.onNewItemAmountChange("500")
        viewModel.onNewItemUnitChange("g")
        viewModel.submitNewItem()

        assertFalse(viewModel.uiState.value.addItemForm.isVisible)
        assertEquals(1, viewModel.uiState.value.unpurchasedCount)
        assertEquals("Pomidory", viewModel.uiState.value.unpurchasedItems.first().name)
        job.cancel()
    }

    @Test
    fun `togglePurchased, clearPurchased, clearAll and buildShareText work as expected`() = runTest {
        val repo = FakeShoppingListRepository()
        repo.addOrMergeItem("Mleko", 1.0, "l")
        repo.addOrMergeItem("Chleb", 2.0, "szt.")

        val viewModel = ShoppingListViewModel(repo)
        val job = backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertEquals(2, viewModel.uiState.value.unpurchasedCount)
        assertEquals(0, viewModel.uiState.value.purchasedCount)

        val mleko = viewModel.uiState.value.unpurchasedItems.first { it.name == "Mleko" }
        viewModel.togglePurchased(mleko)

        assertEquals(1, viewModel.uiState.value.unpurchasedCount)
        assertEquals(1, viewModel.uiState.value.purchasedCount)
        assertEquals(0.5f, viewModel.uiState.value.progress, 0.001f)

        val shareText = viewModel.buildShareText()
        assertTrue(shareText.contains("Chleb"))
        assertTrue(shareText.contains("Mleko"))

        viewModel.clearPurchased()
        assertEquals(0, viewModel.uiState.value.purchasedCount)
        assertEquals(1, viewModel.uiState.value.unpurchasedCount)

        viewModel.clearAll()
        assertTrue(viewModel.uiState.value.isEmpty)
        job.cancel()
    }
}