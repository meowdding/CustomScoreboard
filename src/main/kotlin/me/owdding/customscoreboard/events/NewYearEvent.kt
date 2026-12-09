package me.owdding.customscoreboard.events

import me.owdding.customscoreboard.AutoElement
import me.owdding.customscoreboard.utils.RemoteStrings
import me.owdding.lib.utils.strings.StringGroup.Companion.resolve
import net.minecraft.network.chat.Component
import tech.thatgravyboat.skyblockapi.api.events.info.ScoreboardUpdateEvent

@AutoElement
object NewYearEvent : Event() {
    override fun getDisplay() = formattedLine

    override val configLine = "New Year"


    private var formattedLine: Component? = null

    private val newYearRegex by RemoteStrings.resolve().componentRegex("New Year Event! [\\d:]*")
    override val regexes by repoBound { setOf(newYearRegex) }

    override fun onScoreboardUpdate(event: ScoreboardUpdateEvent) {
        formattedLine = event.newComponents.find(newYearRegex::matches)
    }
}
