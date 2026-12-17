
package com.ads.qtonz.crossplatform

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.widget.AppCompatButton
import com.bumptech.glide.Glide
import com.ads.qtonz.R
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAdView

object CrossPromotionNativeView {

    private const val TAG = "CrossPromotionNative"


    fun show(
        activity: Activity,
        layout: Int,
        container: ViewGroup?
    ) {

        if (container == null ||
            activity.isFinishing ||
            activity.isDestroyed
        ) {
            return
        }

        try {

            // Get Native Cross Promotion Ads from JSON
//            val ads = CrossPromotionManager.getNativeAds(activity,"native")
//
//            if (ads.isEmpty()) {
//                container.removeAllViews()
//                container.visibility = View.GONE
//                return
//            }
//            val ad = ads.first()

            val ad = CrossPromoRotator.next(activity, "native")

            if (ad == null) {
                Log.d(TAG, "No Cross Promotion Ads Available")
                container.removeAllViews()
                container.visibility = View.GONE
                return
            }

            // Get first priority ad


            // Inflate your existing Native XML layout
            val nativeView = LayoutInflater.from(activity)
                .inflate(layout, container, false) as NativeAdView

            // Find existing views
            val headline = nativeView.findViewById<TextView>(
                R.id.ad_headline
            )

            val body = nativeView.findViewById<TextView>(
                R.id.ad_body
            )

            val button = nativeView.findViewById<AppCompatButton>(
                R.id.ad_call_to_action
            )

            val icon = nativeView.findViewById<ImageView>(
                R.id.ad_app_icon
            )

            val advertiser = nativeView.findViewById<TextView>(
                R.id.ad_advertiser
            )

            val mediaView = nativeView.findViewById<MediaView>(
                R.id.ad_media
            )

            // Set title and description
            headline.text = ad.title
            body.text = ad.description
            button.text = ad.cta

            // Hide AdMob advertiser
            advertiser?.visibility = View.GONE

            // Set CTA background and text color
            try {

                button.backgroundTintList =
                    android.content.res.ColorStateList.valueOf(
                        Color.parseColor(ad.ctaColor)
                    )

                button.setTextColor(
                    Color.parseColor(ad.ctaTextColor)
                )

            } catch (e: Exception) {

                button.backgroundTintList =
                    android.content.res.ColorStateList.valueOf(
                        Color.parseColor("#2563EB")
                    )

                button.setTextColor(Color.WHITE)
            }

            // Replace MediaView with ImageView at runtime
            var crossImageView: ImageView? = null

            if (mediaView != null) {

                val parent = mediaView.parent as? ViewGroup

                if (parent != null) {

                    val index = parent.indexOfChild(mediaView)
                    val params = mediaView.layoutParams

                    // Detect width and height
                    val width = params.width
                    val height = params.height

                    val imageType: String
                    val imageUrl: String

                    when {
                        width == ViewGroup.LayoutParams.MATCH_PARENT &&
                                height == ViewGroup.LayoutParams.MATCH_PARENT -> {
                            imageType = "FULL"
                            imageUrl = ad.imageFullUrl
                        }

                        width == ViewGroup.LayoutParams.MATCH_PARENT -> {
                            imageType = "NORMAL"
                            imageUrl = ad.imageUrl
                        }

                        else -> {
                            imageType = "MEDIUM"
                            imageUrl = ad.imageMediumUrl
                        }
                    }

                    Log.d("CrossPromotion", "MediaView Width: $width")
                    Log.d("CrossPromotion", "MediaView Height: $height")
                    Log.d("CrossPromotion", "Selected Image Type: $imageType")
                    Log.d("CrossPromotion", "Selected Image URL: $imageUrl")

                    mediaView.visibility = View.GONE

                    val imageView = ImageView(activity).apply {
                        id = View.generateViewId()
                        layoutParams = params
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        visibility = View.VISIBLE
                    }

                    parent.removeView(mediaView)
                    parent.addView(imageView, index)

                    crossImageView = imageView

                    Glide.with(activity)
                        .load(imageUrl)
                        .into(imageView)
                }
            }

            if (ad.icon.isNotBlank()) {

                Glide.with(activity)
                    .load(ad.icon)
                    .into(icon)

            } else {

                icon.visibility = View.GONE
            }

            // Open Play Store
            val openStore = View.OnClickListener {

                try {
                    CrossPromoTracker.openPlayStore(
                        context = activity,
                        item = ad,
                        placement = "interstitial"
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Play Store open failed", e)
                }
            }

            // Set click listeners
            button.setOnClickListener(openStore)

            crossImageView?.setOnClickListener(openStore)

            icon.setOnClickListener(openStore)

            headline.setOnClickListener(openStore)

            body.setOnClickListener(openStore)

            // Show Native Ad
            container.removeAllViews()

            container.addView(nativeView)

            container.visibility = View.VISIBLE

            Log.d(
                "CrossPromotion",
                "Native Cross Promotion Loaded: ${ad.id}"
            )

        } catch (e: Exception) {

            Log.e(
                "CrossPromotion",
                "Native Cross Promotion Error",
                e
            )

            container.visibility = View.GONE
        }
    }


}
