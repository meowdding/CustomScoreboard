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
object CopperElement : NumberTrackingElement(TextColor.RED) {

    override fun getDisplay(): Any {
        checkDifference(CurrencyAPI.copper)
        val line = Text.join(CurrencyAPI.copper.format(), temporaryChangeDisplay)

        return CustomScoreboardRenderer.formatNumberDisplayDisplay(CustomPrefix.COPPER, line, numberColor).withActions {
            hover(Text.of("Click to teleport to your barn.", TextColor.GRAY))
            command = "/tptoplot barn"
        }
    }

    override fun showIsland() = SkyBlockIsland.inAnyIsland(SkyBlockIsland.GARDEN)
    override fun isLineActive() = CurrencyAPI.copper > 0

    override val configLine = "Copper"
    override val id = "COPPER"

    private val copperRegex by RemoteStrings.resolve().regex("(?:Copper|Brass): [\\d,]+.*")
    override val regexes = setOf(copperRegex)
}
