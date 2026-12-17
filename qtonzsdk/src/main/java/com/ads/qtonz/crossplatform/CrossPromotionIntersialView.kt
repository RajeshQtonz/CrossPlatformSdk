package com.ads.qtonz.crossplatform

import android.app.Activity
import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.appcompat.widget.AppCompatButton
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.ads.qtonz.R
import com.bumptech.glide.Glide

object CrossPromotionIntersialView {

    private const val TAG = "CrossPromotionIntersialView"

    private val handler = Handler(Looper.getMainLooper())

    fun show(
        activity: Activity,
        onClosed: () -> Unit
    ) {

        if (activity.isFinishing || activity.isDestroyed) {
            onClosed()
            return
        }

        try {

            val ad = CrossPromoRotator.next(
                activity,
                "interstitial"
            )

            if (ad == null) {
                Log.d(TAG, "No Cross Promotion Ads Available")
                onClosed()
                return
            }

            val dialog = Dialog(
                activity,
                android.R.style.Theme_Black_NoTitleBar_Fullscreen
            )

            val customView = LayoutInflater.from(activity).inflate(
                R.layout.view_cross_promotion_native,
                null,
                false
            )

            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
            dialog.setContentView(customView)
            dialog.setCancelable(false)
            dialog.setCanceledOnTouchOutside(false)

            dialog.window?.apply {

                setBackgroundDrawable(
                    ColorDrawable(Color.WHITE)
                )

                setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT
                )

                addFlags(
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                )
            }

            // Find Views

            val headline = customView.findViewById<TextView>(
                R.id.ad_headline
            )

            val body = customView.findViewById<TextView>(
                R.id.ad_body
            )

            val button = customView.findViewById<AppCompatButton>(
                R.id.ad_call_to_action
            )

            val icon = customView.findViewById<ImageView>(
                R.id.ad_app_icon
            )

            val imageView = customView.findViewById<ImageView>(
                R.id.ad_image
            )

            val playerView = customView.findViewById<PlayerView>(
                R.id.ad_video
            )

            val mediaContainer = customView.findViewById<FrameLayout>(
                R.id.ad_media_container
            )

            val lltCounter = customView.findViewById<LinearLayout>(
                R.id.lltCounter
            )

            val txtCounter = customView.findViewById<TextView>(
                R.id.txtCounter
            )

            val imgClose = customView.findViewById<ImageView>(
                R.id.imgClose
            )

            val lltProgress = customView.findViewById<LinearLayout>(
                R.id.lltProgress
            )

            val rltMainView = customView.findViewById<RelativeLayout>(
                R.id.rltMainView
            )

            // Player Variables

            var exoPlayer: ExoPlayer? = null
            var isClosed = false
            var isVideoReady = false

            // Visibility Management

            fun showLoading() {

                if (isClosed) return

                rltMainView.visibility = View.VISIBLE

                // Player must remain visible for rendering
                playerView.visibility = View.VISIBLE

                // Keep image as background until video renders
                imageView.visibility = if (ad.imageUrl.isNotBlank()) {
                    View.VISIBLE
                } else {
                    View.GONE
                }

                lltProgress.visibility = View.VISIBLE

                Log.d(TAG, "LOADER VISIBLE")
            }

            fun showVideo() {

                if (isClosed) return

                isVideoReady = true

                lltProgress.visibility = View.GONE

                rltMainView.visibility = View.VISIBLE

                playerView.visibility = View.VISIBLE
                imageView.visibility = View.GONE

                Log.d(TAG, "VIDEO PLAYING - LOADER HIDDEN")
            }
            fun showFallbackImage() {

                if (isClosed) return

                lltProgress.visibility = View.GONE
                rltMainView.visibility = View.VISIBLE

                playerView.visibility = View.GONE
                imageView.visibility = View.VISIBLE

                if (
                    ad.imageUrl.isNotBlank() &&
                    !activity.isFinishing &&
                    !activity.isDestroyed
                ) {

                    Glide.with(activity)
                        .load(ad.imageUrl)
                        .centerInside()
                        .into(imageView)
                }

                Log.d(TAG, "FALLBACK IMAGE VISIBLE")
            }

            // Countdown

            var secondsRemaining = 3

            val countdownRunnable = object : Runnable {

                override fun run() {

                    if (isClosed) return

                    if (secondsRemaining > 0) {

                        lltCounter.visibility = View.VISIBLE
                        imgClose.visibility = View.GONE

                        txtCounter.text =
                            secondsRemaining.toString()

                        secondsRemaining--

                        handler.postDelayed(this, 1000)

                    } else {

                        lltCounter.visibility = View.GONE
                        imgClose.visibility = View.VISIBLE

                        Log.d(TAG, "Close Button Enabled")
                    }
                }
            }

            // Close Callback

            fun notifyClosed() {

                if (isClosed) return

                isClosed = true

                handler.removeCallbacks(countdownRunnable)

                try {

                    playerView.player = null

                    exoPlayer?.release()
                    exoPlayer = null

                    Log.d(TAG, "ExoPlayer Released")

                } catch (e: Exception) {

                    Log.e(TAG, "Player Release Error", e)
                }

                onClosed()
            }

            imgClose.setOnClickListener {

                if (imgClose.visibility == View.VISIBLE) {
                    dialog.dismiss()
                }
            }

            dialog.setOnDismissListener {
                notifyClosed()
            }

            // App Details

            headline.text = ad.title
            body.text = ad.description

            button.text = ad.cta.ifBlank {
                "Install Now"
            }

            // App Icon

            if (ad.icon.isNotBlank()) {

                Glide.with(activity)
                    .load(ad.icon)
                    .into(icon)

            } else {

                icon.visibility = View.GONE
            }

            // CTA Colors

            try {

                button.backgroundTintList =
                    ColorStateList.valueOf(
                        Color.parseColor(ad.ctaColor)
                    )

                button.setTextColor(
                    Color.parseColor(ad.ctaTextColor)
                )

            } catch (e: Exception) {

                button.backgroundTintList =
                    ColorStateList.valueOf(
                        Color.parseColor("#2563EB")
                    )

                button.setTextColor(Color.WHITE)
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

            button.setOnClickListener(openStore)
            imageView.setOnClickListener(openStore)
            playerView.setOnClickListener(openStore)
            mediaContainer.setOnClickListener(openStore)
            icon.setOnClickListener(openStore)
            headline.setOnClickListener(openStore)

            // Initial Visibility

            showLoading()

            // ExoPlayer Online Streaming

            if (ad.videoUrl.isNotBlank()) {

                Log.d(TAG, "ExoPlayer Streaming: ${ad.videoUrl}")

                playerView.useController = false
                playerView.keepScreenOn = true

                val player = ExoPlayer.Builder(activity)
                    .build()

                exoPlayer = player

                playerView.player = player

                player.volume = 0f
                player.repeatMode = Player.REPEAT_MODE_OFF

                player.addListener(object : Player.Listener {

                    override fun onPlaybackStateChanged(
                        playbackState: Int
                    ) {

                        if (isClosed) return

                        when (playbackState) {

                            Player.STATE_BUFFERING -> {

                                Log.d(TAG, "VIDEO BUFFERING")
                            }

                            Player.STATE_READY -> {

                                Log.d(TAG, "VIDEO READY")

                                // Start playback
                                player.playWhenReady = true
                            }

                            Player.STATE_ENDED -> {

                                Log.d(TAG, "VIDEO ENDED")
                            }

                            Player.STATE_IDLE -> {

                                Log.d(TAG, "VIDEO IDLE")
                            }
                        }
                    }

                    override fun onRenderedFirstFrame() {

                        Log.d(TAG, "FIRST FRAME RENDERED")

                        showVideo()
                    }

                    override fun onPlayerError(
                        error: PlaybackException
                    ) {

                        Log.e(
                            TAG,
                            "VIDEO ERROR: ${error.errorCodeName}",
                            error
                        )

                        showFallbackImage()
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {

                        Log.d(TAG, "IS PLAYING: $isPlaying")
                    }
                })

                try {

                    val mediaItem = MediaItem.fromUri(
                        ad.videoUrl
                    )

                    player.setMediaItem(mediaItem)

                    player.prepare()

                    player.playWhenReady = true

                    Log.d(TAG, "ONLINE VIDEO PREPARING")

                } catch (e: Exception) {

                    Log.e(TAG, "ExoPlayer Setup Error", e)

                    showFallbackImage()
                }

            } else {

                Log.d(TAG, "Video URL Not Available")

                showFallbackImage()
            }

            // Show Fullscreen Dialog

            dialog.show()

            dialog.window?.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
            )

            hideNavigationBar(dialog)

            // Start Countdown

            handler.post(countdownRunnable)

            Log.d(
                TAG,
                "Fullscreen Cross Promotion Loaded: ${ad.id}"
            )

        } catch (e: Exception) {

            Log.e(TAG, "Fullscreen Cross Promotion Error", e)

            onClosed()
        }
    }

    private fun hideNavigationBar(dialog: Dialog) {

        dialog.window?.decorView?.apply {

            systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            or View.SYSTEM_UI_FLAG_FULLSCREEN
                            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    )
        }
    }
}
