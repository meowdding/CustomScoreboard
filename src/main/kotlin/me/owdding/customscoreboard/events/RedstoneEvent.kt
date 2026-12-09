package me.owdding.customscoreboard.events

import me.owdding.customscoreboard.AutoElement
import me.owdding.customscoreboard.utils.RemoteStrings
import me.owdding.lib.utils.strings.StringGroup.Companion.resolve
import net.minecraft.network.chat.Component
import tech.thatgravyboat.skyblockapi.api.events.info.ScoreboardUpdateEvent
import tech.thatgravyboat.skyblockapi.api.location.SkyBlockIsland

@AutoElement
object RedstoneEvent : Event() {
    override fun getDisplay() = formattedLine

    override fun showIsland() = SkyBlockIsland.inAnyIsland(SkyBlockIsland.PRIVATE_ISLAND)

    override val configLine = "Redstone"


    private var formattedLine: Component? = null

    private val redstoneRegex by RemoteStrings.resolve().componentRegex(" ⚡ Redstone: [\\d.,]+%")
    override val regexes by repoBound { setOf(redstoneRegex) }

    override fun onScoreboardUpdate(event: ScoreboardUpdateEvent) {
        formattedLine = event.newComponents.find(redstoneRegex::matches)
    }
}
