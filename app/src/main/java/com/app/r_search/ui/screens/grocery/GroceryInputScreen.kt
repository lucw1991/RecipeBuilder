package com.app.r_search.ui.screens.grocery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.r_search.ui.components.IngredientChip
import com.app.r_search.core.model.SearchMode
import androidx.compose.material3.OutlinedButton


// Potentially need to replace experimental api use here in the future.
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GroceryInputScreen(
    onSearchClick: (List<String>, SearchMode) -> Unit,
    viewModel: GroceryInputViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Recipe Matcher") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                actions = {
                    // Clear all button (only show if there are ingredients)
                    if (uiState.ingredients.isNotEmpty()) {
                        IconButton(onClick = viewModel::clearAllIngredients) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Clear all"
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header text
            Text(
                text = "What ingredients do you have?",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Add your ingredients and we'll find recipes you can make.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Input field
            OutlinedTextField(
                value = uiState.currentInput,
                onValueChange = viewModel::onInputChange,
                label = { Text("Add ingredient") },
                placeholder = { Text("e.g., chicken, tomato, garlic") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = uiState.errorMessage != null,
                supportingText = uiState.errorMessage?.let {
                    { Text(it) }
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { viewModel.addIngredient() }
                ),
                trailingIcon = {
                    IconButton(onClick = viewModel::addIngredient) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add ingredient"
                        )
                    }
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Ingredient chips section
            if (uiState.ingredients.isNotEmpty()) {
                Text(
                    text = "Your ingredients (${uiState.ingredients.size}):",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.ingredients.forEach { ingredient ->
                        IngredientChip(
                            text = ingredient,
                            onRemove = { viewModel.removeIngredient(ingredient) }
                        )
                    }
                }
            } else {
                // Empty state hint
                Text(
                    text = "No ingredients added yet. Start by adding what you have!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Spacer(modifier = Modifier.height(24.dp))

            // Similar Recipes, one matching ingredient needed
            Button(
                onClick = { onSearchClick(viewModel.getIngredientsForSearch(), SearchMode.SIMILAR) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = viewModel.canSearch()
            ) {
                Text(
                    text = "Find Similar Recipes",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = { onSearchClick(viewModel.getIngredientsForSearch(), SearchMode.EXACT) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = viewModel.canSearch()
            ) {
                Text(
                    text = "Find Exact Recipe",
                    style = MaterialTheme.typography.titleMedium
                )
            }

        }
    }
}