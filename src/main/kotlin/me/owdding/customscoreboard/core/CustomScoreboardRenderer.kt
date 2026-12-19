package me.owdding.customscoreboard.core

import me.owdding.customscoreboard.CustomScoreboardMod
import me.owdding.customscoreboard.compat.ScoreboardOverhaulCompat
import me.owdding.customscoreboard.compat.TablistCompat
import me.owdding.customscoreboard.config.Config
import me.owdding.customscoreboard.config.category.BackgroundConfig
import me.owdding.customscoreboard.config.category.CustomPrefix
import me.owdding.customscoreboard.config.category.CustomizationConfig
import me.owdding.customscoreboard.config.category.LinesConfig
import me.owdding.customscoreboard.config.category.ModCompatibilityConfig
import me.owdding.customscoreboard.core.ScoreboardLine.Companion.createColumn
import me.owdding.customscoreboard.elements.Element
import me.owdding.customscoreboard.generated.ScoreboardEventEntry
import me.owdding.customscoreboard.utils.rendering.RenderUtils.drawRec
import me.owdding.customscoreboard.utils.rendering.RenderUtils.drawTexture
import me.owdding.customscoreboard.utils.rendering.alignment.HorizontalAlignment
import me.owdding.customscoreboard.utils.rendering.alignment.VerticalAlignment
import me.owdding.ktmodules.Module
import me.owdding.lib.events.FinishRepoLoadingEvent
import me.owdding.lib.overlays.EditableProperty
import me.owdding.lib.overlays.Overlay
import me.owdding.lib.overlays.OverlayAlignment
import me.owdding.lib.overlays.Position
import me.owdding.lib.overlays.Rect
import net.minecraft.client.gui.layouts.LayoutElement
import net.minecraft.client.gui.screens.ChatScreen
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.input.MouseButtonInfo
import net.minecraft.network.chat.Component
import tech.thatgravyboat.skyblockapi.api.events.base.Subscription
import tech.thatgravyboat.skyblockapi.api.events.info.ScoreboardUpdateEvent
import tech.thatgravyboat.skyblockapi.api.events.location.IslandChangeEvent
import tech.thatgravyboat.skyblockapi.api.events.render.HudElement
import tech.thatgravyboat.skyblockapi.api.events.render.RenderHudElementEvent
import tech.thatgravyboat.skyblockapi.api.events.render.RenderHudEvent
import tech.thatgravyboat.skyblockapi.api.events.screen.ScreenMouseClickEvent
import tech.thatgravyboat.skyblockapi.api.events.time.TickEvent
import tech.thatgravyboat.skyblockapi.api.location.LocationAPI
import tech.thatgravyboat.skyblockapi.helpers.McClient
import tech.thatgravyboat.skyblockapi.helpers.McScreen
import tech.thatgravyboat.skyblockapi.utils.extentions.currentInstant
import tech.thatgravyboat.skyblockapi.utils.extentions.isInPast
import tech.thatgravyboat.skyblockapi.utils.extentions.withMousePos
import tech.thatgravyboat.skyblockapi.utils.regex.component.ComponentRegex
import tech.thatgravyboat.skyblockapi.utils.text.Text
import tech.thatgravyboat.skyblockapi.utils.text.Text.asComponent
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

@Module
object CustomScoreboardRenderer : Overlay {

    var lines: List<ScoreboardLine> = emptyList()
        private set
    private var display: LayoutElement? = null
    private var nextPlannedUpdate = Instant.DISTANT_FUTURE
    private var currentIslandElements = emptyList<Element>()
    var currentIslandEvents = emptyList<ScoreboardEventEntry>()
        private set
    var activeRegexes = emptyList<Regex>()
        private set

    override var bounds: Pair<Int, Int> = 0 to 0
    override val modId: String = CustomScoreboardMod.MOD_ID
    override val name = Text.translatable("customscoreboard")
    override val ignoreChatScreenEdits: Boolean = true

    var currentX = 0
        private set
    var currentY = 0
        private set

