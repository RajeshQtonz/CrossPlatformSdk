package com.ads.qtonz.crossplatform

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.ads.qtonz.crossplatform.CrossPromotionManager.onAdClicked
import java.util.UUID

object CrossPromoTracker {

    private const val TAG = "CrossPromoTracker"
    private const val PREF = "cross_promo_tracking"

    fun openPlayStore(
        context: Context,
        item: CrossPromotionItem,
        placement: String
    ) {
        try {
            val sourcePackage = context.packageName
            val targetPackage = item.packageName

            if (targetPackage.isBlank()) {
                Log.e(TAG, "Target package is empty")
                return
            }

            onAdClicked(context,item)

            val clickId = UUID.randomUUID().toString()

            val referrer =
                "cross_click_id=$clickId" +
                        "&source_app=$sourcePackage" +
                        "&target_app=$targetPackage" +
                        "&ad_id=${item.id}" +
                        "&placement=$placement"

            val storeUri = Uri.parse(item.playStoreUrl)
                .buildUpon()
                .appendQueryParameter("referrer", referrer)
                .build()

            // Save click locally
            val prefs = context.getSharedPreferences(
                PREF,
                Context.MODE_PRIVATE
            )

            prefs.edit()
                .putString("last_click_id", clickId)
                .putString("last_source_app", sourcePackage)
                .putString("last_target_app", targetPackage)
                .putString("last_ad_id", item.id)
                .putString("last_placement", placement)
                .putLong("last_click_time", System.currentTimeMillis())
                .apply()

            // Install callback mate pending click save karo
            CrossInstallDetector.savePendingClick(
                context = context,
                clickId = clickId,
                targetApp = targetPackage,
                adId = item.id,
                placement = placement
            )

            Log.d(TAG, "========== CROSS AD CLICK ==========")
            Log.d(TAG, "Click ID: $clickId")
            Log.d(TAG, "Source: $sourcePackage")
            Log.d(TAG, "Target: $targetPackage")
            Log.d(TAG, "Ad ID: ${item.id}")
            Log.d(TAG, "Placement: $placement")
            Log.d(TAG, "Referrer: $referrer")
            Log.d(TAG, "Store URL: $storeUri")
            Log.d(TAG, "====================================")


            val marketUri = Uri.parse("market://details?id=$targetPackage")
                .buildUpon()
                .appendQueryParameter("referrer", referrer)
                .build()

            val intent = Intent(Intent.ACTION_VIEW, marketUri).apply {
                setPackage("com.android.vending")
            }
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
                // Agar Play Store app na ho toh browser fallback
                context.startActivity(Intent(Intent.ACTION_VIEW, storeUri))
            }

        } catch (e: Exception) {
            Log.e(TAG, "Failed to open Play Store", e)
        }
    }
}