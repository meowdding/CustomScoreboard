package me.owdding.customscoreboard.events

import me.owdding.customscoreboard.AutoElement
import me.owdding.customscoreboard.utils.RemoteStrings
import me.owdding.customscoreboard.utils.Utils.replaceWithMatches
import me.owdding.lib.utils.strings.StringGroup.Companion.resolve
import net.minecraft.network.chat.Component
import tech.thatgravyboat.skyblockapi.api.events.info.ScoreboardUpdateEvent
import tech.thatgravyboat.skyblockapi.api.location.SkyBlockAreas
import tech.thatgravyboat.skyblockapi.api.location.SkyBlockIsland
import tech.thatgravyboat.skyblockapi.utils.text.Text
import tech.thatgravyboat.skyblockapi.utils.text.TextColor

@AutoElement
object VotingEvent : Event() {
    override fun getDisplay() = formattedLines

    override fun showWhen() = SkyBlockAreas.ELECTION_ROOM.inArea()

    override fun showIsland() = SkyBlockIsland.inAnyIsland(SkyBlockIsland.HUB)

    override val configLine = "Voting"

    override val configLineHover = listOf(
        "Shows the current voting event.",
        "Only visible in the election room.",
    ).map { Text.of(it, TextColor.GRAY) }


    private val remote = RemoteStrings.resolve()
    private val titleRegex by remote.componentRegex("Year \\d+ Votes")
    private val subtitleRegex by remote.componentRegex("Waiting for|your vote\\.\\.\\.")
    private val candidatesRegex by remote.componentRegex("\\|{15}.+")
    override val regexes by repoBound { setOf(titleRegex, subtitleRegex, candidatesRegex) }

    private val formattedLines = mutableListOf<Component>()

    override fun onScoreboardUpdate(event: ScoreboardUpdateEvent) {
        formattedLines.replaceWithMatches(event.newComponents, regexes)
    }
}
