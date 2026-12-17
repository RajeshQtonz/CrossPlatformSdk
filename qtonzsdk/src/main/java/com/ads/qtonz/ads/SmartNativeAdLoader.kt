package com.ads.qtonz.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.FrameLayout
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import com.ads.qtonz.admob.Admob
import com.ads.qtonz.ads.wrapper.ApNativeAd
import com.ads.qtonz.event.QtonzAppFlyerLogEventManager
import com.ads.qtonz.funtion.AdCallback
import com.ads.qtonz.funtion.AdType
import com.facebook.shimmer.ShimmerFrameLayout
import com.google.android.gms.ads.*
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import io.appmetrica.analytics.AppMetrica
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap

object SmartNativeAdLoader {

    private const val TAG = "SmartNativeAdLoader"

     val nativeAdLiveMap = ConcurrentHashMap<String, MutableLiveData<NativeAd?>>()
    private val shownKeys = Collections.synchronizedSet(mutableSetOf<String>())

    // Store last show() params so reload can instantly show new ad
    private data class ShowParams(
        val activity: Activity,
        val layout: Int,
        val holder: FrameLayout,
        val shimmer: ShimmerFrameLayout
    )
    private val lastShowParams = ConcurrentHashMap<String, ShowParams>()


    /** -------------------- PRELOAD LOGIC ----------------------- **/
     fun preloadAd(
        context: Context,
        adIds: List<String>,
        key: String,
        adCallback: AdCallback
    ) {
        val liveData = nativeAdLiveMap.getOrPut(key) { MutableLiveData() }

        if (adIds.isEmpty()) {
            liveData.postValue(null)
            adCallback.onAdFailedToLoad(LoadAdError(0, "No ad IDs", "", null, null))
            return
        }

        var index = 0

        fun loadNext() {
            val adUnit = adIds[index]
            Log.d(TAG, "🔄 Loading NativeAd[$index] for key=$key")

            val adLoader = AdLoader.Builder(context, adUnit)
                .forNativeAd { nativeAd ->

                    liveData.postValue(nativeAd)
                    adCallback.onNativeAdLoaded(ApNativeAd(0, nativeAd))

                    nativeAd.setOnPaidEventListener { adValue ->
                        QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(
                            context, adValue, adUnit, nativeAd.responseInfo, AdType.NATIVE
                        )
                        try { AppMetrica.reportExternalAdRevenue(adValue, nativeAd) } catch (_: Exception) {}
                    }

                    Log.d(TAG, "✅ Native Ad Loaded → key=$key")

                    // ⭐ AUTO SHOW WHEN RELOADED AFTER CLICK
//                    autoShowIfPending(key, nativeAd)
                }
                .withAdListener(object : AdListener() {
                    override fun onAdImpression() {
                        Log.w(TAG, "On Impression Called")
                        QtonzAppFlyerLogEventManager.sendAdImpression(context)
                        adCallback.onAdImpression()
                    }
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.w(TAG, "❌ Failed index=$index : ${error.message}")

                        index++
                        if (index < adIds.size) loadNext()
                        else {
                            liveData.postValue(null)
                            adCallback.onAdFailedToLoad(
                                LoadAdError(204, error.message, "", null, null)
                            )
                        }
                    }


                    override fun onAdClicked() {
                        Log.d(TAG, "🟦 Ad clicked → scheduling safe reload for key=$key")

                        // 🔥 1. DO NOT destroy ad immediately
                        // Let Google handle click → Play Store opens properly

                        // 2️⃣ Wait 1500 ms for click → open Play Store
//                        Handler(Looper.getMainLooper()).postDelayed({
//
//                            Log.d(TAG, "🧹 Safe cleanup after click for $key")
//
//                            try {
//                                nativeAdLiveMap[key]?.value?.destroy()
//                            } catch (_: Exception) {}
//
//                            nativeAdLiveMap.remove(key)
//                            shownKeys.remove(key)
//
//                            // Create fresh LiveData for reload
//                            nativeAdLiveMap[key] = MutableLiveData()
//
//                            Log.d(TAG, "🔄 Reloading new ad for $key...")
//                            preloadAd(context, adIds, key, adCallback)
//
//                        }, 1000)

                        // Fire callback
                        adCallback.onAdClicked()
                    }
                })
                .withNativeAdOptions(NativeAdOptions.Builder().build())
                .build()

            adLoader.loadAd(Admob.getInstance().getAdRequest())
        }