    override val position: Position = object : Position {
        override var x: Int
            get() = if (CustomizationConfig.horizontalAlignment == HorizontalAlignment.FREE_MOVE) CustomizationConfig.position.x else currentX
            set(value) {
                CustomizationConfig.position.x = value
            }
        override var y: Int
            get() = if (CustomizationConfig.verticalAlignment == VerticalAlignment.FREE_MOVE) CustomizationConfig.position.y else currentY
            set(value) {
                CustomizationConfig.position.y = value
            }
        override var scale: Float
            get() = CustomizationConfig.position.scale
            set(value) {
                CustomizationConfig.position.scale = value
            }
        override var alignment: OverlayAlignment
            get() = CustomizationConfig.position.alignment
            set(value) {
                CustomizationConfig.position.alignment = value
            }

        override fun resetPosition() = CustomizationConfig.position.resetPosition()
    }

    override val alignedX: Float
        get() = currentX.toFloat()

    override val editBounds: Rect
        get() = Rect(currentX, currentY, bounds.first, bounds.second)

    override val enabled: Boolean get() = isEnabled() && !renderScoreboardOverhaul()
    override val properties: Collection<EditableProperty>
        get() = buildList {
            if (CustomizationConfig.horizontalAlignment == HorizontalAlignment.FREE_MOVE) add(EditableProperty.X)
            if (CustomizationConfig.verticalAlignment == VerticalAlignment.FREE_MOVE) add(EditableProperty.Y)
        }

    private val screenWidth get() = McClient.window.guiScaledWidth
    private val screenHeight get() = McClient.window.guiScaledHeight

    fun tryUpdate(force: Boolean = false) {
        if (!isEnabled()) return
        if (force || nextPlannedUpdate.isInPast()) {
            updateDisplay()
            nextPlannedUpdate = currentInstant() + 250.milliseconds
        }
    }

    @Subscription(event = [TickEvent::class])
    private fun onTick() {
        tryUpdate(Config.updateEveryTick || shouldForceUpdatesEveryTick())
    }

    @Subscription(event = [ScoreboardUpdateEvent::class])
    private fun onScoreboardUpdate() {
        tryUpdate(true)
    }

    @Subscription
    private fun onMouseClick(event: ScreenMouseClickEvent.Post) {
        if (!isAllowedScreen()) return

        display?.visitWidgets {
            if (it.mouseClicked(MouseButtonEvent(event.x, event.y, MouseButtonInfo(event.button, 0)), false)) {
                return@visitWidgets
            }
        }
    }

    @Subscription
    private fun onRender(event: RenderHudEvent) {
        if (!isEnabled()) return
        if (renderScoreboardOverhaul()) return
        if (Config.hideWhenTab && TablistCompat.isAnyTabRendering) return
        if (Config.hideWhenChat && McScreen.isOf<ChatScreen>()) return
        if (Config.hideWhenF3 && McClient.self.debugEntries.isOverlayVisible) return
        val display = display ?: return
        //? if < 26.4
        //val (mouseX, mouseY) = McClient.mouse

        updatePosition()
        renderBackground(event)

        display.apply {
            setPosition(currentX, currentY)
        }.visitWidgets { widget ->
            if (isAllowedScreen() && Config.actions) {
                //~ if >= 26.4 'graphics, mouseX.toInt(), mouseY.toInt(), 0f)' -> 'graphics)'
                widget.extractRenderState(event.graphics)
            } else {
                //? if >= 26.4
                event.graphics.extractWithoutMouse { widget.extractRenderState(event.graphics) }
                //? else
                //widget.extractRenderState(event.graphics, 0, 0, 0f)
            }
        }
    }

    fun isAllowedScreen() = when (McScreen.self) {
        is ChatScreen, null -> true
        else -> false
    }

