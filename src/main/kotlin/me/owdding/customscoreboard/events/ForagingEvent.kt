package me.owdding.customscoreboard.events

import me.owdding.customscoreboard.AutoElement
import me.owdding.customscoreboard.config.category.LinesConfig
import me.owdding.customscoreboard.utils.CommonRegexes
import me.owdding.customscoreboard.utils.RemoteStrings
import me.owdding.customscoreboard.utils.Utils.replaceWith
import me.owdding.customscoreboard.utils.Utils.sublistFromFirst
import me.owdding.ktmodules.Module
import me.owdding.lib.utils.strings.StringGroup.Companion.resolve
import net.minecraft.network.chat.Component
import tech.thatgravyboat.skyblockapi.api.events.base.Subscription
import tech.thatgravyboat.skyblockapi.api.events.info.ScoreboardUpdateEvent
import tech.thatgravyboat.skyblockapi.api.events.info.TabWidget
import tech.thatgravyboat.skyblockapi.api.events.info.TabWidgetChangeEvent
import tech.thatgravyboat.skyblockapi.api.location.SkyBlockIsland

@Module
@AutoElement
object ForagingEvent : Event() {
    override fun getDisplay() = formattedLines + (contestScoreboardLines.takeUnless { it.isEmpty() } ?: contestTabLines)

    override fun showIsland() = SkyBlockIsland.inAnyIsland(SkyBlockIsland.GALATEA, SkyBlockIsland.TORRHUS_CANYON, SkyBlockIsland.SAFARI)

    override val configLine = "Foraging"


    private val remote = RemoteStrings.resolve()
    private val whisperRegex by remote.componentRegex(".*Whispers: [\\w,.]+.*")
    private val hotfRegex by remote.componentRegex("\\s*HOTF: [\\w,.]+.*")
    val contestRegex by remote.componentRegex("(?:Agatha|Miria)'s Contest.*")
    private val capturedMobsRegex by remote.componentRegex("Captured Mobs: [\\d,.]+")
    private val autoClosingInRegex by remote.componentRegex("Auto-closing in: (?:[\\d:]+|soon)")

    override val regexes by repoBound { setOf(whisperRegex, hotfRegex, capturedMobsRegex, autoClosingInRegex) }

    private val formattedLines = mutableListOf<Component>()
    private var contestScoreboardLines = listOf<Component>()
    private var contestTabLines = listOf<Component>()

    override fun onScoreboardUpdate(event: ScoreboardUpdateEvent) {
        formattedLines.replaceWith {
            if (LinesConfig.showHypixelPowder) {
                event.newComponents.find(whisperRegex::matches)?.let(::add)
            }
            event.newComponents.find(hotfRegex::matches)?.let(::add)
            event.newComponents.find(capturedMobsRegex::matches)?.let(::add)
            removeIf(CommonRegexes.hypixelFooterRegex::matches)
        }
        contestScoreboardLines = event.newComponents.sublistFromFirst(3, contestRegex::matches)
    }

    @Subscription
    private fun onTabWidget(event: TabWidgetChangeEvent) {
        if (event.widget != TabWidget.AGATHA_CONTEST && event.widget != TabWidget.MIRIA_CONTEST) return
        contestTabLines = event.newComponents
    }
}
