package com.app.r_search.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable


@Serializable
data class MealFilterResponse(
    @SerialName("meals") val meals: List<MealSummaryDto>? = null
)

@Serializable
data class MealSummaryDto (
    @SerialName("idMeal") val idMeal: String,
    @SerialName("strMeal") val strMeal: String,
    @SerialName("strMealThumb") val strMealThumb: String
)