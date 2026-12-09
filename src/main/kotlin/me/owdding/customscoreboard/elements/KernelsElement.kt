package me.owdding.customscoreboard.elements

import me.owdding.customscoreboard.config.category.CustomPrefix
import me.owdding.customscoreboard.core.CustomScoreboardRenderer
import me.owdding.customscoreboard.core.NumberTrackingElement
import me.owdding.customscoreboard.utils.NumberUtils.format
import me.owdding.customscoreboard.utils.RemoteStrings
import me.owdding.customscoreboard.utils.ScoreboardElement
import me.owdding.lib.utils.strings.StringGroup.Companion.resolve
import tech.thatgravyboat.skyblockapi.api.data.MayorPerks
import tech.thatgravyboat.skyblockapi.api.profile.currency.CurrencyAPI
import tech.thatgravyboat.skyblockapi.utils.text.Text
import tech.thatgravyboat.skyblockapi.utils.text.TextColor

@ScoreboardElement
object KernelsElement : NumberTrackingElement(TextColor.YELLOW) {
    override fun getDisplay(): Any {
        val kernels = CurrencyAPI.kernels
        checkDifference(kernels)
        val line = Text.join(kernels.format(), temporaryChangeDisplay)
        return CustomScoreboardRenderer.formatNumberDisplayDisplay(CustomPrefix.KERNELS, line, numberColor)
    }

    override fun showWhen(): Boolean = MayorPerks.GRAND_FEAST.active
    override fun isLineActive() = CurrencyAPI.kernels > 0

    override val configLine = "Kernels"
    override val id = "KERNELS"

    private val kernelsRegex by RemoteStrings.resolve().regex("Kernels: [\\d,.]+.*")
    override val regexes by repoBound { setOf(kernelsRegex) }
}
