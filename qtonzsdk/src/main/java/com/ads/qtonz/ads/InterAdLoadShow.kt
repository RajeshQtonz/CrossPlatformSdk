
package com.ads.qtonz.ads

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.whenResumed
import com.ads.qtonz.admob.Admob
import com.ads.qtonz.admob.AppOpenManager
import com.ads.qtonz.billing.AppPurchase
import com.ads.qtonz.crossplatform.CrossPromotionIntersialView
import com.ads.qtonz.dialog.PrepareLoadingAdsDialog
import com.ads.qtonz.event.FirebaseAnalyticsUtil
import com.ads.qtonz.event.QtonzAppFlyerLogEventManager
import com.ads.qtonz.funtion.AdCallback
import com.ads.qtonz.funtion.AdType
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdValue
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import io.appmetrica.analytics.AppMetrica
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

object InterAdLoadShow {

    private const val TAG = "InterAds"
    private const val LOADING_TIMEOUT = 15_000L
    private const val SHOW_DELAY = 800L

    private var interstitialAd: InterstitialAd? = null

    private var loadingDialog: PrepareLoadingAdsDialog? = null

    private val isLoading = AtomicBoolean(false)
    private val isShowing = AtomicBoolean(false)

    private val handler = Handler(Looper.getMainLooper())

    private fun log(message: String) {
        Log.d(TAG, message)
    }

    // ------------------------------------------------
    // PUBLIC API
    // ------------------------------------------------

    fun loadAndShowInterAd(
        activity: AppCompatActivity,
        adIds: ArrayList<String>,
        onFinish: () -> Unit,
        adCallback: AdCallback
    ) {

        if (activity.isFinishing || activity.isDestroyed) {
            onFinish()
            return
        }

        if (AppPurchase.getInstance().isPurchased) {
            log("User purchased premium")
            onFinish()
            return
        }

        if (isLoading.get() || isShowing.get()) {
            log("Interstitial already loading or showing")
            return
        }

        val finished = AtomicBoolean(false)

        interstitialAd = null
        isLoading.set(true)

        // Show existing loading dialog
        showLoadingDialog(activity)

        // Loading timeout
        handler.postDelayed({

            if (!finished.get() && isLoading.get()) {

                log("Interstitial loading timeout")

                isLoading.set(false)

                dismissLoadingDialog()

                showCrossPromotionFallback(
                    activity,
                    onFinish,
                    adCallback,
                    finished
                )
            }

        }, LOADING_TIMEOUT)

        if (adIds.isEmpty()) {

            isLoading.set(false)

            handler.removeCallbacksAndMessages(null)
            dismissLoadingDialog()

            showCrossPromotionFallback(
                activity,
                onFinish,
                adCallback,
                finished
            )

            return
        }

        loadNext(
            activity = activity,
            adIds = adIds,
            index = 0,
            onFinish = onFinish,
            adCallback = adCallback,
            finished = finished
        )
    }

    // ------------------------------------------------
    // EXISTING PREPARE LOADING DIALOG
    // ------------------------------------------------

    private fun showLoadingDialog(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return

        try {
            if (loadingDialog == null) {
                loadingDialog = PrepareLoadingAdsDialog(activity)
            }

            if (loadingDialog?.isShowing != true) {
                loadingDialog?.show()
            }
        } catch (e: Exception) {
            Log.e("InterAdLoadShow", "Dialog show error: ${e.message}", e)
        }
    }

    private fun dismissLoadingDialog() {
        try {
            loadingDialog?.let { dialog ->
                if (dialog.isShowing) {
                    dialog.dismiss()
                }
            }
        } catch (e: Exception) {
            Log.e("InterAdLoadShow", "Dialog dismiss error: ${e.message}", e)
        } finally {
            loadingDialog = null
        }
    }


