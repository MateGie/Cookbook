package com.example.cookbook.ui.screens.shopping

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cookbook.domain.model.ShoppingItem
import com.example.cookbook.ui.theme.CookbookTheme
import com.example.cookbook.util.formatAmount

private val QUICK_UNITS = listOf("szt.", "g", "kg", "ml", "l", "opak.")

@Composable
fun ShoppingListScreen(
    modifier: Modifier = Modifier,
    viewModel: ShoppingListViewModel = viewModel(factory = ShoppingListViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    ShoppingListScreenContent(
        uiState = uiState,
        onOpenAddDialog = viewModel::openAddDialog,
        onDismissAddDialog = viewModel::dismissAddDialog,
        onNewItemNameChange = viewModel::onNewItemNameChange,
        onNewItemAmountChange = viewModel::onNewItemAmountChange,
        onNewItemUnitChange = viewModel::onNewItemUnitChange,
        onSubmitNewItem = viewModel::submitNewItem,
        onTogglePurchased = viewModel::togglePurchased,
        onDeleteItem = viewModel::deleteItem,
        onClearPurchased = viewModel::clearPurchased,
        onClearAllConfirm = viewModel::clearAll,
        onShareList = {
            val shareText = viewModel.buildShareText()
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Lista zakupów – Cookbook")
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            context.startActivity(Intent.createChooser(sendIntent, "Udostępnij listę zakupów"))
        },
        onMessageShown = viewModel::clearMessage,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingListScreenContent(
    uiState: ShoppingListUiState,
    onOpenAddDialog: () -> Unit,
    onDismissAddDialog: () -> Unit,
    onNewItemNameChange: (String) -> Unit,
    onNewItemAmountChange: (String) -> Unit,
    onNewItemUnitChange: (String) -> Unit,
    onSubmitNewItem: () -> Unit,
    onTogglePurchased: (ShoppingItem) -> Unit,
    onDeleteItem: (ShoppingItem) -> Unit,
    onClearPurchased: () -> Unit,
    onClearAllConfirm: () -> Unit,
    onShareList: () -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showClearAllDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.snackbarMessage, uiState.errorMessage) {
        val message = uiState.snackbarMessage ?: uiState.errorMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onMessageShown()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Lista zakupów") },
                actions = {
                    IconButton(
                        onClick = onShareList,
                        enabled = !uiState.isEmpty
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Udostępnij listę zakupów"
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            enabled = !uiState.isEmpty
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Więcej opcji"
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Wyczyść kupione") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.DoneAll,
                                        contentDescription = null
                                    )
                                },
                                enabled = uiState.purchasedCount > 0,
                                onClick = {
                                    showOverflowMenu = false
                                    onClearPurchased()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Wyczyść całą listę") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteSweep,
                                        contentDescription = null
                                    )
                                },
                                enabled = !uiState.isEmpty,
                                onClick = {
                                    showOverflowMenu = false
                                    showClearAllDialog = true
                                }
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onOpenAddDialog) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Dodaj produkt do listy zakupów"
                )
            }
        }
    ) { innerPadding ->
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.isEmpty -> {
                ShoppingEmptyState(
                    onAddItemClick = onOpenAddDialog,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "summary_card") {
                        ShoppingProgressCard(
                            purchasedCount = uiState.purchasedCount,
                            totalCount = uiState.totalCount,
                            progress = uiState.progress,
                            onClearPurchased = onClearPurchased
                        )
                    }

                    if (uiState.unpurchasedItems.isNotEmpty()) {
                        item(key = "header_unpurchased") {
                            Text(
                                text = "Do kupienia (${uiState.unpurchasedCount})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }

                        items(
                            items = uiState.unpurchasedItems,
                            key = { it.id }
                        ) { item ->
                            ShoppingItemRow(
                                item = item,
                                onTogglePurchased = { onTogglePurchased(item) },
                                onDeleteClick = { onDeleteItem(item) }
                            )
                        }
                    }

                    if (uiState.purchasedItems.isNotEmpty()) {
                        item(key = "header_purchased") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Kupione (${uiState.purchasedCount})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                                TextButton(onClick = onClearPurchased) {
                                    Text("Wyczyść kupione")
                                }
                            }
                        }

                        items(
                            items = uiState.purchasedItems,
                            key = { it.id }
                        ) { item ->
                            ShoppingItemRow(
                                item = item,
                                onTogglePurchased = { onTogglePurchased(item) },
                                onDeleteClick = { onDeleteItem(item) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.addItemForm.isVisible) {
        AddShoppingItemDialog(
            form = uiState.addItemForm,
            onNameChange = onNewItemNameChange,
            onAmountChange = onNewItemAmountChange,
            onUnitChange = onNewItemUnitChange,
            onConfirm = onSubmitNewItem,
            onDismiss = onDismissAddDialog
        )
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("Wyczyść całą listę") },
            text = { Text("Czy na pewno chcesz usunąć wszystkie produkty (${uiState.totalCount}) z listy zakupów?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearAllDialog = false
                        onClearAllConfirm()
                    }
                ) {
                    Text("Wyczyść", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text("Anuluj")
                }
            }
        )
    }
}

@Composable
private fun ShoppingProgressCard(
    purchasedCount: Int,
    totalCount: Int,
    progress: Float,
    onClearPurchased: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Postęp zakupów",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "$purchasedCount / $totalCount kupione",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth()
            )
            if (purchasedCount > 0 && purchasedCount == totalCount) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Wszystkie zakupy gotowe!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    TextButton(onClick = onClearPurchased) {
                        Text("Wyczyść kupione")
                    }
                }
            }
        }
    }
}