    private fun renderBackground(event: RenderHudEvent) {
        if (!BackgroundConfig.enabled) return
        val padding = BackgroundConfig.padding
        val borderOffset = if (BackgroundConfig.borderEnabled) BackgroundConfig.borderSize else 0

        val contentWidth = bounds.first
        val contentHeight = bounds.second

        val actualBackgroundWidth = contentWidth + padding * 2 + borderOffset * 2
        val actualBackgroundHeight = contentHeight + padding * 2 + borderOffset * 2

        val backgroundWidth = maxOf(actualBackgroundWidth, BackgroundConfig.minWidth)
        val backgroundHeight = maxOf(actualBackgroundHeight, BackgroundConfig.minHeight)

        val contentOffsetX = (backgroundWidth - contentWidth) / 2
        val contentOffsetY = (backgroundHeight - contentHeight) / 2

        val x = currentX - contentOffsetX
        val y = currentY - contentOffsetY

        if (BackgroundConfig.blurEnabled) {
            BlurredBackground.render(event.graphics, x, y, backgroundWidth, backgroundHeight, BackgroundConfig.radius)
        }

        if (BackgroundConfig.imageBackground) {
            event.graphics.drawTexture(
                x, y, backgroundWidth, backgroundHeight,
                CustomScoreboardBackground.getTexture(),
                alpha = BackgroundConfig.imageBackgroundTransparency / 100f,
            )
        }
        event.graphics.drawRec(x, y, backgroundWidth, backgroundHeight)
    }

    fun updateIslandCache() {
        currentIslandElements = CustomizationConfig.appearance.filter { it.showIsland() }
        currentIslandEvents = CustomizationConfig.events.filter { it.event.showIsland() }
        activeRegexes = buildList {
            addAll(CustomScoreboardMod.allPossibleScoreboardElements.filter { it.showIsland() }.flatMap { it.regexes })
            addAll(ScoreboardEventEntry.entries.filter { it.event.showIsland() }.flatMap { it.event.regexes })
            addAll(UnknownLinesHandler.brokenLinesRegexes)
        }.map {
            when(it) {
                is ComponentRegex -> it.regex()
                is Regex -> it
                is String -> Regex(it)
                else -> error("Unknown Scoreboad Regex $it")
            }
        }
    }

    fun updateDisplay() {
        if (!isEnabled()) return
        lines = createDisplay().hideLeadingAndTrailingSeparators().condenseConsecutiveSeparators()
        display = lines.takeUnless { it.isEmpty() }?.createColumn()

        ScoreboardOverhaulCompat.updateApi()
    }

    private fun createDisplay() = currentIslandElements.flatMap { it.getLines() }.takeIf { shouldUseCustomLines() } ?: ScoreboardLine.getVanillaLines()

    private fun List<ScoreboardLine>.hideLeadingAndTrailingSeparators() =
        if (LinesConfig.hideSeparatorsAtStartEnd) this.dropLastWhile { it.isBlank }.dropWhile { it.isBlank } else this

    private fun List<ScoreboardLine>.condenseConsecutiveSeparators() =
        if (!LinesConfig.condenseConsecutiveSeparators) this
        else
            fold(mutableListOf<ScoreboardLine>() to false) { (acc, lastWasSeparator), line ->
                if (line.isBlank) {
                    if (!lastWasSeparator) {
                        acc.add(line)
                    }
                    acc to true
                } else {
                    acc.add(line)
                    acc to false
                }
            }.first

    private fun updatePosition() {
        with(BackgroundConfig) {
            val contentWidth = display?.width ?: 0
            val contentHeight = display?.height ?: 0
            val borderSize = if (borderEnabled) this.borderSize else 0

            val actualBackgroundWidth = contentWidth + padding * 2 + borderSize * 2
            val actualBackgroundHeight = contentHeight + padding * 2 + borderSize * 2

            val backgroundWidth = maxOf(actualBackgroundWidth, minWidth)
            val backgroundHeight = maxOf(actualBackgroundHeight, minHeight)

            val contentOffsetX = (backgroundWidth - contentWidth) / 2
            val contentOffsetY = (backgroundHeight - contentHeight) / 2

            currentX = when (CustomizationConfig.horizontalAlignment) {
                HorizontalAlignment.LEFT -> margin + contentOffsetX
                HorizontalAlignment.CENTER -> (screenWidth - backgroundWidth) / 2 + contentOffsetX
                HorizontalAlignment.RIGHT -> screenWidth - backgroundWidth - margin + contentOffsetX
                HorizontalAlignment.FREE_MOVE -> {
                    val configX = CustomizationConfig.position.x
                    if (configX < 0) screenWidth + configX else configX
                }
            }
            if (CustomizationConfig.horizontalAlignment != HorizontalAlignment.FREE_MOVE && CustomizationConfig.position.x != currentX) {
                CustomizationConfig.position.x = currentX
            }

            currentY = when (CustomizationConfig.verticalAlignment) {
                VerticalAlignment.TOP -> margin + contentOffsetY
                VerticalAlignment.CENTER -> (screenHeight - backgroundHeight) / 2 + contentOffsetY
                VerticalAlignment.BOTTOM -> screenHeight - backgroundHeight - margin + contentOffsetY
                VerticalAlignment.FREE_MOVE -> {
                    val configY = CustomizationConfig.position.y
                    if (configY < 0) screenHeight + configY else configY
                }
            }
            if (CustomizationConfig.verticalAlignment != VerticalAlignment.FREE_MOVE && CustomizationConfig.position.y != currentY) {
                CustomizationConfig.position.y = currentY
            }

            bounds = contentWidth to contentHeight
        }
    }


