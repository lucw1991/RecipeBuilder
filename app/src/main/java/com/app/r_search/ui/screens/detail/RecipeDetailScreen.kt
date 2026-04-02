package com.app.r_search.ui.screens.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.app.r_search.core.model.Recipe
import com.app.r_search.ui.components.ErrorState
import com.app.r_search.ui.components.LoadingState
import com.app.r_search.app.RecipeApp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeDetailScreen(
    mealId: String,
    cachedRecipe: Recipe?,
    userIngredients: List<String>,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val repository = (context.applicationContext as RecipeApp).repository
    val viewModel: RecipeDetailViewModel = viewModel(
        factory = RecipeDetailViewModel.factory(repository)
    )
    var showShareMenu by remember { mutableStateOf(false) }

    LaunchedEffect(mealId) {
        viewModel.loadRecipe(mealId, cachedRecipe, userIngredients)
    }

    val uiState by viewModel.uiState.collectAsState()
    val recipe = uiState.recipe

    // Show loading or error states while recipe is unavailable
    if (uiState.isLoading) {
        LoadingState(message = "Loading recipe...")
        return
    }
    if (uiState.errorMessage != null) {
        ErrorState(message = uiState.errorMessage!!, onRetry = {
            viewModel.loadRecipe(mealId, null, userIngredients)
        })
        return
    }
    if (recipe == null) return

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = recipe.name,
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { showShareMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share"
                            )
                        }

                        DropdownMenu(
                            expanded = showShareMenu,
                            onDismissRequest = { showShareMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Share recipe") },
                                onClick = {
                                    showShareMenu = false
                                    viewModel.shareRecipe(context)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Copy to clipboard") },
                                onClick = {
                                    showShareMenu = false
                                    viewModel.copyToClipboard(context)
                                }
                            )
                        }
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
                .verticalScroll(rememberScrollState())
        ) {
            // Hero image
            AsyncImage(
                model = recipe.thumbnailUrl,
                contentDescription = recipe.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp),
                contentScale = ContentScale.Crop
            )

            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                // Category and cuisine tags
                CategoryTags(recipe = recipe)

                Spacer(modifier = Modifier.height(16.dp))

                // Match summary card
                uiState.matchResult?.let { matchResult ->
                    MatchSummaryCard(matchResult = matchResult)
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Ingredients section
                IngredientsSection(
                    recipe = recipe,
                    matchResult = uiState.matchResult
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Instructions section
                InstructionsSection(instructions = recipe.instructions)

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryTags(recipe: Recipe) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (recipe.category.isNotBlank()) {
            AssistChip(
                onClick = { },
                label = { Text(recipe.category) }
            )
        }
        if (recipe.area.isNotBlank()) {
            AssistChip(
                onClick = { },
                label = { Text(recipe.area) }
            )
        }
    }
}

@Composable
private fun MatchSummaryCard(
    matchResult: com.app.r_search.domain.matcher.IngredientMatchResult
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Ingredient Match: ${matchResult.matchPercentage}%",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "You have ${matchResult.matchCount} of ${matchResult.totalIngredients} ingredients",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            if (matchResult.missingIngredients.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Missing ${matchResult.missingIngredients.size} ingredient${if (matchResult.missingIngredients.size != 1) "s" else ""}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun IngredientsSection(
    recipe: Recipe,
    matchResult: com.app.r_search.domain.matcher.IngredientMatchResult?
) {
    Text(
        text = "Ingredients",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold
    )

    Spacer(modifier = Modifier.height(12.dp))

    recipe.ingredients.forEach { item ->
        val isMatched = matchResult?.matchedIngredients?.contains(item.ingredient) == true

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Match indicator
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (isMatched) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline
                    )
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Ingredient text
            val measureText = item.measure.trim()
            val ingredientText = if (measureText.isNotBlank()) {
                "$measureText ${item.ingredient}"
            } else {
                item.ingredient
            }

            Text(
                text = ingredientText,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isMatched) {
                    MaterialTheme.colorScheme.onBackground
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun InstructionsSection(instructions: String) {
    Text(
        text = "Instructions",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold
    )

    Spacer(modifier = Modifier.height(12.dp))

    Text(
        text = instructions,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onBackground
    )
}