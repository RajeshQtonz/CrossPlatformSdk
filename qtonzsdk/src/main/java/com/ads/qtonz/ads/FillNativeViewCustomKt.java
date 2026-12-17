package com.ads.qtonz.ads;

import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;

import com.ads.qtonz.R;
import com.ads.qtonz.remote_run_time.AdExtensionKt;
import com.ads.qtonz.remote_run_time.AdUnitConfig;
import com.google.android.gms.ads.MediaContent;
import com.google.android.gms.ads.VideoController;
import com.google.android.gms.ads.nativead.MediaView;
import com.google.android.gms.ads.nativead.NativeAd;
import com.google.android.gms.ads.nativead.NativeAdView;

import org.jetbrains.annotations.NotNull;

public final class FillNativeViewCustomKt {
    public static final void adViewNative(Activity activity, NativeAd nativeAd, int i3, ViewGroup viewGroup, @NotNull AdUnitConfig config) {
        View viewInflate = activity.getLayoutInflater().inflate(i3, (ViewGroup) null);
        NativeAdView nativeAdView = (NativeAdView) viewInflate;
        AdExtensionKt.populateNativeAdView(activity,  nativeAdView, config);
        populateUnifiedNativeAdView(nativeAd, nativeAdView);

        addMyViewToContainer(viewGroup, nativeAdView);
    }

    private static final void addMyViewToContainer(ViewGroup viewGroup, View view) {
        if (viewGroup == null || view == null) {
            return;
        }
        Context context = viewGroup.getContext();
        if (context instanceof Activity) {
            Activity activity = (Activity) context;
            if (activity.isFinishing() || activity.isDestroyed()) {
                Log.d("NativeAdManager", "addMyViewToContainer context is finishing or destroyed");
                return;
            }
        }
        try {
            if (view.getParent() != null) {
                ViewParent parent = view.getParent();
                ((ViewGroup) parent).removeAllViews();
            }
            viewGroup.removeAllViews();
            viewGroup.addView(view);
        } catch (Exception unused) {
        }
    }

    private static final void populateUnifiedNativeAdView(NativeAd nativeAd, NativeAdView nativeAdView) {
        VideoController videoController;
        MediaView mediaView;
        try {
            nativeAdView.setMediaView((MediaView) nativeAdView.findViewById(R.id.ad_media));
            nativeAdView.setHeadlineView(nativeAdView.findViewById(R.id.ad_headline));
            nativeAdView.setBodyView(nativeAdView.findViewById(R.id.ad_body));
            nativeAdView.setCallToActionView(nativeAdView.findViewById(R.id.ad_call_to_action));
            nativeAdView.setIconView(nativeAdView.findViewById(R.id.ad_app_icon));
//            nativeAdView.setStarRatingView(nativeAdView.findViewById(R.id.ad_stars));
            View headlineView = nativeAdView.getHeadlineView();
            TextView textView = headlineView instanceof TextView ? (TextView) headlineView : null;
            if (textView != null) {
                textView.setText(nativeAd.getHeadline());
            }
            View headlineView2 = nativeAdView.getHeadlineView();
            TextViewUtils.autoScroll(headlineView2 instanceof TextView ? (TextView) headlineView2 : null);
            MediaContent mediaContent = nativeAd.getMediaContent();
            if (mediaContent != null && (mediaView = nativeAdView.getMediaView()) != null) {
                mediaView.setMediaContent(mediaContent);
            }
            String body = nativeAd.getBody();
            if (body == null || body.length() == 0) {
                View bodyView = nativeAdView.getBodyView();
                if (bodyView != null) {
                    bodyView.setVisibility(View.GONE);
                }
            } else {
                View bodyView2 = nativeAdView.getBodyView();
                if (bodyView2 != null) {
                    bodyView2.setVisibility(View.VISIBLE);
                }
                View bodyView3 = nativeAdView.getBodyView();
                TextView textView2 = bodyView3 instanceof TextView ? (TextView) bodyView3 : null;
                if (textView2 != null) {
                    textView2.setText(nativeAd.getBody());
                }
                View bodyView4 = nativeAdView.getBodyView();
                TextViewUtils.autoScroll(bodyView4 instanceof TextView ? (TextView) bodyView4 : null);
            }
            String callToAction = nativeAd.getCallToAction();
            if (callToAction == null || callToAction.length() == 0) {
                View callToActionView = nativeAdView.getCallToActionView();
                if (callToActionView != null) {
                    callToActionView.setVisibility(View.INVISIBLE);
                }
            } else {
                View callToActionView2 = nativeAdView.getCallToActionView();
                if (callToActionView2 != null) {
                    callToActionView2.setVisibility(View.VISIBLE);
                }
                View callToActionView3 = nativeAdView.getCallToActionView();
                TextView textView3 = callToActionView3 instanceof TextView ? (TextView) callToActionView3 : null;
                if (textView3 != null) {
                    textView3.setText(nativeAd.getCallToAction());
                }
            }
            if (nativeAd.getIcon() == null) {
                View iconView = nativeAdView.getIconView();
                if (iconView != null) {
                    iconView.setVisibility(View.GONE);
                }
            } else {
                NativeAd.Image icon = nativeAd.getIcon();
                Drawable drawable = icon != null ? icon.getDrawable() : null;
                if (drawable != null) {
                    View iconView2 = nativeAdView.getIconView();
                    ImageView imageView = iconView2 instanceof ImageView ? (ImageView) iconView2 : null;
                    if (imageView != null) {
                        imageView.setImageDrawable(drawable);
                        imageView.setVisibility(View.VISIBLE);
                    }
                } else {
                    View iconView3 = nativeAdView.getIconView();
                    if (iconView3 != null) {
                        iconView3.setVisibility(View.GONE);
                    }
                }
            }
            Double starRating = nativeAd.getStarRating();
            if (starRating == null || starRating.doubleValue() <= 0.0d) {
                View starRatingView = nativeAdView.getStarRatingView();
                if (starRatingView != null) {
                    starRatingView.setVisibility(View.GONE);
                }
            } else {
                View starRatingView2 = nativeAdView.getStarRatingView();
                if (starRatingView2 != null) {
                    starRatingView2.setVisibility(View.VISIBLE);
                }
                View starRatingView3 = nativeAdView.getStarRatingView();
                RatingBar ratingBar = starRatingView3 instanceof RatingBar ? (RatingBar) starRatingView3 : null;
                if (ratingBar != null) {
                    ratingBar.setRating((float) starRating.doubleValue());
                }
            }
            nativeAdView.setNativeAd(nativeAd);
            MediaContent mediaContent2 = nativeAd.getMediaContent();
            if (mediaContent2 == null || (videoController = mediaContent2.getVideoController()) == null || !videoController.hasVideoContent()) {
                return;
            }
            videoController.setVideoLifecycleCallbacks(new VideoController.VideoLifecycleCallbacks() { // from class: com.core.adslib.sdk.util.FillNativeViewKt$populateUnifiedNativeAdView$3$1
            });
        } catch (Exception unused) {
        }
    }
}
