package me.owdding.customscoreboard.events

import me.owdding.customscoreboard.AutoElement
import me.owdding.customscoreboard.utils.RemoteStrings
import me.owdding.customscoreboard.utils.TextUtils.trim
import me.owdding.ktmodules.Module
import me.owdding.lib.utils.strings.StringGroup.Companion.resolve
import net.minecraft.network.chat.Component
import tech.thatgravyboat.skyblockapi.api.events.base.Subscription
import tech.thatgravyboat.skyblockapi.api.events.base.predicates.OnlyWidget
import tech.thatgravyboat.skyblockapi.api.events.info.TabWidget
import tech.thatgravyboat.skyblockapi.api.events.info.TabWidgetChangeEvent
import tech.thatgravyboat.skyblockapi.api.location.SkyBlockIsland

@Module
@AutoElement
object BroodmotherEvent : Event() {
    override fun getDisplay() = stateString

    override fun showIsland() = SkyBlockIsland.inAnyIsland(SkyBlockIsland.SPIDERS_DEN)

    override val configLine = "Broodmother"


    private var stateString: Component? = null

    private val broodmotherRegex by RemoteStrings.resolve().componentRegex(" ?Broodmother: (?<state>.*)")
    override val regexes by repoBound { setOf(broodmotherRegex) }

    @OnlyWidget(TabWidget.AREA)
    @Subscription
    private fun onTabWidgetUpdate(event: TabWidgetChangeEvent) {
        event.newComponents.find(broodmotherRegex::matches)?.let {
            stateString = it.trim()
        }
    }
}
