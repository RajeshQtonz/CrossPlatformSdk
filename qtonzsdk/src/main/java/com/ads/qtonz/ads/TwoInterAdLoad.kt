package com.ads.qtonz.ads

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.ads.qtonz.admob.Admob
import com.ads.qtonz.admob.AppOpenManager
import com.ads.qtonz.ads.SmartInterAdLoader.interstitialAd
import com.ads.qtonz.event.QtonzAppFlyerLogEventManager
import com.ads.qtonz.funtion.AdCallback
import com.ads.qtonz.funtion.AdType
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdValue
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.OnPaidEventListener
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import io.appmetrica.analytics.AppMetrica

object TwoInterAdLoad {

    private const val TAG = "TwoInterAdLoad"

    private var HIGH_FLOOR_TIMEOUT = 6_000L
    private var NORMAL_FLOOR_TIMEOUT = 15_000L

    private val handler = Handler(Looper.getMainLooper())

    private var highFloorAd: InterstitialAd? = null
    private var normalAd: InterstitialAd? = null

    public var cachedHighFloorAd: InterstitialAd? = null
    public var cachedNormalAd: InterstitialAd? = null

    private var highAdLoaded = false
    private var normalAdLoaded = false

    private var highAdFailed = false
    private var normalAdFailed = false

    private var isLoading = false
    private var isShowing = false
    private var isWaitingForHighFloor = false
    private var decisionCompleted = false
    private var finishCalled = false

    private var highTimeoutRunnable: Runnable? = null
    private var normalTimeoutRunnable: Runnable? = null
    private var deferredWaitRunnable: Runnable? = null

    private var pendingActivity: AppCompatActivity? = null
    private var pendingOnFinish: (() -> Unit)? = null
    private var pendingAdCallback: AdCallback? = null

    enum class AdFloor {
        HIGH,
        NORMAL
    }

    /**
     * Load High Floor and Normal Floor simultaneously.
     *
     * High Floor:
     * - Wait maximum 6 seconds
     *
     * Normal Floor:
     * - Overall maximum wait 15 seconds
     */
    fun loadAndShow(
        activity: AppCompatActivity,
        highFloorTimeout: Long,
        totalTimeout: Long,
        highFloorAdId: String?,
        normalFloorAdId: String?,
        onFinish: () -> Unit,
        adCallback: AdCallback
    ) {

        HIGH_FLOOR_TIMEOUT = highFloorTimeout
        NORMAL_FLOOR_TIMEOUT = totalTimeout
        if (activity.isFinishing || activity.isDestroyed) {
            onFinish.invoke()
            return
        }

        if (isShowing) {
            Log.d(TAG, "Ad is already showing")
            return
        }

        resetCurrentState()

        finishCalled = false
        isLoading = true
        isWaitingForHighFloor = true
        decisionCompleted = false

        val highId = highFloorAdId?.trim().orEmpty()
        val normalId = normalFloorAdId?.trim().orEmpty()

        if (highId.isEmpty()) {
            highAdFailed = true
        }

        if (normalId.isEmpty()) {
            normalAdFailed = true
        }

        if (highId.isEmpty() && normalId.isEmpty()) {
            Log.d(TAG, "Both ad IDs are empty")

            isLoading = false
            isWaitingForHighFloor = false

            finish(
                activity = activity,
                onFinish = onFinish
            )

            return
        }

        /*
         * Load both ads simultaneously.
         */
        if (highId.isNotEmpty()) {
            loadAd(
                activity = activity,
                adId = highId,
                floor = AdFloor.HIGH,
                onFinish = onFinish,
                adCallback = adCallback
            )
        }

        if (normalId.isNotEmpty()) {
            loadAd(
                activity = activity,
                adId = normalId,
                floor = AdFloor.NORMAL,
                onFinish = onFinish,
                adCallback = adCallback
            )
        }

        /*
         * High Floor timeout: 6 seconds.
         */
        highTimeoutRunnable = Runnable {
            if (decisionCompleted || isShowing) {
                return@Runnable
            }

            isWaitingForHighFloor = false

            Log.d(
                TAG,
                "High floor timeout after $HIGH_FLOOR_TIMEOUT ms"
            )

            /*
             * If High loaded just before timeout,
             * High still gets priority.
             */
            if (highFloorAd != null && highAdLoaded) {
                selectAndShowAd(
                    activity = activity,
                    ad = highFloorAd,
                    floor = AdFloor.HIGH,
                    onFinish = onFinish,
                    adCallback = adCallback
                )

                return@Runnable
            }

            /*
             * High unavailable.
             * Show Normal if already loaded.
             */
            if (normalAd != null && normalAdLoaded) {
                selectAndShowAd(
                    activity = activity,
                    ad = normalAd,
                    floor = AdFloor.NORMAL,
                    onFinish = onFinish,
                    adCallback = adCallback
                )

                return@Runnable
            }

            /*
             * If both have failed, finish immediately.
             * Otherwise wait for Normal or 15-second timeout.
             */
            checkBothAdsFailed(
                activity = activity,
                onFinish = onFinish
            )
        }

        handler.postDelayed(
            highTimeoutRunnable!!,
            HIGH_FLOOR_TIMEOUT
        )

        /*
         * Normal Floor timeout: 15 seconds.
         */
        normalTimeoutRunnable = Runnable {
            if (decisionCompleted || isShowing) {
                return@Runnable
            }

            isWaitingForHighFloor = false

            Log.d(
                TAG,
                "Normal floor timeout after $NORMAL_FLOOR_TIMEOUT ms"
            )

            /*
             * High still has priority if available.
             */
            if (highFloorAd != null && highAdLoaded) {
                selectAndShowAd(
                    activity = activity,
                    ad = highFloorAd,
                    floor = AdFloor.HIGH,
                    onFinish = onFinish,
                    adCallback = adCallback
                )

                return@Runnable
            }

            /*
             * Otherwise show Normal if available.
             */
            if (normalAd != null && normalAdLoaded) {
                selectAndShowAd(
                    activity = activity,
                    ad = normalAd,
                    floor = AdFloor.NORMAL,
                    onFinish = onFinish,
                    adCallback = adCallback
                )

                return@Runnable
            }

            /*
             * No ad available.
             */
            decisionCompleted = true
            isLoading = false

            finish(
                activity = activity,
                onFinish = onFinish
            )
        }

        handler.postDelayed(
            normalTimeoutRunnable!!,
            NORMAL_FLOOR_TIMEOUT
        )
    }

