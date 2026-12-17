package com.ads.qtonz.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import android.view.View
import android.widget.FrameLayout
import com.ads.qtonz.admob.Admob
import com.ads.qtonz.ads.wrapper.ApNativeAd
import com.ads.qtonz.event.QtonzAppFlyerLogEventManager
import com.ads.qtonz.funtion.AdCallback
import com.ads.qtonz.funtion.AdType
import com.facebook.shimmer.ShimmerFrameLayout
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.VideoOptions
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import java.util.concurrent.ConcurrentHashMap

object SmartNativeSingleSequenceLoader {


    /* ---------------- STORAGE ---------------- */

    // key -> NativeAd
    public val nativeAdMap = ConcurrentHashMap<String, NativeAd>()

    // ordered fallback sequence
    public val nativeSequence = mutableListOf<String>()

    /* ---------------- CONFIG ---------------- */

    const val TAG = "SmartNativeSingle"


    /* ---------------- PRELOAD ---------------- */

    fun preload(
        context: Context,
        key: String,
        adIds: List<String>,
        callback: AdCallback
    ) {

        if (adIds.isEmpty()) {
            callback.onAdFailedToLoad(
                LoadAdError(0, "No ad ids", "", null, null)
            )
            return
        }

        var index = 0

        fun loadNext() {
            val adUnit = adIds[index]
            Log.d(TAG, "🔄 Loading Native [$index] → $adUnit for key=$key")
            val adOptions = (NativeAdOptions.Builder()).setVideoOptions(
                (VideoOptions.Builder()).setStartMuted(true).build()
            ).setRequestMultipleImages(false).build()

            AdLoader.Builder(context, adUnit)
                .forNativeAd { nativeAd ->
                    nativeAdMap[key] = nativeAd
                    nativeAd.setOnPaidEventListener { adValue ->
                        QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(
                            context,
                            adValue,
                            adUnit,
                            nativeAd.responseInfo,
                            AdType.NATIVE
                        )
                    }
                    callback.onNativeAdLoaded(ApNativeAd(0, nativeAd))
                    Log.d(TAG, "✅ Native Loaded → key=$key")
                }
                .withAdListener(object : AdListener() {

                    override fun onAdImpression() {
                        callback.onAdImpression()
                        QtonzAppFlyerLogEventManager.sendAdImpression(context)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.w(TAG, "❌ Failed [$index] ${error.message}")
                        index++
                        if (index < adIds.size) {
                            loadNext()
                        } else {
                            callback.onAdFailedToLoad(
                                LoadAdError(204, "All native ads failed", "", null, null)
                            )
                        }
                    }
                })
                .withNativeAdOptions(adOptions)
                .build()
                .loadAd(Admob.getInstance().getAdRequest())
        }

        loadNext()
    }

    data class NativeAdEntry(
        val adKey: String,
        val ad: NativeAd
    )

    /* ---------------- SHOW ---------------- */
    fun show(
        activity: Activity,
        requestKey: String,
        layout: Int,
        holder: FrameLayout,
        shimmer: ShimmerFrameLayout
    ) {
        val primaryAd = nativeAdMap[requestKey]

        val finalEntry =
            if (primaryAd != null) {
                NativeAdEntry(requestKey, primaryAd)
            } else {
                getNextAvailableNative(requestKey)
            }

        if (finalEntry == null) {
            shimmer.visibility = View.GONE
            holder.visibility = View.GONE
            Log.d(TAG, "❌ No native available → $requestKey")
            return
        }


        Log.d(TAG, "🔄 show Native [${finalEntry.adKey}] →")
        val finalAd = finalEntry.ad

        activity.runOnUiThread {
            try {
                shimmer.stopShimmer()
                shimmer.visibility = View.GONE
                holder.visibility = View.VISIBLE

                val adView = activity.layoutInflater
                    .inflate(layout, holder, false) as NativeAdView

                Admob.getInstance()
                    .populateUnifiedNativeAdView(finalAd, adView)

                holder.removeAllViews()
                holder.addView(adView)
                nativeAdMap.remove(finalEntry.adKey)

            } catch (e: Exception) {
                holder.visibility = View.GONE
            }
        }
    }

