package me.owdding.customscoreboard.elements

import me.owdding.customscoreboard.config.category.CustomPrefix
import me.owdding.customscoreboard.core.CustomScoreboardRenderer
import me.owdding.customscoreboard.core.NumberTrackingElement
import me.owdding.customscoreboard.utils.NumberUtils.format
import me.owdding.customscoreboard.utils.RemoteStrings
import me.owdding.customscoreboard.utils.ScoreboardElement
import me.owdding.lib.utils.strings.StringGroup.Companion.resolve
import tech.thatgravyboat.skyblockapi.api.location.SkyBlockIsland
import tech.thatgravyboat.skyblockapi.api.profile.currency.CurrencyAPI
import tech.thatgravyboat.skyblockapi.utils.text.Text
import tech.thatgravyboat.skyblockapi.utils.text.TextColor

@ScoreboardElement
object SowdustElement : NumberTrackingElement(TextColor.DARK_GREEN) {
    override fun getDisplay(): Any {
        val sowdust = CurrencyAPI.sowdust
        checkDifference(sowdust)
        val line = Text.join(sowdust.format(), temporaryChangeDisplay)
        return CustomScoreboardRenderer.formatNumberDisplayDisplay(CustomPrefix.SOWDUST, line, numberColor)
    }

    override fun showIsland() = SkyBlockIsland.inAnyIsland(SkyBlockIsland.GARDEN)
    override fun isLineActive() = CurrencyAPI.sowdust > 0

    override val configLine = "Sowdust"
    override val id = "SOWDUST"

    private val sowdustRegex by RemoteStrings.resolve().regex("Sowdust: [\\d,.]+.*")
    override val regexes by repoBound { setOf(sowdustRegex) }
}
