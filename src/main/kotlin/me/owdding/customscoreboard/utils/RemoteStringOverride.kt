package me.owdding.customscoreboard.utils

import me.owdding.customscoreboard.utils.RemoteStrings.cachedValues
import me.owdding.ktmodules.Module
import me.owdding.lib.events.FinishRepoLoadingEvent
import me.owdding.lib.utils.CachedValue
import me.owdding.lib.utils.strings.BaseRemoteStrings
import tech.thatgravyboat.skyblockapi.api.events.base.Subscription

/** Creates a [CachedValue] that gets automatically invalidated on repo reload */
fun <T> repoBoundLazy(supplier: () -> T): CachedValue<T> {
    val cached = CachedValue(supplier = supplier)
    cachedValues.add(cached)
    return cached
}

@Module
object RemoteStrings : BaseRemoteStrings("customscoreboard/strings.json") {

    internal val cachedValues = mutableListOf<CachedValue<*>>()

    @Subscription(FinishRepoLoadingEvent::class)
    private fun onRepoReload() {
        cachedValues.forEach { it.invalidate() }
    }



}
