package com.tecsup.viora.domain.model

data class DetectedIngredient(
    val name: String,
    val quantity: Double = 1.0,
    val unit: String = "unidades",
    val selected: Boolean = true
)
