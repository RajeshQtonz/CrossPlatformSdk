package com.ads.qtonz.remote_run_time
import androidx.annotation.Keep
@Keep
data class AdUnitConfig(
    val id: String,
    val isEnable: Boolean,
    val enableUaCheck: Boolean = false,
    val reloadIntervalSeconds: Int? = null,
    val colorCTA: String = "default",
    val heightCTA: Int = 40,
    val borderHeight: Int = 1,
    val mediaHeight: Int = 180,
    val backgroundColor: String = "default",
    val borderColor: String = "default",
    val textColor: String = "default",
    val positionCTA: String = "BOTTOM",
    val components: List<String> = listOf("icon_headline", "body", "media", "cta")
)