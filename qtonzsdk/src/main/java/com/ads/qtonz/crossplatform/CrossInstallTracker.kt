package com.ads.qtonz.crossplatform

import android.content.Context
import android.net.Uri
import android.util.Log
import com.android.installreferrer.api.InstallReferrerClient
import com.android.installreferrer.api.InstallReferrerStateListener
import com.google.gson.Gson
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object CrossInstallTracker {

    private const val TAG = "CrossInstallTracker"
    private const val PREF = "cross_install_attribution"
    private const val BACKEND_URL = "https://your-domain.com/api/cross-install"

    private val executor = Executors.newSingleThreadExecutor()

    fun initialize(context: Context) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)

        // Case 1: Referrer pehle thi read thay gayo che, pan internet vagar server par sync baki hato -> Retry
        if (prefs.getBoolean("referrer_processed", false)) {
            if (!prefs.getBoolean("backend_synced", false)) {
                Log.d(TAG, "Retrying pending backend attribution sync...")
                syncSavedAttributionToBackend(appContext)
            } else {
                Log.d(TAG, "Install referrer already processed & synced")
            }
            return
        }

        // Case 2: Pehli vaar Play Store mathi referrer read karvo
        fetchFromPlayStore(appContext)
    }

    private fun fetchFromPlayStore(context: Context) {
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val client = InstallReferrerClient.newBuilder(context).build()

        client.startConnection(object : InstallReferrerStateListener {

            override fun onInstallReferrerSetupFinished(responseCode: Int) {
                if (responseCode != InstallReferrerClient.InstallReferrerResponse.OK) {
                    Log.e(TAG, "Referrer response error: $responseCode")
                    try { client.endConnection() } catch (_: Exception) {}
                    return
                }

                try {
                    val response = client.installReferrer
                    val rawReferrer = response.installReferrer
                    Log.d(TAG, "response: ${Gson().toJson(response)}")
                    Log.d(TAG, "Raw Referrer: $rawReferrer")

                    val decodedReferrer = when {
                        rawReferrer.isNullOrBlank() -> ""
                        !rawReferrer.contains("=") && rawReferrer.contains("%3D", ignoreCase = true) ->
                            Uri.decode(rawReferrer)
                        else -> rawReferrer
                    }

                    val uri = Uri.parse("https://tracking.local/?$decodedReferrer")
                    val sourceApp = uri.getQueryParameter("source_app") ?: ""
                    val targetApp = uri.getQueryParameter("target_app") ?: ""
                    val adId = uri.getQueryParameter("ad_id") ?: ""
                    val placement = uri.getQueryParameter("placement") ?: ""
                    val medium = uri.getQueryParameter("utm_medium") ?: ""
                    val clickId = uri.getQueryParameter("cross_click_id") ?: ""

                    val attributionSource = when {
                        clickId.isNotBlank() -> "cross_promotion"
                        medium == "organic" -> "organic"
                        decodedReferrer.isNotBlank() -> "other_campaign"
                        else -> "unknown"
                    }

                    val shouldSyncBackend = attributionSource == "cross_promotion"

                    prefs.edit()
                        .putBoolean("referrer_processed", true)
                        .putBoolean("backend_synced", !shouldSyncBackend)
                        .putString("raw_referrer", rawReferrer ?: "")
                        .putString("attribution_source", attributionSource)
                        .putString("click_id", clickId)
                        .putString("source_app", sourceApp)
                        .putString("target_app", targetApp)
                        .putString("ad_id", adId)
                        .putString("placement", placement)
                        .putLong("click_time", response.referrerClickTimestampSeconds)
                        .putLong("install_time", response.installBeginTimestampSeconds)
                        .apply()

                    if (shouldSyncBackend) {
                        syncSavedAttributionToBackend(context)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Install referrer parsing failed", e)
                } finally {
                    try { client.endConnection() } catch (_: Exception) {}
                }
            }

            override fun onInstallReferrerServiceDisconnected() {
                Log.w(TAG, "Install referrer service disconnected")
            }
        })
    }

    private fun syncSavedAttributionToBackend(context: Context) {
        executor.execute {
            val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            if (prefs.getBoolean("backend_synced", false)) return@execute

            var conn: HttpURLConnection? = null
            try {
                val payload = JSONObject().apply {
                    put("attribution_source", prefs.getString("attribution_source", ""))
                    put("click_id", prefs.getString("click_id", ""))
                    put("source_app", prefs.getString("source_app", ""))
                    put("target_app", prefs.getString("target_app", ""))
                    put("installed_package", context.packageName)
                    put("ad_id", prefs.getString("ad_id", ""))
                    put("placement", prefs.getString("placement", ""))
                    put("click_time", prefs.getLong("click_time", 0L))
                    put("install_time", prefs.getLong("install_time", 0L))
                }

                val url = URL(BACKEND_URL)
                conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }

                OutputStreamWriter(conn.outputStream).use { writer ->
                    writer.write(payload.toString())
                    writer.flush()
                }

                val code = conn.responseCode
                if (code in 200..299) {
                    prefs.edit().putBoolean("backend_synced", true).apply()
                    Log.d(TAG, "Attribution synced to backend successfully ($code)")
                } else {
                    Log.e(TAG, "Backend sync failed with HTTP $code; will retry next launch")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Backend sync error (offline?); will retry next launch", e)
            } finally {
                conn?.disconnect()
            }
        }
    }

    fun getAttribution(context: Context): Map<String, Any?> {
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        return mapOf(
            "source" to prefs.getString("attribution_source", ""),
            "click_id" to prefs.getString("click_id", ""),
            "source_app" to prefs.getString("source_app", ""),
            "target_app" to prefs.getString("target_app", ""),
            "ad_id" to prefs.getString("ad_id", ""),
            "placement" to prefs.getString("placement", ""),
            "click_time" to prefs.getLong("click_time", 0L),
            "install_time" to prefs.getLong("install_time", 0L),
            "backend_synced" to prefs.getBoolean("backend_synced", false)
        )
    }
}