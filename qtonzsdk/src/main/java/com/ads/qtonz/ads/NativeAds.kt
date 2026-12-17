package com.ads.qtonz.ads

import android.app.Activity
import android.util.Log
import android.view.View
import android.view.ViewGroup
import com.ads.qtonz.ads.wrapper.ApNativeAd
import com.ads.qtonz.billing.AppPurchase
import com.ads.qtonz.crossplatform.CrossPromotionNativeView
import com.ads.qtonz.event.FirebaseAnalyticsUtil.logEventAds
import com.ads.qtonz.event.QtonzAppFlyerLogEventManager.sendAdImpression
import com.ads.qtonz.funtion.AdCallback
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.NativeAd
import java.util.concurrent.atomic.AtomicBoolean

class NativeAds private constructor() {
    private fun loadAdRecursive(
        activity: Activity,
        adIds: ArrayList<String>,
        index: Int,
        layout: Int,
        slot: String,
        container: ViewGroup?,
        onAdClick: AdCallback
    ) {
        log("Check : " + index + " | " + adIds.size + " = " + (index >= adIds.size))

        if (index >= adIds.size) {
            isLoading.set(false)
            log("All ad IDs failed")
            if (!activity.isFinishing && !activity.isDestroyed) {
                log("Loading Cross Promotion Native Ad")
                CrossPromotionNativeView.show(
                    activity,
                    layout,
                    container
                )
            }
            return
        }

        if (activity.isDestroyed() || activity.isFinishing()) {
            isLoading.set(false)
            log("Activity is finishing or destroyed, cancel loading")
            return
        }
        val str = adIds.get(index)
        isLoading.set(true)
        log("Loading ad at index " + index)

        val callback = object : AdCallback() {

            override fun onNativeAdLoaded(nativeAd: ApNativeAd) {
                super.onNativeAdLoaded(nativeAd)
                onAdClick.onNativeAdLoaded(nativeAd)
                log("Loading ad at index ${slot.lowercase()}_load")

                logEventAds(activity, "${slot.lowercase()}_load")

                ShowNativeAd(activity, layout, container, nativeAd.admobNativeAd)
            }

            override fun onAdFailedToLoad(i: LoadAdError?) {
                super.onAdFailedToLoad(i)
                onAdClick.onAdFailedToLoad(i)
                log("${slot.lowercase()}_failed_to_load | Error : ${i?.message}")
                logEventAds(
                    activity,
                    "${slot.lowercase()}_failed_to_load"
                )

                isLoading.set(false)
                log("Ad failed: " + i!!.getMessage())
                loadAdRecursive(
                    activity,
                    adIds,
                    index + 1,
                    layout,
                    slot,
                    container,
                    onAdClick
                )
            }

            override fun onAdImpression() {
                super.onAdImpression()
                onAdClick.onAdImpression()

                log("${slot.lowercase()}_display")
                logEventAds(activity, "${slot.lowercase()}_display")
            }

            override fun onAdClicked() {
                super.onAdClicked()
                onAdClick.onAdClicked()
                log("${slot.lowercase()}_ad_click")
                logEventAds(activity, "${slot.lowercase()}_ad_click")
            }

            override fun onAdFailedToShow(adError: AdError?) {
                super.onAdFailedToShow(adError)
                onAdClick.onAdFailedToShow(adError)
                log("${slot.lowercase()}_failed_to_show | Error : ${adError?.message}")
                logEventAds(
                    activity,
                    "${slot.lowercase()}_failed_to_show"
                )
            }
        }

        QtonzAd.getInstance().loadNativeAdResultCallback(
            activity,
            str,
            layout,
            callback
        )
    }

    fun log(msg: String) {
        Log.d("NativeAdManager", msg)
    }

    fun destroy() {
        if (currentAd != null) {
            currentAd!!.destroy()
        }
        currentAd = null
        isLoading.set(false)
    }

    var currentAd: NativeAd?
        get() = Companion.currentAd
        set(nativeAd) {
            Companion.currentAd = nativeAd
        }

    private fun loadAndShow(
        activity: Activity?,
        adIds: ArrayList<String>,
        layout: Int,
        slot: String,
        container: ViewGroup?,
        onAdClick: AdCallback
    ) {

        if (activity == null) {
            log("Activity is null")
            return
        }
        if (AppPurchase.getInstance().isPurchased) {
            log("App Is Purchase")
            container!!.visibility = View.GONE
            return
        }
        if (isLoading.get()) {
            log("Already loading, skip")
            return
        }

        log("list id ads: " + adIds)
        loadAdRecursive(activity, adIds, 0, layout, slot, container, onAdClick)
    }

    fun loadNative(
        activity: Activity?,
        layout: Int,
        container: ViewGroup?,
        slot: String,
        adIds: ArrayList<String>,
        isAdShow: Boolean,
        adCallback: AdCallback,

        ) {
        if (activity == null) {
            log("Activity is null")
            return
        }

        if (!isAdShow) {
            container?.visibility = View.GONE
            return
        }

//        if (currentAd != null) {
//            FillNativeViewKt.adViewNative(activity, currentAd, layout, container)
//            log("Using cached ad")
//        }

        log("Shuffled ad ids: " + adIds)
        loadAndShow(activity, adIds, layout, slot, container, adCallback)
    }


    companion object {
        private var currentAd: NativeAd? = null
        val INSTANCE: NativeAds = NativeAds()
        private val isLoading = AtomicBoolean(false)
        private val TAG = "NAtiveAds"

        fun ShowNativeAd(
            activity: Activity,
            i3: Int,
            viewGroup: ViewGroup?,
            nativeAd: NativeAd
        ) {
            if (currentAd != null) {
                currentAd!!.destroy()
            }
            currentAd = nativeAd
            isLoading.set(false)

            INSTANCE.log("NativeAd loaded")
            if (viewGroup != null && i3 != 0) {
                INSTANCE.log("Attaching to container...")
                FillNativeViewKt.adViewNative(activity, nativeAd, i3, viewGroup)
            }
        }

        fun w(charSequence: CharSequence): Boolean {
            for (i3 in 0..<charSequence.length) {
                if (!Character.isWhitespace(i3)) {
                    return false
                }
            }
            return true
        }
    }
}
