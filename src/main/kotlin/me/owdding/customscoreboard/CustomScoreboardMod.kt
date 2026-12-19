package me.owdding.customscoreboard

import com.mojang.serialization.Codec
import com.teamresourceful.resourcefulconfig.api.client.ResourcefulConfigScreen
import com.teamresourceful.resourcefulconfig.api.client.ResourcefulConfigUI
import com.teamresourceful.resourcefulconfig.api.loader.Configurator
import com.teamresourceful.resourcefulconfig.api.types.ResourcefulConfig
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import me.owdding.customscoreboard.config.CUSTOM_DRAGGABLE_RENDERER
import me.owdding.customscoreboard.config.Config
import me.owdding.customscoreboard.config.CustomDraggableList
import me.owdding.customscoreboard.core.CustomScoreboardBackground
import me.owdding.customscoreboard.core.CustomScoreboardRenderer
import me.owdding.customscoreboard.core.TabWidgetHelper
import me.owdding.customscoreboard.elements.Element
import me.owdding.customscoreboard.generated.CustomScoreboardCodecs
import me.owdding.customscoreboard.generated.CustomScoreboardModules
import me.owdding.customscoreboard.generated.CustomScoreboardScoreboardElements
import me.owdding.customscoreboard.utils.RegisterCustomScoreboardCommandEvent
import me.owdding.customscoreboard.utils.Utils.sendWithPrefix
import me.owdding.customscoreboard.utils.Utils.unsafeCast
import me.owdding.ktmodules.Module
import me.owdding.lib.events.overlay.FinishOverlayEditingEvent
import me.owdding.lib.overlays.EditOverlaysScreen
import me.owdding.lib.overlays.Overlays
import me.owdding.lib.utils.MeowddingUpdateChecker
import me.owdding.lib.utils.mod.MeowddingMod
import net.minecraft.network.chat.MutableComponent
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.server.packs.resources.ResourceManagerReloadListener
import tech.thatgravyboat.skyblockapi.api.SkyBlockAPI
import tech.thatgravyboat.skyblockapi.api.events.base.Subscription
import tech.thatgravyboat.skyblockapi.api.events.misc.RegisterCommandsEvent
import tech.thatgravyboat.skyblockapi.helpers.McClient
import tech.thatgravyboat.skyblockapi.utils.text.Text
import tech.thatgravyboat.skyblockapi.utils.text.Text.send
import tech.thatgravyboat.skyblockapi.utils.text.TextColor
import tech.thatgravyboat.skyblockapi.utils.text.TextStyle.color
import tech.thatgravyboat.skyblockapi.utils.text.TextStyle.hover
import tech.thatgravyboat.skyblockapi.utils.text.TextStyle.url
import kotlin.reflect.KType

@Module
object CustomScoreboardMod : MeowddingMod("customscoreboard"), ResourceManagerReloadListener {

    const val DISCORD = "https://meowdd.ing/discord"

    private val globalJob: Job = Job(null)
    val coroutineScope = CoroutineScope(CoroutineName("CustomScoreboard") + SupervisorJob(globalJob))

    val configurator = Configurator("customscoreboard")
    lateinit var config: ResourcefulConfig

    private val allScoreboardElements = mutableListOf<Element>()
    val allPossibleScoreboardElements get() = allScoreboardElements + TabWidgetHelper.tablistLineCache

    var isModUpdated: Boolean = true
        private set

    override fun onInitializeClient() {
        this.config = Config.register(configurator)
        ResourcefulConfigUI.registerElementRenderer(CUSTOM_DRAGGABLE_RENDERER, ::CustomDraggableList)

        CustomScoreboardModules.init { SkyBlockAPI.eventBus.register(it) }
        CustomScoreboardScoreboardElements.init { allScoreboardElements.add(it as Element) }

        McClient.registerClientReloadListener(id("reload"), this)

        MeowddingUpdateChecker("fpb5uaJt", SELF) { link, current, new ->
            isModUpdated = false
            if (!Config.updateNotification) return@MeowddingUpdateChecker

            fun MutableComponent.withLink() = this.apply {
                this.url = link
                this.hover = Text.of(link).withColor(TextColor.GRAY)
            }

            McClient.runNextTick {
                Text.of().send()
                Text.join(
                    "New version found! (",
                    Text.of(current).withColor(TextColor.RED),
                    Text.of(" -> ").withColor(TextColor.GRAY),
                    Text.of(new).withColor(TextColor.GREEN),
                    ")",
                ).withLink().sendWithPrefix()
                Text.of("Click to download.").withLink().sendWithPrefix()
                Text.of().send()
            }
        }

        Overlays.register(CustomScoreboardRenderer)
    }

    @Subscription
    private fun onCommand(event: RegisterCommandsEvent) = RegisterCustomScoreboardCommandEvent(event).post(SkyBlockAPI.eventBus)

    @Subscription
    private fun onRegisterCommands(event: RegisterCustomScoreboardCommandEvent) {
        event.registerBaseCallback {
            McClient.setScreenAsync { ResourcefulConfigScreen.getFactory("customscoreboard").apply(null) }
        }

        event.registerWithCallback("version") {
            Text.of("Version: $VERSION").withColor(TextColor.GRAY).sendWithPrefix()
        }

        event.registerWithCallback("discord") {
            Text.of("Join the Discord.") {
                url = DISCORD
                color = TextColor.BLUE
            }.sendWithPrefix()
        }

        event.registerWithCallback("overlays") {
            McClient.setScreenAsync { EditOverlaysScreen(MOD_ID) }
        }
    }

    @Subscription
    private fun finishEditing(event: FinishOverlayEditingEvent) {
        if (event.modId == MOD_ID) {
            config.save()
        }
    }

    override fun <T : Any> getCodec(type: KType): Codec<T> = CustomScoreboardCodecs.getCodec(type).unsafeCast()
    //? if < 26.4
    //override fun <T : Any> getCodec(clazz: Class<T>): Codec<T> = CustomScoreboardCodecs.getCodec(clazz).unsafeCast()

    override fun onResourceManagerReload(resourceManager: ResourceManager) {
        CustomScoreboardBackground.load()
    }
}
