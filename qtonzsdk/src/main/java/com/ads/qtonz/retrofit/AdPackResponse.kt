package com.ads.qtonz.retrofit

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

// ---------- GET /v1/sdk/adpack ----------

data class AdPackResponse(
    @SerializedName("cross_promotion") val crossPromotion: CrossPromotion? = null
)

data class CrossPromotion(
    @SerializedName("enabled") val enabled: Boolean = false,
    @SerializedName("version") val version: Long = 0,
    @SerializedName("ttl_sec") val ttlSec: Long = 300,
    @SerializedName("generated_at") val generatedAt: String = "",
    @SerializedName("country") val country: String? = null,
    @SerializedName("apps") val apps: List<AdPackApp> = emptyList()
)

data class AdPackApp(
    @SerializedName("app_id") val appId: String = "",
    @SerializedName("app_name") val appName: String = "",
    @SerializedName("package_name") val packageName: String = "",
    @SerializedName("app_icon") val appIcon: String = "",
    @SerializedName("play_store_url") val playStoreUrl: String = "",
    @SerializedName("enabled") val enabled: Boolean = false,
    @SerializedName("priority") val priority: Int = 0,
    @SerializedName("weight") val weight: Int = 0,
    @SerializedName("placements") val placements: AdPlacements = AdPlacements()
)

data class AdPlacements(
    @SerializedName("banner") val banner: AdPlacement = AdPlacement(),
    @SerializedName("native") val nativeAd: AdPlacement = AdPlacement(),
    @SerializedName("interstitial") val interstitial: AdPlacement = AdPlacement(),
    @SerializedName("app_open") val appOpen: AdPlacement = AdPlacement(),
    @SerializedName("rewarded") val rewarded: AdPlacement = AdPlacement()
)

data class AdPlacement(
    @SerializedName("enabled") val enabled: Boolean = false,
    @SerializedName("items") val items: List<AdItem> = emptyList()
)

/** Unused String values are "" */
data class AdItem(
    @SerializedName("id") val id: String = "",
    @SerializedName("icon") val icon: String = "",
    @SerializedName("title") val title: String = "",
    @SerializedName("description") val description: String = "",
    @SerializedName("cta") val cta: String = "",
    @SerializedName("cta_color") val ctaColor: String = "",
    @SerializedName("cta_text_color") val ctaTextColor: String = "",
    @SerializedName("banner_url") val bannerUrl: String = "",
    @SerializedName("image_url") val imageUrl: String = "",
    @SerializedName("image_medium_url") val imageMediumUrl: String = "",
    @SerializedName("image_full_url") val imageFullUrl: String = "",
    @SerializedName("video_url") val videoUrl: String = "",
    /** banner: 320x50 / 320x100 / 300x250 / 728x90, full screen: portrait / landscape, native: "" */
    @SerializedName("size") val size: String = "",
    @SerializedName("rating") val rating: Double? = null,
    @SerializedName("enabled") val enabled: Boolean = false,
    @SerializedName("priority") val priority: Int = 0,
    @SerializedName("weight") val weight: Int = 0,
    /** Max impressions per user per day, 0 = no limit */
    @SerializedName("freq_cap_per_user") val freqCapPerUser: Int = 0,
    @SerializedName("tracking") val tracking: AdTracking = AdTracking()
)

data class AdTracking(
    /** Send this to /events and /clicks */
    @SerializedName("token") val token: String = "",
    /** Open in a browser if the /clicks call fails */
    @SerializedName("click_url") val clickUrl: String = ""
)

// ---------- POST /v1/sdk/events ----------

data class EventsRequest(
    @SerializedName("events") val events: List<SdkEvent>
)

/** Create once when the ad is visible. On retry send the SAME object, so event_id stays the same. */
data class SdkEvent(
    @SerializedName("token") val token: String,
    @SerializedName("device_id") val deviceId: String? = null,
    @SerializedName("event_id") val eventId: String = UUID.randomUUID().toString(),
    @SerializedName("type") val type: String = "impression",
    @SerializedName("ts") val ts: String = utcNow()
)

data class EventsResult(
    @SerializedName("accepted") val accepted: Int = 0,
    @SerializedName("duplicates") val duplicates: Int = 0,
    /** Drop these, do not retry */
    @SerializedName("rejected") val rejected: List<RejectedEvent> = emptyList()
)

data class RejectedEvent(
    @SerializedName("index") val index: Int = 0,
    @SerializedName("event_id") val eventId: String = "",
    /** invalid_token / wrong_app / too_old */
    @SerializedName("reason") val reason: String = ""
)

// ---------- POST /v1/sdk/clicks ----------

data class ClickRequest(
    @SerializedName("token") val token: String,
    @SerializedName("device_id") val deviceId: String? = null
)

data class ClickResult(
    @SerializedName("click_id") val clickId: String = "",
    @SerializedName("store_url") val storeUrl: String = "",
    @SerializedName("market_url") val marketUrl: String = ""
)

// ---------- POST /v1/sdk/install ----------

data class InstallRequest(
    @SerializedName("install_referrer") val installReferrer: String? = null,
    @SerializedName("click_id") val clickId: String? = null,
    @SerializedName("device_id") val deviceId: String? = null
)

data class InstallResult(
    @SerializedName("attributed") val attributed: Boolean = false,
    @SerializedName("duplicate") val duplicate: Boolean = false,
    @SerializedName("click_id") val clickId: String? = null,
    /** Only when attributed = false: no_click_id / unknown_click / wrong_app */
    @SerializedName("reason") val reason: String? = null
)

// ---------- Error body ----------

/** The server sends message as a String or as an array of Strings */
internal data class ErrorBody(
    @SerializedName("statusCode") val statusCode: Int = 0,
    @SerializedName("message") val message: JsonElement? = null,
    @SerializedName("error") val error: String? = null
)

private fun utcNow(): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date())
