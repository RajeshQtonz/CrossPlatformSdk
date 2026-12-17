package com.ads.qtonz.ads

import android.app.Activity
import android.content.Context
import android.content.res.Resources
import android.os.Bundle
import android.util.DisplayMetrics
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import com.ads.qtonz.billing.AppPurchase
import com.ads.qtonz.crossplatform.CrossPromotionBannerView
import com.ads.qtonz.event.QtonzAppFlyerLogEventManager
import com.ads.qtonz.funtion.AdType
import com.ads.qtonz.funtion.BannerAdCallback
import com.ads.qtonz.helper.BannerType
import com.google.ads.mediation.admob.AdMobAdapter
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdValue
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import io.appmetrica.analytics.AppMetrica
import java.util.concurrent.atomic.AtomicBoolean

class BannerAds private constructor() {

    private val isLoading = AtomicBoolean(false)
//    private var currentAd: AdView? = null

    private val TAG = "BannerAds"

    private fun log(message: String) {
        Log.d(TAG, message)
    }

    fun loadBanner(
        activity: Activity?,
        container: ViewGroup?,
        slot: String,
        adIds: ArrayList<String>,
        isAdShow: Boolean,
        bannerType: BannerType = BannerType.INLINE,
        collapsiblePosition: String = "bottom",
        callback: BannerAdCallback? = null
    ) {

        if (activity == null || container == null) {
            log("Activity or container is null")
            return
        }

        if (!isAdShow) {
            container.visibility = View.GONE
            return
        }

        if (activity.isFinishing || activity.isDestroyed) {
            return
        }

        if (AppPurchase.getInstance().isPurchased) {
            container.visibility = View.GONE
            return
        }

        if (isLoading.get()) {
            log("Banner already loading")
            return
        }

        if (adIds.isEmpty()) {
            log("Banner ad IDs empty")
            showCrossPromotion(activity, container)
            return
        }

        isLoading.set(true)

        // Wait until container has its actual width
        container.post {

            if (activity.isFinishing || activity.isDestroyed) {
                isLoading.set(false)
                return@post
            }


            loadAdRecursive(
                activity = activity,
                container = container,
                adIds = adIds,
                index = 0,
                slot = slot,
                bannerType = bannerType,
                collapsiblePosition = collapsiblePosition,
                callback = callback
            )
        }
    }


    private fun loadAdRecursive(
        activity: Activity,
        container: ViewGroup,
        adIds: ArrayList<String>,
        index: Int,
        slot: String,
        bannerType: BannerType,
        collapsiblePosition: String,
        callback: BannerAdCallback?
    ) {

        if (activity.isFinishing || activity.isDestroyed) {
            isLoading.set(false)
            return
        }

        if (index >= adIds.size) {

            isLoading.set(false)

            log("All Banner Ad IDs failed")

            showCrossPromotion(activity, container)

            callback?.onAdFailed()

            return
        }

        val adUnitId = adIds[index]

        log("Loading Banner: $index | $adUnitId")

        val adView = AdView(activity)

        adView.adUnitId = adUnitId

        container.addView(adView)
        // Get Banner Size
        val bannerSize: AdSize = when (bannerType) {

            BannerType.INLINE -> {

                val adSize = getAdSize(
                    activity,
                )
                val adHeight = adSize.height

                container.layoutParams?.let { params ->
                    params.height = (
                            adHeight *
                                    activity.resources.displayMetrics.density + 0.5f
                            ).toInt()

                    container.layoutParams = params
                }

                adView.setLayerType(
                    View.LAYER_TYPE_SOFTWARE,
                    null
                )

                adSize
            }

            BannerType.COLLAPSIBLE -> {
                val adSize = getAdSize(activity)
                container.getLayoutParams().height =
                    (adSize.getHeight().toFloat() * Resources.getSystem()
                        .getDisplayMetrics().density + 0.5f).toInt()

                adView.setLayerType(
                    View.LAYER_TYPE_SOFTWARE,
                    null
                )
                adSize
            }
        }

        // Set Ad Size Once
        adView.setAdSize(bannerSize)
        adView.setLayerType(View.LAYER_TYPE_SOFTWARE, null)

        adView.adListener = object : AdListener() {

            override fun onAdLoaded() {
                super.onAdLoaded()

                adView.setOnPaidEventListener { adValue: AdValue? ->
                    QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(
                        activity,
                        adValue,
                        adView.adUnitId,
                        adView.responseInfo,
                        AdType.BANNER
                    )
                    try {
                        AppMetrica.reportExternalAdRevenue(*arrayOf<Any>(adValue!!, adView))
                    } catch (_: Exception) {
                    }
                }

                isLoading.set(false)

                log("${slot.lowercase()}_loaded")
//                currentAd?.destroy()
//                currentAd = adView
                container.removeAllViews()
                container.addView(
                    adView,
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                )

                container.visibility = View.VISIBLE
                callback?.onAdLoaded()
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                super.onAdFailedToLoad(error)

                log(
                    "${slot.lowercase()}_failed | ${error.message}"
                )

                adView.destroy()

                loadAdRecursive(
                    activity = activity,
                    container = container,
                    adIds = adIds,
                    index = index + 1,
                    slot = slot,
                    bannerType = bannerType,
                    collapsiblePosition = collapsiblePosition,
                    callback = callback
                )
            }

            override fun onAdImpression() {
                super.onAdImpression()

                log("${slot.lowercase()}_impression")

                callback?.onAdImpression()
            }

            override fun onAdClicked() {
                super.onAdClicked()

                log("${slot.lowercase()}_clicked")

                callback?.onAdClicked()
            }

            override fun onAdOpened() {
                super.onAdOpened()

                callback?.onAdOpened()
            }

            override fun onAdClosed() {
                super.onAdClosed()

                callback?.onAdClosed()
            }
        }

        // Build Ad Request
        val adRequest = when (bannerType) {

            BannerType.INLINE -> {

                AdRequest.Builder().build()
            }

            BannerType.COLLAPSIBLE -> {

                val extras = Bundle().apply {

                    putString(
                        "collapsible",
                        collapsiblePosition
                    )
                }

                AdRequest.Builder()
                    .addNetworkExtrasBundle(
                        AdMobAdapter::class.java,
                        extras
                    )
                    .build()
            }
        }

        adView.loadAd(adRequest)
    }


    private fun showCrossPromotion(
        activity: Activity,
        container: ViewGroup
    ) {

        if (activity.isFinishing || activity.isDestroyed) {
            return
        }

        log("Loading Cross Promotion Banner")

//        currentAd?.destroy()
//        currentAd = null

        CrossPromotionBannerView.show(
            activity,
            container
        )
    }

    fun destroy() {

//        currentAd?.destroy()
//        currentAd = null

        isLoading.set(false)

        log("Banner destroyed")
    }

    companion object {

        @JvmField
        val INSTANCE: BannerAds = BannerAds()
    }

    private fun getAdSize(
        mActivity: Context,
    ): AdSize {
        val windowManager = mActivity.getSystemService("window") as WindowManager
        val display = windowManager.getDefaultDisplay()
        val outMetrics = DisplayMetrics()
        display.getMetrics(outMetrics)
        val widthPixels = outMetrics.widthPixels.toFloat()
        val density = outMetrics.density
        val adWidth = (widthPixels / density).toInt()

            return AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(mActivity, adWidth)
    }
}
