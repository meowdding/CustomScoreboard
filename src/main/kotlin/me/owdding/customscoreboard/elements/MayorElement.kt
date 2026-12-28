package me.owdding.customscoreboard.elements

import com.google.common.collect.ImmutableMultimap
import com.mojang.authlib.GameProfile
import com.mojang.authlib.properties.Property
import com.mojang.authlib.properties.PropertyMap
import me.owdding.customscoreboard.config.category.LinesConfig
import me.owdding.customscoreboard.utils.ScoreboardElement
import me.owdding.customscoreboard.utils.TextUtils.toComponent
import me.owdding.lib.extensions.toReadableTime
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.contents.objects.PlayerSprite
import net.minecraft.world.item.component.ResolvableProfile
import tech.thatgravyboat.skyblockapi.api.area.hub.ElectionAPI
import tech.thatgravyboat.skyblockapi.api.data.FoxyExtraEventType
import tech.thatgravyboat.skyblockapi.api.data.MayorCandidate
import tech.thatgravyboat.skyblockapi.api.data.MayorCandidates
import tech.thatgravyboat.skyblockapi.api.data.MayorPerk
import tech.thatgravyboat.skyblockapi.api.data.MayorPerks
import tech.thatgravyboat.skyblockapi.api.environmental.SkyBlockInstant
import tech.thatgravyboat.skyblockapi.api.location.SkyBlockIsland
import tech.thatgravyboat.skyblockapi.platform.Identifiers
import tech.thatgravyboat.skyblockapi.utils.extentions.until
import tech.thatgravyboat.skyblockapi.utils.text.CommonText
import tech.thatgravyboat.skyblockapi.utils.text.Text
import tech.thatgravyboat.skyblockapi.utils.text.Text.asComponent
import tech.thatgravyboat.skyblockapi.utils.text.TextBuilder.append
import tech.thatgravyboat.skyblockapi.utils.text.TextColor
import tech.thatgravyboat.skyblockapi.utils.text.TextStyle.font
import tech.thatgravyboat.skyblockapi.utils.text.TextUtils.splitToWidth
import java.util.UUID
import kotlin.time.Duration

@ScoreboardElement
object MayorElement : Element() {
    override fun getDisplay() = buildList {
        val jerryActive = MayorCandidates.JERRY.isActive && LinesConfig.showJerryInMinister && ElectionAPI.currentJerryCandidate != null
        val mayor = ElectionAPI.mayor ?: return@buildList

        val perksDisplay = LinesConfig.mayorPerksDisplay
        val ministerDisplay = LinesConfig.ministerDisplay
        val minister = ElectionAPI.minister ?: if (jerryActive) ElectionAPI.currentJerryCandidate?.first else null

        val mayorComponent: Component = if (!LinesConfig.mayorIcon) mayor.formatName() else candidateHeadIcon[mayor] ?: "".toComponent()
        val ministerComponent: Component? = if (!LinesConfig.ministerIcon) minister?.formatName() else candidateHeadIcon[minister] ?: "".toComponent()

        val mainLine = Text.of {
            this.font = Identifiers.of("customscoreboard", "mayor_icons")
            append(mayorComponent)

            if (LinesConfig.showMayorTime) {
                append(" (", TextColor.GRAY)
                append(timeUntilNextMayor().toReadableTime(), TextColor.YELLOW)
                if (jerryActive && ministerDisplay == MinisterDisplay.COMPACT) {
                    append(", ", TextColor.GRAY)
                    append(timeUntilJerryMayor()?.toReadableTime() ?: "", TextColor.YELLOW)
                }
                append(")", TextColor.GRAY)
            }
        }

        add(mainLine) {
            if (perksDisplay != PerkDisplay.ALL) hover(
                buildList<Component> {
                    addHoverPerks(mayor)
                    if (minister != null && ministerDisplay == MinisterDisplay.COMPACT) {
                        add(CommonText.EMPTY)
                        addHoverPerks(minister)
                    }
                    add(CommonText.EMPTY)
                    add(CommonText.EMPTY)
                    add(Text.of("Click to open the calendar.", TextColor.YELLOW))
                },
            ) else hover(Text.of("Click to open the calendar.", TextColor.GRAY))
            command = "/calendar"
        }

        if (perksDisplay == PerkDisplay.ALL) {
            addPerks(mayor)
            if (ministerDisplay == MinisterDisplay.COMPACT && minister != null) {
                addPerks(minister)
            }
        }

        if (minister != null && ministerDisplay == MinisterDisplay.FULL) {
            val ministerLine = Text.of {
                this.font = Identifiers.of("customscoreboard", "mayor_icons")

                append(ministerComponent!!)
                if (jerryActive) {
                    append(" (", TextColor.GRAY)
                    append(timeUntilJerryMayor()?.toReadableTime() ?: "", TextColor.YELLOW)
                    append(")", TextColor.GRAY)
                }
            }

            add(ministerLine) {
                if (perksDisplay == PerkDisplay.OFF) {
                    hover(buildList<Component> { addHoverPerks(minister) })
                }
            }

            if (perksDisplay == PerkDisplay.ALL) {
                addPerks(minister)
            }
        }
    }

