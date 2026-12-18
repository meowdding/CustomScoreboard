package me.owdding.customscoreboard.events

import me.owdding.customscoreboard.AutoElement
import me.owdding.customscoreboard.utils.RemoteStrings
import me.owdding.customscoreboard.utils.Utils.replaceWithMatches
import me.owdding.lib.utils.strings.StringGroup.Companion.resolve
import net.minecraft.network.chat.Component
import tech.thatgravyboat.skyblockapi.api.events.info.ScoreboardUpdateEvent

@AutoElement
object QueueEvent : Event() {
    override fun getDisplay() = formattedLines

    override val configLine = "Queue"


    private val formattedLines = mutableListOf<Component>()

    private val queueRegexes by RemoteStrings.resolve().componentRegexes("Queued:.*", "Tier: .*", "Position: #\\d+ Since: .*", "Waiting on party leader!")
    override val regexes by repoBound { queueRegexes.toSet() }


    override fun onScoreboardUpdate(event: ScoreboardUpdateEvent) {
        formattedLines.replaceWithMatches(event.newComponents, regexes)
    }
}
