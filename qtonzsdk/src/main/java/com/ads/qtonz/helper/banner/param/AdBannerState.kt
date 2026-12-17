package com.ads.qtonz.helper.banner.param

import android.view.ViewGroup
import kotlin.jvm.internal.Intrinsics

sealed class AdBannerState {
    object Cancel : AdBannerState()
    object Fail : AdBannerState()
    data class Loaded(val adBanner: ViewGroup) : AdBannerState() {
        fun updateBanner(newAdBanner: ViewGroup): Loaded {
            return Loaded(newAdBanner)
        }
    }
    object Loading : AdBannerState()
    object None : AdBannerState()

}
