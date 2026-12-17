package com.ads.qtonz.remote_run_time

import android.content.Context
import com.ads.qtonz.remote_run_time.AdRemoteConfig

import com.ads.qtonz.remote_run_time.AdUnitConfig
import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.remoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings


import com.google.gson.Gson


import kotlin.collections.set
import kotlin.math.max
import kotlin.math.min

object RemoteConfigUtils {
    var completed = false
    private const val ON_SHOW_NAVIGATION_BUTTON = "on_show_navigation_button"
    private const val ON_SHOW_DIALOG_CONSENT = "on_show_dialog_consent"
    private const val DELAY_SHOW_LANGUAGE_DONE_BUTTON = "delay_button_done_language"
    private const val TIME_DELAY_SHOW_LANGUAGE_DONE_BUTTON = "time_delay_show_language_done_button"

    private const val ON_ENABLE_UNINSTALL_WIDGET = "on_enable_uninstall_widget"

    private const val AD_REMOTE_CONFIG_FILE_DEBUG = "ad_config_debug.json"
    private const val AD_REMOTE_CONFIG_FILE_RELEASE = "ad_config.json"
    private const val AD_REMOTE_CONFIG = "ad_remote_config"
    private val mapConditionForAd: HashMap<String, Any> = hashMapOf(
        ON_SHOW_DIALOG_CONSENT to true,
        ON_SHOW_NAVIGATION_BUTTON to false,
        DELAY_SHOW_LANGUAGE_DONE_BUTTON to true,
        ON_ENABLE_UNINSTALL_WIDGET to false,
        TIME_DELAY_SHOW_LANGUAGE_DONE_BUTTON to 1000,
    )


    interface Listener {
        fun loadSuccess()
    }

    lateinit var listener: Listener
    lateinit var remoteConfig: FirebaseRemoteConfig
    private val gson = Gson()
    var isDebug = false

    private val adUnitConfigAdapter =
        gson.getAdapter(AdUnitConfig::class.java)

    fun init(context: Context, mListener: Listener, isDebuga: Boolean = false) {
        listener = mListener
        this.isDebug=isDebuga
        remoteConfig = getFirebaseRemoteConfig(context)
    }

    private fun getDefaultsFromAdConfig(context: Context): Map<String, Any> {
        val defaults = mutableMapOf<String, Any>()
        try {
            if (!AdRemoteConfig.isInitialized()) {
                AdRemoteConfig.initializeFromAssets(context, isDebug)
            }
            val adConfig = AdRemoteConfig.getInstance()
            adConfig.ads.forEach { (key, adUnitConfig) ->
                val jsonString = adUnitConfigAdapter.toJson(adUnitConfig)
                defaults[key] = jsonString
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return defaults
    }


    private fun getFirebaseRemoteConfig(context: Context): FirebaseRemoteConfig {
        remoteConfig = Firebase.remoteConfig

        val configSettings = remoteConfigSettings {
            minimumFetchIntervalInSeconds = if (isDebug) {
                0
            } else {
                60 * 60
            }
        }
        val defaults = getDefaultsFromAdConfig(context).toMutableMap()
        remoteConfig.apply {
            setConfigSettingsAsync(configSettings)
            mapConditionForAd.forEach { (key, value) ->
                defaults[key] = value
            }
            setDefaultsAsync(defaults)
            fetchAndActivate().addOnCompleteListener {
                listener.loadSuccess()
                completed = true

            }
        }
        return remoteConfig
    }


    private fun getBoolean(key: String, defaultValue: Boolean = false): Boolean {
        return try {
            if (!completed) defaultValue
            else remoteConfig.getBoolean(key)
        } catch (ex: Exception) {
            ex.printStackTrace()
            defaultValue
        }
    }


    private fun getLong(key: String, defaultValue: Long = 0): Long {
        return try {
            if (!completed) defaultValue
            else remoteConfig.getLong(key)
        } catch (ex: Exception) {
            ex.printStackTrace()
            defaultValue
        }
    }

    fun getAdRemoteConfig(defaultValue: String): String {

        if (!RemoteConfigUtils.completed) {
            return defaultValue
        } else {
            val configValue = RemoteConfigUtils.remoteConfig.getString(AD_REMOTE_CONFIG)
            return configValue.ifBlank { defaultValue }
        }
    }
//    private fun loadDefaultAdRemoteConfig(): String {
//        val fileName = if (RemoteConfigUtils.isDebug) {
//            AD_REMOTE_CONFIG_FILE_DEBUG
//        } else {
//            AD_REMOTE_CONFIG_FILE_RELEASE
//        }
//        return try {
//            GlobalApp.instance.assets.open(fileName).bufferedReader().use { reader ->
//                reader.readText()
//            }
//        } catch (ex: Exception) {
//            "{}"
//        }
//    }



}