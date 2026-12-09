package me.owdding.customscoreboard.elements

import me.owdding.customscoreboard.config.category.CustomPrefix
import me.owdding.customscoreboard.config.category.LinesConfig
import me.owdding.customscoreboard.core.CustomScoreboardRenderer
import me.owdding.customscoreboard.core.NumberTrackingElement
import me.owdding.customscoreboard.core.ScoreboardLine.Companion.withActions
import me.owdding.customscoreboard.utils.NumberUtils.format
import me.owdding.customscoreboard.utils.RemoteStrings
import me.owdding.customscoreboard.utils.ScoreboardElement
import me.owdding.lib.utils.strings.StringGroup.Companion.resolve
import tech.thatgravyboat.skyblockapi.api.location.SkyBlockIsland
import tech.thatgravyboat.skyblockapi.api.profile.community.CommunityCenterAPI
import tech.thatgravyboat.skyblockapi.api.profile.currency.CurrencyAPI
import tech.thatgravyboat.skyblockapi.utils.text.Text
import tech.thatgravyboat.skyblockapi.utils.text.TextBuilder.append
import tech.thatgravyboat.skyblockapi.utils.text.TextColor

@ScoreboardElement
object BitsElement : NumberTrackingElement(TextColor.AQUA) {
    fun line() = Text.of(CurrencyAPI.bits.format()) {
        if (LinesConfig.showBitsAvailable) {
            append("/", TextColor.GRAY)
            append(CommunityCenterAPI.bitsAvailable.format())
        }
    }

    override fun getDisplay(): Any {
        val bits = CurrencyAPI.bits
        checkDifference(bits)
        val line = Text.join(line(), temporaryChangeDisplay)

        return CustomScoreboardRenderer.formatNumberDisplayDisplay(CustomPrefix.BITS, line, numberColor).withActions {
            hover(Text.of("Click to open the SkyBlock menu to resync your bits.", TextColor.GRAY))
            command = "/sbmenu"
        }
    }

    override fun showIsland() = !SkyBlockIsland.inAnyIsland(SkyBlockIsland.THE_CATACOMBS, SkyBlockIsland.KUUDRA)
    override fun isLineActive() = CurrencyAPI.bits > 0 || (LinesConfig.showBitsAvailable && CommunityCenterAPI.bitsAvailable > 0)

    override val configLine = "Bits"
    override val id = "BITS"

    private val bitsRegex by RemoteStrings.resolve().regex("Bits: [\\d,.]+.*")
    override val regexes by repoBound { setOf(bitsRegex) }
}
