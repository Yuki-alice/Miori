package com.miori.quality

import dev.detekt.api.RuleName
import dev.detekt.api.RuleSet
import dev.detekt.api.RuleSetId
import dev.detekt.api.RuleSetProvider

class UiRuleSetProvider : RuleSetProvider {
    override val ruleSetId = RuleSetId("app-ui")

    override fun instance() = RuleSet(
        ruleSetId,
        mapOf(
            RuleName("HardcodedUiText") to ::HardcodedUiText,
            RuleName("LiteralUiDimensions") to ::LiteralUiDimensions,
        ),
    )
}