    private fun MutableList<Any>.addPerks(candidate: MayorCandidate) {
        val color = candidateColor[candidate] ?: TextColor.YELLOW
        candidate.activePerks.forEach { perk ->
            val perkLine = Text.of {
                this.font = Identifiers.of("customscoreboard", "mayor_icons")
                append(" - ", TextColor.GRAY)
                if (candidate == ElectionAPI.minister) append(candidateHeadIcon[candidate]!!)
                if (candidate == ElectionAPI.minister) append(" ")
                append(perk.formatName(), color)
            }

            add(perkLine) {
                hover(perk.description.splitToWidth(" ", 140).map { Text.of(it, TextColor.GRAY) })
            }
        }
    }

    private fun MutableList<Component>.addHoverPerks(candidate: MayorCandidate) {
        val color = candidateColor[candidate] ?: TextColor.YELLOW
        candidate.activePerks.forEachIndexed { i, perk ->
            if (i != 0) add(CommonText.EMPTY)
            add(Text.of("${perk.formatName()}:", color))
            perk.description.splitToWidth(" ", 140).mapTo(this) { Text.of("  $it", TextColor.GRAY) }
        }
    }

    private fun MayorPerk.formatName(): String {
        if (LinesConfig.showFoxyEvent && this == MayorPerks.EXTRA_EVENT) {
            val eventType = MayorPerks.foxyExtraEventType
            if (eventType != null && eventType != FoxyExtraEventType.UNKNOWN) {
                return "Extra Event (${eventType.eventName})"
            }
        }
        return this.perkName
    }

    override fun showIsland() = !SkyBlockIsland.inAnyIsland(SkyBlockIsland.THE_RIFT)

    override fun showWhen() = ElectionAPI.mayor != null

    override val configLine = "Mayor"
    override val id = "MAYOR"


    private const val ELECTION_MONTH = 3
    private const val ELECTION_DAY = 27

    private fun timeUntilJerryMayor(): Duration? = ElectionAPI.currentJerryCandidate?.second?.until()

    private fun timeUntilNextMayor(): Duration {
        val instant = SkyBlockInstant.now()

        val mayorYear = if (instant.month < ELECTION_MONTH || (instant.day < ELECTION_DAY && instant.month == ELECTION_MONTH)) {
            instant.year
        } else {
            instant.year + 1
        }

        return SkyBlockInstant(mayorYear, 3, 27) - instant
    }

    private fun MayorCandidate.formatName(): Component = Text.of(candidateName, candidateColor[this] ?: TextColor.YELLOW)

    private val candidateColor = mapOf(
        MayorCandidates.AATROX to TextColor.DARK_AQUA,
        MayorCandidates.COLE to TextColor.YELLOW,
        MayorCandidates.DIANA to TextColor.DARK_GREEN,
        MayorCandidates.DIAZ to TextColor.GOLD,
        MayorCandidates.FINNEGAN to TextColor.RED,
        MayorCandidates.FOXY to TextColor.PINK,
        MayorCandidates.MARINA to TextColor.AQUA,
        MayorCandidates.PAUL to TextColor.RED,
        MayorCandidates.SCORPIUS to TextColor.PINK,
        MayorCandidates.JERRY to TextColor.PINK,
        MayorCandidates.DERPY to TextColor.PINK,
    )

    private val candidateHeadIcon = mapOf(
        MayorCandidates.AATROX to "\ue501".asComponent(),
        MayorCandidates.COLE to "\ue502".asComponent(),
        MayorCandidates.DIANA to "\ue503".asComponent(),
        MayorCandidates.DIAZ to "\ue504".asComponent(),
        MayorCandidates.FINNEGAN to "\ue505".asComponent(),
        MayorCandidates.FOXY to "\ue506".asComponent(),
        MayorCandidates.MARINA to "\ue507".asComponent(),
        MayorCandidates.PAUL to "\ue508".asComponent(),
        MayorCandidates.JERRY to "\ue509".asComponent(),
        MayorCandidates.DERPY to "\ue510".asComponent(),
    )

