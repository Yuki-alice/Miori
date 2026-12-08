package com.miori.quality

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtExpression

class LiteralUiDimensions(config: Config) : Rule(
    config,
    "Use a design token for numeric dp dimensions and corner sizes.",
) {
    override fun visitDotQualifiedExpression(expression: KtDotQualifiedExpression) {
        super.visitDotQualifiedExpression(expression)
        if (expression.selectorExpression?.text == "dp" && expression.receiverExpression.isNumber()) {
            report(Finding(Entity.from(expression), "Use a design token for this dp dimension."))
        }
    }

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        if (expression.calleeExpression?.text == "RoundedCornerShape") {
            expression.valueArguments.mapNotNull { it.getArgumentExpression() }
                .filter { it.isNumber() }
                .forEach { radius ->
                    report(Finding(Entity.from(radius), "Use a shape or radius token for this corner size."))
                }
        }
    }

    private fun KtExpression.isNumber(): Boolean = numericLiteral.matches(text)

    private companion object {
        val numericLiteral = Regex("""[+-]?(?:\d[\d_]*(?:\.\d[\d_]*)?|\.\d[\d_]+)(?:[eE][+-]?\d[\d_]*)?[fF]?""")
    }
}
