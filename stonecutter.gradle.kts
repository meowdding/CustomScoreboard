import com.github.javaparser.printer.concretesyntaxmodel.CsmElement.string
import dev.kikugie.stonecutter.build.config.ReplacementContainer

plugins {
    id("dev.kikugie.stonecutter")
    id("net.fabricmc.fabric-loom") apply false
}

stonecutter active "26.4"

stonecutter parameters {
    swaps["mod_version"] = "\"" + property("version") + "\";"
    swaps["minecraft"] = "\"" + node.metadata.version + "\";"

    fun ReplacementContainer.StringReplacementSpec.rename(
        from: String,
        to: String,
        prefix: String? = null
    ) {
        val prefix = prefix?.plus(".") ?: ""
        replace("import $prefix$from;", "import $prefix$to;")
        replace("import $prefix$from as ${to.substringAfterLast('.')}", "import $prefix$to")
    }
    fun ReplacementContainer.StringReplacementSpec.move(
        from: String,
        to: String,
        prefix: String? = null
    ) {
        val prefix = prefix?.plus(".") ?: ""
        replace("$prefix$from".replace('/', '.'), "$prefix$to".replace('/', '.'))
        replace("$prefix$from".replace('.', '/'), "$prefix$to".replace('.', '/'))
    }

    class PackageMover(val fromPackage: String, val toPackage: String) {
        fun ReplacementContainer.StringReplacementSpec.moveRelative(vararg names: String) {
            names.forEach { name ->
                move("$fromPackage.$name", "$toPackage.$name")
            }
        }
        fun ReplacementContainer.StringReplacementSpec.move(vararg relatives: Pair<String, String>) {
            relatives.forEach { (old, new) ->
                move("$fromPackage.$old", "$toPackage.$new")
            }
        }
        fun ReplacementContainer.StringReplacementSpec.moveAndRename(vararg relatives: Pair<String, String>) {
            relatives.forEach { (old, new) ->
                rename("$fromPackage.$old", "$toPackage.$new")
            }
        }
    }

    fun movePackage(
        from: String,
        to: String,
        callback: PackageMover.() -> Unit
    ) = PackageMover(from, to).callback()

    val minecraft = "net.minecraft"
    val blaze3d = "com.mojang.blaze3d"
    val renderpearl = "com.mojang.renderpearl.api"


    replacements {
        string(current.version == "26.3") {
            move("$blaze3d.pipeline.RenderPipeline", "$renderpearl.pipeline.RenderPipeline")
            move("$blaze3d.vertex.VertexFormat", "$renderpearl.vertex.VertexFormat")
        }

        string(current.parsed > "26.2") {
            rename("DynamicUniformStorage", "DynamicGpuDataStorage", "$minecraft.client.renderer")
            move("me.owdding.lib.platform.screens.*", "net.minecraft.client.input.*")

            move("me.owdding.lib.platform.screens.BaseParentWidget", "earth.terrarium.olympus.client.components.base.BaseParentWidget")

            movePackage(blaze3d, renderpearl) {
                moveRelative(
                    "GpuFormat",
                    "buffers.GpuBuffer",
                    "buffers.GpuBufferSlice",
                    "pipeline.BindGroupLayout",
                    "pipeline.BlendFunction",
                    "pipeline.ColorTargetState",
                    "pipeline.DepthStencilState",
                    "textures.AddressMode",
                    "textures.FilterMode",
                    "textures.GpuTexture",
                    "textures.GpuTextureView",
                )
                move(
                    "systems.RenderPass" to "commands.RenderPass",
                    "systems.GpuDevice" to "device.GpuDevice",
                    "platform.CompareOp" to "pipeline.CompareOp",
                    "IndexType" to "pipeline.IndexType",
                    "PrimitiveTopology" to "pipeline.PrimitiveTopology",
                    "shaders.UniformType" to "pipeline.UniformType",
                )
            }
            movePackage(blaze3d, "com.mojang.renderpearl.backend.api") {
                move("systems.CommandEncoderBackend" to "CommandEncoderBackend")
            }

            rename("PipelineRenderer", "PipelineSubmit", "earth.terrarium.olympus.client.pipelines.renderer")
        }

        string(current.parsed >= "26.4", "gui_extraction") {
            listOf("graphics", "guiGraphics").forEach { graphics ->
                listOf("extractRenderState", "extractBackground", "extractWidgetRenderState", "extractContents").forEach { method ->
                    replace(
                        "override fun $method($graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTicks: Float)",
                        "override fun $method($graphics: GuiGraphicsExtractor)",
                    )
                    replace("$method($graphics, mouseX, mouseY, partialTicks)", "$method($graphics)")
                }
                replace("this, $graphics, mouseX, mouseY", "this, $graphics, $graphics.mouseX(), $graphics.mouseY()")
                replace("{ $graphics, a ->", "{ $graphics ->")
                replace("extractDeferredElements(mouseX, mouseY, partialTicks)", "extractDeferredElements()")
                replace(
                    "GuiGraphicsExtractor $graphics, int mouseX, int mouseY, float partialTicks, CallbackInfo",
                    "GuiGraphicsExtractor $graphics, CallbackInfo",
                )
                replace("GuiGraphicsExtractor $graphics, Slot slot, int x, int y, CallbackInfo", "GuiGraphicsExtractor $graphics, Slot slot, CallbackInfo")
            }
        }

        string(current.parsed >= "26.4") {
            replace("net.minecraft.commands.SharedSuggestionProvider", "net.minecraft.commands.suggestions.SuggestionContext")
            replace("SharedSuggestionProvider", "SuggestionContext")
            move("$minecraft.client.renderer.RenderPipelines", "$minecraft.client.renderer.pipeline.RenderPipelines")
        }
    }
}