    private fun loadNext(
        activity: AppCompatActivity,
        adIds: ArrayList<String>,
        index: Int,
        onFinish: () -> Unit,
        adCallback: AdCallback,
        finished: AtomicBoolean
    ) {

        if (finished.get()) return

        if (activity.isFinishing || activity.isDestroyed) {

            isLoading.set(false)

            finish(onFinish, finished)

            return
        }

        if (index >= adIds.size) {

            isLoading.set(false)

            handler.removeCallbacksAndMessages(null)

            dismissLoadingDialog()

            log("All Interstitial IDs failed")

            showCrossPromotionFallback(
                activity,
                onFinish,
                adCallback,
                finished
            )

            return
        }

        val adId = adIds[index]

        log("Loading Interstitial ID: $adId")

        FirebaseAnalyticsUtil.logEventAds(
            activity,
            "inter_load_request"
        )

        InterstitialAd.load(
            activity,
            adId,
            Admob.getInstance().getAdRequest(),

            object : InterstitialAdLoadCallback() {

                override fun onAdLoaded(ad: InterstitialAd) {
                    super.onAdLoaded(ad)

                    if (finished.get()) return

                    if (activity.isFinishing || activity.isDestroyed) {

                        isLoading.set(false)

                        finish(onFinish, finished)

                        return
                    }

                    log("Interstitial loaded: $adId")

                    interstitialAd = ad

                    isLoading.set(false)

                    handler.removeCallbacksAndMessages(null)

                    // Dismiss loading dialog

                    FirebaseAnalyticsUtil.logEventAds(
                        activity,
                        "inter_load"
                    )

                    adCallback.onAdLoaded()

                    // Paid event
                    ad.setOnPaidEventListener { adValue: AdValue ->

                        log("Interstitial paid event: $adId")

                        QtonzAppFlyerLogEventManager
                            .sendAdRevenueToAppsFlyer(
                                activity,
                                adValue,
                                ad.adUnitId,
                                ad.responseInfo,
                                AdType.INTERSTITIAL
                            )

                        try {

                            AppMetrica.reportExternalAdRevenue(adValue, ad)
                        } catch (e: Exception) {
                            Log.e(TAG, "AppMetrica revenue error", e)
                        }
                    }

                    // Show successfully loaded ad
                    showInterstitial(
                        activity,
                        ad,
                        onFinish,
                        adCallback,
                        finished
                    )

                }

                override fun onAdFailedToLoad(error: LoadAdError) {

                    super.onAdFailedToLoad(error)

                    if (finished.get()) return

                    log(
                        "Interstitial failed: $adId | ${error.message}"
                    )

                    FirebaseAnalyticsUtil.logEventAds(
                        activity,
                        "inter_failed_load"
                    )

                    adCallback.onAdFailedToLoad(error)

                    interstitialAd = null

                    // Try next ID
                    loadNext(
                        activity,
                        adIds,
                        index + 1,
                        onFinish,
                        adCallback,
                        finished
                    )
                }
            }
        )
    }

    // ------------------------------------------------
    // SHOW INTERSTITIAL
    // ------------------------------------------------

