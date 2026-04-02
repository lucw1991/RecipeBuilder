package com.app.r_search.ui.screens.results

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.r_search.core.model.Recipe
import com.app.r_search.ui.components.EmptyState
import com.app.r_search.ui.components.ErrorState
import com.app.r_search.ui.components.LoadingState
import com.app.r_search.ui.components.RecipeCard
import com.app.r_search.core.model.SearchMode
import com.app.r_search.app.RecipeApp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeResultsScreen(
    ingredients: List<String>,
    searchMode: SearchMode = SearchMode.SIMILAR,
    onRecipeClick: (Recipe) -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val repository = (context.applicationContext as RecipeApp).repository
    val viewModel: RecipeResultsViewModel = viewModel(
        factory = RecipeResultsViewModel.factory(repository)
    )
    val uiState by viewModel.uiState.collectAsState()

    // Trigger search when screen loads
    LaunchedEffect(ingredients, searchMode) {
        viewModel.searchRecipes(ingredients, searchMode)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Matching Recipes") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (val state = uiState) {
                is RecipeResultsUiState.Idle -> {
                    // Initial state, do nothing
                }

                is RecipeResultsUiState.Loading -> {
                    LoadingState(message = "Finding recipes...")
                }

                is RecipeResultsUiState.Error -> {
                    ErrorState(
                        message = state.message,
                        onRetry = viewModel::retry
                    )
                }

                is RecipeResultsUiState.Empty -> {
                    EmptyState(message = state.message)
                }

                is RecipeResultsUiState.Success -> {
                    RecipeResultsList(
                        recipes = state.recipes,
                        ingredientCount = ingredients.size,
                        onRecipeClick = onRecipeClick
                    )
                }
            }
        }
    }
}

@Composable
private fun RecipeResultsList(
    recipes: List<Recipe>,
    ingredientCount: Int,
    onRecipeClick: (Recipe) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header with result count
        item {
            Column {
                Text(
                    text = "Found ${recipes.size} recipe${if (recipes.size != 1) "s" else ""}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Based on your $ingredientCount ingredient${if (ingredientCount != 1) "s" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // Recipe cards
        items(
            items = recipes,
            key = { it.id }
        ) { recipe ->
            RecipeCard(
                recipe = recipe,
                onClick = { onRecipeClick(recipe) }
            )
        }
    }
}