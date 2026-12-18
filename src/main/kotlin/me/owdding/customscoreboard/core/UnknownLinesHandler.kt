package me.owdding.customscoreboard.core

import me.owdding.customscoreboard.CustomScoreboardMod
import me.owdding.customscoreboard.config.Config
import me.owdding.customscoreboard.elements.ObjectiveElement
import me.owdding.customscoreboard.elements.SlayerElement
import me.owdding.customscoreboard.events.DarkAuctionEvent
import me.owdding.customscoreboard.events.ForagingEvent
import me.owdding.customscoreboard.events.JacobsContestEvent
import me.owdding.customscoreboard.events.TrapperEvent
import me.owdding.customscoreboard.utils.RegisterCustomScoreboardCommandEvent
import me.owdding.customscoreboard.utils.RemoteStrings
import me.owdding.customscoreboard.utils.Utils.nextAfter
import me.owdding.customscoreboard.utils.Utils.sendWithPrefix
import me.owdding.ktmodules.Module
import me.owdding.lib.extensions.removeIf
import me.owdding.lib.utils.strings.StringGroup.Companion.resolve
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.ComponentSerialization
import tech.thatgravyboat.skyblockapi.api.SkyBlockAPI
import tech.thatgravyboat.skyblockapi.api.events.base.Subscription
import tech.thatgravyboat.skyblockapi.api.events.base.predicates.OnlyOnSkyBlock
import tech.thatgravyboat.skyblockapi.api.events.hypixel.ServerChangeEvent
import tech.thatgravyboat.skyblockapi.api.events.info.ScoreboardUpdateEvent
import tech.thatgravyboat.skyblockapi.api.location.LocationAPI
import tech.thatgravyboat.skyblockapi.api.location.SkyBlockArea
import tech.thatgravyboat.skyblockapi.api.location.SkyBlockIsland
import tech.thatgravyboat.skyblockapi.helpers.McClient
import tech.thatgravyboat.skyblockapi.utils.extentions.currentInstant
import tech.thatgravyboat.skyblockapi.utils.extentions.since
import tech.thatgravyboat.skyblockapi.utils.json.Json.toJson
import tech.thatgravyboat.skyblockapi.utils.text.Text
import tech.thatgravyboat.skyblockapi.utils.text.TextBuilder.append
import tech.thatgravyboat.skyblockapi.utils.text.TextColor
import tech.thatgravyboat.skyblockapi.utils.text.TextProperties.stripped
import tech.thatgravyboat.skyblockapi.utils.text.TextStyle.color
import tech.thatgravyboat.skyblockapi.utils.text.TextStyle.hover
import tech.thatgravyboat.skyblockapi.utils.text.TextStyle.onClick
import tech.thatgravyboat.skyblockapi.utils.text.TextStyle.url
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@Module
object UnknownLinesHandler {

    private val digitsRegex = "\\d[\\d,.:/]*".toRegex()

    // we replace all digits and timers with '§', to make it so they all match exactly and don't get spammed
    private fun normalizeDigits(string: String): String = string.replace(digitsRegex, "§")

    private fun normalize(string: String): String {
        // TODO: maybe add more things to this apart from normalizing digits?
        return normalizeDigits(string)
    }

    private data class UnknownLine(
        val stripped: String,
        val component: Component,
        val island: SkyBlockIsland?,
        val area: SkyBlockArea?,
        val surrounding: Pair<String?, String?>?,
    )
    private const val MAX_SIZE = 100

    private val foundUnknownLines: MutableMap<String, UnknownLine> = object : LinkedHashMap<String, UnknownLine>() {
        override fun removeEldestEntry(eldest: Map.Entry<String, UnknownLine>): Boolean {
            return size > MAX_SIZE
        }
    }

    private fun addUnknownLine(string: String, component: Component) {
        val unknownStrippedLines = foundUnknownLines.keys

        val normalizedString = normalize(string)
        if (normalizedString in unknownStrippedLines) return

        val scoreboard = McClient.scoreboard.map { it.stripped }
        val index = scoreboard.indexOf(string)

        val surrounding: Pair<String?, String?>? = if (index == -1) null // if we cant find it, we just don't show surrounding
        else scoreboard.getOrNull(index - 1) to scoreboard.getOrNull(index + 1)

        val unknownLine = UnknownLine(component.stripped, component, LocationAPI.island, LocationAPI.area, surrounding)
        foundUnknownLines[normalizedString] = unknownLine
        warn(unknownLine)
    }


    val brokenLinesRegexes by RemoteStrings.resolve().regexes()
    private val currentUnknownLines = mutableMapOf<String, Component>()
    private var lastScoreboard = emptyList<Component>()
    private var lastIslandChange = Instant.DISTANT_PAST

    @Subscription
    private fun onServerChange(event: ServerChangeEvent) {
        lastIslandChange = currentInstant()
    }