    /* ---------------- SEQUENCE FALLBACK ---------------- */

    private fun getNextAvailableNative(
        excludeKey: String
    ): NativeAdEntry? {
        for (key in nativeSequence) {
            if (key == excludeKey) continue
            val ad = nativeAdMap[key]
            if (ad != null) {
                return NativeAdEntry(key, ad)
            }
        }
        return null
    }



    fun loadAndShow(
        context: Activity,
        key: String,
        adIds: List<String>,
        callback: AdCallback,
        holder: FrameLayout,
        shimmer: ShimmerFrameLayout,
        layout: Int,
    ) {

        if (adIds.isEmpty()) {
            callback.onAdFailedToLoad(
                LoadAdError(0, "No ad ids", "", null, null)
            )
            return
        }


        val primaryAd = nativeAdMap[key]
        val finalEntry =
            if (primaryAd != null) {
                NativeAdEntry(key, primaryAd)
            } else {
                getNextAvailableNative(key)
            }


        if (finalEntry == null) {

            var index = 0

            fun loadNext() {
                val adUnit = adIds[index]
                Log.d(TAG, "🔄 Loading Native [$index] → $adUnit for key=$key")
                val adOptions = (NativeAdOptions.Builder()).setVideoOptions(
                    (VideoOptions.Builder()).setStartMuted(true).build()
                ).setRequestMultipleImages(false).build()

                AdLoader.Builder(context, adUnit)
                    .forNativeAd { nativeAd ->
                        nativeAd.setOnPaidEventListener { adValue ->
                            QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(
                                context,
                                adValue,
                                adUnit,
                                nativeAd.responseInfo,
                                AdType.NATIVE
                            )
                        }
                        context.runOnUiThread {
                            try {
                                shimmer.stopShimmer()
                                shimmer.visibility = View.GONE
                                holder.visibility = View.VISIBLE

                                val adView = context.layoutInflater
                                    .inflate(layout, holder, false) as NativeAdView

                                Admob.getInstance().populateUnifiedNativeAdView(nativeAd, adView)

                                holder.removeAllViews()
                                holder.addView(adView)


                            } catch (e: Exception) {
                                holder.visibility = View.GONE
                                Log.e(TAG, "Show error", e)
                            }
                        }
                        callback.onNativeAdLoaded(ApNativeAd(0, nativeAd))
                        Log.d(TAG, "✅ Native Loaded → key=$key")
                    }
                    .withAdListener(object : AdListener() {

                        override fun onAdImpression() {
                            Log.w(TAG, "On Impression")
                            QtonzAppFlyerLogEventManager.sendAdImpression(context)
                            callback.onAdImpression()
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            Log.w(TAG, "❌ Failed [$index] ${error.message}")
                            index++
                            if (index < adIds.size) {
                                loadNext()
                            } else {
                                shimmer.stopShimmer()
                                shimmer.visibility = View.GONE
                                holder.visibility = View.GONE
                                callback.onAdFailedToLoad(LoadAdError(204, "All native ads failed", "", null, null))
                            }
                        }
                    })
                    .withNativeAdOptions(adOptions)
                    .build()
                    .loadAd(Admob.getInstance().getAdRequest())
            }

            loadNext()

        }else{

            val finalAd = finalEntry.ad
            context.runOnUiThread {
                try {
                    shimmer.stopShimmer()
                    shimmer.visibility = View.GONE
                    holder.visibility = View.VISIBLE

                    val adView = context.layoutInflater
                        .inflate(layout, holder, false) as NativeAdView

                    Admob.getInstance()
                        .populateUnifiedNativeAdView(finalAd, adView)

                    holder.removeAllViews()
                    holder.addView(adView)
                    nativeAdMap.remove(finalEntry.adKey)

                } catch (e: Exception) {
                    holder.visibility = View.GONE
                    Log.e(TAG, "Show error", e)
                }
            }

        }

    }



}
