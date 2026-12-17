package com.ads.qtonz.retrofit

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.telephony.TelephonyManager
import android.util.Log
import com.google.gson.Gson
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


object HouseAds {

    private const val TAG = "HouseAds"
    private const val KEY_PACK = "pack"
    private const val KEY_FETCHED_AT = "fetched_at"
    private const val KEY_QUEUE = "queue"
    private const val KEY_CAP_DAY = "cap_day"
    private const val KEY_CAP_PREFIX = "cap_"
    private const val MAX_QUEUE = 500
    private const val RETRY_DELAY_MS = 5_000L
    private const val CLICK_TIMEOUT_MS = 4_000L

    private val gson = Gson()
    private val handler by lazy { Handler(Looper.getMainLooper()) }

    private lateinit var prefs: SharedPreferences

    @Volatile
    private var pack: CrossPromotion? = null
    private var fetchedAt = 0L
    private var blockedUntil = 0L
    private var loading = false
    private var sending = false
    private var clicking = false
    private val waiting = mutableListOf<(Boolean) -> Unit>()
    private val queue = mutableListOf<SdkEvent>()
    private val nextIndex = mutableMapOf<String, Int>()

    fun init(context: Context, packageName: String, appKey: String) {
        Log.e(TAG, "init : ")
        val app = context.applicationContext
        prefs = app.getSharedPreferences("house_ads", Context.MODE_PRIVATE)
        HouseAdsClient.init(packageName, appKey)

        pack = read(KEY_PACK, CrossPromotion::class.java)
        fetchedAt = prefs.getLong(KEY_FETCHED_AT, 0)
        queue.clear()
        read(KEY_QUEUE, EventsRequest::class.java)?.let { queue.addAll(it.events) }
        load(context,{})
    }
    fun getCountryCode(context: Context): String {

        val telephonyManager =
            context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager

        val networkCountry = telephonyManager.networkCountryIso
        val simCountry = telephonyManager.simCountryIso
        val localeCountry = Locale.getDefault().country

        return when {
            networkCountry.isNotBlank() -> networkCountry.uppercase()
            simCountry.isNotBlank() -> simCountry.uppercase()
            localeCountry.isNotBlank() -> localeCountry.uppercase()
            else -> "UNKNOWN"
        }
    }

    /** onReady(true) = ads are available. If the network fails, the last saved ads are used. */
    fun load(context: Context,onReady: (Boolean) -> Unit = {}) {
        sendQueue()
        if (isFresh() || System.currentTimeMillis() < blockedUntil) {
            onReady(hasAds())
            return
        }
        waiting.add(onReady)
        if (loading) return
        loading = true
        val country = getCountryCode(context)
        Log.e(TAG, "onCountry:-  ${country}: ")
        HouseAdsClient.getAdPack(callback = object : ApiCallback<AdPackResponse> {
            override fun onSuccess(data: AdPackResponse) {
                Log.e(TAG, "onSuccess ${data}: ")
                data.crossPromotion?.let { savePack(it) }
                finishLoad()
            }

            override fun onError(error: ApiError) {
                Log.e(TAG, "load failed ${error.code}: ${error.message}")
                blockedUntil = System.currentTimeMillis() +
                        (error.retryAfterSec?.times(1000) ?: RETRY_DELAY_MS)
                if (error.code == 403) clearPack() // app was made inactive in the Admin Panel
                finishLoad()
            }
        })
    }

    // ---------- Data for CrossPromotionManager ----------

    /** The loaded (or last saved) pack. null = nothing loaded yet. Refreshes in the background after ttl_sec. */
    fun currentPack(ctx: Context): CrossPromotion? {
        if (!::prefs.isInitialized) {
            Log.e(TAG, "Call HouseAds.init() first")
            return null
        }
        if (!isFresh()) handler.post { load(ctx,{}) }
        return pack
    }

    /** Finds the ad with this id in the current pack, for tracking. */
    fun findItem(id: String): AdItem? = pack?.apps?.asSequence()
        ?.flatMap { a ->
            with(a.placements) { sequenceOf(banner, nativeAd, interstitial, appOpen, rewarded) }
        }
        ?.flatMap { it.items.asSequence() }
        ?.firstOrNull { it.id == id }

    /** false = this ad reached its daily limit (freq_cap_per_user) */
    fun canShow(item: AdItem): Boolean {
        if (item.freqCapPerUser <= 0) return true
        resetCapsOnNewDay()
        return shownToday(item) < item.freqCapPerUser
    }

    // ---------- Tracking ----------

    /** Call once each time the ad becomes visible. Saved on disk and sent later if offline. */
    fun onAdShown(item: AdItem) {
        if (item.freqCapPerUser > 0) {
            resetCapsOnNewDay()
            prefs.edit().putInt(KEY_CAP_PREFIX + item.id, shownToday(item) + 1).apply()
        }
        queue.add(SdkEvent(token = item.tracking.token))
        while (queue.size > MAX_QUEUE) queue.removeAt(0)
        saveQueue()
        sendQueue()
    }