    fun headComponentFromTexture(texture: String): Component { // this should maybe be moved somewhere else?
        val builder = ImmutableMultimap.builder<String, Property>()
        builder.put("textures", Property("textures", texture, ""))
        val propertyMap = PropertyMap(builder.build())
        val profile = GameProfile(UUID.nameUUIDFromBytes(texture.toByteArray()), "", propertyMap)
        return Component.`object`(PlayerSprite(ResolvableProfile.createResolved(profile), true))
    }

    // candidates as player object components instead of custom unicode characters
    private val candidateHeadComponent = mapOf(
        MayorCandidates.AATROX to headComponentFromTexture("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYzFiZGY1MDViYjhjMGYxZjMzNjVhMDMwMzJkZTE5MzE2NjNmZjcxYzU3ZTAyMjU1OGRlMzEyYjhmMWI1YzQ0NSJ9fX0="),
        MayorCandidates.COLE to headComponentFromTexture("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMTY0MjJkZTA4ODQ4OTUyZDFjYmVhZDY2YmJiYWQ2ZjA3MTkxYmRjYzk1MmYzZDEwMzZhZWIwYzIyOTM4ZjM5YiJ9fX0="),
        MayorCandidates.DIANA to headComponentFromTexture("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvODNjYzFjZjY3MmE0YjI1NDBiZTM0NmVhZDc5YWMyZDllZDE5ZDk1YjYwNzViZjk1YmUwYjZkMGRhNjEzNzdiZSJ9fX0="),
        MayorCandidates.DIAZ to headComponentFromTexture("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOWNmNDczN2NkNDQ0YjU5MDU0NTczNGE2NDA4Y2JlMjNjMTgyZjQyODNmMTY3YTNlM2MwOTUzMmNjYmVmMTdmOSJ9fX0="),
        MayorCandidates.FINNEGAN to headComponentFromTexture("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZTc3NDdmYmVlOWZiMzliZTM5YjAwZDNkNDgzZWIyZjg4YjRiYWU4MjQxN2FiNWNiMWIxYWE5MzBkZDdiNjY4OSJ9fX0="),
        MayorCandidates.FOXY to headComponentFromTexture("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMzQ4NWE3MTdmYTBmNTFkN2ZhZGM2NmE1ZDVlOTg1MzkwNWJlZjkxNGUzYjI4NDhhMmYxMjhlNjNkMmRiODcifX19"),
        MayorCandidates.MARINA to headComponentFromTexture("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvODA3ZmM5YmVlOGQzMzQ0ZTg0MGU0MDMxYTM3MjQ5YTRjM2M4N2ZjODBjZjE2NDMyY2M1YzIxNTNkMWY5YzUzZCJ9fX0="),
        MayorCandidates.PAUL to headComponentFromTexture("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMWI1OWM0M2Q4ZGJjY2ZkN2VjNmU2Mzk0YjYzMDRiNzBkNGVkMzE1YWRkMDQ5NGVlNzdjNzMzZjQxODE4YzczYSJ9fX0="),
        MayorCandidates.JERRY to headComponentFromTexture("e3RleHR1cmVzOntTS0lOOnt1cmw6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNDVmNzI5NzM2OTk2YTM4ZTE4NmZlOWZlN2Y1YTA0YjM4N2VkMDNmMzg3MWVjYzgyZmE3OGQ4YTJiZGQzMTEwOSJ9fX0="),
        MayorCandidates.DERPY to headComponentFromTexture("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZjQ1MGQxMjY5Mjg4NmM0N2IwNzhhMzhmNGQ0OTJhY2ZlNjEyMTZlMmQwMjM3YWI4MjQzMzQwOWIzMDQ2YjQ2NCJ9fX0="),
    )

    enum class PerkDisplay(private val display: String) {
        OFF("Off"),
        COUNT("Perk Amount"),
        ALL("All Perks"),
        ;

        override fun toString(): String = display
    }

    enum class MinisterDisplay(private val display: String) {
        OFF("Off"),
        COMPACT("Compact"),
        FULL("Show"),
        ;

        override fun toString(): String = display
    }
}
