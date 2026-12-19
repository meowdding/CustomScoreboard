package me.owdding.customscoreboard.core

import com.mojang.blaze3d.platform.NativeImage
import com.mojang.blaze3d.systems.RenderSystem
import me.owdding.customscoreboard.CustomScoreboardMod
import me.owdding.customscoreboard.config.category.BackgroundConfig
import net.minecraft.resources.Identifier
import java.awt.image.BufferedImage
import java.io.InputStream
import javax.imageio.ImageIO
import javax.imageio.ImageReader
import javax.imageio.metadata.IIOMetadataNode

//? if >= 26.4
import net.minecraft.client.renderer.texture.TextureResources
//? else
//import net.minecraft.client.renderer.texture.DynamicTexture

private const val DEFAULT_FRAME_DELAY = 15L
private const val MAX_FRAMES = 100

object CustomScoreboardAnimatedBackground {

    private val maxTextureSize by lazy { RenderSystem.getDevice().deviceInfo.limits.maxTextureSize }
    private var index = -1
    private var frameStart = 0L
    private var _frames = mutableListOf<Frame>()

    val frames: List<Frame> get() = _frames

    val frame: Frame?
        get() {
            val progress = (System.currentTimeMillis()) - frameStart
            val duration = _frames.getOrNull(index)?.duration ?: return null
            if (progress >= duration) {
                frameStart = System.currentTimeMillis()
                index = (index + 1) % _frames.size
            }
            return _frames.getOrNull(index)
        }

    fun load(stream: InputStream) {
        index = 0
        frameStart = System.currentTimeMillis()
        _frames.clear()

        ImageIO.createImageInputStream(stream).use {
            val readers = ImageIO.getImageReaders(it)
            if (readers.hasNext()) {
                val reader = readers.next().apply { this.setInput(it, false) }
                if (reader.formatName.equals("gif", ignoreCase = true)) {
                    val totalFrames = reader.getNumImages(true)

                    val framesToLoad = if (totalFrames > MAX_FRAMES) {
                        if (BackgroundConfig.unlimitedGifFrames) {
                            CustomScoreboardMod.warn("Using unlimited frames with count $totalFrames.")
                            totalFrames
                        } else {
                            CustomScoreboardMod.warn("Animated background has $totalFrames frames, but only $MAX_FRAMES can fit in a single texture. Some frames will be ignored.")
                            MAX_FRAMES
                        }
                    } else totalFrames

                    // Minecraft doesn't clear the buffer from previously closed images,
                    // so we need to do it ourselves to prevent artifacts from showing up in the first frame.
                    val background = reader.createBackground()
                    background.clear()

                    for (i in 0 until framesToLoad) {
                        val metadata = reader.getImageMetadata(i)

                        val node = metadata.getAsTree(metadata.nativeMetadataFormatName) as IIOMetadataNode
                        val descriptor = node.getElementsByTagName("ImageDescriptor").item(0) as IIOMetadataNode
                        val control = node.getElementsByTagName("GraphicControlExtension").item(0) as IIOMetadataNode

                        val width = descriptor.getAttribute("imageWidth").toInt()
                        val height = descriptor.getAttribute("imageHeight").toInt()
                        val x = descriptor.getAttribute("imageLeftPosition").toInt()
                        val y = descriptor.getAttribute("imageTopPosition").toInt()

                        val disposalMethod = control.getAttribute("disposalMethod")

                        val image = background.copy()
                        reader.read(i).copyTo(image, x, y, width, height)

                        when (disposalMethod) {
                            "restoreToBackgroundColor" -> background.clear()
                            "restoreToPrevious" -> {} // Do nothing, keep the previous frame
                            else -> background.copyFrom(image) // Keep the current frame for the next one
                        }

                        this._frames.add(
                            Frame(
                                sprite = Identifier.fromNamespaceAndPath("customscoreboard", "dynamic/scoreboard/$i"),
                                image = image,
                                duration = control.getAttribute("delayTime").toLongOrNull()?.times(10) ?: DEFAULT_FRAME_DELAY,
                            ),
                        )
                    }

                    background.close()
                }
            }
        }
    }

    private fun ImageReader.createBackground(): NativeImage {
        val global = this.streamMetadata.getAsTree(this.streamMetadata.nativeMetadataFormatName) as IIOMetadataNode
        val screenDescriptor = global.getElementsByTagName("LogicalScreenDescriptor").item(0) as? IIOMetadataNode
        var width = screenDescriptor?.getAttribute("logicalScreenWidth")?.toIntOrNull()
        var height = screenDescriptor?.getAttribute("logicalScreenHeight")?.toIntOrNull()

        if (width == null || height == null) {
            width = this.getWidth(0)
            height = this.getHeight(0)
        }

        check(width <= maxTextureSize && height <= maxTextureSize) {
            "Animated background frame size $width x $height exceeds the maximum texture size of $maxTextureSize."
        }

        return NativeImage(width, height, false)
    }

    private fun NativeImage.clear() {
        this.fillRect(0, 0, this.width, this.height, 0)
    }

    private fun NativeImage.copy(): NativeImage {
        val copy = NativeImage(this.format(), this.width, this.height, false)
        copy.copyFrom(this)
        return copy
    }

    private fun BufferedImage.copyTo(native: NativeImage, x: Int, y: Int, width: Int, height: Int) {
        for (j in 0 until height) {
            for (i in 0 until width) {
                val pixel = this.getRGB(i, j)
                if ((pixel ushr 24) == 0) continue

                native.setPixel(x + i, y + j, pixel)
            }
        }
    }

    data class Frame(val sprite: Identifier, val image: NativeImage, val duration: Long) {

        //? if >= 26.4 {
        fun load(): TextureResources = TextureResources.from2dImage({ "Custom Scoreboard Background" }, image)
        //?} else
        //fun load(): DynamicTexture = DynamicTexture({ "Custom Scoreboard Background" },image)
    }
}
