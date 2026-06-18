package com.tecsup.viora.domain.model

data class RecipeSearchFilter(
    val query: String = "",
    val diet: String? = null,
    val area: String? = null,
    val maxReadyTime: Int? = null,
    val minProtein: Int? = null,
    val maxCalories: Int? = null
)
