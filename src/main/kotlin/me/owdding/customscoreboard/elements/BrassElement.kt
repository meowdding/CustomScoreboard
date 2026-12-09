package me.owdding.customscoreboard.elements

import me.owdding.customscoreboard.config.category.CustomPrefix
import me.owdding.customscoreboard.core.CustomScoreboardRenderer
import me.owdding.customscoreboard.core.NumberTrackingElement
import me.owdding.customscoreboard.core.ScoreboardLine.Companion.withActions
import me.owdding.customscoreboard.utils.NumberUtils.format
import me.owdding.customscoreboard.utils.RemoteStrings
import me.owdding.customscoreboard.utils.ScoreboardElement
import me.owdding.lib.utils.strings.StringGroup.Companion.resolve
import tech.thatgravyboat.skyblockapi.api.location.SkyBlockIsland
import tech.thatgravyboat.skyblockapi.api.profile.currency.CurrencyAPI
import tech.thatgravyboat.skyblockapi.utils.text.Text
import tech.thatgravyboat.skyblockapi.utils.text.TextColor

@ScoreboardElement
object BrassElement : NumberTrackingElement(TextColor.RED) {

    override fun getDisplay(): Any {
        checkDifference(CurrencyAPI.brass)
        val line = Text.join(CurrencyAPI.brass.format(), temporaryChangeDisplay)

        return CustomScoreboardRenderer.formatNumberDisplayDisplay(CustomPrefix.BRASS, line, numberColor).withActions {
            hover(Text.of("Click to teleport to your barn.", TextColor.GRAY))
            command = "/tptoplot barn"
        }
    }

    override fun showIsland() = SkyBlockIsland.inAnyIsland(SkyBlockIsland.GARDEN)
    override fun isLineActive() = CurrencyAPI.brass > 0

    override val configLine = "Brass"
    override val id = "BRASS"

    private val brassRegex by RemoteStrings.resolve().regex("(?:Copper|Brass): [\\d,]+.*")
    override val regexes by repoBound { setOf(brassRegex) }
}
