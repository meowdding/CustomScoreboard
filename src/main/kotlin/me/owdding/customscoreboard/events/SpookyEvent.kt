package me.owdding.customscoreboard.events

import me.owdding.customscoreboard.AutoElement
import me.owdding.customscoreboard.utils.NumberUtils.format
import me.owdding.customscoreboard.utils.RemoteStrings
import me.owdding.lib.utils.strings.StringGroup.Companion.resolve
import net.minecraft.network.chat.Component
import tech.thatgravyboat.skyblockapi.api.area.hub.SpookyFestivalAPI
import tech.thatgravyboat.skyblockapi.api.events.info.ScoreboardUpdateEvent
import tech.thatgravyboat.skyblockapi.utils.extentions.isInFuture
import tech.thatgravyboat.skyblockapi.utils.extentions.until
import tech.thatgravyboat.skyblockapi.utils.text.Text
import tech.thatgravyboat.skyblockapi.utils.text.TextBuilder.append
import tech.thatgravyboat.skyblockapi.utils.text.TextColor
import tech.thatgravyboat.skyblockapi.utils.text.TextStyle.color

@AutoElement
object SpookyEvent : Event() {
    override fun getDisplay() = formattedLines

    override val configLine = "Spooky"

    private val timeRegex by RemoteStrings.resolve().regex("Spooky Festival (\\d+:)?\\d{1,2}:\\d{2}")
    override val regexes by repoBound { setOf(timeRegex) }

    private var formattedLines: List<Component> = emptyList()

    override fun onScoreboardUpdate(event: ScoreboardUpdateEvent) {
        if (SpookyFestivalAPI.onGoing && SpookyFestivalAPI.estimatedEnd.isInFuture()) {
            formattedLines = listOf(
                Text.of("Spooky Festival ") {
                    color = TextColor.ORANGE
                    append(getTime(), TextColor.WHITE)
                },
                Text.of("Your Candy:", TextColor.GRAY),
                getCandy(),
            )
        } else formattedLines = emptyList()
    }

    private fun getTime(): String = SpookyFestivalAPI.estimatedEnd.until().toComponents { hours, minutes, seconds, _ ->
        if (hours > 0) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }

    private fun getCandy() = Text.of {
        color = TextColor.GRAY
        append("${SpookyFestivalAPI.greenCandy.format()} Green", TextColor.GREEN)
        append(", ")
        append("${SpookyFestivalAPI.purpleCandy.format()} Purple", TextColor.DARK_PURPLE)
        append(" (")
        append(SpookyFestivalAPI.points.format(), TextColor.ORANGE)
        append(" pts.)")
    }
}