    @Subscription
    private fun onRenderHudElement(event: RenderHudElementEvent) {
        if (event.element == HudElement.SCOREBOARD && hideHypixelScoreboard()) {
            event.cancel()
        }
    }

    @Subscription(IslandChangeEvent::class, FinishRepoLoadingEvent::class, priority = Subscription.LOW)
    private fun onIslandChange() {
        updateIslandCache()
    }

    fun formatNumberDisplayDisplay(prefix: CustomPrefix, number: String, color: Int): Component =
        formatNumberDisplayDisplay(prefix, number.asComponent(), color)

    fun formatNumberDisplayDisplay(prefix: CustomPrefix, number: Component, color: Int): Component {
        return if (CustomizationConfig.enableCustomPrefixes) {
            formatNumberDisplayDisplay(prefix.prefix, number, color, false)
        } else {
            formatNumberDisplayDisplay(Text.of(prefix.default.removeSuffix(":")), number, color)
        }
    }

    fun formatNumberDisplayDisplay(text: String, number: String, color: Int): Component = formatNumberDisplayDisplay(text, number.asComponent(), color)
    fun formatNumberDisplayDisplay(text: String, number: Component, color: Int): Component = formatNumberDisplayDisplay(text.asComponent(), number, color)

    fun formatNumberDisplayDisplay(text: Component, number: Component, color: Int, withColon: Boolean = true): Component =
        LinesConfig.numberDisplayFormat.component(text, number, color, withColon)

    enum class NumberDisplayFormat(val config: String, val component: (Component, Component, Int, Boolean) -> Component) {
        TEXT_COLOR_NUMBER(
            "§fPurse: §6123",
            { text, number, color, colon -> Text.join(text, if (colon) Text.of(": ") else Text.of(" "), number.copy().withColor(color)) },
        ),
        COLOR_TEXT_NUMBER(
            "§6Purse: 123",
            { text, number, color, colon -> Text.join(text, if (colon) Text.of(": ") else Text.of(" "), number.copy()).withColor(color) },
        ),
        COLOR_NUMBER_TEXT("§6123 Purse", { text, number, color, _ -> Text.join(number, Text.of(" "), text).withColor(color) }),
        COLOR_NUMBER_RESET_TEXT("§6123 §fPurse", { text, number, color, _ -> Text.join(number.copy().withColor(color), Text.of(" "), text) }),
        ;

        override fun toString() = config
    }

    private fun shouldForceUpdatesEveryTick(): Boolean =
        !LocationAPI.isOnSkyBlock && Config.outsideSkyBlock
    private fun isEnabled() = (LocationAPI.isOnSkyBlock || Config.outsideSkyBlock) && Config.enabled
    fun shouldUseCustomLines() = Config.customLines && LocationAPI.isOnSkyBlock
    private fun hideHypixelScoreboard() = isEnabled() && Config.hideHypixelScoreboard
    fun renderScoreboardOverhaul() =
        LocationAPI.isOnSkyBlock && Config.enabled && ModCompatibilityConfig.scoreboardOverhaul && ScoreboardOverhaulCompat.isEnabled()
}
