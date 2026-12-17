package com.ads.qtonz.crossplatform

import android.app.Activity
import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import org.json.JSONObject

/**
 * SOURCE app ma chale che: ad click pachhi target app install thay to callback aape che.
 *
 * 1) App process chalu hoy -> PACKAGE_ADDED broadcast thi tarat callback
 * 2) Process kill thai gayi hoy -> user app ma pacho aave tyare (onResume) callback
 *
 * JARURI: target app nu package manifest na <queries> ma hovu joie (Android 11+).
 */
object CrossInstallDetector {

    private const val TAG = "CrossInstallDetector"
    private const val PREF = "cross_install_pending"
    private const val EXPIRY_MS = 7L * 24 * 60 * 60 * 1000

    private var initialized = false
    private var callback: CrossInstallCallback? = null

    /** Application.onCreate() ma main thread par call karo. */
    fun init(app: Application, callback: CrossInstallCallback) {
        this.callback = callback
        if (initialized) return
        initialized = true

        val filter = IntentFilter(Intent.ACTION_PACKAGE_ADDED).apply {
            addDataScheme("package")
        }
        app.registerReceiver(object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val pkg = intent.data?.schemeSpecificPart ?: return
                Log.d(TAG, "PACKAGE_ADDED: $pkg")
                checkPending(app)
            }
        }, filter)

        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: Activity) = checkPending(app)
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityStarted(activity: Activity) {}
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
    }

    /** Play Store kholta pehla click save karo. Ek target app mate chhello click rahe che. */
    fun savePendingClick(
        context: Context,
        clickId: String,
        targetApp: String,
        adId: String,
        placement: String
    ) {
        val json = JSONObject()
            .put("click_id", clickId)
            .put("ad_id", adId)
            .put("placement", placement)
            .put("click_time", System.currentTimeMillis())

        prefs(context).edit().putString(targetApp, json.toString()).apply()
        Log.d(TAG, "Pending click saved: $targetApp")
    }

    private fun checkPending(context: Context) {
        val cb = callback ?: return
        val prefs = prefs(context)

        for ((targetApp, value) in prefs.all) {
            try {
                val json = JSONObject(value as String)
                val clickTime = json.getLong("click_time")
                val installTime = firstInstallTime(context, targetApp)

                if (installTime == null) {
                    if (System.currentTimeMillis() - clickTime > EXPIRY_MS) {
                        prefs.edit().remove(targetApp).apply()
                    }
                    continue
                }

                // Pehla remove, jethi ek install no callback ek j vaar aave
                prefs.edit().remove(targetApp).apply()

                if (installTime < clickTime) {
                    Log.d(TAG, "$targetApp click pehla thi j installed hati")
                    continue
                }

                // Installed app ni ad have na dekhay
                CrossPromoRotator.refresh()

                Log.d(TAG, "Target app installed: $targetApp")
                cb.onTargetAppInstalled(
                    CrossInstallEvent(
                        clickId = json.optString("click_id"),
                        sourceApp = context.packageName,
                        targetApp = targetApp,
                        adId = json.optString("ad_id"),
                        placement = json.optString("placement"),
                        clickTime = clickTime,
                        installTime = installTime
                    )
                )
            } catch (e: Exception) {
                Log.e(TAG, "Pending install check failed: $targetApp", e)
            }
        }
    }

    /** null = installed nathi, athva <queries> ma package nathi. */
    private fun firstInstallTime(context: Context, packageName: String): Long? = try {
        context.packageManager.getPackageInfo(packageName, 0).firstInstallTime
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)
}