@Composable
private fun ShoppingItemRow(
    item: ShoppingItem,
    onTogglePurchased: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onTogglePurchased)
                .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = item.isPurchased,
                onCheckedChange = { onTogglePurchased() }
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (item.isPurchased) TextDecoration.LineThrough else null,
                    color = if (item.isPurchased) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${formatAmount(item.amount)} ${item.unit}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (item.isPurchased) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                    Surface(
                        color = if (item.recipeSourceId != null) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer
                        },
                        shape = MaterialTheme.shapes.extraSmall
                    ) {
                        Text(
                            text = if (item.recipeSourceId != null) "Z przepisu" else "Własny",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.recipeSourceId != null) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Usuń ${item.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (item.isPurchased) {
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    } else {
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun ShoppingEmptyState(
    onAddItemClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.ShoppingCart,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Lista zakupów jest pusta",
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Wygeneruj składniki z Planera posiłków, dodaj je ze szczegółów przepisu albo wpisz własny produkt.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        OutlinedButton(onClick = onAddItemClick) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Dodaj produkt")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddShoppingItemDialog(
    form: AddShoppingItemFormState,
    onNameChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onUnitChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Dodaj produkt") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = form.name,
                    onValueChange = onNameChange,
                    label = { Text("Nazwa produktu *") },
                    isError = form.validation.nameError != null,
                    supportingText = form.validation.nameError?.let { err -> { Text(err) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = form.amountText,
                        onValueChange = onAmountChange,
                        label = { Text("Ilość *") },
                        isError = form.validation.amountError != null,
                        supportingText = form.validation.amountError?.let { err -> { Text(err) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = form.unit,
                        onValueChange = onUnitChange,
                        label = { Text("Jednostka *") },
                        isError = form.validation.unitError != null,
                        supportingText = form.validation.unitError?.let { err -> { Text(err) } },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    QUICK_UNITS.forEach { quickUnit ->
                        FilterChip(
                            selected = form.unit.equals(quickUnit, ignoreCase = true),
                            onClick = { onUnitChange(quickUnit) },
                            label = { Text(quickUnit) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Dodaj")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj")
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun ShoppingListScreenPreview() {
    CookbookTheme {
        ShoppingListScreenContent(
            uiState = ShoppingListUiState(
                unpurchasedItems = listOf(
                    ShoppingItem("1", "Jajka", 6.0, "szt.", isPurchased = false, recipeSourceId = "seed-1"),
                    ShoppingItem("2", "Chleb żytni", 1.0, "szt.", isPurchased = false, recipeSourceId = null)
                ),
                purchasedItems = listOf(
                    ShoppingItem("3", "Masło", 200.0, "g", isPurchased = true, recipeSourceId = "seed-1")
                ),
                isLoading = false
            ),
            onOpenAddDialog = {},
            onDismissAddDialog = {},
            onNewItemNameChange = {},
            onNewItemAmountChange = {},
            onNewItemUnitChange = {},
            onSubmitNewItem = {},
            onTogglePurchased = {},
            onDeleteItem = {},
            onClearPurchased = {},
            onClearAllConfirm = {},
            onShareList = {},
            onMessageShown = {}
        )
    }
}