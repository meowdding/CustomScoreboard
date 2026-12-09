package me.owdding.customscoreboard.elements

import me.owdding.customscoreboard.config.category.CustomPrefix
import me.owdding.customscoreboard.core.CustomScoreboardRenderer
import me.owdding.customscoreboard.core.ScoreboardLine.Companion.withActions
import me.owdding.customscoreboard.utils.RemoteStrings
import me.owdding.customscoreboard.utils.ScoreboardElement
import me.owdding.lib.utils.strings.StringGroup.Companion.resolve
import tech.thatgravyboat.skyblockapi.api.area.mining.GlaciteAPI
import tech.thatgravyboat.skyblockapi.api.location.SkyBlockIsland
import tech.thatgravyboat.skyblockapi.utils.text.Text
import tech.thatgravyboat.skyblockapi.utils.text.TextColor

@ScoreboardElement
object ColdElement : Element() {
    override fun getDisplay() =
        CustomScoreboardRenderer.formatNumberDisplayDisplay(CustomPrefix.COLD, Text.of("${-GlaciteAPI.cold}❄"), TextColor.AQUA).withActions {
            hover(Text.of("Click to warp to the basecamp.", TextColor.GRAY))
            command = "/warp basecamp"
        }

    override fun showWhen() = GlaciteAPI.inColdArea() && (GlaciteAPI.cold > 0)

    override fun showIsland() = SkyBlockIsland.inAnyIsland(SkyBlockIsland.DWARVEN_MINES, SkyBlockIsland.SAFARI, SkyBlockIsland.MINESHAFT)

    override val configLine = "Cold"
    override val id = "COLD"

    private val coldRegex by RemoteStrings.resolve().regex("Cold: -?\\d+❄")
    override val regexes by repoBound { setOf(coldRegex) }
}
