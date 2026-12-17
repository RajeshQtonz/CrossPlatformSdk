package com.ads.qtonz.crossplatform

import android.content.Context
import android.util.Log
import com.ads.qtonz.retrofit.AdPlacement
import com.ads.qtonz.retrofit.AdPlacements
import com.ads.qtonz.retrofit.HouseAds

object CrossPromotionManager {

    private const val TAG = "CrossPromotionManager"

    /**
     * Ads from the pack loaded by HouseAds.load().
     * type: "native", "banner", "interstitial", "app_open", "rewarded"
     * Returns an empty list until the first load has finished.
     */
    fun getNativeAds(context: Context, type: String): List<CrossPromotionItem> {
        return try {

            val crossPromotion = HouseAds.currentPack(context) ?: return emptyList()
            if (!crossPromotion.enabled) return emptyList()

            val result = mutableListOf<CrossPromotionItem>()

            for (app in crossPromotion.apps) {

                if (!app.enabled) continue

                val packageName = app.packageName
                if (packageName.isBlank() || isAppInstalled(context, packageName)) continue

                val placement = placementOf(app.placements, type) ?: continue
                if (!placement.enabled) continue

                for (item in placement.items) {

                    if (!item.enabled || !HouseAds.canShow(item)) continue

                    // Skip items without any media.
                    if (item.imageUrl.isBlank() && item.videoUrl.isBlank()) continue

                    result.add(
                        CrossPromotionItem(
                            id = item.id,
                            packageName = packageName,
                            icon = item.icon,
                            imageUrl = item.imageUrl,
                            bannerUrl = item.bannerUrl,
                            imageMediumUrl = item.imageMediumUrl,
                            imageFullUrl = item.imageFullUrl,
                            videoUrl = item.videoUrl,
                            title = item.title,
                            description = item.description,
                            cta = item.cta,
                            ctaColor = item.ctaColor.ifBlank { "#2563EB" },
                            ctaTextColor = item.ctaTextColor.ifBlank { "#FFFFFF" },
                            playStoreUrl = app.playStoreUrl,
                            priority = item.priority
                        )
                    )
                }
            }

            result.sortedBy { it.priority }

        } catch (e: Exception) {
            Log.e(TAG, "Ad pack read failed", e)
            emptyList()
        }
    }

    /** Call when the ad is visible on screen. */
    fun onAdShown(item: CrossPromotionItem) {
        HouseAds.findItem(item.id)?.let { HouseAds.onAdShown(it) }
    }

    /** Call when the user taps the ad. Records the click and opens the Play Store. */
    fun onAdClicked(context: Context, item: CrossPromotionItem) {
        val adItem = HouseAds.findItem(item.id)
        if (adItem != null) {
            HouseAds.onAdClicked(context, adItem)
        } else {
            // The pack changed while this ad was on screen
            HouseAds.open(context.applicationContext, item.playStoreUrl)
        }
    }

    private fun placementOf(placements: AdPlacements, type: String): AdPlacement? = when (type) {
        "native" -> placements.nativeAd
        "banner" -> placements.banner
        "interstitial" -> placements.interstitial
        "app_open" -> placements.appOpen
        "rewarded" -> placements.rewarded
        else -> null
    }



    private fun isAppInstalled(context: Context, packageName: String): Boolean {
        return try {

            // ખાલી package, પોતાની app અથવા MIUI system app → install નથી ગણો
            if (packageName.isBlank() ||
                packageName == context.packageName ||
                packageName.contains("com.miui")
            ) {
                return false
            }

            val installedPackages = context.packageManager
                .getInstalledApplications(0)
                .map { it.packageName }
                .toSet()

            installedPackages.contains(packageName)   // true = install છે, false = નથી

        } catch (e: Exception) {
            Log.e(TAG, "Installed apps fetch failed", e)
            false
        }
    }

}
