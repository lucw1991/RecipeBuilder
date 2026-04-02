package com.app.r_search.app

import android.app.Application
import com.app.r_search.data.repository.RecipeRepository

/**
 * Application class that holds app-wide singletons.
 * Scoping RecipeRepository here ensures a single HttpClient exists for the
 * lifetime of the app, and makes the repository injectable into ViewModels
 * via ViewModelProvider.Factory without requiring a DI framework.
 */
class RecipeApp : Application() {
    val repository: RecipeRepository by lazy { RecipeRepository() }
}