    private fun showInterstitial(
        activity: AppCompatActivity,
        ad: InterstitialAd,
        onFinish: () -> Unit,
        adCallback: AdCallback,
        finished: AtomicBoolean
    ) {

        if (finished.get()) return

        if (activity.isFinishing || activity.isDestroyed) {

            interstitialAd = null

            finish(onFinish, finished)

            return
        }

        if (!isShowing.compareAndSet(false, true)) {

            log("Interstitial already showing")

            return
        }

        AppOpenManager.getInstance().isInterstitialShowing = true

        handler.postDelayed({

            if (finished.get()) return@postDelayed

            if (activity.isFinishing || activity.isDestroyed) {

                isShowing.set(false)

                AppOpenManager.getInstance()
                    .isInterstitialShowing = false

                interstitialAd = null

                finish(onFinish, finished)

                return@postDelayed
            }

            activity.lifecycleScope.launch {

                activity.lifecycle.whenResumed {

                    if (finished.get()) return@whenResumed

                    ad.fullScreenContentCallback =
                        object : FullScreenContentCallback() {

                            override fun onAdShowedFullScreenContent() {

                                super.onAdShowedFullScreenContent()

                                log("Interstitial displayed")
                                dismissLoadingDialog()

                                FirebaseAnalyticsUtil.logEventAds(
                                    activity,
                                    "inter_show_ad"
                                )

                                AppOpenManager.getInstance()
                                    .isInterstitialShowing = true
                            }

                            override fun onAdImpression() {

                                super.onAdImpression()

                                log("Interstitial impression")

                                QtonzAppFlyerLogEventManager
                                    .sendAdImpression(activity)

                                FirebaseAnalyticsUtil.logEventAds(
                                    activity,
                                    "inter_impression"
                                )

                                adCallback.onAdImpression()
                            }

                            override fun onAdClicked() {

                                super.onAdClicked()

                                log("Interstitial clicked")

                                FirebaseAnalyticsUtil.logEventAds(
                                    activity,
                                    "inter_click"
                                )

                                adCallback.onAdClicked()
                            }

                            override fun onAdDismissedFullScreenContent() {

                                super.onAdDismissedFullScreenContent()

                                log("Interstitial closed")

                                interstitialAd = null

                                isShowing.set(false)

                                AppOpenManager.getInstance()
                                    .isInterstitialShowing = false

                                adCallback.onAdClosed()

                                finish(onFinish, finished)
                            }

                            override fun onAdFailedToShowFullScreenContent(
                                adError: AdError
                            ) {

                                super.onAdFailedToShowFullScreenContent(
                                    adError
                                )

                                log(
                                    "Interstitial show failed: ${adError.message}"
                                )

                                FirebaseAnalyticsUtil.logEventAds(
                                    activity,
                                    "inter_failed_to_show_ad"
                                )

                                interstitialAd = null

                                isShowing.set(false)

                                AppOpenManager.getInstance()
                                    .isInterstitialShowing = false

                                adCallback.onAdFailedToShow(adError)

                                showCrossPromotionFallback(
                                    activity,
                                    onFinish,
                                    adCallback,
                                    finished
                                )
                            }
                        }

                    log("Showing Interstitial")

                    ad.show(activity)
                }
            }

        }, SHOW_DELAY)
    }

    // ------------------------------------------------
    // CROSS PROMOTION FALLBACK
    // ------------------------------------------------

    private fun showCrossPromotionFallback(
        activity: AppCompatActivity,
        onFinish: () -> Unit,
        adCallback: AdCallback,
        finished: AtomicBoolean
    ) {

        if (finished.get()) return

        if (activity.isFinishing || activity.isDestroyed) {

            finish(onFinish, finished)

            return
        }

        handler.removeCallbacksAndMessages(null)

        dismissLoadingDialog()

        isLoading.set(false)

        if (!isShowing.compareAndSet(false, true)) {

            log("Another ad is already showing")

            return
        }

        AppOpenManager.getInstance().isInterstitialShowing = true

        log("Showing Cross Promotion Interstitial")

        FirebaseAnalyticsUtil.logEventAds(
            activity,
            "inter_cross_promotion_show"
        )

        try {

            CrossPromotionIntersialView.show(
                activity = activity
            ) {

                log("Cross Promotion closed")

                isShowing.set(false)

                AppOpenManager.getInstance()
                    .isInterstitialShowing = false

                FirebaseAnalyticsUtil.logEventAds(
                    activity,
                    "inter_cross_promotion_close"
                )

                adCallback.onAdClosed()

                finish(onFinish, finished)
            }

        } catch (e: Exception) {

            Log.e(TAG, "Cross promotion error", e)

            isShowing.set(false)

            AppOpenManager.getInstance()
                .isInterstitialShowing = false

            finish(onFinish, finished)
        }
    }

    // ------------------------------------------------
    // FINISH ONLY ONCE
    // ------------------------------------------------

    private fun finish(
        onFinish: () -> Unit,
        finished: AtomicBoolean
    ) {

        if (!finished.compareAndSet(false, true)) return

        handler.removeCallbacksAndMessages(null)

        dismissLoadingDialog()

        interstitialAd = null

        isLoading.set(false)

        isShowing.set(false)

        AppOpenManager.getInstance()
            .isInterstitialShowing = false

        log("Interstitial flow finished")

        onFinish()
    }

    // ------------------------------------------------
    // DESTROY
    // ------------------------------------------------

    fun destroy() {

        handler.removeCallbacksAndMessages(null)

        dismissLoadingDialog()

        interstitialAd = null

        isLoading.set(false)

        isShowing.set(false)

        AppOpenManager.getInstance()
            .isInterstitialShowing = false

        log("InterAdLoadShow destroyed")
    }
}
