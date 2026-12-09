package me.owdding.customscoreboard.events

import me.owdding.customscoreboard.AutoElement
import me.owdding.customscoreboard.utils.RemoteStrings
import me.owdding.lib.utils.strings.StringGroup.Companion.resolve
import net.minecraft.network.chat.Component
import tech.thatgravyboat.skyblockapi.api.events.info.ScoreboardUpdateEvent

@AutoElement
object EssenceEvent : Event() {
    override fun getDisplay() = formattedLine

    override val configLine = "Essence"


    private var formattedLine: Component? = null

    private val essenceRegex by RemoteStrings.resolve().componentRegex(".*Essence: [\\d,.]+")
    override val regexes by repoBound { setOf(essenceRegex) }

    override fun onScoreboardUpdate(event: ScoreboardUpdateEvent) {
        formattedLine = event.newComponents.find(essenceRegex::matches)
    }
}