    /** Records the click and opens the Play Store. */
    fun onAdClicked(context: Context, item: AdItem) {
        if (clicking) return // ignore double taps
        val app = context.applicationContext // never hold the Activity during the request
        clicking = true

        var timeout: Runnable? = null
        val call = HouseAdsClient.sendClick(item.tracking.token, callback = object : ApiCallback<ClickResult> {
            override fun onSuccess(data: ClickResult) {
                Log.e(TAG, "AdClicked onSuccess ${data}")
                finish()
                if (!open(app, data.marketUrl)) open(app, data.storeUrl)
            }

            override fun onError(error: ApiError) {
                Log.e(TAG, "AdClicked onError ${error.code}: ${error.message}")
                finish()
                open(app, item.tracking.clickUrl)
            }

            private fun finish() {
                clicking = false
                timeout?.let { handler.removeCallbacks(it) }
            }
        })

        // Slow network: do not keep the user waiting
        if (clicking) {
            timeout = Runnable {
                if (clicking) {
                    clicking = false
                    call.cancel()
                    open(app, item.tracking.clickUrl)
                }
            }.also { handler.postDelayed(it, CLICK_TIMEOUT_MS) }
        }
    }

    // ---------- Internal ----------

    private fun isFresh(): Boolean {
        val p = pack ?: return false
        return System.currentTimeMillis() - fetchedAt in 0 until p.ttlSec * 1000
    }

    private fun hasAds(): Boolean = pack?.let { p ->
        p.enabled && p.apps.any { a ->
            a.enabled && with(a.placements) {
                listOf(banner, nativeAd, interstitial, appOpen, rewarded)
                    .any { it.enabled && it.items.isNotEmpty() }
            }
        }
    } ?: false

    private fun finishLoad() {
        loading = false
        val listeners = waiting.toList()
        waiting.clear()
        val ready = hasAds()
        listeners.forEach { it(ready) }
    }

    private fun savePack(newPack: CrossPromotion) {
        pack = newPack
        fetchedAt = System.currentTimeMillis()
        prefs.edit()
            .putString(KEY_PACK, gson.toJson(newPack))
            .putLong(KEY_FETCHED_AT, fetchedAt)
            .apply()
    }

    private fun clearPack() {
        pack = null
        fetchedAt = 0
        prefs.edit().remove(KEY_PACK).remove(KEY_FETCHED_AT).apply()
    }



    private fun oriented(items: List<AdItem>, portrait: Boolean): List<AdItem> {
        val wanted = if (portrait) "portrait" else "landscape"
        return items.filter { it.size == wanted }.ifEmpty { items }
    }

    /** Shows the ads one after another, in server order. */
    private fun next(key: String, items: List<AdItem>): AdItem? {
        if (items.isEmpty()) return null
        val index = (nextIndex[key] ?: 0) % items.size
        nextIndex[key] = index + 1
        return items[index]
    }

    private fun shownToday(item: AdItem): Int = prefs.getInt(KEY_CAP_PREFIX + item.id, 0)

    private fun resetCapsOnNewDay() {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (prefs.getString(KEY_CAP_DAY, null) == today) return
        val edit = prefs.edit()
        prefs.all.keys.filter { it.startsWith(KEY_CAP_PREFIX) }.forEach { edit.remove(it) }
        edit.putString(KEY_CAP_DAY, today).apply()
    }

    private fun sendQueue() {
        if (sending || queue.isEmpty()) return
        sending = true
        val batch = queue.take(HouseAdsClient.MAX_EVENTS_PER_BATCH)

        HouseAdsClient.sendImpressions(batch, object : ApiCallback<EventsResult> {
            override fun onSuccess(data: EventsResult) {
                Log.e(TAG, "impressions onSuccess ${data}")
                removeBatch()
                sendQueue()
            }

            override fun onError(error: ApiError) {
                Log.e(TAG, "impressions failed ${error.code}: ${error.message}")
                // 400 = this batch can never succeed. Everything else stays saved for the next try.
                if (error.code == 400) removeBatch() else sending = false
            }

            private fun removeBatch() {
                val sent = batch.map { it.eventId }.toSet()
                queue.removeAll { it.eventId in sent }
                saveQueue()
                sending = false
            }
        })
    }

    private fun saveQueue() {
        prefs.edit().putString(KEY_QUEUE, gson.toJson(EventsRequest(queue))).apply()
    }

    private fun <T> read(key: String, type: Class<T>): T? = try {
        gson.fromJson(prefs.getString(key, null), type)
    } catch (e: Exception) {
        null
    }

    fun open(app: Context, url: String): Boolean {
        if (url.isEmpty()) return false
        return try {
            app.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        } catch (e: ActivityNotFoundException) {
            false
        }
    }
}