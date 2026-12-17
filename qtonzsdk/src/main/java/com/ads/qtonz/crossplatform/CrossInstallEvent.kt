package com.ads.qtonz.crossplatform

data class CrossInstallEvent(
    val clickId: String,
    val sourceApp: String,
    val targetApp: String,
    val adId: String,
    val placement: String,
    val clickTime: Long,
    val installTime: Long
)

fun interface CrossInstallCallback {
    fun onTargetAppInstalled(event: CrossInstallEvent)
}