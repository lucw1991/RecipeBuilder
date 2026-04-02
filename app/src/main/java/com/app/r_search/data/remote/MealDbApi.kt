package com.app.r_search.data.remote

import com.app.r_search.core.util.Constants
import com.app.r_search.data.remote.dto.MealFilterResponse
import com.app.r_search.data.remote.dto.MealLookupResponse
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json

class MealDbApi {

    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
    }

    private val baseUrl = Constants.MEAL_DB_BASE_URL

    /**
     * Filter meals by a single ingredient.
     * Returns a lightweight list (id, name, thumbnail only).
     */
    suspend fun filterByIngredient(ingredient: String): Result<MealFilterResponse> {
        return runCatching {
            client.get("${baseUrl}filter.php") {
                parameter("i", ingredient)
            }.body<MealFilterResponse>()
        }
    }

    /**
     * Lookup full meal details by ID.
     */
    suspend fun lookupMealById(mealId: String): Result<MealLookupResponse> {
        return runCatching {
            client.get("${baseUrl}lookup.php") {
                parameter("i", mealId)
            }.body<MealLookupResponse>()
        }
    }

    fun close() {
        client.close()
    }
}