        loadNext()
    }


    /** -------------------- MAIN SHOW LOGIC ----------------------- **/
     fun showNativeAd(
        activity: Activity,
        layout: Int,
        positionKey: String,
        adPlaceHolder: FrameLayout,
        shimmer: ShimmerFrameLayout
    ) {
        if (activity.isFinishing || activity.isDestroyed) return

        // Cache UI params so reload can auto-show
        lastShowParams[positionKey] =
            ShowParams(activity, layout, adPlaceHolder, shimmer)

        val liveData = observeAd(positionKey)
        val cached = liveData.value

        if (cached != null) {
            Log.d(TAG, "🎯 Showing cached ad for $positionKey")
            handleAdDisplay(activity, layout, positionKey, cached, adPlaceHolder, shimmer)
            return
        }

        if (liveData.hasActiveObservers()) {
            Log.d(TAG, "⏳ Already observing → skip duplicate")
            return
        }

        shimmer.startShimmer()
        shimmer.visibility = View.VISIBLE
        adPlaceHolder.visibility = View.GONE

        val observer = object : Observer<NativeAd?> {
            override fun onChanged(ad: NativeAd?) {
                liveData.removeObserver(this)

                if (ad != null) {
                    Log.d(TAG, "📥 LiveData delivered ad for $positionKey")
                    handleAdDisplay(activity, layout, positionKey, ad, adPlaceHolder, shimmer)
                } else {
                    val fallback = getAnyLoadedAd(positionKey)
                    if (fallback != null) {
                        handleAdDisplay(activity, layout, positionKey, fallback, adPlaceHolder, shimmer)
                    } else {
                        shimmer.stopShimmer()
                        shimmer.visibility = View.GONE
                        adPlaceHolder.visibility = View.GONE
                    }
                }
            }
        }

        liveData.observeForever(observer)

        Handler(Looper.getMainLooper()).postDelayed({
            if (liveData.value == null) {
                try { liveData.removeObserver(observer) } catch (_: Exception) {}
                shimmer.stopShimmer()
                shimmer.visibility = View.GONE
                adPlaceHolder.visibility = View.GONE
            }
        }, 8000)
    }


    /** Auto display after reload */
    private fun autoShowIfPending(key: String, ad: NativeAd) {
        val params = lastShowParams[key] ?: return

        Log.d(TAG, "✨ Auto-show fresh ad after reload → key=$key")

        handleAdDisplay(
            params.activity,
            params.layout,
            key,
            ad,
            params.holder,
            params.shimmer
        )
    }


    /** Return any ad from other keys */
    fun getAnyLoadedAd(excludeKey: String): NativeAd? {
        for ((key, live) in nativeAdLiveMap) {
            if (key != excludeKey && key !in shownKeys && live.value != null) return live.value
        }
        return null
    }


    /** -------------------- FINAL DISPLAY ----------------------- **/
    private fun handleAdDisplay(
        activity: Activity,
        layout: Int,
        key: String,
        nativeAd: NativeAd,
        adPlaceHolder: FrameLayout,
        shimmer: ShimmerFrameLayout
    ) {
        activity.runOnUiThread {
            try {
                shimmer.stopShimmer()
                shimmer.visibility = View.GONE
                adPlaceHolder.visibility = View.VISIBLE

                val adView =
                    activity.layoutInflater.inflate(layout, adPlaceHolder, false) as NativeAdView

                Admob.getInstance().populateUnifiedNativeAdView(nativeAd, adView)

                adPlaceHolder.removeAllViews()
                adPlaceHolder.addView(adView)

                shownKeys.add(key)

                Log.d(TAG, "📌 Native Ad SHOWN → key=$key")

            } catch (e: Exception) {
                Log.e(TAG, "Show error: ${e.message}")
                adPlaceHolder.visibility = View.GONE
            }
        }
    }


    private fun observeAd(key: String): MutableLiveData<NativeAd?> =
        nativeAdLiveMap.getOrPut(key) { MutableLiveData() }
}