    /**
     * Your requested loadAd function.
     */
    private fun loadAd(
        activity: AppCompatActivity,
        adId: String,
        floor: AdFloor,
        onFinish: () -> Unit,
        adCallback: AdCallback
    ) {
        Log.d(
            TAG,
            "Loading ${floor.name}, adId=$adId"
        )

        InterstitialAd.load(
            activity,
            adId,
            Admob.getInstance().getAdRequest(),

            object : InterstitialAdLoadCallback() {

                // =================================================
                // LOADED
                // =================================================

                override fun onAdLoaded(ad: InterstitialAd) {

                    Log.d(
                        TAG,
                        "${floor.name} LOADED -> ${ad.adUnitId}"
                    )

                    adCallback.onAdLoaded()
                    setupPaidEvent(
                        activity = activity,
                        ad = ad
                    )

                    when (floor) {

                        // ==========================================
                        // HIGH FLOOR
                        // ==========================================

                        AdFloor.HIGH -> {

                            highAdLoaded = true
                            highAdFailed = false
                            highFloorAd = ad

                            /*
                             * High loaded during 6 seconds.
                             * High gets priority and is shown immediately.
                             */
                            if (
                                isWaitingForHighFloor &&
                                !decisionCompleted &&
                                !isShowing
                            ) {

                                Log.d(
                                    TAG,
                                    "HIGH loaded during 6 sec -> SHOW HIGH"
                                )

                                selectAndShowAd(
                                    activity = activity,
                                    ad = ad,
                                    floor = AdFloor.HIGH,
                                    onFinish = onFinish,
                                    adCallback = adCallback
                                )

                            } else {

                                /*
                                 * Decision already completed.
                                 * Save High for another screen.
                                 */
                                highFloorAd = null

                                cacheAd(
                                    ad = ad,
                                    floor = AdFloor.HIGH
                                )
                            }
                        }

                        // ==========================================
                        // NORMAL FLOOR
                        // ==========================================

                        AdFloor.NORMAL -> {

                            normalAdLoaded = true
                            normalAdFailed = false
                            normalAd = ad

                            /*
                             * Another ad is already selected/shown.
                             * Cache Normal for the next screen.
                             */
                            if (
                                decisionCompleted ||
                                isShowing
                            ) {

                                normalAd = null

                                cacheAd(
                                    ad = ad,
                                    floor = AdFloor.NORMAL
                                )

                                return
                            }

                            /*
                             * Before 6 seconds:
                             * Do not show Normal.
                             * Wait for High Floor.
                             */
                            if (isWaitingForHighFloor) {

                                Log.d(
                                    TAG,
                                    "NORMAL loaded before 6 sec -> WAIT FOR HIGH"
                                )

                                return
                            }

                            /*
                             * After High timeout:
                             * Normal can be shown.
                             */
                            if (!decisionCompleted) {

                                Log.d(
                                    TAG,
                                    "NORMAL loaded after 6 sec -> SHOW NORMAL"
                                )

                                selectAndShowAd(
                                    activity = activity,
                                    ad = ad,
                                    floor = AdFloor.NORMAL,
                                    onFinish = onFinish,
                                    adCallback = adCallback
                                )
                            }
                        }
                    }
                }

                // =================================================
                // FAILED
                // =================================================

                override fun onAdFailedToLoad(error: LoadAdError) {

                    Log.d(
                        TAG,
                        "${floor.name} FAILED: ${error.message}"
                    )

                    when (floor) {

                        AdFloor.HIGH -> {
                            highAdFailed = true
                            highFloorAd = null
                        }

                        AdFloor.NORMAL -> {
                            normalAdFailed = true
                            normalAd = null
                        }
                    }

                    checkBothAdsFailed(
                        activity = activity,
                        onFinish = onFinish
                    )
                }
            }
        )
    }

