package com.ads.qtonz.crossplatform

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.bumptech.glide.Glide

object CrossPromotionBannerView {

    private const val TAG = "CrossPromotionBanner"

    fun show(
        activity: Activity,
        container: ViewGroup
    ) {

        if (activity.isFinishing || activity.isDestroyed) return

        try {

//            val ads = CrossPromotionManager.getNativeAds(activity, "banner")
//
//            if (ads.isEmpty()) {
//                Log.d(TAG, "No Banner Cross Promotion Available")
//                hide(container)
//                return
//            }
//
//            val ad = ads.first()

            val ad = CrossPromoRotator.next(activity, "banner")

            if (ad == null) {
                Log.d(TAG, "No Banner Cross Promotion Available")
                container.visibility = View.GONE
                return
            }
            val openStore = View.OnClickListener {
                try {
                    CrossPromoTracker.openPlayStore(
                        context = activity,
                        item = ad,
                        placement = "banner"
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Play Store open failed", e)
                }
            }

            // bannerUrl hai to sirf banner image, nahi to pehle wala layout
            val bannerView = if (ad.bannerUrl.isNotBlank()) {
                createImageBanner(activity, ad.bannerUrl)
            } else {
                createNormalBanner(activity, ad)
            }

            bannerView.setOnClickListener(openStore)
            container.removeAllViews()
            container.addView(bannerView)
            container.visibility = View.VISIBLE
            CrossPromotionManager.onAdShown(ad)

            Log.d(TAG, "Banner Cross Promotion Loaded: ${ad.id}")

        } catch (e: Exception) {
            Log.e(TAG, "Banner Cross Promotion Error", e)
            hide(container)
        }
    }

    // ---------- 1) Sirf Banner Image (Full Width) ----------
    private fun createImageBanner(activity: Activity, bannerUrl: String): View {

        val imageView = ImageView(activity).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            scaleType = ImageView.ScaleType.FIT_XY
        }

        Glide.with(activity)
            .load(bannerUrl)
            .into(imageView)

        return imageView
    }

    // ---------- 2) Normal Banner (Icon + Title + Description + Button) ----------
    private fun createNormalBanner(activity: Activity, ad: CrossPromotionItem): View {

        val context = activity
        val rootLayout = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(
                dp(context, 10), dp(context, 8),
                dp(context, 10), dp(context, 8)
            )
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(context, 10).toFloat()
            }
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val imageView = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = LinearLayout.LayoutParams(
                dp(context, 60),
                dp(context, 60)
            )
        }

        if (ad.icon.isNotBlank()) {
            Glide.with(activity)
                .load(ad.icon)
                .into(imageView)
        } else {
            imageView.visibility = View.GONE
        }

        val textLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                marginStart = dp(context, 10)
            }
        }

        val titleView = TextView(context).apply {
            text = ad.title
            setTextColor(Color.BLACK)
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            maxLines = 1
        }

        val descriptionView = TextView(context).apply {
            text = ad.description
            setTextColor(Color.DKGRAY)
            textSize = 12f
            maxLines = 2
        }

        textLayout.addView(titleView)
        textLayout.addView(descriptionView)

        val button = Button(context).apply {
            text = ad.cta.ifBlank { "Install" }
            textSize = 11f
            isAllCaps = false
            setTextColor(safeColor(ad.ctaTextColor, Color.WHITE))
            background = GradientDrawable().apply {
                setColor(safeColor(ad.ctaColor, Color.BLUE))
                cornerRadius = dp(context, 8).toFloat()
            }
            setPadding(
                dp(context, 8), dp(context, 2),
                dp(context, 8), dp(context, 2)
            )
            // Button par click bhi root jaisa hi kaam kare
            setOnClickListener { rootLayout.performClick() }
        }

        val buttonParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            dp(context, 42)
        ).apply {
            marginStart = dp(context, 8)
        }

        rootLayout.addView(imageView)
        rootLayout.addView(textLayout)
        rootLayout.addView(button, buttonParams)

        return rootLayout
    }

    private fun safeColor(value: String, fallback: Int): Int {
        return try {
            Color.parseColor(value)
        } catch (_: Exception) {
            fallback
        }
    }

    private fun dp(activity: Activity, value: Int): Int {
        return (value * activity.resources.displayMetrics.density).toInt()
    }

    private fun hide(container: ViewGroup) {
        container.removeAllViews()
        container.visibility = View.GONE
    }
}