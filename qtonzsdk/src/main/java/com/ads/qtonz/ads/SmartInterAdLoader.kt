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
import com.ads.qtonz.crossplatform.CrossPromotionIntersialView
import com.ads.qtonz.dialog.PrepareLoadingAdsDialog
import com.ads.qtonz.event.QtonzAppFlyerLogEventManager
import com.ads.qtonz.funtion.AdCallback
import com.ads.qtonz.funtion.AdType
import com.google.android.gms.ads.*
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import io.appmetrica.analytics.AppMetrica
import kotlinx.coroutines.launch

object SmartInterAdLoader {

    private const val TAG = "SmartInterAdLoader"

    var interstitialAd: InterstitialAd? = null
    private var isLoading = false
    private var isShowing = false

    private val handler = Handler(Looper.getMainLooper())
    private var timeoutRunnable: Runnable? = null
    private var timeoutReached = false

    private var loadingDialog: Dialog? = null
    private var currentIndex = 0


    /**
     * PUBLIC API
     */
    fun loadAndShowSplash(
        activity: AppCompatActivity,
        adIds: ArrayList<String>,     // 👈 SINGLE ARRAY MULTI IDS
        maxTimeoutSec: Long = 8,
        onFinish: () -> Unit,
        adCallback: AdCallback
    ) {

        if (isLoading || isShowing || activity.isFinishing || activity.isDestroyed) {
            onFinish()
            return
        }

        if (adIds.isEmpty()) {
            onFinish()
            return
        }

        isLoading = true
        timeoutReached = false
        currentIndex = 0
        AppOpenManager.getInstance().isInterstitialShowing = true
        loadingDialog = PrepareLoadingAdsDialog(activity)
        loadingDialog?.show()

        startTimeout(maxTimeoutSec * 1000, onFinish)
        loadNext(activity, adIds, onFinish, adCallback)
    }


    private fun startTimeout(
        timeoutMs: Long,
        onFinish: () -> Unit
    ) {
        timeoutRunnable = Runnable {
            Log.d(TAG, "Max timeout reached")
            timeoutReached = true
            AppOpenManager.getInstance().isInterstitialShowing = false
            finish(onFinish)
        }
        handler.postDelayed(timeoutRunnable!!, timeoutMs)
    }