    /**
     * Check whether both ads failed.
     */
    private fun checkBothAdsFailed(
        activity: AppCompatActivity,
        onFinish: () -> Unit
    ) {
        if (
            highAdFailed &&
            normalAdFailed &&
            !decisionCompleted &&
            !isShowing
        ) {

            Log.d(
                TAG,
                "BOTH ADS FAILED -> FINISH"
            )

            decisionCompleted = true
            isWaitingForHighFloor = false
            isLoading = false

            removeTimeouts()

            finish(
                activity = activity,
                onFinish = onFinish
            )
        }
    }

    /**
     * Select and show selected ad.
     */
    private fun selectAndShowAd(
        activity: AppCompatActivity,
        ad: InterstitialAd?,
        floor: AdFloor,
        onFinish: () -> Unit,
        adCallback: AdCallback
    ) {
        if (decisionCompleted || isShowing) {
            return
        }

        if (ad == null) {
            Log.d(TAG, "${floor.name} ad is null")

            decisionCompleted = true
            isLoading = false

            finish(
                activity = activity,
                onFinish = onFinish
            )

            return
        }

        decisionCompleted = true
        isWaitingForHighFloor = false
        isLoading = false

        removeTimeouts()

        when (floor) {
            AdFloor.HIGH -> {
                highFloorAd = null

                /*
                 * Normal may already be loaded.
                 * Cache it for the next screen.
                 */
                normalAd?.let {
                    normalAd = null

                    cacheAd(
                        ad = it,
                        floor = AdFloor.NORMAL
                    )
                }
            }

            AdFloor.NORMAL -> {
                normalAd = null

                /*
                 * High may already be loaded.
                 * Cache it for the next screen.
                 */
                highFloorAd?.let {
                    highFloorAd = null

                    cacheAd(
                        ad = it,
                        floor = AdFloor.HIGH
                    )
                }
            }
        }

        showAd(
            activity = activity,
            ad = ad,
            floor = floor,
            onFinish = onFinish,
            adCallback = adCallback
        )
    }

    /**
     * Show interstitial ad.
     */
    private fun showAd(
        activity: AppCompatActivity,
        ad: InterstitialAd,
        floor: AdFloor,
        onFinish: () -> Unit,
        adCallback: AdCallback
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            cacheAd(
                ad = ad,
                floor = floor
            )

            finish(
                activity = activity,
                onFinish = onFinish
            )

            return
        }

