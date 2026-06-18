package com.tecsup.viora.domain.model

data class Ingredient(
    val id: String = "",
    val userId: String = "",
    val name: String = "",
    val quantity: Double = 0.0,
    val unit: String = "",
    val registrationDate: Long = System.currentTimeMillis(),
    val expiryDate: Long? = null
)
