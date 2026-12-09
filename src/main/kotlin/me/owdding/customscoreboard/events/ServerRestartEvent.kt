package me.owdding.customscoreboard.events

import me.owdding.customscoreboard.AutoElement
import me.owdding.customscoreboard.utils.RemoteStrings
import me.owdding.lib.utils.strings.StringGroup.Companion.resolve
import net.minecraft.network.chat.Component
import tech.thatgravyboat.skyblockapi.api.events.info.ScoreboardUpdateEvent

@AutoElement
object ServerRestartEvent : Event() {
    override fun getDisplay() = formattedLine

    override val configLine = "Server Restart"


    private var formattedLine: Component? = null

    private val restartRegex by RemoteStrings.resolve().componentRegex("Server closing.*")
    override val regexes by repoBound { setOf(restartRegex) }

    override fun onScoreboardUpdate(event: ScoreboardUpdateEvent) {
        formattedLine = event.newComponents.find(restartRegex::matches)
    }
}
