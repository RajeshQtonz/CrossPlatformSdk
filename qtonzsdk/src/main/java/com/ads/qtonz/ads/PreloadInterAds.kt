package com.ads.qtonz.ads

import android.app.Dialog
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
import com.ads.qtonz.event.FirebaseAnalyticsUtil.logEventAds
import com.ads.qtonz.event.QtonzAppFlyerLogEventManager
import com.ads.qtonz.funtion.AdCallback
import com.ads.qtonz.funtion.AdType
import com.google.android.gms.ads.*
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import io.appmetrica.analytics.AppMetrica
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

object PreloadInterAds {

    private const val TAG = "PreloadInterAds"

    var interstitialAd: InterstitialAd? = null


    private var loadingDialog: Dialog? = null


    private val isLoading = AtomicBoolean(false)
    private var Ids = ArrayList<String>()


    /**
     * PUBLIC API
     */
    fun loadInterAds(
        activity: AppCompatActivity,
        adIds: ArrayList<String>,     // 👈 SINGLE ARRAY MULTI IDS
        adCallback: AdCallback
    ) {
        if (AppPurchase.getInstance().isPurchased) {
            return
        }

        Ids = adIds
        loadNext(activity, adIds, 0, adCallback)
    }


    private fun loadNext(
        activity: AppCompatActivity,
        adIds: ArrayList<String>,
        index: Int,
        adCallback: AdCallback
    ) {

        if (isLoading.get()) {
            return
        }

        if (index >= adIds.size) {
            isLoading.set(false)
            return
        }
        logEventAds(activity, "inter_pre_load")

        val adId = adIds[index]
        Log.d(TAG, "Loading Ad ID: $adId")
        isLoading.set(true)
        InterstitialAd.load(
            activity,
            adId,
            Admob.getInstance().getAdRequest(),
            object : InterstitialAdLoadCallback() {

                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad

                    logEventAds(activity, "inter_load")
                    adCallback.onAdLoaded()
                    interstitialAd!!.setOnPaidEventListener { adValue: AdValue? ->
                        Log.e(TAG, "setOnPaidEventListener id " + interstitialAd!!.getAdUnitId())
                        QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(
                            activity,
                            adValue,
                            interstitialAd!!.getAdUnitId(),
                            interstitialAd!!.getResponseInfo(),
                            AdType.INTERSTITIAL
                        )
                        try {
                            AppMetrica.reportExternalAdRevenue(adValue, interstitialAd)
                        } catch (e: Exception) {
                        }
                    }
                    Log.d(TAG, "onAdLoaded Ad ID: $adId")

                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    logEventAds(activity, "inter_failed_load")

                    if (index >= adIds.size) {
                        adCallback.onAdFailedToLoad(error)
                    }
                    isLoading.set(false)
                    Log.d(TAG, "Load failed: ${error.code}")
                    loadNext(activity, adIds, index + 1, adCallback)
                }

            }
        )
    }

    fun showInterAd(
        activity: AppCompatActivity,
        onFinish: () -> Unit,
        adCallback: AdCallback
    ) {

        Log.d(TAG, "showAdWithSplashDelay() called")

        if (interstitialAd == null) {
            Log.d(TAG, "Interstitial ad is NULL → finish immediately")
            loadNext(activity, Ids, 0, adCallback)
//            finish(onFinish)
            showCrossPromotionFallback(
                activity = activity,
                onFinish = onFinish,
                adCallback = adCallback
            )
            return
        }

        AppOpenManager.getInstance().isInterstitialShowing = true
        loadingDialog = PrepareLoadingAdsDialog(activity)
        loadingDialog?.show()
        Log.d(TAG, "Interstitial ad available → waiting 800ms delay")

        Handler(Looper.getMainLooper()).postDelayed({

            Log.d(TAG, "800ms delay completed")

            activity.lifecycleScope.launch {

                Log.d(TAG, "Coroutine launched → waiting for ON_RESUME")

                activity.lifecycle.whenResumed {

                    Log.d(TAG, "Activity is RESUMED")

                    interstitialAd?.fullScreenContentCallback =
                        object : FullScreenContentCallback() {

                            override fun onAdShowedFullScreenContent() {
                                logEventAds(activity, "inter_show_ad")
                                Log.d(TAG, "Ad showed fullscreen")
                                AppOpenManager.getInstance().isInterstitialShowing = true
                                if (loadingDialog?.isShowing == true && !activity.isDestroyed) {
                                    loadingDialog?.dismiss()
                                }
                            }

                            override fun onAdDismissedFullScreenContent() {
                                Log.d(TAG, "Ad dismissed")
                                logEventAds(activity, "inter_close_ad")
                                interstitialAd = null
                                AppOpenManager.getInstance().isInterstitialShowing = false
                                isLoading.set(false)
                                loadNext(activity, Ids, 0, adCallback)
                                if (loadingDialog?.isShowing == true && !activity.isDestroyed) {
                                    loadingDialog?.dismiss()
                                }

                                adCallback.onAdClosed()

                                Log.d(TAG, "Finishing after ad dismissed")
                                finish(onFinish)
                            }

                            override fun onAdImpression() {

                                super.onAdImpression()
                                QtonzAppFlyerLogEventManager.sendAdImpression(activity)
                                logEventAds(activity, "inter_impression")
                                adCallback.onAdImpression()

                            }

                            override fun onAdClicked() {
                                super.onAdClicked()
                                logEventAds(activity, "inter_click")
                                adCallback.onAdClicked()
                            }

                            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                                Log.d(
                                    TAG,
                                    "Ad failed to show → ${adError.message}"
                                )
                                AppOpenManager.getInstance().isInterstitialShowing = false
                                logEventAds(activity, "inter_failed_to _show_ad")
                                adCallback.onAdClosed()

                                if (loadingDialog?.isShowing == true && !activity.isDestroyed) {
                                    loadingDialog?.dismiss()
                                }
                                Log.d(TAG, "Finishing after show failed")
                                finish(onFinish)
                            }
                        }

                    interstitialAd?.show(activity)


                }
            }

        }, 800)
    }


    fun showAdsSplashInater(
        activity: AppCompatActivity,
        onFinish: () -> Unit
    ) {

        Log.d(TAG, "showAdWithSplashDelay() called")

        if (interstitialAd == null) {
            Log.d(TAG, "Interstitial ad is NULL → finish immediately")
            finish(onFinish)
            return
        }



        if (interstitialAd != null) {

            Log.d(TAG, "Showing interstitial ad")

            interstitialAd?.fullScreenContentCallback =
                object : FullScreenContentCallback() {

                    override fun onAdShowedFullScreenContent() {
                        Log.d(TAG, "Ad showed fullscreen")
                        AppOpenManager.getInstance().isInterstitialShowing = true
                        if (loadingDialog?.isShowing == true && !activity.isDestroyed) {
                            loadingDialog?.dismiss()
                        }
                    }

                    override fun onAdDismissedFullScreenContent() {
                        Log.d(TAG, "Ad dismissed")
                        interstitialAd = null
                        AppOpenManager.getInstance().isInterstitialShowing = false
                        if (loadingDialog?.isShowing == true && !activity.isDestroyed) {
                            loadingDialog?.dismiss()
                        }

                        finish(onFinish)
                    }

                    override fun onAdImpression() {
                        super.onAdImpression()
                        QtonzAppFlyerLogEventManager.sendAdImpression(activity)
                    }

                    override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                        Log.d(
                            TAG,
                            "Ad failed to show → ${adError.message}"
                        )
                        AppOpenManager.getInstance().isInterstitialShowing = false

                        if (loadingDialog?.isShowing == true && !activity.isDestroyed) {
                            loadingDialog?.dismiss()
                        }
                        finish(onFinish)
                    }
                }

            interstitialAd?.show(activity)

        } else {

            Log.d(TAG, "Interstitial became NULL before show")

            if (loadingDialog?.isShowing == true && !activity.isDestroyed) {
                Log.d(TAG, "Dismissing loading dialog")
                loadingDialog?.dismiss()
            }

            if (!Admob.getInstance().openActivityAfterShowInterAds) {
                Log.d(TAG, "Finishing because ad is NULL")
                finish(onFinish)
            }
        }


    }

    /**
     * CLEAN FINISH
     */
    private fun finish(onFinish: () -> Unit) {
        try {
            if (loadingDialog!!.isShowing) {
                loadingDialog!!.dismiss()
            }
        } catch (e: Exception) {
        }
        onFinish()
    }

    private fun showCrossPromotionFallback(
        activity: AppCompatActivity,
        onFinish: () -> Unit,
        adCallback: AdCallback
    ) {

        // Stop loading timeout


        // Mark fullscreen ad showing

        AppOpenManager.getInstance().isInterstitialShowing = true

        // Dismiss loading dialog
        try {
            loadingDialog?.let {
                if (it.isShowing) {
                    it.dismiss()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Loading dialog dismiss error", e)
        }

        loadingDialog = null

        Log.d(TAG, "Showing Cross Promotion Fullscreen")

        CrossPromotionIntersialView.show(
            activity = activity
        ) {

            Log.d(TAG, "Cross Promotion Fullscreen Closed")

            AppOpenManager.getInstance().isInterstitialShowing = false

            // Callback after user closes fullscreen ad
            adCallback.onAdClosed()

            // Finish splash / continue next screen
            finish(onFinish)

        }
    }

}