    private fun loadNext(
        activity: AppCompatActivity,
        adIds: ArrayList<String>,
        onFinish: () -> Unit,
        adCallback: AdCallback
    ) {
        if (timeoutReached) return

        if (currentIndex >= adIds.size) {
            Log.d(TAG, "All ad IDs failed")
            showCrossPromotionFallback(
                activity = activity,
                onFinish = onFinish,
                adCallback = adCallback
            )
            return
        }

        val adId = adIds[currentIndex++]
        Log.d(TAG, "Loading Ad ID: $adId")

        InterstitialAd.load(
            activity,
            adId,
            Admob.getInstance().getAdRequest(),
            object : InterstitialAdLoadCallback() {

                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                    adCallback.onAdLoaded()
                    cancelTimeout()
                    interstitialAd!!.setOnPaidEventListener(OnPaidEventListener { adValue: AdValue? ->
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
                    })

                    if (timeoutReached) return
                    Log.d(TAG, "onAdLoaded Ad ID: $adId")
                    showAdWithSplashDelay(activity, onFinish, adCallback)
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    if (currentIndex >= adIds.size) {
                        adCallback.onAdFailedToLoad(error)
                    }
                    AppOpenManager.getInstance().isInterstitialShowing = false
                    if (timeoutReached) return
                    Log.d(TAG, "Load failed: ${error.code}")
                    loadNext(activity, adIds, onFinish, adCallback)
                }

            }
        )
    }

    fun showAdWithSplashDelay(
        activity: AppCompatActivity,
        onFinish: () -> Unit,
        adCallback: AdCallback
    ) {

        Log.d(TAG, "showAdWithSplashDelay() called")

        if (interstitialAd == null) {
            Log.d(TAG, "Interstitial ad is NULL → finish immediately")
            finish(onFinish)
            return
        }

        Log.d(TAG, "Interstitial ad available → waiting 800ms delay")

        Handler(Looper.getMainLooper()).postDelayed({

            Log.d(TAG, "800ms delay completed")

            activity.lifecycleScope.launch {

                Log.d(TAG, "Coroutine launched → waiting for ON_RESUME")

                activity.lifecycle.whenResumed {

                    Log.d(TAG, "Activity is RESUMED")

                    if (Admob.getInstance().openActivityAfterShowInterAds) {
                        Log.d(TAG, "openActivityAfterShowInterAds = TRUE → finish before ad")

                        finish(onFinish)

                        Handler(Looper.getMainLooper()).postDelayed({
                            if (loadingDialog?.isShowing == true && !activity.isDestroyed) {
                                Log.d(TAG, "Dismissing loading dialog after delay")
                                loadingDialog?.dismiss()
                            }
                        }, 1500)
                    }

                    if (interstitialAd != null) {

                        Log.d(TAG, "Showing interstitial ad")

                        interstitialAd?.fullScreenContentCallback =
                            object : FullScreenContentCallback() {

                                override fun onAdShowedFullScreenContent() {
                                    AppOpenManager.getInstance().isInterstitialShowing = true
                                    Log.d(TAG, "Ad showed fullscreen")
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

                                    adCallback.onAdClosed()

                                    if (!Admob.getInstance().openActivityAfterShowInterAds) {
                                        Log.d(TAG, "Finishing after ad dismissed")
                                        finish(onFinish)
                                    }
                                }

                                override fun onAdImpression() {
                                    super.onAdImpression()
                                    QtonzAppFlyerLogEventManager.sendAdImpression(activity)
                                    adCallback.onAdImpression()

                                }

                                override fun onAdClicked() {
                                    super.onAdClicked()
                                    adCallback.onAdClicked()
                                }

                                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                                    Log.d(
                                        TAG,
                                        "Ad failed to show → ${adError.message}"
                                    )
                                    adCallback.onAdClosed()
                                    AppOpenManager.getInstance().isInterstitialShowing = false
                                    if (loadingDialog?.isShowing == true && !activity.isDestroyed) {
                                        loadingDialog?.dismiss()
                                    }
                                    if (!Admob.getInstance().openActivityAfterShowInterAds) {

                                        Log.d(TAG, "Finishing after show failed")
                                        finish(onFinish)
                                    }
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
                            AppOpenManager.getInstance().isInterstitialShowing = false
                            Log.d(TAG, "Finishing because ad is NULL")
                            finish(onFinish)
                        }
                    }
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
                        if (loadingDialog?.isShowing == true && !activity.isDestroyed) {
                            loadingDialog?.dismiss()
                        }
                        AppOpenManager.getInstance().isInterstitialShowing = false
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
                AppOpenManager.getInstance().isInterstitialShowing = false
                Log.d(TAG, "Finishing because ad is NULL")
                finish(onFinish)
            }
        }


    }

    /**
     * CLEAN FINISH
     */
    private fun finish(onFinish: () -> Unit) {
        reset()
        try {
            if (loadingDialog!!.isShowing) {
                loadingDialog!!.dismiss()
            }
        } catch (e: Exception) {
        }
        onFinish()
    }

    /**
     * RESET STATE
     */
    private fun reset() {
        cancelTimeout()
//        interstitialAd = null
        isLoading = false
        isShowing = false
        currentIndex = 0
    }

    private fun cancelTimeout() {
        timeoutRunnable?.let { handler.removeCallbacks(it) }
        timeoutRunnable = null
    }

    private fun showCrossPromotionFallback(
        activity: AppCompatActivity,
        onFinish: () -> Unit,
        adCallback: AdCallback
    ) {

        // Stop loading timeout
        cancelTimeout()

        // Mark fullscreen ad showing
        isShowing = true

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
