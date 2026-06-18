package com.tecsup.viora.util

data class ParsedIngredient(
    val quantity: String?,
    val name: String
)

object RecipeTextFormatter {

    private val numberedStepRegex = Regex("""(?m)^\s*\d+[\.\):\-]\s*""")
    private val ingredientMeasureRegex = Regex(
        """^([\d.,/½¼¾⅓⅔]+\s*(?:g|gr|gramos?|kg|ml|l|litros?|tsp|tbsp|cup|cups|oz|lb|unidad(?:es)?|tazas?|cucharadas?|cucharaditas?|dientes?|ramas?|hojas?|rodajas?|pizca|al gusto)?)\s+(.+)$""",
        RegexOption.IGNORE_CASE
    )

    fun parseIngredient(raw: String): ParsedIngredient {
        val text = raw.trim().removePrefix("•").trim()
        if (text.isBlank()) return ParsedIngredient(null, text)

        ingredientMeasureRegex.find(text)?.let { match ->
            return ParsedIngredient(
                quantity = match.groupValues[1].trim(),
                name = match.groupValues[2].trim().replaceFirstChar { it.uppercase() }
            )
        }

        val simpleNumber = Regex("""^([\d.,/]+)\s+(.+)$""").find(text)
        return if (simpleNumber != null) {
            ParsedIngredient(
                quantity = simpleNumber.groupValues[1].trim(),
                name = simpleNumber.groupValues[2].trim().replaceFirstChar { it.uppercase() }
            )
        } else {
            ParsedIngredient(null, text.replaceFirstChar { it.uppercase() })
        }
    }

    fun parseCookingSteps(instructions: String): List<String> {
        val text = instructions
            .trim()
            .replace("\r\n", "\n")
            .replace(Regex("""\n{3,}"""), "\n\n")

        if (text.isBlank()) return emptyList()

        if (numberedStepRegex.containsMatchIn(text)) {
            return text.split(numberedStepRegex)
                .map { cleanStep(it) }
                .filter { it.isNotBlank() }
        }

        val pasoSteps = text.split(Regex("""(?i)(?=paso\s+\d+[\.\):\-]\s*)"""))
            .map { cleanStep(it.replace(Regex("""(?i)^paso\s+\d+[\.\):\-]\s*"""), "")) }
            .filter { it.length > 10 }
        if (pasoSteps.size > 1) return pasoSteps

        val paragraphSteps = text.split(Regex("""\n\s*\n"""))
            .map { cleanStep(it) }
            .filter { it.length > 12 }
        if (paragraphSteps.size > 1) return paragraphSteps

        val sentenceSteps = text.split(Regex("""(?<=[.!?])\s+"""))
            .map { cleanStep(it) }
            .filter { it.length > 15 }

        return if (sentenceSteps.size > 1) sentenceSteps else listOf(cleanStep(text))
    }

    private fun cleanStep(step: String): String {
        return step
            .trim()
            .removePrefix("•")
            .trim()
            .replace(Regex("""\s+"""), " ")
            .trimEnd('.', ' ')
            .let { if (it.endsWith(".")) it else "$it." }
    }
}
