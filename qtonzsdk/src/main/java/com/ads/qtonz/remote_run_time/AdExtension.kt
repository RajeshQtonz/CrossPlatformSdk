package com.ads.qtonz.remote_run_time


import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.DisplayMetrics
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.updateLayoutParams
import com.ads.qtonz.R
import com.ads.qtonz.admob.Admob
import com.facebook.shimmer.ShimmerFrameLayout
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import com.google.gson.Gson


fun populateNativeAdView(
    activity: Activity,

    adView: NativeAdView,

    config: AdUnitConfig

) {

    adView.findViewById<View>(R.id.ad_call_to_action)?.let { ctaButton ->
        ctaButton.updateLayoutParams {
            val rawHeightDp = config?.heightCTA ?: 40
            val clampedHeightDp = rawHeightDp.coerceIn(36, 52)
            height = clampedHeightDp.dpToPx(activity).toInt()

        }
        applyCtaColor(ctaButton, config?.colorCTA ?: "default")
    }




    // Dynamic component reordering and visibility control
    if (config != null) {
        val validKeys = setOf("icon_headline", "body", "media", "cta")
        var enabledComponents = config.components
        if (enabledComponents.isEmpty() || enabledComponents.none { it in validKeys }) {
            enabledComponents = listOf("icon_headline", "body", "media", "cta")
        }
        Log.e("HHH", "config:  " + enabledComponents)
        var blockMap = mutableMapOf<String, View>()


        Log.e("HHH", "blockMap:  " + Gson().toJson(blockMap))
        adView.findViewById<View>(R.id.block_icon_headline)?.let { blockMap["icon_headline"] = it }
        adView.findViewById<View>(R.id.ad_body)?.let { blockMap["body"] = it }
        adView.findViewById<View>(R.id.ad_media)?.let { blockMap["media"] = it }
        adView.findViewById<View>(R.id.ad_call_to_action)?.let { blockMap["cta"] = it }



// Apply headline text color
        adView.findViewById<android.widget.TextView>(R.id.ad_headline)?.let { headline ->

            val headlineColor = try {
                Color.parseColor(config.textColor ?: "#FFFFFF")
            } catch (_: IllegalArgumentException) {
                Color.WHITE
            }

            headline.setTextColor(headlineColor)

            Log.d("NativeAdStyle", "Headline textColor = ${config.textColor}")
        }

// Apply MediaView runtime height
        val mediaView = adView.findViewById<MediaView>(R.id.ad_media)

        if (mediaView != null) {

            val heightDp = (config.mediaHeight ?: 180).coerceIn(100, 300)
            val heightPx = heightDp.dpToPx(activity).toInt()

            mediaView.updateLayoutParams {
                height = heightPx
            }

            Log.d(
                "NativeAdStyle",
                "MediaView height = ${heightDp}dp | ${heightPx}px"
            )

        } else {
            Log.e("NativeAdStyle", "MediaView not found!")
        }

// Apply 50% transparency to ad_body
        adView.findViewById<android.widget.TextView>(R.id.ad_body)?.let { body ->

            val bodyColor = try {
                Color.parseColor(config.textColor ?: "#FFFFFF")
            } catch (_: IllegalArgumentException) {
                Color.WHITE
            }

            val transparentColor = Color.argb(
                128,
                Color.red(bodyColor),
                Color.green(bodyColor),
                Color.blue(bodyColor)
            )

            body.setTextColor(transparentColor)

            Log.d(
                "NativeAdStyle",
                "Body textColor = ${config.textColor} | Alpha = 128 (50%)"
            )
        }

        val adContainer = adView.findViewById<View>(R.id.ad_container) as? LinearLayout

        adContainer?.let { container ->

            val density = activity.resources.displayMetrics.density

            val backgroundColor = try {
                Color.parseColor(config.backgroundColor ?: "#FFFFFF")
            } catch (_: IllegalArgumentException) {
                Color.WHITE
            }

            val borderColor = try { Color.parseColor(config.borderColor ?: "#000000")
            } catch (_: IllegalArgumentException) {
                Color.BLACK
            }

            val borderWidth = ((config.borderHeight ?: 1) * density).toInt()

            container.background = GradientDrawable().apply {
                setColor(backgroundColor)
                cornerRadius = 12f * density

                if (borderWidth > 0) {
                    setStroke(borderWidth, borderColor)
                }
            }

            // Optional: maintain space inside the border
            container.clipToOutline = true
        }

        if (adContainer != null) {



            Log.e("HHH", "if: adContainer " )
            // Option 2: Dynamic reordering in LinearLayout container
            blockMap.values.forEach { view ->
                (view.parent as? ViewGroup)?.removeView(view)
                view.visibility = View.GONE
            }
            enabledComponents.forEach { componentName ->
                blockMap[componentName]?.let { view ->
                    adContainer.addView(view)
                    view.visibility = View.VISIBLE
                }
            }
        } else {
            Log.e("HHH", "else: adContainer " )
            // Option 1 fallback: Toggle visibility on existing flat structures
            val showIconHeadline = enabledComponents.contains("icon_headline")
            val blockIconHeadline = adView.findViewById<View>(R.id.block_icon_headline)
            if (blockIconHeadline != null) {
                blockIconHeadline.visibility = if (showIconHeadline) View.VISIBLE else View.GONE
            } else {
                adView.findViewById<View>(R.id.ad_app_icon)?.visibility =
                    if (showIconHeadline) View.VISIBLE else View.GONE
                adView.findViewById<View>(R.id.ad_icon)?.visibility =
                    if (showIconHeadline) View.VISIBLE else View.GONE
                adView.findViewById<View>(R.id.ad_headline)?.visibility =
                    if (showIconHeadline) View.VISIBLE else View.GONE
                adView.findViewById<View>(R.id.ad_advertiser)?.visibility =
                    if (showIconHeadline) View.VISIBLE else View.GONE
            }
            adView.findViewById<View>(R.id.ad_body)?.visibility =
                if (enabledComponents.contains("body")) View.VISIBLE else View.GONE
            adView.findViewById<View>(R.id.ad_media)?.visibility =
                if (enabledComponents.contains("media")) View.VISIBLE else View.GONE
            adView.findViewById<View>(R.id.ad_call_to_action)?.visibility =
                if (enabledComponents.contains("cta")) View.VISIBLE else View.GONE
        }
    }
}

private fun applyCtaColor(ctaButton: View, colorCTA: String) {
    if (colorCTA == "default" || colorCTA.isBlank()) return
    try {
        val color = Color.parseColor(colorCTA)
        ctaButton.background = GradientDrawable().apply {
            setColor(color)
            cornerRadius = 20.dpToPx(ctaButton.context).toFloat()
        }
    } catch (_: IllegalArgumentException) {
    }
}

fun Number.dpToPx(context: Context): Float {
    return this.toFloat() * (context.resources.displayMetrics.densityDpi.toFloat() / DisplayMetrics.DENSITY_DEFAULT)
}

