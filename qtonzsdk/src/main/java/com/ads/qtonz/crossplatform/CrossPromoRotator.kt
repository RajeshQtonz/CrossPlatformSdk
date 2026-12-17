package com.ads.qtonz.crossplatform

import android.content.Context
import android.content.SharedPreferences
import com.ads.qtonz.retrofit.CrossPromotion
import com.ads.qtonz.retrofit.HouseAds

/**
 * After an ad of one app (any type), the next ad (any type) is from another app.
 * It always picks the app that was shown longest ago among the apps that have this ad type.
 */
object CrossPromoRotator {

    private const val KEY_COUNTER = "counter"
    private const val KEY_APP_SEEN = "app_seen_"
    private const val KEY_ITEM_POS = "item_pos_"

    private var sp: SharedPreferences? = null
    private val cache = mutableMapOf<String, List<CrossPromotionItem>>()
    private var cachedPack: CrossPromotion? = null

    private fun prefs(ctx: Context): SharedPreferences {
        return sp ?: ctx.applicationContext
            .getSharedPreferences("cp_rotation", Context.MODE_PRIVATE)
            .also { sp = it }
    }

    @Synchronized
    fun refresh() = cache.clear()

    @Synchronized
    fun next(ctx: Context, placement: String): CrossPromotionItem? {
        val sp = prefs(ctx)

        val all = getAds(ctx, placement)
        if (all.isEmpty()) return null

        // One group per app, in server order
        val byApp = all.groupBy { it.packageName }

        // App shown longest ago (never shown = 0 = first). Shared by all ad types.
        val chosen = byApp.keys.minByOrNull { sp.getLong(KEY_APP_SEEN + it, 0L) } ?: return null

        // Item rotation inside the app, separate for each ad type
        val items = byApp.getValue(chosen)
        val itemKey = "$KEY_ITEM_POS${chosen}_$placement"
        val itemPos = sp.getInt(itemKey, 0) % items.size

        val counter = sp.getLong(KEY_COUNTER, 0L) + 1
        sp.edit()
            .putLong(KEY_COUNTER, counter)
            .putLong(KEY_APP_SEEN + chosen, counter)
            .putInt(itemKey, (itemPos + 1) % items.size)
            .apply()

        return items[itemPos]
    }

    private fun getAds(ctx: Context, placement: String): List<CrossPromotionItem> {
        // New data came from the server: drop the old lists
        val pack = HouseAds.currentPack(ctx)
        if (pack !== cachedPack) {
            cache.clear()
            cachedPack = pack
        }

        cache[placement]?.let { return it }

        val ads = CrossPromotionManager.getNativeAds(ctx, placement)
        // Do not cache an empty list: the first load may still be running
        if (ads.isNotEmpty()) cache[placement] = ads
        return ads
    }
}