        isShowing = true

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {

            override fun onAdShowedFullScreenContent() {
                Log.d(
                    TAG,
                    "${floor.name} AD SHOWED"
                )
                AppOpenManager.getInstance().isInterstitialShowing = true
                adCallback.onAdImpression()

            }

            override fun onAdDismissedFullScreenContent() {
                Log.d(
                    TAG,
                    "${floor.name} AD DISMISSED"
                )
                AppOpenManager.getInstance().isInterstitialShowing = false
                isShowing = false

                adCallback.onAdClosed()

                finish(
                    activity = activity,
                    onFinish = onFinish
                )
            }

            override fun onAdFailedToShowFullScreenContent(
                adError: AdError
            ) {
                Log.d(
                    TAG,
                    "${floor.name} AD FAILED TO SHOW: ${adError.message}"
                )
                AppOpenManager.getInstance().isInterstitialShowing = false
                isShowing = false

                adCallback.onAdFailedToShow(adError)

                finish(
                    activity = activity,
                    onFinish = onFinish
                )
            }

            override fun onAdClicked() {
                Log.d(
                    TAG,
                    "${floor.name} AD CLICKED"
                )

                adCallback.onAdClicked()
            }
        }

        try {
            ad.show(activity)
        } catch (e: Exception) {
            Log.e(
                TAG,
                "Exception while showing ${floor.name} ad",
                e
            )

            isShowing = false

            adCallback.onAdFailedToShow(null)

            finish(
                activity = activity,
                onFinish = onFinish
            )
        }
    }

    /**
     * Show cached ad on another screen.
     *
     * No slot name is required.
     */
    fun showDeferredAdIfAvailable(
        activity: AppCompatActivity,
        onFinish: () -> Unit,
        adCallback: AdCallback
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            onFinish.invoke()
            return
        }

        if (isShowing) {
            Log.d(TAG, "Ad is already showing")
            return
        }

        /*
         * Important:
         * Reset finishCalled for every new screen.
         */
        finishCalled = false

        /*
         * High cached ad has priority.
         */
        cachedHighFloorAd?.let { ad ->

            cachedHighFloorAd = null

            Log.d(
                TAG,
                "SHOW CACHED HIGH FLOOR"
            )

            showCachedAd(
                activity = activity,
                ad = ad,
                floor = AdFloor.HIGH,
                onFinish = onFinish,
                adCallback = adCallback
            )

            return
        }

        /*
         * Normal cached ad.
         */
        cachedNormalAd?.let { ad ->

            cachedNormalAd = null

            Log.d(
                TAG,
                "SHOW CACHED NORMAL FLOOR"
            )

            showCachedAd(
                activity = activity,
                ad = ad,
                floor = AdFloor.NORMAL,
                onFinish = onFinish,
                adCallback = adCallback
            )

            return
        }

        /*
         * No cached ad.
         * Wait for late loaded ad up to 5 seconds.
         */
        pendingActivity = activity
        pendingOnFinish = onFinish
        pendingAdCallback = adCallback

        clearPendingDeferred()

        finish(
            activity = activity,
            onFinish = onFinish
        )


    }

    /**
     * Show late cached ad.
     */
    private fun showCachedAd(
        activity: AppCompatActivity,
        ad: InterstitialAd,
        floor: AdFloor,
        onFinish: () -> Unit,
        adCallback: AdCallback
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            cacheAd(
                ad = ad,
                floor = floor
            )

            finish(
                activity = activity,
                onFinish = onFinish
            )

            return
        }

        /*
         * Reset for cached flow.
         */
        finishCalled = false
        isShowing = true

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {

            override fun onAdShowedFullScreenContent() {
                Log.d(
                    TAG,
                    "CACHED ${floor.name} AD SHOWED"
                )
                adCallback.onAdImpression()

            }

            override fun onAdDismissedFullScreenContent() {
                Log.d(
                    TAG,
                    "CACHED ${floor.name} AD DISMISSED"
                )

                isShowing = false

                adCallback.onAdClosed()

                finish(
                    activity = activity,
                    onFinish = onFinish
                )
            }

            override fun onAdFailedToShowFullScreenContent(
                adError: AdError
            ) {
                Log.d(
                    TAG,
                    "CACHED ${floor.name} AD FAILED: ${adError.message}"
                )

                isShowing = false

                adCallback.onAdFailedToShow(adError)

                finish(
                    activity = activity,
                    onFinish = onFinish
                )
            }

            override fun onAdClicked() {
                Log.d(
                    TAG,
                    "CACHED ${floor.name} AD CLICKED"
                )

                adCallback.onAdClicked()
            }
        }

        try {
            ad.show(activity)
        } catch (e: Exception) {
            Log.e(
                TAG,
                "Exception while showing cached ${floor.name} ad",
                e
            )

            isShowing = false

            adCallback.onAdFailedToShow(null)

            finish(
                activity = activity,
                onFinish = onFinish
            )
        }
    }

    /**
     * Cache ad for the next screen.
     */
    private fun cacheAd(
        ad: InterstitialAd,
        floor: AdFloor
    ) {
        when (floor) {

            AdFloor.HIGH -> {
                if (cachedHighFloorAd == null) {
                    cachedHighFloorAd = ad

                    Log.d(
                        TAG,
                        "HIGH AD CACHED"
                    )

                    tryShowPendingDeferredAd()
                } else {
                    Log.d(
                        TAG,
                        "HIGH CACHE ALREADY EXISTS"
                    )
                }
            }

            AdFloor.NORMAL -> {
                if (cachedNormalAd == null) {
                    cachedNormalAd = ad

                    Log.d(
                        TAG,
                        "NORMAL AD CACHED"
                    )

                    tryShowPendingDeferredAd()
                } else {
                    Log.d(
                        TAG,
                        "NORMAL CACHE ALREADY EXISTS"
                    )
                }
            }
        }
    }

    /**
     * Show newly cached ad if another screen is waiting.
     */
    private fun tryShowPendingDeferredAd() {
        val activity = pendingActivity ?: return
        val onFinish = pendingOnFinish ?: return
        val adCallback = pendingAdCallback ?: return

        if (activity.isFinishing || activity.isDestroyed) {
            clearPendingDeferred()
            return
        }

        if (isShowing) {
            return
        }

        val ad: InterstitialAd?
        val floor: AdFloor

        if (cachedHighFloorAd != null) {
            ad = cachedHighFloorAd
            floor = AdFloor.HIGH
            cachedHighFloorAd = null
        } else if (cachedNormalAd != null) {
            ad = cachedNormalAd
            floor = AdFloor.NORMAL
            cachedNormalAd = null
        } else {
            return
        }

        clearPendingDeferred()

        Log.d(
            TAG,
            "SHOW LATE CACHED ${floor.name}"
        )

        showCachedAd(
            activity = activity,
            ad = ad!!,
            floor = floor,
            onFinish = onFinish,
            adCallback = adCallback
        )
    }

    /**
     * Setup paid event.
     */
    private fun setupPaidEvent(
        activity: Activity,
        ad: InterstitialAd
    ) {

        ad.setOnPaidEventListener { adValue: AdValue? ->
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
    }

    /**
     * Finish callback only once.
     */
    private fun finish(
        activity: Activity,
        onFinish: () -> Unit
    ) {
        if (finishCalled) {
            Log.d(
                TAG,
                "Finish already called"
            )

            return
        }

        finishCalled = true
        onFinish.invoke()
    }

    /**
     * Remove all timeout callbacks.
     */
    private fun removeTimeouts() {
        highTimeoutRunnable?.let {
            handler.removeCallbacks(it)
        }

        normalTimeoutRunnable?.let {
            handler.removeCallbacks(it)
        }

        highTimeoutRunnable = null
        normalTimeoutRunnable = null
    }

    /**
     * Clear deferred request.
     */
    private fun clearPendingDeferred() {
        deferredWaitRunnable?.let {
            handler.removeCallbacks(it)
        }

        deferredWaitRunnable = null

        pendingActivity = null
        pendingOnFinish = null
        pendingAdCallback = null
    }

    /**
     * Reset current loading state.
     *
     * Cached ads are intentionally not cleared.
     */
    private fun resetCurrentState() {
        removeTimeouts()

        highFloorAd = null
        normalAd = null

        highAdLoaded = false
        normalAdLoaded = false

        highAdFailed = false
        normalAdFailed = false

        isLoading = false
        isWaitingForHighFloor = false
        decisionCompleted = false
    }

    /**
     * Clear all cached ads manually.
     */
    fun clearAllCachedAds() {
        cachedHighFloorAd = null
        cachedNormalAd = null

        clearPendingDeferred()

        Log.d(
            TAG,
            "All cached ads cleared"
        )
    }

    fun isCachedAdAvailable(): Boolean {
        return cachedHighFloorAd != null ||
                cachedNormalAd != null
    }

    fun isAdShowing(): Boolean {
        return isShowing
    }

    fun isAdLoading(): Boolean {
        return isLoading
    }
}