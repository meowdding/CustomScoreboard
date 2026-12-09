package me.owdding.customscoreboard.events

import me.owdding.customscoreboard.AutoElement
import me.owdding.customscoreboard.utils.RemoteStrings
import me.owdding.lib.utils.strings.StringGroup.Companion.resolve
import net.minecraft.network.chat.Component
import tech.thatgravyboat.skyblockapi.api.events.info.ScoreboardUpdateEvent

@AutoElement
object AnniversaryEvent : Event() {
    override fun getDisplay() = formattedLine

    override val configLine = "Anniversary"


    private var formattedLine: Component? = null

    private val anniversaryRegex by RemoteStrings.resolve().componentRegex("\\d+th Anniversary [\\d:]+")
    override val regexes by repoBound { setOf(anniversaryRegex) }

    override fun onScoreboardUpdate(event: ScoreboardUpdateEvent) {
        formattedLine = event.newComponents.find(anniversaryRegex::matches)
    }
}
