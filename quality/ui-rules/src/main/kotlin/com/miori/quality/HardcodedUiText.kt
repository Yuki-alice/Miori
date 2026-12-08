package com.miori.quality

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtBinaryExpression
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtStringTemplateEntryWithExpression
import org.jetbrains.kotlin.psi.KtStringTemplateExpression
import org.jetbrains.kotlin.psi.KtValueArgument

class HardcodedUiText(config: Config) : Rule(
    config,
    "Use a Compose string resource for user-facing text.",
) {
    override fun visitStringTemplateExpression(expression: KtStringTemplateExpression) {
        super.visitStringTemplateExpression(expression)
        val literalText = expression.entries
            .filterNot { it is KtStringTemplateEntryWithExpression }
            .joinToString("") { it.text }
        if (literalText == "Miori" || literalText.none { it.isLetter() }) return

        val parents = generateSequence(expression.parent) { it.parent }
            .takeWhile { it !is KtNamedFunction }
        if (parents.any { parent ->
                when (parent) {
                    is KtBinaryExpression -> parent.left?.text in accessibilityArguments
                    is KtValueArgument -> parent.isUiTextArgument()
                    else -> false
                }
            }
        ) {
            report(Finding(Entity.from(expression), "Move this user-facing text to Compose string resources."))
        }
    }

    private fun KtValueArgument.isUiTextArgument(): Boolean {
        val call = parent.parent as? KtCallExpression ?: return false
        val callee = call.calleeExpression?.text ?: return false
        val name = getArgumentName()?.asName?.asString()
        if (name in accessibilityArguments) return true
        if (name == null) return callee in positionalTextCalls && call.valueArguments.firstOrNull() == this
        return name in textArguments && (
            callee in textCalls ||
                callee.endsWith("Preference") ||
                callee.endsWith("Dialog") ||
                callee.endsWith("AppBar") ||
                callee.endsWith("Sheet")
            )
    }

    private companion object {
        val accessibilityArguments = setOf("contentDescription", "stateDescription", "onClickLabel", "onLongClickLabel")
        val textArguments = setOf("text", "title", "label", "message", "summary", "description", "retryLabel", "placeholder")
        val positionalTextCalls = setOf("Text", "SmallTitle", "ShellShortcut", "ShellSubPage", "ShowMessage", "showSnackbar")
        val textCalls = positionalTextCalls + setOf(
            "AppEmptyState", "AppErrorState", "AppStatusBanner", "AppTagPill", "BasicComponent",
            "Button", "TextButton", "TextField", "NavigationRailItem", "NavigationBarItem", "DropdownImpl",
        )
    }
}
