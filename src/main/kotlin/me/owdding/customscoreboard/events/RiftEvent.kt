package me.owdding.customscoreboard.events

import me.owdding.customscoreboard.AutoElement
import me.owdding.customscoreboard.utils.RemoteStrings
import me.owdding.customscoreboard.utils.Utils.replaceWithMatches
import me.owdding.lib.utils.strings.StringGroup.Companion.resolve
import net.minecraft.network.chat.Component
import tech.thatgravyboat.skyblockapi.api.events.info.ScoreboardUpdateEvent
import tech.thatgravyboat.skyblockapi.api.location.SkyBlockIsland

@AutoElement
object RiftEvent : Event() {
    override fun getDisplay() = formattedLines

    override fun showIsland() = SkyBlockIsland.inAnyIsland(SkyBlockIsland.THE_RIFT)

    override val configLine = "Rift"


    private val formattedLines = mutableListOf<Component>()

    private val remote = RemoteStrings.resolve()
    private val effigiesRegex by remote.componentRegex("Effigies: ⧯*")
    private val hotdogContestRegex by remote.componentRegex("Hot Dog Contest|Eaten: \\d+/\\d+")
    private val aveikxRegex by remote.componentRegex("Time spent sitting|with Ävaeìkx: .*")
    private val cluesRegex by remote.componentRegex("Clues: \\d+/\\d+")
    private val barryProtestRegex by remote.componentRegex("First Up|Find and talk with Barry|Talk with Barry")
    private val protestorsHandledRegex by remote.componentRegex("Protestors handled: \\d+/\\d+")
    private val timeSlicedRegex by remote.componentRegex("TIME SLICED!")
    private val bigDamageRegex by remote.componentRegex("\\s*Big damage in: [\\w\\s]+")

    private val riftDimensionRegex by remote.componentRegex(" Rift Dimension")

    private val lineRegexes by repoBound {
        setOf(
            effigiesRegex,
            hotdogContestRegex,
            aveikxRegex,
            cluesRegex,
            barryProtestRegex,
            protestorsHandledRegex,
            timeSlicedRegex,
            bigDamageRegex,
        )
    }

    override val regexes get() = lineRegexes + riftDimensionRegex

    override fun onScoreboardUpdate(event: ScoreboardUpdateEvent) {
        formattedLines.replaceWithMatches(event.newComponents, lineRegexes)
    }
}