    @Subscription
    @OnlyOnSkyBlock
    private fun onScoreboardUpdate(event: ScoreboardUpdateEvent) {
        if (!Config.enabled || !CustomScoreboardRenderer.shouldUseCustomLines() || lastIslandChange.since() <= 5.seconds) return
        
        lastScoreboard = event.newComponents
        val patternsToExclude = CustomScoreboardRenderer.activeRegexes
        val unknownLines: MutableMap<String, Component> = event.newComponents.filter { it.stripped.isNotBlank() }.associateBy { it.stripped }
            .filterNotTo(mutableMapOf()) { line ->
                patternsToExclude.any { pattern -> pattern.matches(line.key) }
            }


        removeSidebarSection(
            unknownLines,
            event.new,
            ObjectiveElement.objectiveTitleRegex,
            2,
        )

        removeSidebarSection(
            unknownLines,
            event.new,
            JacobsContestEvent.contestRegex.regex(),
            3,
        )

        removeSidebarSection(
            unknownLines,
            event.new,
            ForagingEvent.contestRegex.regex(),
            2,
        )

        removeSidebarSection(
            unknownLines,
            event.new,
            SlayerElement.slayerQuestRegex.regex(),
            2,
        )

        removeSidebarSection(
            unknownLines,
            event.new,
            TrapperEvent.mobLocationRegex.regex(),
        )

        removeSidebarSection(
            unknownLines,
            event.new,
            DarkAuctionEvent.currentItemRegex.regex(),
        )

        currentUnknownLines.removeIf { it.key in event.removed }
        if (unknownLines.isEmpty()) return

        unknownLines.forEach { (key, value) ->
            addUnknownLine(key, value)
            currentUnknownLines[key] = value
        }
    }

    val unknownLines: Collection<Component> get() = currentUnknownLines.values

    private fun removeSidebarSection(
        unknownLines: MutableMap<String, Component>,
        scoreboard: List<String>,
        regex: Regex,
        linesAfter: Int = 1,
    ) {
        val header = scoreboard.firstOrNull { regex.matches(it) } ?: return
        unknownLines.remove(header)

        for (i in 1..linesAfter) {
            val lineToRemove = scoreboard.nextAfter(header, i) ?: continue
            if (lineToRemove.isBlank()) continue
            unknownLines.remove(lineToRemove)
        }
    }

    private fun copyUnknownToClipboard() {
        if (foundUnknownLines.isEmpty()) {
            Text.of("No unknown lines found!").sendWithPrefix()
            return
        }
        McClient.clipboard = buildString {
            appendLine("```")
            appendLine("Custom Scoreboard: v${CustomScoreboardMod.VERSION}")
            foundUnknownLines.values
                .groupBy { it.island }
                .forEach { (island, lines) ->
                    appendLine("-- Island: $island --")
                    lines.forEach { line ->
                        appendLine("-".repeat(5))
                        appendLine("Line: \"${line.component.stripped}\"")
                        appendLine("Json: ${line.component.toJson(ComponentSerialization.CODEC)}")
                        appendLine("Area: ${line.area?.name}")
                        if (line.surrounding != null) {
                            appendLine("Surrounding: [")
                            appendLine("    ${line.surrounding.first?.let { "\"$it\"" }},")
                            appendLine("    \"${line.component.stripped}\",")
                            appendLine("    ${line.surrounding.second?.let { "\"$it\"" }},")
                            appendLine("]")
                        }
                    }
                    appendLine("-".repeat(5))
                    appendLine()
                }
            appendLine("```")
        }
        Text.of("Copied all unknown lines to clipboard!").sendWithPrefix()
    }

    @Subscription
    private fun onCommand(event: RegisterCustomScoreboardCommandEvent) {
        event.registerWithCallback("unknown_lines") {
            copyUnknownToClipboard()
        }
    }

    private fun warn(line: UnknownLine) {
        if (Config.unknownLinesWarning) {
            if (!CustomScoreboardMod.isModUpdated) {
                Text.of("Found unknown line, but your Mod isn't updated. Please update your mod and try again.", TextColor.GREEN)
                    .sendWithPrefix("CUSTOM_SCOREBOARD_UNKNOWN_LINE_OUTDATED")
            } else {
                Text.of("Found unknown line: ") {
                    color = TextColor.RED
                    onClick {
                        copyUnknownToClipboard()
                    }
                    hover = Text.of("Click to copy all found unknown lines.", TextColor.GREEN)

                    append("'")
                    append(line.component.stripped, TextColor.GREEN)
                    append("'")
                    append(".")
                    append(" Report this on the Discord.") {
                        color = TextColor.BLUE
                        url = CustomScoreboardMod.DISCORD
                        hover = Text.of("Click to join the Discord.", TextColor.BLUE)
                    }
                }.sendWithPrefix("CUSTOM_SCOREBOARD_UNKNOWN_LINE")
            }
        }
        CustomScoreboardMod.warn("Found unknown line: $line")
    }
}
