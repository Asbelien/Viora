package com.tecsup.viora.util

data class EstimatedNutrition(
    val calories: Int,
    val proteins: Int,
    val fats: Int,
    val carbs: Int
)

object RecipeNutritionEstimator {

    fun estimate(ingredients: List<String>, category: String?, servings: Int = 2): EstimatedNutrition {
        val safeServings = servings.coerceAtLeast(1)
        var calories = categoryBaseline(category)
        var proteins = 0
        var fats = 0
        var carbs = 0

        ingredients.forEach { ingredient ->
            val text = ingredient.lowercase()
            when {
                text.contains("chicken") || text.contains("pollo") -> {
                    calories += 140; proteins += 18; fats += 5; carbs += 0
                }
                text.contains("beef") || text.contains("carne") || text.contains("steak") -> {
                    calories += 180; proteins += 16; fats += 12; carbs += 0
                }
                text.contains("fish") || text.contains("salmon") || text.contains("tuna") ||
                    text.contains("pescado") || text.contains("shrimp") || text.contains("prawn") ||
                    text.contains("gambas") || text.contains("calamari") -> {
                    calories += 120; proteins += 15; fats += 4; carbs += 0
                }
                text.contains("egg") || text.contains("huevo") -> {
                    calories += 70; proteins += 6; fats += 5; carbs += 1
                }
                text.contains("rice") || text.contains("arroz") || text.contains("pasta") ||
                    text.contains("noodle") || text.contains("spaghetti") -> {
                    calories += 130; proteins += 3; fats += 1; carbs += 28
                }
                text.contains("potato") || text.contains("papa") || text.contains("patata") -> {
                    calories += 90; proteins += 2; fats += 0; carbs += 20
                }
                text.contains("bread") || text.contains("pan") || text.contains("tortilla") -> {
                    calories += 80; proteins += 3; fats += 1; carbs += 14
                }
                text.contains("cheese") || text.contains("queso") -> {
                    calories += 100; proteins += 6; fats += 8; carbs += 1
                }
                text.contains("cream") || text.contains("crema") || text.contains("butter") ||
                    text.contains("mantequilla") || text.contains("oil") || text.contains("aceite") -> {
                    calories += 90; proteins += 0; fats += 10; carbs += 0
                }
                text.contains("bean") || text.contains("lentil") || text.contains("chickpea") ||
                    text.contains("garbanzo") || text.contains("frijol") -> {
                    calories += 80; proteins += 5; fats += 1; carbs += 12
                }
                text.contains("tomato") || text.contains("tomate") || text.contains("onion") ||
                    text.contains("cebolla") || text.contains("pepper") || text.contains("pimiento") ||
                    text.contains("vegetable") || text.contains("verdura") || text.contains("spinach") ||
                    text.contains("espinaca") || text.contains("salad") || text.contains("ensalada") -> {
                    calories += 25; proteins += 1; fats += 0; carbs += 4
                }
                text.contains("sugar") || text.contains("azúcar") || text.contains("azucar") ||
                    text.contains("chocolate") || text.contains("honey") || text.contains("miel") -> {
                    calories += 60; proteins += 0; fats += 1; carbs += 14
                }
                text.contains("chorizo") || text.contains("bacon") || text.contains("ham") ||
                    text.contains("jamón") || text.contains("jamon") -> {
                    calories += 120; proteins += 8; fats += 9; carbs += 1
                }
                text.contains("yogurt") || text.contains("yogur") || text.contains("milk") ||
                    text.contains("leche") -> {
                    calories += 50; proteins += 3; fats += 2; carbs += 4
                }
                else -> {
                    calories += 35; proteins += 1; fats += 1; carbs += 3
                }
            }
        }

        return EstimatedNutrition(
            calories = (calories / safeServings).coerceIn(180, 900),
            proteins = (proteins / safeServings).coerceIn(8, 60),
            fats = (fats / safeServings).coerceIn(5, 45),
            carbs = (carbs / safeServings).coerceIn(10, 90)
        )
    }

    private fun categoryBaseline(category: String?): Int = when (category?.lowercase()) {
        "dessert", "postre" -> 380
        "breakfast", "desayuno" -> 320
        "seafood", "mariscos" -> 340
        "chicken", "pollo" -> 360
        "beef", "carne" -> 400
        "vegetarian", "vegetariano", "vegan" -> 280
        "pasta" -> 350
        else -> 300
    }
}
