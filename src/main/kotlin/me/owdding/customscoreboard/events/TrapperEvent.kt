package me.owdding.customscoreboard.events

import me.owdding.customscoreboard.AutoElement
import me.owdding.customscoreboard.utils.RemoteStrings
import me.owdding.customscoreboard.utils.Utils.replaceWith
import me.owdding.customscoreboard.utils.Utils.sublistFromFirst
import me.owdding.lib.utils.strings.StringGroup.Companion.resolve
import net.minecraft.network.chat.Component
import tech.thatgravyboat.skyblockapi.api.events.info.ScoreboardUpdateEvent
import tech.thatgravyboat.skyblockapi.api.location.SkyBlockIsland

@AutoElement
object TrapperEvent : Event() {
    override fun getDisplay() = formattedLines

    override fun showIsland() = SkyBlockIsland.inAnyIsland(SkyBlockIsland.THE_BARN)

    override val configLine = "Dark Auction"


    private val formattedLines = mutableListOf<Component>()

    private val remote = RemoteStrings.resolve()
    private val peltsRegex by remote.componentRegex("Pelts: [\\d,.]+.*")
    val mobLocationRegex by remote.componentRegex("Tracker Mob Location:")

    override val regexes by repoBound { setOf(peltsRegex,) }

    override fun onScoreboardUpdate(event: ScoreboardUpdateEvent) {
        formattedLines.replaceWith {
            event.newComponents.find(peltsRegex::matches)?.let(::add)
            addAll(event.newComponents.sublistFromFirst(2, mobLocationRegex::matches))
        }
    }

}
