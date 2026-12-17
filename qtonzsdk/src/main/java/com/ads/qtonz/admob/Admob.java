package com.ads.qtonz.admob;

import static com.ads.qtonz.event.QtonzAppFlyerLogEventManager.sendAdImpression;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.Application;
import android.content.Context;
import android.content.res.Resources;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Display;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleEventObserver;
import androidx.lifecycle.LifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.OnLifecycleEvent;
import androidx.lifecycle.ProcessLifecycleOwner;
import androidx.recyclerview.widget.RecyclerView;

import com.ads.qtonz.R;
import com.ads.qtonz.adapternative.AdmobRecyclerAdapter;
import com.ads.qtonz.adapternative.QtonzAdAdapter;
import com.ads.qtonz.adapternative.QtonzAdPlacer;
import com.ads.qtonz.adapternative.QtonzAdPlacerSettings;
import com.ads.qtonz.ads.QtonzAd;
import com.ads.qtonz.ads.wrapper.ApNativeAd;
import com.ads.qtonz.billing.AppPurchase;
import com.ads.qtonz.dialog.PrepareLoadingAdsDialog;
import com.ads.qtonz.dialog.PrepareLoadingRewardAdsDialog;
import com.ads.qtonz.event.QtonzAppFlyerLogEventManager;
import com.ads.qtonz.event.QtonzLogEventManager;
import com.ads.qtonz.funtion.AdCallback;
import com.ads.qtonz.funtion.AdType;
import com.ads.qtonz.funtion.AdmobHelper;
import com.ads.qtonz.funtion.RewardCallback;
import com.ads.qtonz.helper.banner.param.BannerSize;
import com.ads.qtonz.util.SharePreferenceUtils;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.google.ads.mediation.admob.AdMobAdapter;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.AdLoader;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdValue;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.AdapterResponseInfo;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MediaAspectRatio;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.OnPaidEventListener;
import com.google.android.gms.ads.OnUserEarnedRewardListener;
import com.google.android.gms.ads.RequestConfiguration;
import com.google.android.gms.ads.VideoController;
import com.google.android.gms.ads.VideoOptions;
import com.google.android.gms.ads.admanager.AdManagerAdRequest;
import com.google.android.gms.ads.initialization.AdapterStatus;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import com.google.android.gms.ads.nativead.MediaView;
import com.google.android.gms.ads.nativead.NativeAd;
import com.google.android.gms.ads.nativead.NativeAdOptions;
import com.google.android.gms.ads.nativead.NativeAdView;
import com.google.android.gms.ads.rewarded.RewardItem;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd;
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import io.appmetrica.analytics.AppMetrica;

public class Admob {
    private static final String TAG = "Qtonz-Studio";
    private static Admob instance;
    public int currentClicked = 0;
    private String nativeId;
    private int numShowAds = 3;
    public long timeToShowAds = 30000L;
    public long savedTime = 30000L;
    private int maxClickAds = 100;
    private Handler handlerTimeout;
    private Runnable rdTimeout;
    private PrepareLoadingAdsDialog dialog;
    private boolean isTimeout;
    private boolean disableAdResumeWhenClickAds = false;
    private boolean isShowLoadingSplash = false;
    boolean isTimeDelay = false;
    public boolean openActivityAfterShowInterAds = false;
    private Context context;
    public static final String BANNER_INLINE_SMALL_STYLE = "BANNER_INLINE_SMALL_STYLE";
    public static final String BANNER_INLINE_LARGE_STYLE = "BANNER_INLINE_LARGE_STYLE";
    private final int MAX_SMALL_INLINE_BANNER_HEIGHT = 50;
    InterstitialAd mInterstitialSplash;
    private String tokenAdjust;
    private String appFlayerToken;


    public void setMaxClickAdsPerDay(int maxClickAds) {
        this.maxClickAds = maxClickAds;
    }

    public static Admob getInstance() {
        if (instance == null) {
            instance = new Admob();
            instance.isShowLoadingSplash = false;
        }
        return instance;
    }

    private Admob() {

    }

    public void setNumToShowAds(int numShowAds) {
        this.numShowAds = numShowAds;
    }

    public void setTimeToAdShow(long adsTimeMiliSecond, boolean isFirstTimeShow) {
        timeToShowAds = adsTimeMiliSecond;
        if (isFirstTimeShow) {
            savedTime = adsTimeMiliSecond;
        } else {
            savedTime = System.currentTimeMillis();
        }
    }

    public void setNumToShowAds(int numShowAds, int currentClicked) {
        this.numShowAds = numShowAds;
        this.currentClicked = currentClicked;
    }

    public void setDisableAdResumeWhenClickAds(boolean disableAdResumeWhenClickAds) {
        this.disableAdResumeWhenClickAds = disableAdResumeWhenClickAds;
    }

    public void init(Context context, List<String> testDeviceList, String tokenAdjust, String appFlayerToken) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            String processName = Application.getProcessName();
            String packageName = context.getPackageName();
            if (!packageName.equals(processName)) {
                WebView.setDataDirectorySuffix(processName);
            }
        }

        if (context != null) {
            new Thread(() -> {
                try {
                    // MobileAds.initialize can accept a Context. We pass application context.
                    // We still log initialization status in the callback.
                    MobileAds.initialize(context, initializationStatus -> {
                        Map<String, AdapterStatus> statusMap = initializationStatus.getAdapterStatusMap();
                        for (String adapterClass : statusMap.keySet()) {
                            AdapterStatus status = statusMap.get(adapterClass);
                            if (status != null) {
                                Log.d(TAG, String.format("Adapter name: %s, Description: %s, Latency: %d", adapterClass, status.getDescription(), status.getLatency()));
                            }
                        }
                    });
                } catch (Throwable t) {
                    // Catch Throwable to prevent any underlying native/binder crash from killing the process.
                    Log.e("Admob", "MobileAds.initialize() failed safely.", t);
                }
            }, "admob-init-thread").start();
        } else {
            Log.w("Admob", "Application context is null. Skipping MobileAds.initialize()");
        }


        MobileAds.setRequestConfiguration(new RequestConfiguration.Builder().setTestDeviceIds(testDeviceList).build());

        this.tokenAdjust = tokenAdjust;
        this.appFlayerToken = appFlayerToken;
        this.context = context;
    }

    public void init(Context context, String tokenAdjust) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            String processName = Application.getProcessName();
            String packageName = context.getPackageName();
            if (!packageName.equals(processName)) {
                WebView.setDataDirectorySuffix(processName);
            }
        }

        if (context != null) {
            new Thread(() -> {
                try {
                    // MobileAds.initialize can accept a Context. We pass application context.
                    // We still log initialization status in the callback.

                    MobileAds.initialize(context, initializationStatus -> {
                        Map<String, AdapterStatus> statusMap = initializationStatus.getAdapterStatusMap();
                        for (String adapterClass : statusMap.keySet()) {
                            AdapterStatus status = statusMap.get(adapterClass);
                            if (status != null) {
                                Log.d(TAG, String.format("Adapter name: %s, Description: %s, Latency: %d", adapterClass, status.getDescription(), status.getLatency()));
                            }
                        }
                    });
                } catch (Throwable t) {
                    // Catch Throwable to prevent any underlying native/binder crash from killing the process.
                    Log.e("Admob", "MobileAds.initialize() failed safely.", t);
                }
            }, "admob-init-thread").start();
        } else {
            Log.w("Admob", "Application context is null. Skipping MobileAds.initialize()");
        }


        this.tokenAdjust = tokenAdjust;
        this.context = context;
    }

    public boolean isShowLoadingSplash() {
        return isShowLoadingSplash;
    }

    private String getProcessName(Context context) {
        if (context == null) return null;
        ActivityManager manager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        for (ActivityManager.RunningAppProcessInfo processInfo : manager.getRunningAppProcesses()) {
            if (processInfo.pid == android.os.Process.myPid()) {
                return processInfo.processName;
            }
        }
        return null;
    }

    public void setOpenActivityAfterShowInterAds(boolean openActivityAfterShowInterAds) {
        this.openActivityAfterShowInterAds = openActivityAfterShowInterAds;
    }


//    public AdRequest getAdRequest() {
//        Bundle extras = new Bundle();
//        if (!isTCFCheck().isEmpty()) {
//            if (String.valueOf(isTCFCheck().charAt(0)).equals("0")) {
//                extras.putString("npa", "1");
//            }
//            extras.putString("IABTCF_TCString", isTCFCheckString());
//        }
//        AdRequest.Builder builder = new AdRequest.Builder().addNetworkExtrasBundle(AdMobAdapter.class, extras);
//        return builder.build();
//    }


    public AdRequest getAdRequest() {
        AdRequest.Builder builder = new AdRequest.Builder();
//        if (!isTCFCheck().isEmpty()) {
//            builder.addCustomTargeting("IABTCF_TCString", isTCFCheckString());
//
//            if (String.valueOf(isTCFCheck().charAt(0)).equals("0")) {
//                builder.addCustomTargeting("npa", "1");
//            }
//        }

        return builder.build();
    }

    public boolean interstitialSplashLoaded() {
        return mInterstitialSplash != null;
    }

    public InterstitialAd getInterstitialSplash() {
        return mInterstitialSplash;
    }


    public void loadSplashInterstitialAds(final Context context, String id, long timeOut, long timeDelay, AdCallback adListener) {
        isTimeDelay = false;
        isTimeout = false;

        if (AppPurchase.getInstance().isPurchased(context)) {
            if (adListener != null) {
                adListener.onNextAction();
            }
            return;
        }
        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                //check delay show ad splash
                if (mInterstitialSplash != null) {
                    onShowSplash((AppCompatActivity) context, adListener);
                    return;
                }
                isTimeDelay = true;
            }
        }, timeDelay);

        if (timeOut > 0) {
            handlerTimeout = new Handler();
            rdTimeout = new Runnable() {
                @Override
                public void run() {
                    isTimeout = true;
                    if (mInterstitialSplash != null) {
                        onShowSplash((AppCompatActivity) context, adListener);
                        return;
                    }
                    if (adListener != null) {
                        adListener.onNextAction();
                        isShowLoadingSplash = false;
                    }
                }
            };
            handlerTimeout.postDelayed(rdTimeout, timeOut);
        }


        isShowLoadingSplash = true;
        getInterstitialAds(context, id, new AdCallback() {
            @Override
            public void onInterstitialLoad(InterstitialAd interstitialAd) {
                super.onInterstitialLoad(interstitialAd);
                if (isTimeout) return;
                if (interstitialAd != null) {
                    mInterstitialSplash = interstitialAd;
                    if (isTimeDelay) {
                        onShowSplash((AppCompatActivity) context, adListener);
                    }
                }
            }


            @Override
            public void onAdFailedToLoad(LoadAdError i) {
                super.onAdFailedToLoad(i);
                isShowLoadingSplash = false;
                if (isTimeout) return;
                if (adListener != null) {
                    if (handlerTimeout != null && rdTimeout != null) {
                        handlerTimeout.removeCallbacks(rdTimeout);
                    }
                    adListener.onAdFailedToLoad(i);
                    adListener.onNextAction();
                }
            }

            @Override
            public void onAdFailedToShow(@Nullable AdError adError) {
                super.onAdFailedToShow(adError);
                if (adListener != null) {
                    adListener.onAdFailedToShow(adError);
                    adListener.onNextAction();
                }
            }
        });

    }


    public void loadSplashInterstitialAds(final Context context, String id, long timeOut, long timeDelay, boolean showSplashIfReady, AdCallback adListener) {
        isTimeDelay = false;
        isTimeout = false;
        Log.e(TAG, " loadSplashInterstitialAds call");
//        new Handler().postDelayed(new Runnable() {
//            @Override
//            public void run() {
        if (AppPurchase.getInstance().isPurchased(context)) {
            Log.e(TAG, "loadSplashInterstitialAds ==> 1");
            if (adListener != null) {
                Log.e(TAG, "loadSplashInterstitialAds ==> 2");
                adListener.onNextAction();
            }
            return;
        }

        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                if (mInterstitialSplash != null) {

                    if (showSplashIfReady) {
                        Log.e(TAG, "loadSplashInterstitialAds ==> 4");
                        onShowSplash((AppCompatActivity) context, adListener);
                    } else {
                        Log.e(TAG, "loadSplashInterstitialAds ==> 5");
                        adListener.onAdSplashReady();
                    }
                    return;
                }
                Log.e(TAG, "loadSplashInterstitialAds ==> 6");
                isTimeDelay = true;
            }
        }, timeDelay);

        if (timeOut > 0) {
            Log.e(TAG, "loadSplashInterstitialAds ==> 7");
            handlerTimeout = new Handler();
            rdTimeout = new Runnable() {
                @Override
                public void run() {
                    Log.e(TAG, "loadSplashInterstitialAds ==> 8");
                    isTimeout = true;
                    if (mInterstitialSplash != null) {
                        if (showSplashIfReady)
                            onShowSplash((AppCompatActivity) context, adListener);
                        else adListener.onAdSplashReady();
                        return;
                    }
                    if (adListener != null) {
                        adListener.onNextAction();
                        isShowLoadingSplash = false;
                    }
                }
            };
            handlerTimeout.postDelayed(rdTimeout, timeOut);
        }

        isShowLoadingSplash = true;
        getInterstitialAds(context, id, new AdCallback() {
            @Override
            public void onInterstitialLoad(InterstitialAd interstitialAd) {
                super.onInterstitialLoad(interstitialAd);
                Log.e(TAG, "onInterstitialLoad ==> 8");
                if (isTimeout) return;
                if (interstitialAd != null) {
                    mInterstitialSplash = interstitialAd;
                    if (isTimeDelay) {
                        if (showSplashIfReady)
                            onShowSplash((AppCompatActivity) context, adListener);
                        else adListener.onAdSplashReady();
                    }
                }
            }

            @Override
            public void onAdFailedToShow(@Nullable AdError adError) {
                super.onAdFailedToShow(adError);
                Log.e(TAG, "onInterstitialLoad ==> onAdFailedToShow");
                if (adListener != null) {
                    if (handlerTimeout != null && rdTimeout != null) {
                        handlerTimeout.removeCallbacks(rdTimeout);
                    }
                    adListener.onNextAction();
                    adListener.onAdFailedToShow(adError);
                }
            }

            @Override
            public void onAdFailedToLoad(LoadAdError i) {
                super.onAdFailedToLoad(i);
                Log.e(TAG, "onInterstitialLoad ==> onAdFailedToLoad");
                if (isTimeout) return;
                if (adListener != null) {


                    adListener.onNextAction();
                    if (handlerTimeout != null && rdTimeout != null) {
                        handlerTimeout.removeCallbacks(rdTimeout);
                    }
                    adListener.onAdFailedToLoad(i);
                }
            }
        });
//            }
//        }, 3000);

    }


    public void loadSplashInterstitialAdsAlterntive(final Context context,
                                                    String highId,
                                                    String normalId,
                                                    long timeOut,
                                                    long timeDelay,
                                                    boolean showSplashIfReady,
                                                    AdCallback adListener) {
        isTimeDelay = false;
        isTimeout = false;
        isShowLoadingSplash = true;
        Log.e(TAG, "loadSplashInterstitialAdsAlterntive call");

        // Case: user has purchased → skip ads
        if (AppPurchase.getInstance().isPurchased(context)) {
            if (adListener != null) {
                if (!openActivityAfterShowInterAds) {
                    adListener.onNextAction();
                }
                adListener.onAdClosed();
            }
            return;
        }

        // Helper to clear timeout handler
        Runnable clearTimeoutHandler = () -> {
            if (handlerTimeout != null && rdTimeout != null) {
                handlerTimeout.removeCallbacks(rdTimeout);
                handlerTimeout = null;
                rdTimeout = null;
            }
        };

        // ---- Delay logic ----
        new Handler().postDelayed(() -> {
            if (mInterstitialSplash != null) {
                clearTimeoutHandler.run();
                if (showSplashIfReady) {
                    onShowSplash((AppCompatActivity) context, adListener);
                } else if (adListener != null) {
                    adListener.onAdSplashReady();
                }
            } else {
                isTimeDelay = true;
            }
        }, timeDelay);

        // ---- Timeout logic ----
        if (timeOut > 0) {
            handlerTimeout = new Handler();
            rdTimeout = () -> {
                isTimeout = true;
                Log.e(TAG, "Timeout reached, no ads loaded → go next");
                if (mInterstitialSplash != null) {
                    if (showSplashIfReady) {
                        onShowSplash((AppCompatActivity) context, adListener);
                    } else if (adListener != null) {
                        adListener.onAdSplashReady();
                    }
                } else if (adListener != null) {
                    if (!openActivityAfterShowInterAds) {
                        adListener.onNextAction();
                    }
                    adListener.onAdClosed();
                }
                isShowLoadingSplash = false;
                clearTimeoutHandler.run();
            };
            handlerTimeout.postDelayed(rdTimeout, timeOut);
        }

        // ---- Load High ID first ----
        getInterstitialAds(context, highId, new AdCallback() {
            @Override
            public void onInterstitialLoad(InterstitialAd interstitialAd) {
                super.onInterstitialLoad(interstitialAd);
                if (isTimeout) return; // already moved on
                Log.e(TAG, "High ID loaded");

                if (interstitialAd != null) {
                    mInterstitialSplash = interstitialAd;
                    clearTimeoutHandler.run();

                    if (isTimeDelay) {
                        if (showSplashIfReady) {
                            onShowSplash((AppCompatActivity) context, adListener);
                        } else if (adListener != null) {
                            adListener.onAdSplashReady();
                        }
                    }
                }
            }

            @Override
            public void onAdFailedToShow(@Nullable AdError adError) {
                super.onAdFailedToShow(adError);
                Log.e(TAG, "High ID failed to show");
                clearTimeoutHandler.run();
                if (adListener != null) {
                    if (!openActivityAfterShowInterAds) {
                        adListener.onNextAction();
                    }
                    adListener.onAdFailedToShow(adError);
                }
            }

            @Override
            public void onAdFailedToLoad(LoadAdError i) {
                super.onAdFailedToLoad(i);
                Log.e(TAG, "High ID failed → fallback to normal");

                // ---- Try Normal ID ----
                getInterstitialAds(context, normalId, new AdCallback() {
                    @Override
                    public void onInterstitialLoad(InterstitialAd interstitialAd) {
                        super.onInterstitialLoad(interstitialAd);
                        if (isTimeout) return;
                        Log.e(TAG, "Normal ID loaded");

                        if (interstitialAd != null) {
                            mInterstitialSplash = interstitialAd;
                            clearTimeoutHandler.run();

                            if (isTimeDelay) {
                                if (showSplashIfReady) {
                                    onShowSplash((AppCompatActivity) context, adListener);
                                } else if (adListener != null) {
                                    adListener.onAdSplashReady();
                                }
                            }
                        }
                    }

                    @Override
                    public void onAdFailedToShow(@Nullable AdError adError) {
                        super.onAdFailedToShow(adError);
                        Log.e(TAG, "Normal ID failed to show");
                        clearTimeoutHandler.run();
                        if (adListener != null) {
                            if (!openActivityAfterShowInterAds) {
                                adListener.onNextAction();
                            }
                            adListener.onAdFailedToShow(adError);
                        }
                    }

                    @Override
                    public void onAdFailedToLoad(LoadAdError i) {
                        super.onAdFailedToLoad(i);
                        if (isTimeout) return;
                        Log.e(TAG, "Normal ID failed to load → next action");
                        clearTimeoutHandler.run();
                        if (adListener != null) {
                            if (!openActivityAfterShowInterAds) {
                                adListener.onNextAction();
                            }
                            adListener.onAdFailedToLoad(i);
                        }
                    }
                });
            }
        });
    }


    /* public void loadSplashInterstitialAdsAlterntive(final Context context, String highId, String normalId, long timeOut, long timeDelay, boolean showSplashIfReady, AdCallback adListener) {
        isTimeDelay = false;
        isTimeout = false;
        Log.e(TAG, " loadSplashInterstitialAdsAlterntive call");

        if (AppPurchase.getInstance().isPurchased(context)) {
            if (adListener != null) {
                if (!openActivityAfterShowInterAds) {
                    adListener.onNextAction();
                }
                adListener.onAdClosed();
            }
            return;
        }
        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                if (mInterstitialSplash != null) {
                    if (showSplashIfReady) {
                        onShowSplash((AppCompatActivity) context, adListener);
                    } else {
                        adListener.onAdSplashReady();
                    }
                    return;
                }

                isTimeDelay = true;
            }
        }, timeDelay);

        if (timeOut > 0) {
            handlerTimeout = new Handler();
            rdTimeout = new Runnable() {
                @Override
                public void run() {

                    isTimeout = true;
                    if (mInterstitialSplash != null) {
                        if (showSplashIfReady)
                            onShowSplash((AppCompatActivity) context, adListener);
                        else adListener.onAdSplashReady();
                        return;
                    }
                    if (adListener != null) {
                        if (!openActivityAfterShowInterAds) {
                            adListener.onNextAction();
                        }
                        adListener.onAdClosed();
                        isShowLoadingSplash = false;
                    }
                }
            };
            handlerTimeout.postDelayed(rdTimeout, timeOut);
        }

        isShowLoadingSplash = true;
        getInterstitialAds(context, highId, new AdCallback() {
            @Override
            public void onInterstitialLoad(InterstitialAd interstitialAd) {
                super.onInterstitialLoad(interstitialAd);
                Log.e(TAG, "loadSplashInterstitialAdsAlterntive high ==> onInterstitialLoad");
                if (isTimeout) return;
                if (interstitialAd != null) {
                    mInterstitialSplash = interstitialAd;
                    if (isTimeDelay) {
                        if (showSplashIfReady)
                            onShowSplash((AppCompatActivity) context, adListener);
                        else adListener.onAdSplashReady();
                    }
                }
            }

            @Override
            public void onAdFailedToShow(@Nullable AdError adError) {
                super.onAdFailedToShow(adError);
                Log.e(TAG, "loadSplashInterstitialAdsAlterntive high ==> onAdFailedToShow");
                if (adListener != null) {
                    if (!openActivityAfterShowInterAds) {
                        adListener.onNextAction();
                    }
                    adListener.onAdFailedToShow(adError);
                }
            }

            @Override
            public void onAdFailedToLoad(LoadAdError i) {
                super.onAdFailedToLoad(i);
                Log.e(TAG, "loadSplashInterstitialAdsAlterntive high ==> onAdFailedToLoad");

                getInterstitialAds(context, normalId, new AdCallback() {
                    @Override
                    public void onInterstitialLoad(InterstitialAd interstitialAd) {
                        super.onInterstitialLoad(interstitialAd);
                        Log.e(TAG, "loadSplashInterstitialAdsAlterntive normal ==> onAdFailedToLoad");
                        if (isTimeout) return;
                        if (interstitialAd != null) {
                            mInterstitialSplash = interstitialAd;
                            if (isTimeDelay) {
                                if (showSplashIfReady)
                                    onShowSplash((AppCompatActivity) context, adListener);
                                else adListener.onAdSplashReady();
                            }
                        }
                    }

                    @Override
                    public void onAdFailedToShow(@Nullable AdError adError) {
                        super.onAdFailedToShow(adError);
                        Log.e(TAG, "loadSplashInterstitialAdsAlterntive normal ==> onAdFailedToShow");
                        if (adListener != null) {
                            if (!openActivityAfterShowInterAds) {
                                adListener.onNextAction();
                            }
                            adListener.onAdFailedToShow(adError);
                        }
                    }

                    @Override
                    public void onAdFailedToLoad(LoadAdError i) {
                        super.onAdFailedToLoad(i);
                        Log.e(TAG, "loadSplashInterstitialAdsAlterntive normal ==> onAdFailedToLoad");
                        if (isTimeout) return;
                        Log.e(TAG, "loadSplashInterstitialAdsAlterntive normal ==> isTimeout");
                        if (adListener != null) {
                            Log.e(TAG, "loadSplashInterstitialAdsAlterntive normal ==> not null");
                            if (!openActivityAfterShowInterAds) {
                                Log.e(TAG, "loadSplashInterstitialAdsAlterntive normal ==> next call");
                                adListener.onNextAction();
                            }

                            if (handlerTimeout != null && rdTimeout != null) {
                                handlerTimeout.removeCallbacks(rdTimeout);
                            }
                            adListener.onAdFailedToLoad(i);
                        }
                    }
                });
            }
        });


    }
*/
    public void onShowSplash(AppCompatActivity activity, AdCallback adListener) {
        isShowLoadingSplash = true;
        Log.e(TAG, "onShowSplash");

        if (mInterstitialSplash == null) {
            if (!openActivityAfterShowInterAds) {
                adListener.onNextAction();
            }
            adListener.onAdClosed();
            return;
        }


        if (handlerTimeout != null && rdTimeout != null) {
            handlerTimeout.removeCallbacks(rdTimeout);
        }

        if (adListener != null) {
            adListener.onAdLoaded();
        }

//        if (ProcessLifecycleOwner.get().getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
        Log.e(TAG, "==>" + "RESUMED");
        try {
            if (dialog != null && dialog.isShowing()) dialog.dismiss();
            dialog = new PrepareLoadingAdsDialog(activity);
            try {
                dialog.setCancelable(false);
                dialog.show();
                AppOpenManager.getInstance().setInterstitialShowing(true);
            } catch (Exception e) {
                assert adListener != null;
                if (!openActivityAfterShowInterAds) {
                    adListener.onNextAction();
                }
                adListener.onAdClosed();
                return;
            }
        } catch (Exception e) {
            dialog = null;
            Log.e(TAG, "==>" + "Exception");
            e.printStackTrace();
        }


        new Handler().postDelayed(() -> {
            if (activity.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
                if (openActivityAfterShowInterAds && adListener != null) {
                    Log.e(TAG, "HHH ==>" + openActivityAfterShowInterAds);
                    adListener.onNextAction();
                    new Handler().postDelayed(() -> {
                        if (dialog != null && dialog.isShowing() && !activity.isDestroyed())
                            dialog.dismiss();
                    }, 1500);
                }
                Log.e(TAG, "HHH ==>" + openActivityAfterShowInterAds);
                if (mInterstitialSplash != null) {
                    mInterstitialSplash.setFullScreenContentCallback(new FullScreenContentCallback() {
                        @Override
                        public void onAdShowedFullScreenContent() {
                            Log.e(TAG, "HHH ==>" + "onAdShowedFullScreenContent");
                            AppOpenManager.getInstance().setInterstitialShowing(true);
                            isShowLoadingSplash = false;
                        }

                        @Override
                        public void onAdDismissedFullScreenContent() {
                            Log.e(TAG, "HH ==>" + "onAdDismissedFullScreenContent");
                            AppOpenManager.getInstance().setInterstitialShowing(false);
                            mInterstitialSplash = null;
                            if (adListener != null) {
                                if (!openActivityAfterShowInterAds) {
                                    adListener.onNextAction();
                                }
                                adListener.onAdClosed();
                                if (dialog != null) {
                                    dialog.dismiss();
                                }
                            }
                            isShowLoadingSplash = false;
                        }

                        @Override
                        public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                            Log.e(TAG, "HH ==>" + "onAdFailedToShowFullScreenContent");
                            mInterstitialSplash = null;
                            isShowLoadingSplash = false;
                            if (adListener != null) {

                                if (!openActivityAfterShowInterAds) {
                                    adListener.onNextAction();
                                }
                                adListener.onAdFailedToShow(adError);
                                if (dialog != null) {
                                    dialog.dismiss();
                                }
                            }
                        }

                        @Override
                        public void onAdClicked() {
                            super.onAdClicked();
                            Log.e(TAG, "HH ==>" + "onAdClicked");
                            if (disableAdResumeWhenClickAds)
                                AppOpenManager.getInstance().disableAdResumeByClickAction();
                            QtonzLogEventManager.logClickAdsEvent(context, mInterstitialSplash.getAdUnitId());
                        }

                        @Override
                        public void onAdImpression() {
                            super.onAdImpression();
                            Log.e(TAG, "HH ==>" + "onAdImpression");
                            if (adListener != null) {
                                adListener.onAdImpression();
                            }

                            Log.e(TAG, "onShowSplash onAdImpression");
                            Log.e(TAG, "onShowSplash onAdImpression id " + mInterstitialSplash.getAdUnitId());


                        }
                    });
                    mInterstitialSplash.show(activity);

                    isShowLoadingSplash = false;
                } else if (adListener != null) {
                    Log.e(TAG, "HH ==>" + "adListener not ");
                    if (dialog != null) {
                        dialog.dismiss();
                    }
                    if (!openActivityAfterShowInterAds) {
                        adListener.onNextAction();
                    }
                    adListener.onAdClosed();
                    isShowLoadingSplash = false;
                }

            } else {
                Log.e(TAG, "HH ==>" + "adListener acsa ");
                if (dialog != null && dialog.isShowing() && !activity.isDestroyed())
                    dialog.dismiss();
                isShowLoadingSplash = false;
                assert adListener != null;
                if (!openActivityAfterShowInterAds) {
                    adListener.onNextAction();
                }
                adListener.onAdFailedToShow(new AdError(0, "Show fail in background after show loading ad", "LuanDT"));
            }
        }, 800);

//        } else {
//            Log.e(TAG, "==>" + "RESUMED else");
//            isShowLoadingSplash = false;
//        }


    }

    public void onShowSplash(AppCompatActivity activity, AdCallback adListener, InterstitialAd mInter) {
        mInterstitialSplash = mInter;
        isShowLoadingSplash = true;

        if (mInter == null) {
            if (!openActivityAfterShowInterAds) {
                adListener.onNextAction();
            }
            adListener.onAdClosed();
            return;
        }


        if (handlerTimeout != null && rdTimeout != null) {
            handlerTimeout.removeCallbacks(rdTimeout);
        }

        if (adListener != null) {
            adListener.onAdLoaded();
        }

        mInterstitialSplash.setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override
            public void onAdShowedFullScreenContent() {
                AppOpenManager.getInstance().setInterstitialShowing(true);
                isShowLoadingSplash = false;
            }

            @Override
            public void onAdDismissedFullScreenContent() {
                AppOpenManager.getInstance().setInterstitialShowing(false);
                mInterstitialSplash = null;
                if (adListener != null) {
                    if (!openActivityAfterShowInterAds) {
                        adListener.onNextAction();
                    }
                    adListener.onAdClosed();

                    if (dialog != null) {
                        dialog.dismiss();
                    }
                }
                isShowLoadingSplash = false;
            }

            @Override
            public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                mInterstitialSplash = null;
                isShowLoadingSplash = false;
                if (adListener != null) {
                    adListener.onAdFailedToShow(adError);
                    if (!openActivityAfterShowInterAds) {
                        adListener.onNextAction();
                    }

                    if (dialog != null) {
                        dialog.dismiss();
                    }
                }
            }

            @Override
            public void onAdClicked() {
                super.onAdClicked();
                if (disableAdResumeWhenClickAds)
                    AppOpenManager.getInstance().disableAdResumeByClickAction();
                QtonzLogEventManager.logClickAdsEvent(context, mInterstitialSplash.getAdUnitId());
            }

            @Override
            public void onAdImpression() {
                super.onAdImpression();
                if (adListener != null) {
                    adListener.onAdImpression();
                }


            }
        });

        if (ProcessLifecycleOwner.get().getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
            try {
                if (dialog != null && dialog.isShowing()) dialog.dismiss();
                dialog = new PrepareLoadingAdsDialog(activity);
                try {
                    dialog.setCancelable(false);
                    dialog.show();
                    AppOpenManager.getInstance().setInterstitialShowing(true);
                } catch (Exception e) {
                    adListener.onNextAction();
                    return;
                }
            } catch (Exception e) {
                dialog = null;
                e.printStackTrace();
            }
            new Handler().postDelayed(() -> {
                if (activity.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
                    if (openActivityAfterShowInterAds && adListener != null) {
                        adListener.onNextAction();
                        new Handler().postDelayed(() -> {
                            if (dialog != null && dialog.isShowing() && !activity.isDestroyed())
                                dialog.dismiss();
                        }, 1500);
                    }
                    if (mInterstitialSplash != null) {
                        mInterstitialSplash.show(activity);
                        isShowLoadingSplash = false;
                    } else if (adListener != null) {
                        if (dialog != null) {
                            dialog.dismiss();
                        }
                        if (!openActivityAfterShowInterAds) {
                            adListener.onNextAction();
                        }
                        adListener.onAdClosed();
                        isShowLoadingSplash = false;
                    }
                } else {
                    if (dialog != null && dialog.isShowing() && !activity.isDestroyed())
                        dialog.dismiss();
                    isShowLoadingSplash = false;
                    assert adListener != null;
                    if (!openActivityAfterShowInterAds) {
                        adListener.onNextAction();
                    }
                    adListener.onAdFailedToShow(new AdError(0, "Show fail in background after show loading ad", "LuanDT"));
                }
            }, 800);

        } else {
            isShowLoadingSplash = false;
        }
    }

    public void onCheckShowSplashWhenFail(AppCompatActivity activity, AdCallback callback, int timeDelay) {
        new Handler(activity.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                if (interstitialSplashLoaded() && !isShowLoadingSplash()) {
                    Admob.getInstance().onShowSplash(activity, callback);
                }
            }
        }, timeDelay);
    }

    public void getInterstitialAds(Context context, String id, AdCallback adCallback) {

        if (AppPurchase.getInstance().isPurchased(context) || AdmobHelper.getNumClickAdsPerDay(context, id) >= maxClickAds) {
            adCallback.onInterstitialLoad(null);
            return;
        }

        InterstitialAd.load(context, id, getAdRequest(), new InterstitialAdLoadCallback() {
            @Override
            public void onAdLoaded(@NonNull InterstitialAd interstitialAd) {
                if (adCallback != null) adCallback.onInterstitialLoad(interstitialAd);

                interstitialAd.setOnPaidEventListener(adValue -> {

                    Log.e(TAG, "setOnPaidEventListener id " + interstitialAd.getAdUnitId());
                    QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(context, adValue, interstitialAd.getAdUnitId(), interstitialAd.getResponseInfo(), AdType.INTERSTITIAL);
                    try {
                        AppMetrica.reportExternalAdRevenue(adValue, interstitialAd);
                    } catch (Exception e) {
                    }
                    //this part is ok my friend
                });


                interstitialAd.setFullScreenContentCallback(new FullScreenContentCallback() {
                    @Override
                    public void onAdDismissedFullScreenContent() {
                        super.onAdDismissedFullScreenContent();
                        if (dialog != null) {
                            dialog.dismiss();
                        }
                        AppOpenManager.getInstance().setInterstitialShowing(false);
                        SharePreferenceUtils.setLastImpressionInterstitialTime(context);
                        if (adCallback != null) {
                            if (!openActivityAfterShowInterAds) {
                                adCallback.onNextAction();
                            }
                            adCallback.onAdClosed();
                        }

                    }

                    @Override
                    public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                        super.onAdFailedToShowFullScreenContent(adError);
                        if (dialog != null) {
                            dialog.dismiss();
                        }
                        if (adCallback != null) {
                            if (!openActivityAfterShowInterAds) {
                                adCallback.onNextAction();
                            }
                            adCallback.onAdFailedToShow(adError);

                        }
                    }

                    @Override
                    public void onAdShowedFullScreenContent() {
                        super.onAdShowedFullScreenContent();
                        AppOpenManager.getInstance().setInterstitialShowing(true);
                    }

                    @Override
                    public void onAdClicked() {
                        super.onAdClicked();
                        if (disableAdResumeWhenClickAds)
                            AppOpenManager.getInstance().disableAdResumeByClickAction();
                        if (adCallback != null) {
                            adCallback.onAdClicked();
                        }
                        QtonzLogEventManager.logClickAdsEvent(context, interstitialAd.getAdUnitId());
                    }

                    @Override
                    public void onAdImpression() {
                        super.onAdImpression();
                        sendAdImpression(context);
                        if (adCallback != null) {
                            adCallback.onAdImpression();
                        }

                        Log.e(TAG, "getInterstitialAds ==> onAdImpression");
                        Log.e(TAG, "getInterstitialAds ==> onAdImpression ID " + interstitialAd.getAdUnitId());

                    }
                });

            }

            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                Log.i(TAG, loadAdError.getMessage());
                if (dialog != null) {
                    dialog.dismiss();
                }
                if (adCallback != null) {
                    if (!openActivityAfterShowInterAds) {
                        adCallback.onNextAction();
                    }
                    adCallback.onAdFailedToLoad(loadAdError);
                }
            }

        });

    }


    public void showInterstitialAdByTimes(final Context context, final InterstitialAd mInterstitialAd, final AdCallback callback, long timeDelay) {
        if (timeDelay > 0) {
            handlerTimeout = new Handler();
            rdTimeout = new Runnable() {
                @Override
                public void run() {
                    forceShowInterstitial(context, mInterstitialAd, callback);
                }
            };
            handlerTimeout.postDelayed(rdTimeout, timeDelay);
        } else {
            forceShowInterstitial(context, mInterstitialAd, callback);
        }
    }


    public void showInterstitialAdByTimes(final Context context, InterstitialAd mInterstitialAd, final AdCallback callback) {
        AdmobHelper.setupAdmobData(context);
        if (AppPurchase.getInstance().isPurchased(context)) {
            if (!openActivityAfterShowInterAds) {
                callback.onNextAction();
            }
            callback.onAdClosed();
            return;
        }
        if (mInterstitialAd == null) {
            if (callback != null) {
                if (!openActivityAfterShowInterAds) {
                    callback.onNextAction();
                }
                callback.onAdClosed();
            }

            return;
        }

        mInterstitialAd.setFullScreenContentCallback(new FullScreenContentCallback() {

            @Override
            public void onAdDismissedFullScreenContent() {
                super.onAdDismissedFullScreenContent();
                AppOpenManager.getInstance().setInterstitialShowing(false);
                SharePreferenceUtils.setLastImpressionInterstitialTime(context);
                if (callback != null) {
                    if (!openActivityAfterShowInterAds) {
                        callback.onNextAction();
                    }
                    callback.onAdClosed();
                }
                if (dialog != null) {
                    dialog.dismiss();
                }
            }

            @Override
            public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                super.onAdFailedToShowFullScreenContent(adError);
                if (callback != null) {
                    callback.onAdFailedToShow(adError);
                    if (!openActivityAfterShowInterAds) {
                        callback.onNextAction();
                    }


                    if (dialog != null) {
                        dialog.dismiss();
                    }
                }
            }

            @Override
            public void onAdShowedFullScreenContent() {
                super.onAdShowedFullScreenContent();
                AppOpenManager.getInstance().setInterstitialShowing(true);
            }

            @Override
            public void onAdClicked() {
                super.onAdClicked();
                if (disableAdResumeWhenClickAds)
                    AppOpenManager.getInstance().disableAdResumeByClickAction();
                if (callback != null) {
                    callback.onAdClicked();
                }
                QtonzLogEventManager.logClickAdsEvent(context, mInterstitialAd.getAdUnitId());
            }
        });

        if (AdmobHelper.getNumClickAdsPerDay(context, mInterstitialAd.getAdUnitId()) < maxClickAds) {
            showInterstitialAd(context, mInterstitialAd, callback);
            return;
        }
        if (callback != null) {
            if (!openActivityAfterShowInterAds) {
                callback.onNextAction();
            }
            callback.onAdClosed();
        }
    }


    public void showClickCount(final Context context, InterstitialAd mInterstitialAd, final AdCallback callback) {


        if (AppPurchase.getInstance().isPurchased(context)) {
            if (!openActivityAfterShowInterAds) {
                callback.onNextAction();
            }
            callback.onAdClosed();
            return;
        }
        if (mInterstitialAd == null) {
            if (callback != null) {
                if (!openActivityAfterShowInterAds) {
                    callback.onNextAction();
                }
                callback.onAdClosed();
            }
            return;
        }
        mInterstitialAd.setFullScreenContentCallback(new FullScreenContentCallback() {

            @Override
            public void onAdDismissedFullScreenContent() {
                super.onAdDismissedFullScreenContent();
                AppOpenManager.getInstance().setInterstitialShowing(false);
                SharePreferenceUtils.setLastImpressionInterstitialTime(context);
                if (callback != null) {
                    if (!openActivityAfterShowInterAds) {
                        callback.onNextAction();
                    }
                    callback.onAdClosed();
                }
                if (dialog != null) {
                    dialog.dismiss();
                }
            }

            @Override
            public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                super.onAdFailedToShowFullScreenContent(adError);
                if (callback != null) {
                    callback.onAdFailedToShow(adError);
                    if (!openActivityAfterShowInterAds) {
                        callback.onNextAction();
                    }

                    if (dialog != null) {
                        dialog.dismiss();
                    }
                }
            }

            @Override
            public void onAdShowedFullScreenContent() {
                super.onAdShowedFullScreenContent();
                AppOpenManager.getInstance().setInterstitialShowing(true);
            }

            @Override
            public void onAdClicked() {
                super.onAdClicked();
                if (disableAdResumeWhenClickAds)
                    AppOpenManager.getInstance().disableAdResumeByClickAction();
                if (callback != null) {
                    callback.onAdClicked();
                }
                QtonzLogEventManager.logClickAdsEvent(context, mInterstitialAd.getAdUnitId());
            }
        });

        showInterstitialAd(context, mInterstitialAd, callback);

    }


    public void showintersialTime(final Context context, InterstitialAd mInterstitialAd, final AdCallback callback) {


        if (AppPurchase.getInstance().isPurchased(context)) {
            if (!openActivityAfterShowInterAds) {
                callback.onNextAction();
            }
            callback.onAdClosed();
            return;
        }
        if (mInterstitialAd == null) {
            if (callback != null) {
                if (!openActivityAfterShowInterAds) {
                    callback.onNextAction();
                }
                callback.onAdClosed();
            }
            return;
        }
        mInterstitialAd.setFullScreenContentCallback(new FullScreenContentCallback() {

            @Override
            public void onAdDismissedFullScreenContent() {
                super.onAdDismissedFullScreenContent();

                savedTime = System.currentTimeMillis();

                AppOpenManager.getInstance().setInterstitialShowing(false);
                SharePreferenceUtils.setLastImpressionInterstitialTime(context);
                if (callback != null) {
                    if (!openActivityAfterShowInterAds) {
                        callback.onNextAction();
                    }
                    callback.onAdClosed();
                }
                if (dialog != null) {
                    dialog.dismiss();
                }
            }

            @Override
            public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                super.onAdFailedToShowFullScreenContent(adError);
                savedTime = System.currentTimeMillis();
                if (callback != null) {
                    callback.onAdFailedToShow(adError);
                    if (!openActivityAfterShowInterAds) {
                        callback.onNextAction();
                    }

                    if (dialog != null) {
                        dialog.dismiss();
                    }
                }
            }

            @Override
            public void onAdShowedFullScreenContent() {
                super.onAdShowedFullScreenContent();
                AppOpenManager.getInstance().setInterstitialShowing(true);
            }

            @Override
            public void onAdClicked() {
                super.onAdClicked();
                if (disableAdResumeWhenClickAds)
                    AppOpenManager.getInstance().disableAdResumeByClickAction();
                if (callback != null) {
                    callback.onAdClicked();
                }
                QtonzLogEventManager.logClickAdsEvent(context, mInterstitialAd.getAdUnitId());
            }
        });

        showInterstitialAdTime(context, mInterstitialAd, callback);

    }


    public void forceShowInterstitial(Context context, InterstitialAd mInterstitialAd, final AdCallback callback) {
        currentClicked = numShowAds;
        showInterstitialAdByTimes(context, mInterstitialAd, callback);
    }


    public void showInterstitialAd(Context context, InterstitialAd mInterstitialAd, AdCallback adCallback) {

        currentClicked++;
        if (currentClicked >= numShowAds && mInterstitialAd != null && !AppOpenManager.getInstance().isAppResumeClose) {
            Log.e("showInterstitialAd", " 1");
            if (ProcessLifecycleOwner.get().getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
                Log.e("showInterstitialAd", " 2");

                try {
                    Log.e("showInterstitialAd", " 3");
                    if (dialog != null && dialog.isShowing()) dialog.dismiss();
                    dialog = new PrepareLoadingAdsDialog(context);
                    dialog.setCancelable(false);
                    try {
                        Log.e("showInterstitialAd", " 4");
                        adCallback.onInterstitialShow();
                        dialog.setCancelable(false);
                        dialog.show();
                        AppOpenManager.getInstance().setInterstitialShowing(true);
                    } catch (Exception e) {
                        Log.e("showInterstitialAd", " 5");
                        if (!openActivityAfterShowInterAds) {
                            adCallback.onNextAction();
                        }
                        adCallback.onAdClosed();
                        return;
                    }
                } catch (Exception e) {
                    dialog = null;
                    Log.e("showInterstitialAd", " 6");
                    e.printStackTrace();
                }

                new Handler().postDelayed(() -> {
                    ((AppCompatActivity) context).getLifecycle().addObserver(new LifecycleEventObserver() {
                        @Override
                        public void onStateChanged(@NonNull LifecycleOwner source, @NonNull Lifecycle.Event event) {
                            Log.d("AdDebug", "Lifecycle event: " + event);

                            if (event == Lifecycle.Event.ON_RESUME) {
                                Log.d("AdDebug", "App resumed → try to show ad");

                                if (openActivityAfterShowInterAds && adCallback != null) {
                                    adCallback.onNextAction();

                                    new Handler().postDelayed(() -> {
                                        if (dialog != null && dialog.isShowing() && !((Activity) context).isDestroyed()) {
                                            dialog.dismiss();
                                        }
                                    }, 1500);
                                }

                                if (mInterstitialAd != null) {
                                    mInterstitialAd.show((Activity) context);
                                    ((AppCompatActivity) context).getLifecycle().removeObserver(this);
                                } else {
                                    Log.d("AdDebug", "Interstitial not ready");
                                }
                            }
                        }
                    });

                }, 800);
//                new Handler().postDelayed(() -> {
//                    if (((AppCompatActivity) context).getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
//                        Log.e("showInterstitialAd", " 7" + openActivityAfterShowInterAds);
//                        if (openActivityAfterShowInterAds && adCallback != null) {
//                            Log.e("showInterstitialAd", " 8");
//                            adCallback.onNextAction();
//                            new Handler().postDelayed(() -> {
//                                if (dialog != null && dialog.isShowing() && !((Activity) context).isDestroyed())
//                                    dialog.dismiss();
//                            }, 1500);
//                        }
//
//                        mInterstitialAd.show((Activity) context);
//
//
//                    } else {
//                        Log.e("showInterstitialAd", " 9");
//                        if (dialog != null && dialog.isShowing() && !((Activity) context).isDestroyed())
//                            dialog.dismiss();
//                        adCallback.onAdFailedToShow(new AdError(0, "Show fail in background after show loading ad", "LuanDT"));
//                    }
//                }, 800);

            }
            currentClicked = 0;
        } else if (adCallback != null) {
            AppOpenManager.getInstance().isAppResumeClose = false;
            Log.e("showInterstitialAd", " 9");
            if (dialog != null) {
                dialog.dismiss();
            }
            if (!openActivityAfterShowInterAds) {
                adCallback.onNextAction();
            }
            adCallback.onAdClosed();


        }
    }


    public void showInterstitialAdTime(Context context, InterstitialAd mInterstitialAd, AdCallback adCallback) {

        long currentTime = System.currentTimeMillis();
        if (currentTime > (savedTime + timeToShowAds) && mInterstitialAd != null && !AppOpenManager.getInstance().isAppResumeClose) {

            if (ProcessLifecycleOwner.get().getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
                try {
                    if (dialog != null && dialog.isShowing()) dialog.dismiss();
                    dialog = new PrepareLoadingAdsDialog(context);
                    dialog.setCancelable(false);
                    try {
                        adCallback.onInterstitialShow();
                        dialog.show();
                        AppOpenManager.getInstance().setInterstitialShowing(true);
                    } catch (Exception e) {

                        adCallback.onNextAction();
                        return;
                    }
                } catch (Exception e) {
                    dialog = null;
                    e.printStackTrace();
                }

                new Handler().postDelayed(() -> {
                    ((AppCompatActivity) context).getLifecycle().addObserver(new LifecycleEventObserver() {
                        @Override
                        public void onStateChanged(@NonNull LifecycleOwner source, @NonNull Lifecycle.Event event) {
                            Log.d("AdDebug", "Lifecycle event: " + event);

                            if (event == Lifecycle.Event.ON_RESUME) {
                                Log.d("AdDebug", "App resumed → try to show ad");

                                if (openActivityAfterShowInterAds && adCallback != null) {
                                    adCallback.onNextAction();

                                    new Handler().postDelayed(() -> {
                                        if (dialog != null && dialog.isShowing() && !((Activity) context).isDestroyed()) {
                                            dialog.dismiss();
                                        }
                                    }, 1500);
                                }

                                if (mInterstitialAd != null) {
                                    mInterstitialAd.show((Activity) context);
                                    ((AppCompatActivity) context).getLifecycle().removeObserver(this);
                                } else {
                                    Log.d("AdDebug", "Interstitial not ready");
                                }
                            }
                        }
                    });

                }, 800);

//                new Handler().postDelayed(() -> {
//                    if (((AppCompatActivity) context).getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
//
//                        if (openActivityAfterShowInterAds && adCallback != null) {
//
//                            adCallback.onNextAction();
//                            new Handler().postDelayed(() -> {
//                                if (dialog != null && dialog.isShowing() && !((Activity) context).isDestroyed())
//                                    dialog.dismiss();
//                            }, 1500);
//                        }
//
//                        mInterstitialAd.show((Activity) context);
//
//
//                    } else {
//
//                        if (dialog != null && dialog.isShowing() && !((Activity) context).isDestroyed())
//                            dialog.dismiss();
//                        adCallback.onAdFailedToShow(new AdError(0, "Show fail in background after show loading ad", "LuanDT"));
//                    }
//                }, 800);

            }
            currentClicked = 0;
        } else if (adCallback != null) {
            AppOpenManager.getInstance().isAppResumeClose = false;
            if (dialog != null) {
                dialog.dismiss();
            }
            if (!openActivityAfterShowInterAds) {
                adCallback.onNextAction();
            }
            adCallback.onAdClosed();
        }
    }


    public void directLoadAndInterstitial(Context context, String id, final AdCallback callback) {
        AdmobHelper.setupAdmobData(context);

        if (AppOpenManager.getInstance().isAppResumeClose) {
            AppOpenManager.getInstance().isAppResumeClose = false;
            if (callback != null) {
                if (!openActivityAfterShowInterAds) {
                    callback.onNextAction();
                }
                callback.onAdClosed();
            }
            return;
        }

        if (AppPurchase.getInstance().isPurchased(context)) {
            callback.onNextAction();
            return;
        }

        try {
            if (dialog != null && dialog.isShowing()) dialog.dismiss();
            dialog = new PrepareLoadingAdsDialog(context);
            try {
                dialog.setCancelable(false);
                dialog.show();
                AppOpenManager.getInstance().setInterstitialShowing(true);
            } catch (Exception e) {
                assert callback != null;
                if (!openActivityAfterShowInterAds) {
                    callback.onNextAction();
                }
                callback.onAdClosed();
                return;
            }
        } catch (Exception e) {
            dialog = null;
            e.printStackTrace();
        }

        InterstitialAd.load(context, id, getAdRequest(), new InterstitialAdLoadCallback() {
            @Override
            public void onAdLoaded(@NonNull InterstitialAd mInterstitialAd) {
                if (callback != null)
                    callback.onInterstitialLoad(mInterstitialAd);
                Log.e("intersial", "directLoadAndInterstitial ==> onAdLoaded");

                mInterstitialAd.setOnPaidEventListener(adValue -> {
                    Log.e(TAG, "setOnPaidEventListener id " + mInterstitialAd.getAdUnitId());
                    QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(context, adValue, mInterstitialAd.getAdUnitId(), mInterstitialAd.getResponseInfo(), AdType.INTERSTITIAL);

                    try {
                        AppMetrica.reportExternalAdRevenue(adValue, mInterstitialAd);
                    } catch (Exception e) {
                    }
                });


                mInterstitialAd.setFullScreenContentCallback(new FullScreenContentCallback() {
                    @Override
                    public void onAdImpression() {
                        super.onAdImpression();
                        sendAdImpression(context);
                        if (callback != null) {
                            callback.onAdImpression();
                        }

                        Log.e(TAG, "directLoadAndInterstitial ==> onAdImpression");
                        Log.e(TAG, "directLoadAndInterstitial ==> onAdImpression ID " + mInterstitialAd.getAdUnitId());


                    }

                    @Override
                    public void onAdDismissedFullScreenContent() {
                        super.onAdDismissedFullScreenContent();
                        Log.e("intersial", "==> onAdDismissedFullScreenContent");
                        AppOpenManager.getInstance().setInterstitialShowing(false);
                        SharePreferenceUtils.setLastImpressionInterstitialTime(context);
                        if (callback != null) {
                            if (!openActivityAfterShowInterAds) {
                                callback.onNextAction();
                            }
                            callback.onAdClosed();
                        }
                        if (dialog != null) {
                            dialog.dismiss();
                        }
                    }

                    @Override
                    public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                        super.onAdFailedToShowFullScreenContent(adError);
                        Log.e("intersial", "==> onAdFailedToShowFullScreenContent");
                        if (callback != null) {
                            callback.onAdFailedToShow(adError);
                            if (!openActivityAfterShowInterAds) {
                                callback.onNextAction();
                            }

                            if (dialog != null) {
                                dialog.dismiss();
                            }
                        }
                    }

                    @Override
                    public void onAdShowedFullScreenContent() {
                        super.onAdShowedFullScreenContent();
                        Log.e("intersial", "==> onAdShowedFullScreenContent");
                        AppOpenManager.getInstance().setInterstitialShowing(true);
                    }

                    @Override
                    public void onAdClicked() {
                        super.onAdClicked();
                        Log.e("intersial", "==> onAdClicked");
                        if (disableAdResumeWhenClickAds)
                            AppOpenManager.getInstance().disableAdResumeByClickAction();
                        if (callback != null) {
                            callback.onAdClicked();
                        }
                        QtonzLogEventManager.logClickAdsEvent(context, mInterstitialAd.getAdUnitId());
                    }
                });

                ((AppCompatActivity) context).getLifecycle().addObserver(
                        new LifecycleEventObserver() {
                            @Override
                            public void onStateChanged(@NonNull LifecycleOwner source, @NonNull Lifecycle.Event event) {
                                Log.d("AdDebug", "App resumed → try to show ad --> " + event);
                                if (event == Lifecycle.Event.ON_RESUME) {
                                    Log.d("AdDebug", "App resumed → try to show ad");
                                    if (mInterstitialAd != null) {
//                                        mInterstitialAd.show((Activity) context);
                                    } else {
                                        Log.d("AdDebug", "Interstitial not ready → loading now");
//                                        loadInterstitialAd(context);
                                    }
                                }
                            }
                        }
                );


                new Handler().postDelayed(() -> {

                    ((AppCompatActivity) context).getLifecycle().addObserver(new LifecycleEventObserver() {
                        @Override
                        public void onStateChanged(@NonNull LifecycleOwner source, @NonNull Lifecycle.Event event) {
                            Log.d("AdDebug", "Lifecycle event: " + event);

                            if (event == Lifecycle.Event.ON_RESUME) {
                                Log.d("AdDebug", "App resumed → try to show ad");

                                if (openActivityAfterShowInterAds && callback != null) {
                                    callback.onNextAction();

                                    new Handler().postDelayed(() -> {
                                        if (dialog != null && dialog.isShowing() && !((Activity) context).isDestroyed()) {
                                            dialog.dismiss();
                                        }
                                    }, 1500);
                                }

                                if (mInterstitialAd != null) {
                                    mInterstitialAd.show((Activity) context);
                                    ((AppCompatActivity) context).getLifecycle().removeObserver(this);
                                } else {
                                    Log.d("AdDebug", "Interstitial not ready");
                                }
                            }
                        }
                    });

                }, 800);
//
//                new Handler().postDelayed(() -> {
//                    if (((AppCompatActivity) context).getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
//                        if (openActivityAfterShowInterAds && callback != null) {
//                            callback.onNextAction();
//                            new Handler().postDelayed(() -> {
//                                if (dialog != null && dialog.isShowing() && !((Activity) context).isDestroyed())
//                                    dialog.dismiss();
//                            }, 1500);
//                        }
//                        mInterstitialAd.show((Activity) context);
//                    }
//                    else {
//                        if (dialog != null && dialog.isShowing() && !((Activity) context).isDestroyed())
//                            dialog.dismiss();
//                        callback.onAdFailedToShow(new AdError(0, "Show fail in background after show loading ad", "LuanDT"));
//                    }
//                }, 800);


            }

            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                Log.i(TAG, loadAdError.getMessage());
                Log.e("intersial", "==> onAdFailedToLoad");
                if (dialog != null) {
                    dialog.dismiss();
                }
                if (!openActivityAfterShowInterAds) {
                    callback.onNextAction();
                }
                if (callback != null) callback.onAdFailedToLoad(loadAdError);
            }

        });
    }


    public void directLoadAndInterstitialHighFloor(Context context, String highId, String normalId, final AdCallback callback) {
        AdmobHelper.setupAdmobData(context);

        if (AppOpenManager.getInstance().isAppResumeClose) {
            AppOpenManager.getInstance().isAppResumeClose = false;
            if (callback != null) {
                if (!openActivityAfterShowInterAds) {
                    callback.onNextAction();
                }
                callback.onAdClosed();
            }
            return;
        }

        if (AppPurchase.getInstance().isPurchased(context)) {
            callback.onNextAction();
            return;
        }

        try {
            if (dialog != null && dialog.isShowing()) dialog.dismiss();
            dialog = new PrepareLoadingAdsDialog(context);
            try {
                dialog.setCancelable(false);
                dialog.show();
                AppOpenManager.getInstance().setInterstitialShowing(true);
            } catch (Exception e) {
                assert callback != null;
                callback.onNextAction();
                return;
            }
        } catch (Exception e) {
            dialog = null;
            e.printStackTrace();
        }

        InterstitialAd.load(context, highId, getAdRequest(), new InterstitialAdLoadCallback() {
            @Override
            public void onAdLoaded(@NonNull InterstitialAd mInterstitialAd) {
                if (callback != null) {
                    callback.onInterstitialLoad(mInterstitialAd);
                }
                Log.e("InterHighFloor", "directLoadAndInterstitialHighFloor ==> onAdLoaded high");

                mInterstitialAd.setOnPaidEventListener(adValue -> {
                    Log.e(TAG, "setOnPaidEventListener id " + mInterstitialAd.getAdUnitId());
                    QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(context, adValue, mInterstitialAd.getAdUnitId(), mInterstitialAd.getResponseInfo(), AdType.INTERSTITIAL);

                    try {
                        AppMetrica.reportExternalAdRevenue(adValue, mInterstitialAd);
                    } catch (Exception e) {
                    }
                });

                mInterstitialAd.setFullScreenContentCallback(new FullScreenContentCallback() {
                    @Override
                    public void onAdImpression() {
                        super.onAdImpression();
                        sendAdImpression(context);
                        Log.e(TAG, "directLoadAndInterstitialHighFloor ==> onAdImpression high");
                        Log.e(TAG, "directLoadAndInterstitialHighFloor ==> onAdImpression high ID " + mInterstitialAd.getAdUnitId());


                    }

                    @Override
                    public void onAdDismissedFullScreenContent() {
                        super.onAdDismissedFullScreenContent();
                        Log.e("InterHighFloor", "==> onAdDismissedFullScreenContent high");
                        AppOpenManager.getInstance().setInterstitialShowing(false);
                        SharePreferenceUtils.setLastImpressionInterstitialTime(context);
                        if (callback != null) {
                            if (!openActivityAfterShowInterAds) {
                                callback.onNextAction();
                            }
                            callback.onAdClosed();
                        }
                        if (dialog != null) {
                            dialog.dismiss();
                        }
                    }

                    @Override
                    public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                        super.onAdFailedToShowFullScreenContent(adError);
                        Log.e("InterHighFloor", "==> onAdFailedToShowFullScreenContent high");
                        if (callback != null) {
                            callback.onAdFailedToShow(adError);
                            if (!openActivityAfterShowInterAds) {
                                callback.onNextAction();
                            }

                            if (dialog != null) {
                                dialog.dismiss();
                            }
                        }
                    }

                    @Override
                    public void onAdShowedFullScreenContent() {
                        super.onAdShowedFullScreenContent();
                        Log.e("InterHighFloor", "==> onAdShowedFullScreenContent high");
                        AppOpenManager.getInstance().setInterstitialShowing(true);
                    }

                    @Override
                    public void onAdClicked() {
                        super.onAdClicked();
                        Log.e("InterHighFloor", "==> onAdClicked high");
                        if (disableAdResumeWhenClickAds)
                            AppOpenManager.getInstance().disableAdResumeByClickAction();
                        if (callback != null) {
                            callback.onAdClicked();
                        }
                        QtonzLogEventManager.logClickAdsEvent(context, mInterstitialAd.getAdUnitId());
                    }
                });


                new Handler().postDelayed(() -> {
                    ((AppCompatActivity) context).getLifecycle().addObserver(new LifecycleEventObserver() {
                        @Override
                        public void onStateChanged(@NonNull LifecycleOwner source, @NonNull Lifecycle.Event event) {
                            Log.d("AdDebug", "Lifecycle event: " + event);

                            if (event == Lifecycle.Event.ON_RESUME) {
                                Log.d("AdDebug", "App resumed → try to show ad");

                                if (openActivityAfterShowInterAds && callback != null) {
                                    callback.onNextAction();

                                    new Handler().postDelayed(() -> {
                                        if (dialog != null && dialog.isShowing() && !((Activity) context).isDestroyed()) {
                                            dialog.dismiss();
                                        }
                                    }, 1500);
                                }

                                if (mInterstitialAd != null) {
                                    mInterstitialAd.show((Activity) context);
                                    ((AppCompatActivity) context).getLifecycle().removeObserver(this);
                                } else {
                                    Log.d("AdDebug", "Interstitial not ready");
                                }
                            }
                        }
                    });

                }, 800);


            }

            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                Log.i(TAG, loadAdError.getMessage());
                Log.e("InterHighFloor", "==> onAdFailedToLoad high");
//                if (callback != null) callback.onAdFailedToLoad(loadAdError);

                InterstitialAd.load(context, normalId, getAdRequest(), new InterstitialAdLoadCallback() {
                    @Override
                    public void onAdLoaded(@NonNull InterstitialAd mInterstitialAd) {


                        mInterstitialAd.setOnPaidEventListener(adValue -> {
                            Log.e(TAG, "setOnPaidEventListener id " + mInterstitialAd.getAdUnitId());
                            QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(context, adValue, mInterstitialAd.getAdUnitId(), mInterstitialAd.getResponseInfo(), AdType.INTERSTITIAL);

                            try {
                                AppMetrica.reportExternalAdRevenue(adValue, mInterstitialAd);
                            } catch (Exception e) {
                            }
                        });

                        Log.e("InterHighFloor", "directLoadAndInterstitialHighFloor ==> onAdLoaded normal");

                        if (callback != null) {
                            callback.onInterstitialLoad(mInterstitialAd);
                        }

                        mInterstitialAd.setFullScreenContentCallback(new FullScreenContentCallback() {
                            @Override
                            public void onAdImpression() {
                                super.onAdImpression();
                                sendAdImpression(context);
                                Log.e(TAG, "directLoadAndInterstitialHighFloor ==> onAdImpression Normal");
                                Log.e(TAG, "directLoadAndInterstitialHighFloor ==> onAdImpression Normal ID " + mInterstitialAd.getAdUnitId());

                            }

                            @Override
                            public void onAdDismissedFullScreenContent() {
                                super.onAdDismissedFullScreenContent();
                                Log.e("InterHighFloor", "==> onAdDismissedFullScreenContent normal");
                                AppOpenManager.getInstance().setInterstitialShowing(false);
                                SharePreferenceUtils.setLastImpressionInterstitialTime(context);
                                if (callback != null) {
                                    if (!openActivityAfterShowInterAds) {
                                        callback.onNextAction();
                                    }
                                    callback.onAdClosed();
                                }
                                if (dialog != null) {
                                    dialog.dismiss();
                                }
                            }

                            @Override
                            public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                                super.onAdFailedToShowFullScreenContent(adError);
                                Log.e("InterHighFloor", "==> onAdFailedToShowFullScreenContent normal");
                                if (callback != null) {
                                    callback.onAdFailedToShow(adError);
                                    if (!openActivityAfterShowInterAds) {
                                        callback.onNextAction();
                                    }

                                    if (dialog != null) {
                                        dialog.dismiss();
                                    }
                                }
                            }

                            @Override
                            public void onAdShowedFullScreenContent() {
                                super.onAdShowedFullScreenContent();
                                Log.e("InterHighFloor", "==> onAdShowedFullScreenContent normal");
                                AppOpenManager.getInstance().setInterstitialShowing(true);
                            }

                            @Override
                            public void onAdClicked() {
                                super.onAdClicked();
                                Log.e("InterHighFloor", "==> onAdClicked normal");
                                if (disableAdResumeWhenClickAds)
                                    AppOpenManager.getInstance().disableAdResumeByClickAction();
                                if (callback != null) {
                                    callback.onAdClicked();
                                }
                                QtonzLogEventManager.logClickAdsEvent(context, mInterstitialAd.getAdUnitId());
                            }
                        });

                        new Handler().postDelayed(() -> {
                            if (((AppCompatActivity) context).getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
                                if (openActivityAfterShowInterAds && callback != null) {
                                    callback.onNextAction();
                                    new Handler().postDelayed(() -> {
                                        if (dialog != null && dialog.isShowing() && !((Activity) context).isDestroyed())
                                            dialog.dismiss();
                                    }, 1500);
                                }
                                mInterstitialAd.show((Activity) context);
                            } else {
                                if (dialog != null && dialog.isShowing() && !((Activity) context).isDestroyed())
                                    dialog.dismiss();
                                callback.onAdFailedToShow(new AdError(0, "Show fail in background after show loading ad", "LuanDT"));
                            }
                        }, 800);

                    }

                    @Override
                    public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                        if (dialog != null && dialog.isShowing() && !((Activity) context).isDestroyed())
                            dialog.dismiss();
                        Log.i(TAG, loadAdError.getMessage());
                        Log.e("InterHighFloor", "==> onAdFailedToLoad normal");
                        if (!openActivityAfterShowInterAds) {
                            callback.onNextAction();
                        }
                        if (callback != null) callback.onAdFailedToLoad(loadAdError);

                    }

                });
            }

        });
    }


    public void loadBanner(final Activity mActivity, String id) {
        final FrameLayout adContainer = mActivity.findViewById(R.id.banner_container);
        final ShimmerFrameLayout containerShimmer = mActivity.findViewById(R.id.shimmer_container_banner);
        loadBanner(mActivity, id, adContainer, containerShimmer, null, false, BANNER_INLINE_LARGE_STYLE);
    }

    public void loadBanner(final Activity mActivity, String id, AdCallback callback) {
        final FrameLayout adContainer = mActivity.findViewById(R.id.banner_container);
        final ShimmerFrameLayout containerShimmer = mActivity.findViewById(R.id.shimmer_container_banner);
        loadBanner(mActivity, id, adContainer, containerShimmer, callback, false, BANNER_INLINE_LARGE_STYLE);
    }

    public void preLoadBanner(final Context mActivity, String id, AdCallback callback) {

        preLoadBanner(mActivity, id, callback, false, BANNER_INLINE_LARGE_STYLE);
    }


    public void showBanner(ViewGroup adView, final Activity mActivity) {
        final FrameLayout adContainer = mActivity.findViewById(R.id.banner_container);
        final ShimmerFrameLayout containerShimmer = mActivity.findViewById(R.id.shimmer_container_banner);
        showBanner(adView, adContainer, containerShimmer);
    }


    public void loadBannerSplash(final Activity mActivity, FrameLayout adContainer, ShimmerFrameLayout containerShimmer, String id, AdCallback callback) {
        loadBanner(mActivity, id, adContainer, containerShimmer, callback, false, BANNER_INLINE_LARGE_STYLE);
    }

    public void loadBannerService(final Context mActivity, FrameLayout adContainer, ShimmerFrameLayout containerShimmer, String id, AdCallback callback) {
        loadBannerService(mActivity, id, adContainer, containerShimmer, callback, false, BANNER_INLINE_LARGE_STYLE);
    }


    public void reloadBanner(final Activity mActivity, String id, AdCallback callback, int timeInSecond, boolean isReload) {
        final FrameLayout adContainer = mActivity.findViewById(R.id.banner_container);
        final ShimmerFrameLayout containerShimmer = mActivity.findViewById(R.id.shimmer_container_banner);
        reloadBanner(mActivity, id, adContainer, containerShimmer, callback, false, BANNER_INLINE_LARGE_STYLE, timeInSecond, isReload);
    }

    @Deprecated
    public void loadBanner(final Activity mActivity, String id, Boolean useInlineAdaptive) {
        final FrameLayout adContainer = mActivity.findViewById(R.id.banner_container);
        final ShimmerFrameLayout containerShimmer = mActivity.findViewById(R.id.shimmer_container_banner);
        loadBanner(mActivity, id, adContainer, containerShimmer, null, useInlineAdaptive, BANNER_INLINE_LARGE_STYLE);
    }


    public void loadBannerLarge(final Activity mActivity, String id, FrameLayout adContainer, ShimmerFrameLayout containerShimmer, final AdCallback callback) {
        loadBannerLarges(mActivity, id, adContainer, containerShimmer, callback);
    }


    public void loadInlineBanner(final Activity activity, String id, String inlineStyle) {
        final FrameLayout adContainer = activity.findViewById(R.id.banner_container);
        final ShimmerFrameLayout containerShimmer = activity.findViewById(R.id.shimmer_container_banner);
        loadBanner(activity, id, adContainer, containerShimmer, null, true, inlineStyle);
    }

    @Deprecated
    public void loadBanner(final Activity mActivity, String id, final AdCallback callback, Boolean useInlineAdaptive) {
        final FrameLayout adContainer = mActivity.findViewById(R.id.banner_container);
        final ShimmerFrameLayout containerShimmer = mActivity.findViewById(R.id.shimmer_container_banner);
        loadBanner(mActivity, id, adContainer, containerShimmer, callback, useInlineAdaptive, BANNER_INLINE_LARGE_STYLE);
    }

    public void loadInlineBanner(final Activity activity, String id, String inlineStyle, final AdCallback callback) {
        final FrameLayout adContainer = activity.findViewById(R.id.banner_container);
        final ShimmerFrameLayout containerShimmer = activity.findViewById(R.id.shimmer_container_banner);
        loadBanner(activity, id, adContainer, containerShimmer, callback, true, inlineStyle);
    }

    public void loadCollapsibleBanner(final Activity mActivity, String ids, String gravity, final AdCallback callback) {
        final FrameLayout adContainer = mActivity.findViewById(R.id.banner_container);
        final ShimmerFrameLayout containerShimmer = mActivity.findViewById(R.id.shimmer_container_banner);
        loadCollapsibleBanner(mActivity, ids, gravity, adContainer, containerShimmer, callback);
    }

    public void loadCollapsibleBannerSizeMedium(final Activity mActivity, String ids, String gravity, AdSize sizeBanner, final AdCallback callback) {
        final FrameLayout adContainer = mActivity.findViewById(R.id.banner_container);
        final ShimmerFrameLayout containerShimmer = mActivity.findViewById(R.id.shimmer_container_banner);
        loadCollapsibleAutoSizeMedium(mActivity, ids, gravity, sizeBanner, adContainer, containerShimmer, callback);
    }

    public void loadBannerFragment(final Activity mActivity, String id, final View rootView) {
        final FrameLayout adContainer = rootView.findViewById(R.id.banner_container);
        final ShimmerFrameLayout containerShimmer = rootView.findViewById(R.id.shimmer_container_banner);
        loadBanner(mActivity, id, adContainer, containerShimmer, null, false, BANNER_INLINE_LARGE_STYLE);
    }

    public void loadBannerFragment(final Activity mActivity, String id, final View rootView, final AdCallback callback) {
        final FrameLayout adContainer = rootView.findViewById(R.id.banner_container);
        final ShimmerFrameLayout containerShimmer = rootView.findViewById(R.id.shimmer_container_banner);
        loadBanner(mActivity, id, adContainer, containerShimmer, callback, false, BANNER_INLINE_LARGE_STYLE);
    }

    @Deprecated
    public void loadBannerFragment(final Activity mActivity, String id, final View rootView, Boolean useInlineAdaptive) {
        final FrameLayout adContainer = rootView.findViewById(R.id.banner_container);
        final ShimmerFrameLayout containerShimmer = rootView.findViewById(R.id.shimmer_container_banner);
        loadBanner(mActivity, id, adContainer, containerShimmer, null, useInlineAdaptive, BANNER_INLINE_LARGE_STYLE);
    }

    public void loadInlineBannerFragment(final Activity activity, String id, final View rootView, String inlineStyle) {
        final FrameLayout adContainer = rootView.findViewById(R.id.banner_container);
        final ShimmerFrameLayout containerShimmer = rootView.findViewById(R.id.shimmer_container_banner);
        loadBanner(activity, id, adContainer, containerShimmer, null, true, inlineStyle);
    }

    @Deprecated
    public void loadBannerFragment(final Activity mActivity, String id, final View rootView, final AdCallback callback, Boolean useInlineAdaptive) {
        final FrameLayout adContainer = rootView.findViewById(R.id.banner_container);
        final ShimmerFrameLayout containerShimmer = rootView.findViewById(R.id.shimmer_container_banner);
        loadBanner(mActivity, id, adContainer, containerShimmer, callback, useInlineAdaptive, BANNER_INLINE_LARGE_STYLE);
    }

    public void loadInlineBannerFragment(final Activity activity, String id, final View rootView, String inlineStyle, final AdCallback callback) {
        final FrameLayout adContainer = rootView.findViewById(R.id.banner_container);
        final ShimmerFrameLayout containerShimmer = rootView.findViewById(R.id.shimmer_container_banner);
        loadBanner(activity, id, adContainer, containerShimmer, callback, true, inlineStyle);
    }

    public void loadCollapsibleBannerFragment(final Activity mActivity, String id, final View rootView, String gravity, final AdCallback callback) {
        final FrameLayout adContainer = rootView.findViewById(R.id.banner_container);
        final ShimmerFrameLayout containerShimmer = rootView.findViewById(R.id.shimmer_container_banner);
        loadCollapsibleBanner(mActivity, id, gravity, adContainer, containerShimmer, callback);
    }


    private void loadBanner(final Activity mActivity, String id, final FrameLayout adContainer, final ShimmerFrameLayout containerShimmer, final AdCallback callback, Boolean useInlineAdaptive, String inlineStyle) {
        try {

            if (AppPurchase.getInstance().isPurchased(mActivity)) {
                containerShimmer.setVisibility(View.GONE);
                return;
            }

            if (adContainer != null) {
                adContainer.removeAllViews();
            }

            containerShimmer.setVisibility(View.VISIBLE);
            containerShimmer.startShimmer();
            AdView adView = new AdView(mActivity);
            adView.setAdUnitId(id);
            adContainer.addView(adView);
            Log.e("loadBanner", " --> useInlineAdaptive " + useInlineAdaptive);
            Log.e("loadBanner", " --> inlineStyle " + inlineStyle);

            AdSize adSize = getAdSize(mActivity, useInlineAdaptive, inlineStyle);
            int adHeight;
            if (useInlineAdaptive && inlineStyle.equalsIgnoreCase(BANNER_INLINE_SMALL_STYLE)) {
                Log.e("loadBanner", " --> if ");
                adHeight = MAX_SMALL_INLINE_BANNER_HEIGHT;
            } else {
                Log.e("loadBanner", " --> else " + adSize.getHeight());
                adHeight = adSize.getHeight();
            }

            containerShimmer.getLayoutParams().height = (int) (adHeight * Resources.getSystem().getDisplayMetrics().density + 0.5f);
            adView.setAdSize(adSize);
            adView.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            adView.setAdListener(new AdListener() {
                @Override
                public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                    containerShimmer.stopShimmer();
                    adContainer.setVisibility(View.GONE);
                    containerShimmer.setVisibility(View.GONE);

                    if (callback != null) {
                        callback.onAdFailedToLoad(loadAdError);
                    }
                }


                @Override
                public void onAdLoaded() {
                    Log.d(TAG, "Banner adapter class name: " + adView.getResponseInfo());
                    adView.setOnPaidEventListener(adValue -> {
                        Log.d(TAG, "OnPaidEvent banner:" + adValue.getValueMicros());
                        Log.e(TAG, "loadBanner banner ID:" + adView.getAdUnitId());
                        QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(context, adValue, adView.getAdUnitId(), adView.getResponseInfo(), AdType.BANNER);

                        try {
                            AppMetrica.reportExternalAdRevenue(adValue, adView);
                        } catch (Exception e) {
                        }
                    });

                    containerShimmer.stopShimmer();
                    containerShimmer.setVisibility(View.GONE);
                    adContainer.setVisibility(View.VISIBLE);

                    if (callback != null) {
                        callback.onAdLoaded();
                        callback.onBannerLoaded(adView);
                    }
                }

                @Override
                public void onAdClicked() {
                    super.onAdClicked();

                    QtonzLogEventManager.logClickAdsEvent(context, id);

                    if (disableAdResumeWhenClickAds)
                        AppOpenManager.getInstance().disableAdResumeByClickAction();
                    if (callback != null) {
                        callback.onAdClicked();
                        Log.d(TAG, "onAdClicked");
                    }

                }

                @Override
                public void onAdImpression() {
                    super.onAdImpression();
                    sendAdImpression(context);
                    if (callback != null) {
                        callback.onAdImpression();
                    }

                    Log.d(TAG, "onAdImpression banner:");
                    Log.e(TAG, "loadBanner banner id " + adView.getAdUnitId());


                }
            });

            adView.loadAd(getAdRequest());
        } catch (Exception e) {
        }
    }


    private void loadBannerService(final Context mActivity, String id, final FrameLayout adContainer, final ShimmerFrameLayout containerShimmer, final AdCallback callback, Boolean useInlineAdaptive, String inlineStyle) {
        try {

            if (AppPurchase.getInstance().isPurchased(mActivity)) {
                containerShimmer.setVisibility(View.GONE);
                return;
            }

            if (adContainer != null) {
                adContainer.removeAllViews();
            }

            containerShimmer.setVisibility(View.VISIBLE);
            containerShimmer.startShimmer();
            AdView adView = new AdView(mActivity);
            adView.setAdUnitId(id);
            adContainer.addView(adView);
            AdSize adSize = getAdSizeService(mActivity, useInlineAdaptive, inlineStyle);
            int adHeight;
            if (useInlineAdaptive && inlineStyle.equalsIgnoreCase(BANNER_INLINE_SMALL_STYLE)) {
                adHeight = MAX_SMALL_INLINE_BANNER_HEIGHT;
            } else {
                adHeight = adSize.getHeight();
            }
            containerShimmer.getLayoutParams().height = (int) (adHeight * Resources.getSystem().getDisplayMetrics().density + 0.5f);
            adView.setAdSize(adSize);
            adView.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            adView.setAdListener(new AdListener() {
                @Override
                public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                    containerShimmer.stopShimmer();
                    adContainer.setVisibility(View.GONE);
                    containerShimmer.setVisibility(View.GONE);

                    if (callback != null) {
                        callback.onAdFailedToLoad(loadAdError);
                    }
                }


                @Override
                public void onAdLoaded() {
                    Log.d(TAG, "Banner adapter class name: " + adView.getResponseInfo());

                    adView.setOnPaidEventListener(adValue -> {
                        Log.d(TAG, "loadBannerService banner:" + adValue.getValueMicros());
                        Log.e(TAG, "loadBannerService banner ID:" + adView.getAdUnitId());
                        QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(context, adValue, adView.getAdUnitId(), adView.getResponseInfo(), AdType.BANNER);

                        try {
                            AppMetrica.reportExternalAdRevenue(adValue, adView);
                        } catch (Exception e) {
                        }
                    });

                    containerShimmer.stopShimmer();
                    containerShimmer.setVisibility(View.GONE);
                    adContainer.setVisibility(View.VISIBLE);

                    if (callback != null) {
                        callback.onAdLoaded();
                        callback.onBannerLoaded(adView);
                    }
                }

                @Override
                public void onAdClicked() {
                    super.onAdClicked();

                    QtonzLogEventManager.logClickAdsEvent(context, id);

                    if (disableAdResumeWhenClickAds)
                        AppOpenManager.getInstance().disableAdResumeByClickAction();
                    if (callback != null) {
                        callback.onAdClicked();
                        Log.d(TAG, "onAdClicked");
                    }

                }

                @Override
                public void onAdImpression() {
                    super.onAdImpression();
                    sendAdImpression(context);
                    if (callback != null) {
                        callback.onAdImpression();
                    }

                    Log.e(TAG, "loadBannerService banner ID:" + adView.getAdUnitId());


                }
            });

            adView.loadAd(getAdRequest());
        } catch (Exception e) {
        }
    }


    private void reloadBanner(final Activity mActivity, String id, final FrameLayout adContainer, final ShimmerFrameLayout containerShimmer, final AdCallback callback, Boolean useInlineAdaptive, String inlineStyle, int timeInSecond, boolean isReload) {

        try {
            if (AppPurchase.getInstance().isPurchased(mActivity)) {
                containerShimmer.setVisibility(View.GONE);
                return;
            }
            if (adContainer != null) {
                adContainer.removeAllViews();
            }
            containerShimmer.setVisibility(View.VISIBLE);
            containerShimmer.startShimmer();

            AdView adView = new AdView(mActivity);
            adView.setAdUnitId(id);

            adContainer.addView(adView);
            AdSize adSize = getAdSize(mActivity, useInlineAdaptive, inlineStyle);
            int adHeight;
            if (useInlineAdaptive && inlineStyle.equalsIgnoreCase(BANNER_INLINE_SMALL_STYLE)) {
                adHeight = MAX_SMALL_INLINE_BANNER_HEIGHT;
            } else {
                adHeight = adSize.getHeight();
            }
            containerShimmer.getLayoutParams().height = (int) (adHeight * Resources.getSystem().getDisplayMetrics().density + 0.5f);
            adView.setAdSize(adSize);
            adView.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            adView.setAdListener(new AdListener() {
                @Override
                public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                    containerShimmer.stopShimmer();
                    adContainer.setVisibility(View.GONE);
                    containerShimmer.setVisibility(View.GONE);

                    if (callback != null) {
                        callback.onAdFailedToLoad(loadAdError);
                    }
                }


                @Override
                public void onAdLoaded() {

                    Log.d(TAG, "Banner adapter class name: " + adView.getResponseInfo());

                    adView.setOnPaidEventListener(adValue -> {
                        Log.d(TAG, "reloadBanner banner:" + adValue.getValueMicros());
                        Log.e(TAG, "reloadBanner banner ID:" + adView.getAdUnitId());
                        QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(context, adValue, adView.getAdUnitId(), adView.getResponseInfo(), AdType.BANNER);

                        try {
                            AppMetrica.reportExternalAdRevenue(adValue, adView);
                        } catch (Exception e) {
                        }
                    });


                    containerShimmer.stopShimmer();
                    containerShimmer.setVisibility(View.GONE);
                    adContainer.setVisibility(View.VISIBLE);


                    if (callback != null) {
                        callback.onAdLoaded();
                        callback.onBannerLoaded(adView);
                    }


                    if (isReload) {
                        reloadAdEvery30Seconds(adView, timeInSecond);
                    }
                }


                @Override
                public void onAdClicked() {
                    super.onAdClicked();
                    if (disableAdResumeWhenClickAds)
                        AppOpenManager.getInstance().disableAdResumeByClickAction();
                    if (callback != null) {
                        callback.onAdClicked();
                        Log.d(TAG, "onAdClicked");
                    }
                    QtonzLogEventManager.logClickAdsEvent(context, id);
                }

                @Override
                public void onAdImpression() {
                    super.onAdImpression();
                    sendAdImpression(context);
                    if (callback != null) {
                        callback.onAdImpression();
                    }


                }
            });


            adView.loadAd(getAdRequest());
        } catch (Exception e) {
        }
    }

    CountDownTimer countDownTimer;

    private void reloadAdEvery30Seconds(AdView adView, int timeInSecond) {

        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        countDownTimer = new CountDownTimer(timeInSecond * 1000, 1000) {
            public void onTick(long millisUntilFinished) {
            }

            public void onFinish() {
                Log.d(TAG, "Reloading banner ad..." + " --> " + adView.getAdUnitId());
                if (adView != null && adView.getAdUnitId() != null) {
                    adView.loadAd(getAdRequest()); // Reload the ad
                }
            }
        };
        countDownTimer.start();
    }

    private void loadBannerLarges(final Activity mActivity, String id, final FrameLayout adContainer, final ShimmerFrameLayout containerShimmer, final AdCallback callback) {
        try {

            if (AppPurchase.getInstance().isPurchased(mActivity)) {
                containerShimmer.setVisibility(View.GONE);
                return;
            }

            if (adContainer != null) {
                adContainer.removeAllViews();
            }

            containerShimmer.setVisibility(View.VISIBLE);
            containerShimmer.startShimmer();

            AdView adView = new AdView(mActivity);
            adView.setAdUnitId(id);
            adContainer.addView(adView);
            adView.setAdSize(AdSize.LARGE_BANNER);
            adView.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            adView.setAdListener(new AdListener() {
                @Override
                public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                    containerShimmer.stopShimmer();
                    adContainer.setVisibility(View.GONE);
                    containerShimmer.setVisibility(View.GONE);

                    if (callback != null) {
                        callback.onAdFailedToLoad(loadAdError);
                    }
                }


                @Override
                public void onAdLoaded() {
                    Log.d(TAG, "Banner adapter class name: " + adView.getResponseInfo());

                    adView.setOnPaidEventListener(adValue -> {

                        Log.d(TAG, "loadBannerLarges banner:" + adValue.getValueMicros());
                        Log.e(TAG, "loadBannerLarges banner ID:" + adView.getAdUnitId());
                        QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(context, adValue, adView.getAdUnitId(), adView.getResponseInfo(), AdType.BANNER);
                        try {
                            AppMetrica.reportExternalAdRevenue(adValue, adView);
                        } catch (Exception e) {
                        }
                    });

                    containerShimmer.stopShimmer();
                    containerShimmer.setVisibility(View.GONE);
                    adContainer.setVisibility(View.VISIBLE);

                    if (callback != null) {
                        callback.onAdLoaded();
                        callback.onBannerLoaded(adView);
                    }
                }

                @Override
                public void onAdClicked() {
                    super.onAdClicked();
                    if (disableAdResumeWhenClickAds)
                        AppOpenManager.getInstance().disableAdResumeByClickAction();
                    if (callback != null) {
                        callback.onAdClicked();
                        Log.d(TAG, "onAdClicked");
                    }
                    QtonzLogEventManager.logClickAdsEvent(context, id);
                }

                @Override
                public void onAdImpression() {
                    super.onAdImpression();
                    sendAdImpression(context);
                    if (callback != null) {
                        callback.onAdImpression();
                    }

                }
            });

            adView.loadAd(getAdRequest());
        } catch (Exception e) {
        }
    }

    public void loadCollapsibleBanner(final Activity mActivity, String id, String gravity, final FrameLayout adContainer, final ShimmerFrameLayout containerShimmer, final AdCallback callback) {
        try {
            if (AppPurchase.getInstance().isPurchased(mActivity)) {
                containerShimmer.setVisibility(View.GONE);
                return;
            }

            containerShimmer.setVisibility(View.VISIBLE);
            containerShimmer.startShimmer();
            if (adContainer != null) {
                adContainer.removeAllViews();
            }

            AdView adView = new AdView(mActivity);
            adView.setAdUnitId(id);
            assert adContainer != null;
            adContainer.addView(adView);
            AdSize adSize = getAdSize(mActivity, false, "");
            containerShimmer.getLayoutParams().height = (int) (adSize.getHeight() * Resources.getSystem().getDisplayMetrics().density + 0.5f);
            adView.setAdSize(adSize);
            adView.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
//            adView.loadAd(getAdRequestForCollapsibleBanner(gravity));

            Bundle bundle = new Bundle();

            if (!isTCFCheck().isEmpty()) {
                if (String.valueOf(isTCFCheck().charAt(0)).equals("0")) {
                    bundle.putString("npa", "1");
                }
                bundle.putString("IABTCF_TCString", isTCFCheckString());
            }
            bundle.putString("collapsible", gravity);

            AdRequest.Builder builder = new AdRequest.Builder();
            builder.addNetworkExtrasBundle(AdMobAdapter.class, bundle);
            adView.loadAd(builder.build());

            adView.setAdListener(new AdListener() {

                @Override
                public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                    super.onAdFailedToLoad(loadAdError);
                    containerShimmer.stopShimmer();
                    adContainer.setVisibility(View.GONE);
                    containerShimmer.setVisibility(View.GONE);
                    if (callback != null) {
                        callback.onAdFailedToLoad(loadAdError);
                    }
                }

                @Override
                public void onAdLoaded() {
                    Log.d(TAG, "Banner adapter class name: " + adView.getResponseInfo());
                    Log.d(TAG, "Banner adapter class name: " + "onAdLoaded");

                    Log.e(TAG, "loadCollapsibleBanner ==> onAdImpression");
                    Log.e(TAG, "loadCollapsibleBanner ==> onAdImpression ID: " + adView.getAdUnitId());

                    adView.setOnPaidEventListener(adValue -> {
                        QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(context, adValue, adView.getAdUnitId(), adView.getResponseInfo(), AdType.BANNER);

                        try {
                            AppMetrica.reportExternalAdRevenue(adValue, adView);
                        } catch (Exception e) {
                        }
                    });

                    containerShimmer.stopShimmer();
                    containerShimmer.setVisibility(View.GONE);
                    adContainer.setVisibility(View.VISIBLE);

                    if (callback != null) {
                        callback.onAdLoaded();
                        callback.onBannerLoaded(adView);
                    }
                }

                @Override
                public void onAdClicked() {
                    super.onAdClicked();
                    if (disableAdResumeWhenClickAds)
                        AppOpenManager.getInstance().disableAdResumeByClickAction();
                    QtonzLogEventManager.logClickAdsEvent(context, id);
                    if (callback != null) {
                        callback.onAdClicked();
                    }
                }

                @Override
                public void onAdImpression() {
                    super.onAdImpression();
                    sendAdImpression(context);
                    if (callback != null) {
                        callback.onAdImpression();
                    }


                }
            });
        } catch (Exception e) {
        }
    }

    private void loadCollapsibleAutoSizeMedium(final Activity mActivity, String id, String gravity, AdSize sizeBanner, final FrameLayout adContainer, final ShimmerFrameLayout containerShimmer, final AdCallback callback) {
        try {
            if (AppPurchase.getInstance().isPurchased(mActivity)) {
                containerShimmer.setVisibility(View.GONE);
                return;
            }

            containerShimmer.setVisibility(View.VISIBLE);
            containerShimmer.startShimmer();
            if (adContainer != null) {
                adContainer.removeAllViews();
            }

            AdView adView = new AdView(mActivity);
            adView.setAdUnitId(id);
            adContainer.addView(adView);
            AdSize adSize = sizeBanner;
            containerShimmer.getLayoutParams().height = (int) (adSize.getHeight() * Resources.getSystem().getDisplayMetrics().density + 0.5f);
            adView.setAdSize(adSize);
            adView.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            adView.loadAd(getAdRequestForCollapsibleBanner(gravity));
            adView.setAdListener(new AdListener() {

                @Override
                public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                    super.onAdFailedToLoad(loadAdError);
                    containerShimmer.stopShimmer();
                    adContainer.setVisibility(View.GONE);
                    containerShimmer.setVisibility(View.GONE);
                    if (callback != null) {
                        callback.onAdFailedToLoad(loadAdError);
                    }
                }

                @Override
                public void onAdLoaded() {
                    Log.d(TAG, "Banner adapter class name: " + adView.getResponseInfo());

                    Log.e(TAG, "loadCollapsibleAutoSizeMedium onAdLoaded");
                    Log.e(TAG, "loadCollapsibleAutoSizeMedium onAdLoaded ID: " + adView.getAdUnitId());

                    adView.setOnPaidEventListener(adValue -> {
                        QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(context, adValue, adView.getAdUnitId(), adView.getResponseInfo(), AdType.BANNER);

                        try {
                            AppMetrica.reportExternalAdRevenue(adValue, adView);
                        } catch (Exception e) {
                        }
                    });

                    containerShimmer.stopShimmer();
                    containerShimmer.setVisibility(View.GONE);
                    adContainer.setVisibility(View.VISIBLE);

                    if (callback != null) {
                        callback.onAdLoaded();
                        callback.onBannerLoaded(adView);
                    }
                }

                @Override
                public void onAdClicked() {
                    super.onAdClicked();
                    if (disableAdResumeWhenClickAds)
                        AppOpenManager.getInstance().disableAdResumeByClickAction();
                    QtonzLogEventManager.logClickAdsEvent(context, id);
                    if (callback != null) {
                        callback.onAdClicked();
                    }
                }

                @Override
                public void onAdImpression() {
                    super.onAdImpression();
                    sendAdImpression(context);
                    if (callback != null) {
                        callback.onAdImpression();
                    }

                }
            });
        } catch (Exception e) {
        }
    }

    private void loadInlineAdaptiveBanner(final Activity mActivity, String id, AdCallback adCallback) {
        @SuppressLint("VisibleForTests") AdSize adSize = AdSize.getCurrentOrientationInlineAdaptiveBannerAdSize(mActivity, 320);
        AdView bannerView = new AdView(mActivity);
        bannerView.setAdUnitId(id);
        bannerView.setAdSize(adSize);
        bannerView.setAdListener(new AdListener() {
            @Override
            public void onAdLoaded() {
                super.onAdLoaded();
                adCallback.onAdLoaded();
            }

            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                super.onAdFailedToLoad(loadAdError);
                adCallback.onAdFailedToLoad(loadAdError);
            }
        });
        bannerView.loadAd(getAdRequest());
    }

    @SuppressLint("VisibleForTests")
    private AdSize getAdSize(Context mActivity, Boolean useInlineAdaptive, String inlineStyle) {
        // Step 2 - Determine the screen width (less decorations) to use for the ad width.
//        Display display = QtonzAd.getInstance().context.getWindowManager().getDefaultDisplay();
        WindowManager windowManager = (WindowManager) mActivity.getSystemService(Context.WINDOW_SERVICE);

        Display display = windowManager.getDefaultDisplay();
        DisplayMetrics outMetrics = new DisplayMetrics();
        display.getMetrics(outMetrics);

        float widthPixels = outMetrics.widthPixels;
        float density = outMetrics.density;

        int adWidth = (int) (widthPixels / density);

        // Step 3 - Get adaptive ad size and return for setting on the ad view.
        if (useInlineAdaptive) {
            if (inlineStyle.equalsIgnoreCase(BANNER_INLINE_LARGE_STYLE)) {
                Log.e("loadBanner", " --> useInlineAdaptive ads " + inlineStyle);
                return AdSize.getCurrentOrientationInlineAdaptiveBannerAdSize(mActivity, adWidth);
            } else {
                Log.e("loadBanner", " --> useInlineAdaptive else  " + inlineStyle);
                return AdSize.getInlineAdaptiveBannerAdSize(adWidth, MAX_SMALL_INLINE_BANNER_HEIGHT);
            }
        }

        return AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(mActivity, adWidth);
//        return AdSize.BANNER;

    }

    @SuppressLint("VisibleForTests")
    private AdSize getAdSizeService(Context mActivity, Boolean useInlineAdaptive, String inlineStyle) {
        // Step 2 - Determine the screen width (less decorations) to use for the ad width.
        WindowManager windowManager = (WindowManager) mActivity.getSystemService(Context.WINDOW_SERVICE);
        Display display = windowManager.getDefaultDisplay();
        DisplayMetrics outMetrics = new DisplayMetrics();
        display.getMetrics(outMetrics);

        float widthPixels = outMetrics.widthPixels;
        float density = outMetrics.density;

        int adWidth = (int) (widthPixels / density);

        // Step 3 - Get adaptive ad size and return for setting on the ad view.
        if (useInlineAdaptive) {
            if (inlineStyle.equalsIgnoreCase(BANNER_INLINE_LARGE_STYLE)) {
                return AdSize.getCurrentOrientationInlineAdaptiveBannerAdSize(mActivity, adWidth);
            } else {
                return AdSize.getInlineAdaptiveBannerAdSize(adWidth, MAX_SMALL_INLINE_BANNER_HEIGHT);
            }
        }

        return AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(mActivity, adWidth);
//        return AdSize.BANNER;
    }


    private AdRequest getAdRequestForCollapsibleBanner(String gravity) {
        Bundle bundle = new Bundle();

        if (!isTCFCheck().isEmpty()) {
            if (String.valueOf(isTCFCheck().charAt(0)).equals("0")) {
                bundle.putString("npa", "1");
            }
            bundle.putString("IABTCF_TCString", isTCFCheckString());
        }

        bundle.putString("collapsible", gravity);


        AdRequest adRequest = new AdRequest.Builder().addNetworkExtrasBundle(AdMobAdapter.class, bundle).build();
        return adRequest;
    }

    public void loadNative(final Activity mActivity, String id) {
        final FrameLayout frameLayout = mActivity.findViewById(R.id.fl_adplaceholder);
        final ShimmerFrameLayout containerShimmer = mActivity.findViewById(R.id.shimmer_container_native);
        loadNative(mActivity, containerShimmer, frameLayout, id, R.layout.custom_native_admob_free_size);
    }

    public void loadNativeFragment(final Activity mActivity, String id, View parent) {
        final FrameLayout frameLayout = parent.findViewById(R.id.fl_adplaceholder);
        final ShimmerFrameLayout containerShimmer = parent.findViewById(R.id.shimmer_container_native);
        loadNative(mActivity, containerShimmer, frameLayout, id, R.layout.custom_native_admob_free_size);
    }

    public void loadSmallNative(final Activity mActivity, String adUnitId) {
        final FrameLayout frameLayout = mActivity.findViewById(R.id.fl_adplaceholder);
        final ShimmerFrameLayout containerShimmer = mActivity.findViewById(R.id.shimmer_container_native);
        loadNative(mActivity, containerShimmer, frameLayout, adUnitId, R.layout.custom_native_admob_medium);
    }

    public void loadSmallNativeFragment(final Activity mActivity, String adUnitId, View parent) {
        final FrameLayout frameLayout = parent.findViewById(R.id.fl_adplaceholder);
        final ShimmerFrameLayout containerShimmer = parent.findViewById(R.id.shimmer_container_native);
        loadNative(mActivity, containerShimmer, frameLayout, adUnitId, R.layout.custom_native_admob_medium);
    }

    public void loadNativeAd(Context context, String id, final AdCallback callback) {
        AtomicReference<NativeAd> currentNativeAd = new AtomicReference<>();

        if (AppPurchase.getInstance().isPurchased(context)) {
            if (callback != null) {
                callback.onAdFailedToLoad(new LoadAdError(101, "isPremumUser", null, null, null));
            }
            return;
        }


        new Thread(() -> {
            NativeAdOptions adOptions = new NativeAdOptions.Builder()
                    .setVideoOptions(new VideoOptions.Builder().setStartMuted(true).build())
                    .setRequestMultipleImages(false) // speeds up
                    .build();

            AdLoader adLoader = new AdLoader.Builder(context, id)
                    .forNativeAd(nativeAd -> {
                        // Destroy previous ad
                        NativeAd oldAd = currentNativeAd.get();
                        if (oldAd != null) {
                            oldAd.destroy();
                        }
                        currentNativeAd.set(nativeAd);
                        nativeAd.setOnPaidEventListener(adValue -> {
                            QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(
                                    context, adValue,
                                    id,
                                    nativeAd.getResponseInfo(),
                                    AdType.NATIVE
                            );

                            try {
                                AppMetrica.reportExternalAdRevenue(adValue, nativeAd);
                            } catch (Exception e) {
                            }
                        });


                        callback.onUnifiedNativeAdLoaded(nativeAd);
                        Log.d(TAG, "Ad loaded successfully");
                    })
                    .withAdListener(new AdListener() {
                        @Override
                        public void onAdFailedToLoad(LoadAdError error) {
                            Log.e(TAG, "Ad failed to load: " + error.getCode() + ", " + error.getMessage());
                            callback.onAdFailedToLoad(error);
                        }

                        @Override
                        public void onAdImpression() {
                            super.onAdImpression();
                            sendAdImpression(context);
                            if (callback != null) {
                                callback.onAdImpression();
                            }
                        }

                        @Override
                        public void onAdClicked() {
                            super.onAdClicked();
                            Log.d(TAG, "Native ad clicked: " + id);
                            if (callback != null) {
                                callback.onAdClicked();
                            }
                            if (disableAdResumeWhenClickAds) {
                                AppOpenManager.getInstance().disableAdResumeByClickAction();
                            }
                            QtonzLogEventManager.logClickAdsEvent(context, id);
                        }
                    })
                    .withNativeAdOptions(adOptions)
                    .build();

            // Check if ad is already loading
            adLoader.loadAd(getAdRequest());
        }).start();




    }

    public void loadNativeAds(Context context, String id, final AdCallback callback, int countAd) {
        final NativeAd[] currentNativeAdHolder = new NativeAd[1]; // workaround for final requirement

        if (AppPurchase.getInstance().isPurchased(context)) {
            callback.onAdClosed();
            return;
        }

        NativeAdOptions adOptions = new NativeAdOptions.Builder()
                .setVideoOptions(new VideoOptions.Builder().setStartMuted(true).build())
                .setRequestMultipleImages(false) // speeds up
                .build();

        AdLoader adLoader = new AdLoader.Builder(context, id)
                .forNativeAd(nativeAd -> {

                    nativeAd.setOnPaidEventListener(adValue -> {
                        Log.d(TAG, "loadNativeAd onAdImpression OnPaidEvent " + adValue.getValueMicros());
                        QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(
                                context, adValue,
                                id,
                                nativeAd.getResponseInfo(),
                                AdType.NATIVE
                        );


                        try {
//                            QtonzAppFlyerLogEventManager.appMetricSendRevanue(adValue,nativeAd,null,null,null)
                            AppMetrica.reportExternalAdRevenue(adValue, nativeAd);
                        } catch (Exception e) {
                        }
                    });

                    currentNativeAdHolder[0] = nativeAd;
                    if (callback != null) callback.onUnifiedNativeAdLoaded(nativeAd);

                })
                .withAdListener(new AdListener() {
                    @Override
                    public void onAdImpression() {
                        super.onAdImpression();
                        sendAdImpression(context);
                        if (callback != null) callback.onAdImpression();

                        Log.e(TAG, "loadNativeAds ==> onAdImpression");
                        Log.e(TAG, "loadNativeAds ==> onAdImpression ID: " + id);


                    }

                    @Override
                    public void onAdFailedToLoad(LoadAdError error) {
                        if (callback != null) callback.onAdFailedToLoad(error);
                    }

                    @Override
                    public void onAdClicked() {
                        super.onAdClicked();
                        Log.d(TAG, "Native ad clicked: " + id);
                        if (disableAdResumeWhenClickAds)
                            AppOpenManager.getInstance().disableAdResumeByClickAction();

                        if (callback != null) callback.onAdClicked();
                        QtonzLogEventManager.logClickAdsEvent(context, id);
                    }
                })
                .withNativeAdOptions(adOptions)
                .build();

        adLoader.loadAds(getAdRequest(), countAd);
    }



    private void loadNative(final Context context, final ShimmerFrameLayout containerShimmer, final FrameLayout frameLayout, final String id, final int layout) {

        final NativeAd[] currentNativeAdHolder = new NativeAd[1]; // workaround for final requirement
        if (AppPurchase.getInstance().isPurchased(context)) {
            containerShimmer.setVisibility(View.GONE);
            return;
        }

        frameLayout.removeAllViews();
        frameLayout.setVisibility(View.GONE);
        containerShimmer.setVisibility(View.VISIBLE);
        containerShimmer.startShimmer();

        NativeAdOptions adOptions = new NativeAdOptions.Builder()
                .setVideoOptions(new VideoOptions.Builder().setStartMuted(true).build())
                .setRequestMultipleImages(false) // speeds up
                .build();

        AdLoader adLoader = new AdLoader.Builder(context, id).forNativeAd(new NativeAd.OnNativeAdLoadedListener() {


            @Override
            public void onNativeAdLoaded(@NonNull NativeAd nativeAd) {
                Log.e(TAG, "loadNative ==> onAdImpression");
                Log.e(TAG, "loadNative ==> onAdImpression ID " + id);
                nativeAd.setOnPaidEventListener(adValue -> {
                    Log.d(TAG, "loadNativeAd onAdImpression OnPaidEvent " + adValue.getValueMicros());
                    QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(
                            context, adValue,
                            id,
                            nativeAd.getResponseInfo(),
                            AdType.NATIVE
                    );
                    try {
                        AppMetrica.reportExternalAdRevenue(adValue, nativeAd);
                    } catch (Exception e) {
                    }

                });
                currentNativeAdHolder[0] = nativeAd;
                containerShimmer.stopShimmer();
                containerShimmer.setVisibility(View.GONE);
                frameLayout.setVisibility(View.VISIBLE);


                @SuppressLint("InflateParams") NativeAdView adView = (NativeAdView) LayoutInflater.from(context).inflate(layout, null);
                populateUnifiedNativeAdView(nativeAd, adView);
                frameLayout.removeAllViews();
                frameLayout.addView(adView);
            }


        }).withAdListener(new AdListener() {

            @Override
            public void onAdImpression() {
                super.onAdImpression();
                sendAdImpression(context);

            }

            @Override
            public void onAdFailedToLoad(LoadAdError error) {
                containerShimmer.stopShimmer();
                containerShimmer.setVisibility(View.GONE);
                frameLayout.setVisibility(View.GONE);
            }

            @Override
            public void onAdClicked() {
                super.onAdClicked();
                Log.d(TAG, "Native ad clicked: " + id);
                if (disableAdResumeWhenClickAds)
                    AppOpenManager.getInstance().disableAdResumeByClickAction();
                QtonzLogEventManager.logClickAdsEvent(context, id);
            }
        }).withNativeAdOptions(adOptions).build();

        adLoader.loadAd(getAdRequest());
    }


    public void loadNativeAdsFullScreen(Context context, String id, final AdCallback callback) {
        Log.e("loadNativeAdsFullScreen", " => call");
        if (AppPurchase.getInstance().isPurchased(context)) {
            return;
        }
        NativeAdOptions adOptions = new NativeAdOptions.Builder()
                .setVideoOptions(new VideoOptions.Builder().setStartMuted(true).build())
                .setRequestMultipleImages(false) // speeds up
                .build();

        final NativeAd[] currentNativeAdHolder = new NativeAd[1]; // workaround for final requirement
        AdLoader adLoader = new AdLoader.Builder(context, id).forNativeAd(new NativeAd.OnNativeAdLoadedListener() {

                    @Override
                    public void onNativeAdLoaded(@NonNull NativeAd nativeAd) {
                        Log.e(TAG, "loadNativeAdsFullScreen onAdImpression: ");
                        Log.e(TAG, "loadNativeAdsFullScreen onAdImpression: ID" + id);
                        nativeAd.setOnPaidEventListener(adValue -> {
                            QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(
                                    context, adValue,
                                    id,
                                    nativeAd.getResponseInfo(),
                                    AdType.NATIVE
                            );
                            try {
                                AppMetrica.reportExternalAdRevenue(adValue, nativeAd);
                            } catch (Exception e) {
                            }
                        });

                        currentNativeAdHolder[0] = nativeAd;
                        callback.onUnifiedNativeAdLoaded(nativeAd);


                    }
                }).withAdListener(new AdListener() {

                    @Override
                    public void onAdImpression() {
                        super.onAdImpression();
                        sendAdImpression(context);
                        if (callback != null) {
                            callback.onAdImpression();
                        }


                    }

                    @Override
                    public void onAdFailedToLoad(LoadAdError error) {
                        callback.onAdFailedToLoad(error);
                    }

                    @Override
                    public void onAdClicked() {
                        super.onAdClicked();
                        Log.d(TAG, "Native ad clicked: " + id);
                        if (disableAdResumeWhenClickAds)
                            AppOpenManager.getInstance().disableAdResumeByClickAction();
                        if (callback != null) {
                            callback.onAdClicked();
                        }
                        QtonzLogEventManager.logClickAdsEvent(context, id);
                    }
                })
                .withNativeAdOptions(adOptions)
                .build();
        adLoader.loadAd(getAdRequest());

    }

    public void loadNativeAdsFullScreen(final Context context, final ShimmerFrameLayout containerShimmer, final FrameLayout frameLayout, final String id, final int adMoblayout, final int fbMoblayout, final AdCallback callback) {
        if (AppPurchase.getInstance().isPurchased(context)) {
            containerShimmer.setVisibility(View.GONE);
            return;
        }
        frameLayout.removeAllViews();
        frameLayout.setVisibility(View.GONE);
        containerShimmer.setVisibility(View.VISIBLE);
        containerShimmer.startShimmer();

        NativeAdOptions adOptions = new NativeAdOptions.Builder()
                .setVideoOptions(new VideoOptions.Builder().setStartMuted(true).build())
                .setRequestMultipleImages(false) // speeds up
                .build();


        AdLoader adLoader = new AdLoader.Builder(context, id).forNativeAd(nativeAd -> {
            containerShimmer.stopShimmer();
            containerShimmer.setVisibility(View.GONE);
            frameLayout.setVisibility(View.VISIBLE);

            nativeAd.setOnPaidEventListener(adValue -> {
                QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(
                        context, adValue,
                        id,
                        nativeAd.getResponseInfo(),
                        AdType.NATIVE
                );
                try {
                    AppMetrica.reportExternalAdRevenue(adValue, nativeAd);
                } catch (Exception e) {
                }
            });

            NativeAdView adView = null;

            try {
                // Check if the mediation adapter is Facebook
                if (nativeAd.getResponseInfo().getMediationAdapterClassName().equalsIgnoreCase("com.google.ads.mediation.facebook.FacebookAdapter")) {
                    // Facebook mediation adapter is being used
                    adView = (NativeAdView) LayoutInflater.from(context).inflate(fbMoblayout, null);

                } else {
                    adView = (NativeAdView) LayoutInflater.from(context).inflate(adMoblayout, null);
                }
            } catch (Exception e) {
                adView = (NativeAdView) LayoutInflater.from(context).inflate(adMoblayout, null);
            }


            populateUnifiedNativeAdView(nativeAd, adView);
            frameLayout.removeAllViews();
            frameLayout.addView(adView);
        }).withAdListener(new AdListener() {
            @Override
            public void onAdFailedToLoad(LoadAdError error) {
                containerShimmer.stopShimmer();
                containerShimmer.setVisibility(View.GONE);
                frameLayout.setVisibility(View.GONE);
            }

            @Override
            public void onAdImpression() {
                super.onAdImpression();
                sendAdImpression(context);
            }

            @Override
            public void onAdClicked() {
                super.onAdClicked();
                Log.d(TAG, "Native ad clicked: " + id);
                if (disableAdResumeWhenClickAds)
                    AppOpenManager.getInstance().disableAdResumeByClickAction();
                if (callback != null) {
                    callback.onAdClicked();
                }
                QtonzLogEventManager.logClickAdsEvent(context, id);
            }
        }).withNativeAdOptions(adOptions).build();


        adLoader.loadAds(getAdRequest(), 5);
    }


    boolean i = false;
    boolean j = false;
    boolean k = false;

    private ApNativeAd m;
    private ApNativeAd l;

    public void loadNative3SameTime(Activity activity, String ID_NATIVE_PRIORITY, String ID_NATIVE_MEDIUM, String ID_NATIVE_NORMAL, int layout, final AdCallback adCallback) {
        this.i = false;
        this.j = false;
        this.k = false;
        this.m = null;
        this.l = null;
        loadNativeAdResultCallback(activity, ID_NATIVE_PRIORITY, layout, new AdCallback() {
            @Override
            public void onAdClicked() {
                super.onAdClicked();
                adCallback.onAdClicked();
            }

            @Override
            public void onAdFailedToLoad(@Nullable LoadAdError apAdError) {
                super.onAdFailedToLoad(apAdError);
                Log.e(TAG, "onAdFailedToLoad: loadAdNative3Sametime priority - " + apAdError.getMessage());
                if (j) {
                    if (m != null) {
                        adCallback.onNativeAdLoaded(m);
                        return;
                    } else if (k) {
                        if (l != null) {
                            adCallback.onNativeAdLoaded(l);
                            return;
                        } else {
                            adCallback.onAdFailedToLoad(apAdError);
                            return;
                        }
                    } else {
                        i = true;
                        return;
                    }
                }
                i = true;
            }


            @Override
            public void onNativeAdLoaded(ApNativeAd apNativeAd) {
                super.onNativeAdLoaded(apNativeAd);
                Log.d(TAG, "onNativeAdLoaded: loadAdNative3Sametime priority");
                adCallback.onNativeAdLoaded(apNativeAd);
            }
        });
        loadNativeAdResultCallback(activity, ID_NATIVE_MEDIUM, layout, new AdCallback() {
            @Override
            public void onAdClicked() {
                super.onAdClicked();
                adCallback.onAdClicked();
            }

            @Override
            public void onAdFailedToLoad(@Nullable LoadAdError apAdError) {
                super.onAdFailedToLoad(apAdError);

                Log.e(TAG, "onAdFailedToLoad: loadAdNative3Sametime medium - " + apAdError.getMessage());
                if (i && k) {
                    if (l != null) {
                        adCallback.onNativeAdLoaded(l);
                        return;
                    } else {
                        adCallback.onAdFailedToLoad(apAdError);
                        return;
                    }
                }
                m = null;
                j = true;
            }


            @Override
            public void onNativeAdLoaded(ApNativeAd apNativeAd) {
                super.onNativeAdLoaded(apNativeAd);
                Log.d(TAG, "onNativeAdLoaded: loadAdNative3Sametime medium");
                if (i) {
                    adCallback.onNativeAdLoaded(apNativeAd);
                    return;
                }
                m = apNativeAd;
                j = true;
            }
        });
        loadNativeAdResultCallback(activity, ID_NATIVE_NORMAL, layout, new AdCallback() {
            @Override
            public void onAdClicked() {
                super.onAdClicked();
                adCallback.onAdClicked();
            }

            @Override
            public void onAdFailedToLoad(@Nullable LoadAdError adError) {
                super.onAdFailedToLoad(adError);
                Log.e(TAG, "onAdFailedToLoad: loadAdNative3Sametime normal - " + adError.getMessage());
                if (i && j && m == null) {
                    adCallback.onAdFailedToLoad(adError);
                    return;
                }
                l = null;
                k = true;
            }


            @Override
            public void onNativeAdLoaded(ApNativeAd apNativeAd) {
                super.onNativeAdLoaded(apNativeAd);
                Log.d(TAG, "onNativeAdLoaded: loadAdNative3Sametime normal");
                if (i && j && m == null) {
                    adCallback.onNativeAdLoaded(apNativeAd);
                    return;
                }
                l = apNativeAd;
                k = true;
            }
        });
    }


    public void loadNativePriorityAlternate(final Activity activity, String ID_NATIVE_PRIORITY, final String ID_NATIVE_NORMAL, final int layout, final AdCallback adCallback) {
        loadNativeAdResultCallback(activity, ID_NATIVE_PRIORITY, layout, new AdCallback() {

            @Override
            public void onAdClicked() {
                super.onAdClicked();
                Log.d(TAG, "Native ad clicked: 2");
                adCallback.onAdClicked();
            }

            @Override
            public void onAdImpression() {
                super.onAdImpression();
                Log.d(TAG, "Native ad onAdImpression: 4");
                adCallback.onAdImpression();

            }

            @Override
            public void onAdFailedToLoad(@Nullable LoadAdError apAdError) {
                super.onAdFailedToLoad(apAdError);
                Log.e(TAG, "onAdFailedToLoad: loadAdNativeLanguageAlternate priority - " + apAdError.getMessage());
                loadNativeAdResultCallback(activity, ID_NATIVE_NORMAL, layout, new AdCallback() {
                    @Override
                    public void onAdFailedToLoad(@Nullable LoadAdError apAdError2) {
                        super.onAdFailedToLoad(apAdError2);
                        Log.e(TAG, "onAdFailedToLoad: loadAdNativeLanguageAlternate normal - " + apAdError2.getMessage());
                        adCallback.onAdFailedToLoad(apAdError2);
                    }

                    @Override
                    public void onAdClicked() {
                        super.onAdClicked();
                        Log.d(TAG, "Native ad clicked: 4");
                        adCallback.onAdClicked();
                    }

                    @Override
                    public void onAdImpression() {
                        super.onAdImpression();
                        Log.d(TAG, "Native ad onAdImpression: 4");
                        adCallback.onAdImpression();

                    }

                    @Override
                    public void onNativeAdLoaded(ApNativeAd apNativeAd) {
                        super.onNativeAdLoaded(apNativeAd);
                        Log.d(TAG, "onNativeAdLoaded: loadAdNativeLanguageAlternate normal");
                        adCallback.onNativeAdLoaded(apNativeAd);
                    }
                });
            }

            @Override
            public void onNativeAdLoaded(ApNativeAd apNativeAd) {
                super.onNativeAdLoaded(apNativeAd);
                Log.d(TAG, "onNativeAdLoaded: loadAdNativeLanguageAlternate priority");
                adCallback.onNativeAdLoaded(apNativeAd);
            }
        });
    }


    public void loadNativePrioritySameTime(Activity activity, String ID_NATIVE_PRIORITY, String ID_NATIVE_NORMAL, int layout, final AdCallback callback) {
        this.i = false;
        this.k = false;
        this.l = null;
        loadNativeAdResultCallback(activity, ID_NATIVE_PRIORITY, layout, new AdCallback() {


            @Override
            public void onAdFailedToLoad(@Nullable LoadAdError apAdError) {
                super.onAdFailedToLoad(apAdError);

                Log.e(TAG, "onAdFailedToLoad: loadAdNativeLanguageSametime priority - " + apAdError.getMessage());
                if (k) {
                    if (l != null) {
                        callback.onNativeAdLoaded(l);
                        return;
                    } else {
                        callback.onAdFailedToLoad(apAdError);
                        return;
                    }
                }
                i = true;
            }

            @Override
            public void onNativeAdLoaded(ApNativeAd apNativeAd) {
                super.onNativeAdLoaded(apNativeAd);
                Log.d(TAG, "onNativeAdLoaded: loadAdNativeLanguageSametime priority");
                callback.onNativeAdLoaded(apNativeAd);
            }
        });
        loadNativeAdResultCallback(activity, ID_NATIVE_NORMAL, layout, new AdCallback() {
            @Override
            public void onAdFailedToLoad(@Nullable LoadAdError apAdError) {
                super.onAdFailedToLoad(apAdError);

                Log.e(TAG, "onAdFailedToLoad: loadAdNativeLanguageSametime normal - " + apAdError.getMessage());
                if (!i) {
                    k = true;
                    l = null;
                    return;
                }
                callback.onAdFailedToLoad(apAdError);
            }

            @Override
            public void onNativeAdLoaded(ApNativeAd apNativeAd) {
                super.onNativeAdLoaded(apNativeAd);
                Log.d(TAG, "onNativeAdLoaded: loadAdNativeLanguageSametime normal");
                if (!i) {
                    k = true;
                    l = apNativeAd;
                    return;
                }
                callback.onNativeAdLoaded(apNativeAd);
            }
        });
    }


    public void loadNative3Alternate(Activity activity, String ID_NATIVE_PRIORITY, String ID_NATIVE_MEDIUM, String ID_NATIVE_NORMAL, int layout, AdCallback callback) {
        loadNativeAdResultCallback(activity, ID_NATIVE_PRIORITY, layout, new AnonymousClass25(callback, activity, ID_NATIVE_MEDIUM, layout, ID_NATIVE_NORMAL));
    }

    class AnonymousClass25 extends AdCallback {


        AdCallback callback;
        Activity activity;
        String ID_NATIVE_MEDIUM;
        int layout;
        String ID_NATIVE_NORMAL;

        AnonymousClass25(AdCallback adCallback, Activity activity, String ID_NATIVE_MEDIUM, int layout, String ID_NATIVE_NORMAL) {
            this.callback = adCallback;
            this.activity = activity;
            this.ID_NATIVE_MEDIUM = ID_NATIVE_MEDIUM;
            this.layout = layout;
            this.ID_NATIVE_NORMAL = ID_NATIVE_NORMAL;
        }

        @Override
        public void onAdClicked() {
            super.onAdClicked();
            this.callback.onAdClicked();
        }

        @Override
        public void onAdFailedToLoad(@Nullable LoadAdError apAdError) {
            super.onAdFailedToLoad(apAdError);

            Log.e(TAG, "onAdFailedToLoad: loadAdNative3Alternate priority - " + apAdError.getMessage());
            loadNativeAdResultCallback(this.activity, this.ID_NATIVE_MEDIUM, this.layout, new AdCallback() {
                @Override
                public void onAdClicked() {
                    super.onAdClicked();
                    callback.onAdClicked();
                }

                @Override
                public void onAdFailedToLoad(@Nullable LoadAdError apAdError2) {
                    super.onAdFailedToLoad(apAdError2);

                    Log.e(TAG, "onAdFailedToLoad: loadAdNative3Alternate medium - " + apAdError2.getMessage());

                    loadNativeAdResultCallback(activity, ID_NATIVE_NORMAL, layout, new AdCallback() {
                        @Override
                        public void onAdClicked() {
                            super.onAdClicked();
                            callback.onAdClicked();
                        }


                        @Override
                        public void onAdFailedToLoad(@Nullable LoadAdError apAdError3) {
                            super.onAdFailedToLoad(apAdError3);
                            Log.e(TAG, "onAdFailedToLoad: loadAdNative3Alternate normal - " + apAdError3.getMessage());
                            onAdFailedToLoad(apAdError3);

                        }

                        @Override
                        public void onNativeAdLoaded(ApNativeAd apNativeAd) {
                            super.onNativeAdLoaded(apNativeAd);
                            Log.d(TAG, "onNativeAdLoaded: loadAdNative3Alternate normal");
                            callback.onNativeAdLoaded(apNativeAd);
                        }
                    });

                }


                @Override
                public void onNativeAdLoaded(ApNativeAd apNativeAd) {
                    super.onNativeAdLoaded(apNativeAd);
                    Log.d(TAG, "onNativeAdLoaded: loadAdNative3Alternate medium");
                    callback.onNativeAdLoaded(apNativeAd);
                }
            });
        }


        @Override
        public void onNativeAdLoaded(ApNativeAd apNativeAd) {
            super.onNativeAdLoaded(apNativeAd);
            Log.d(TAG, "onNativeAdLoaded: loadAdNative3Alternate priority");
            this.callback.onNativeAdLoaded(apNativeAd);
        }
    }


    public void loadNativeAdResultCallback(Activity activity, String nativeId, final int layout, final AdCallback callback) {
        Admob.getInstance().loadNativeAd(activity, nativeId, new AdCallback() {
            @Override
            public void onAdClicked() {
                super.onAdClicked();
                Log.d(TAG, "Native ad clicked: 3");
                callback.onAdClicked();
            }

            @Override
            public void onAdFailedToLoad(LoadAdError loadAdError) {
                super.onAdFailedToLoad(loadAdError);
                callback.onAdFailedToLoad(loadAdError);
            }

            @Override // com.ads.control.funtion.AdCallback
            public void onAdFailedToShow(AdError adError) {
                super.onAdFailedToShow(adError);
                callback.onAdFailedToShow(adError);
            }

            @Override
            public void onAdImpression() {
                super.onAdImpression();
                callback.onAdImpression();
            }

            @Override // com.ads.control.funtion.AdCallback
            public void onUnifiedNativeAdLoaded(NativeAd nativeAd) {
                super.onUnifiedNativeAdLoaded(nativeAd);
                callback.onNativeAdLoaded(new ApNativeAd(layout, nativeAd));
            }
        });
    }

    public void populateUnifiedNativeAdView(NativeAd nativeAd, NativeAdView adView) {
        adView.setMediaView(adView.findViewById(R.id.ad_media));
        adView.setHeadlineView(adView.findViewById(R.id.ad_headline));
        adView.setBodyView(adView.findViewById(R.id.ad_body));
        adView.setCallToActionView(adView.findViewById(R.id.ad_call_to_action));
        adView.setIconView(adView.findViewById(R.id.ad_app_icon));
        adView.setPriceView(adView.findViewById(R.id.ad_price));
        adView.setStarRatingView(adView.findViewById(R.id.ad_stars));
        adView.setAdvertiserView(adView.findViewById(R.id.ad_advertiser));

        try {
            ((TextView) Objects.requireNonNull(adView.getHeadlineView())).setText(nativeAd.getHeadline());
        } catch (Exception e) {
            e.printStackTrace();
        }

        try {
//            if (nativeAd.getMediaContent() == null) {
//                adView.getMediaView().setVisibility(View.INVISIBLE);
//            } else {
//                adView.getMediaView().setVisibility(View.VISIBLE);
//                ((MediaView) adView.getBodyView()).setMediaContent(nativeAd.getMediaContent());
//            }

            if (nativeAd.getMediaContent() == null) {
                Objects.requireNonNull(adView.getMediaView()).setVisibility(View.INVISIBLE);
            } else {
                Objects.requireNonNull(adView.getMediaView()).setVisibility(View.VISIBLE);
                adView.getMediaView().setMediaContent(nativeAd.getMediaContent());
            }

            VideoController videoController = nativeAd.getMediaContent().getVideoController();
            if (videoController.hasVideoContent()) {
                videoController.setVideoLifecycleCallbacks(new VideoController.VideoLifecycleCallbacks() {
                    @Override
                    public void onVideoEnd() {
                        super.onVideoEnd();
                    }
                });
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        // These assets aren't guaranteed to be in every UnifiedNativeAd, so it's important to
        // check before trying to display them.
        try {
            if (nativeAd.getBody() == null) {
                Objects.requireNonNull(adView.getBodyView()).setVisibility(View.INVISIBLE);
            } else {
                Objects.requireNonNull(adView.getBodyView()).setVisibility(View.VISIBLE);
                ((TextView) adView.getBodyView()).setText(nativeAd.getBody());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        try {
            if (nativeAd.getCallToAction() == null) {
                Objects.requireNonNull(adView.getCallToActionView()).setVisibility(View.INVISIBLE);
            } else {
                Objects.requireNonNull(adView.getCallToActionView()).setVisibility(View.VISIBLE);
                ((TextView) adView.getCallToActionView()).setText(nativeAd.getCallToAction());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        try {
            if (nativeAd.getIcon() == null) {
                Objects.requireNonNull(adView.getIconView()).setVisibility(View.GONE);
            } else {
                ((ImageView) Objects.requireNonNull(adView.getIconView())).setImageDrawable(nativeAd.getIcon().getDrawable());
                adView.getIconView().setVisibility(View.VISIBLE);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        try {
            if (nativeAd.getPrice() == null) {
                Objects.requireNonNull(adView.getPriceView()).setVisibility(View.INVISIBLE);
            } else {
                Objects.requireNonNull(adView.getPriceView()).setVisibility(View.VISIBLE);
                ((TextView) adView.getPriceView()).setText(nativeAd.getPrice());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        try {
            if (nativeAd.getStarRating() == null) {
                Objects.requireNonNull(adView.getStarRatingView()).setVisibility(View.INVISIBLE);
            } else {
                ((RatingBar) Objects.requireNonNull(adView.getStarRatingView())).setRating(nativeAd.getStarRating().floatValue());
                adView.getStarRatingView().setVisibility(View.VISIBLE);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        try {
            if (nativeAd.getStarRating() == null) {
                (adView.findViewById(R.id.ad_rating_text)).setVisibility(View.INVISIBLE);
            } else {
                ((TextView) Objects.requireNonNull((adView.findViewById(R.id.ad_rating_text)))).setText(nativeAd.getStarRating().floatValue() + "");
                Objects.requireNonNull(adView.getStarRatingView()).setVisibility(View.VISIBLE);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        try {
            if (nativeAd.getAdvertiser() == null) {
                Objects.requireNonNull(adView.getAdvertiserView()).setVisibility(View.INVISIBLE);
            } else {
                ((TextView) Objects.requireNonNull(adView.getAdvertiserView())).setText(nativeAd.getAdvertiser());
                adView.getAdvertiserView().setVisibility(View.VISIBLE);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        adView.setClickable(true);
        adView.setNativeAd(nativeAd);

    }


    private RewardedAd rewardedAd;

    public void initRewardAds(Context context, String id) {
        if (AppPurchase.getInstance().isPurchased(context)) {
            return;
        }
        this.nativeId = id;

        RewardedAd.load(context, id, getAdRequest(), new RewardedAdLoadCallback() {
            @Override
            public void onAdLoaded(@NonNull RewardedAd rewardedAd) {
                Admob.this.rewardedAd = rewardedAd;
                Log.e(TAG, "initRewardAds onAdImpression");
                Log.e(TAG, "initRewardAds onAdImpression id " + rewardedAd.getAdUnitId());

                rewardedAd.setOnPaidEventListener(adValue -> {
                    QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(context, adValue, rewardedAd.getAdUnitId(), rewardedAd.getResponseInfo(), AdType.REWARDED);
                    try {
                        AppMetrica.reportExternalAdRevenue(adValue, rewardedAd);
                    } catch (Exception e) {
                    }
                });

                rewardedAd.setFullScreenContentCallback(new FullScreenContentCallback() {
                    @Override
                    public void onAdImpression() {
                        super.onAdImpression();
                        sendAdImpression(context);
                    }
                });

            }




            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                super.onAdFailedToLoad(loadAdError);
            }
        });
    }

    public void initRewardAds(Context context, String id, AdCallback callback) {
        if (AppPurchase.getInstance().isPurchased(context)) {
            return;
        }
        this.nativeId = id;

        RewardedAd.load(context, id, getAdRequest(), new RewardedAdLoadCallback() {
            @Override
            public void onAdLoaded(@NonNull RewardedAd rewardedAd) {
                callback.onRewardAdLoaded(rewardedAd);

                Log.e(TAG, "initRewardAds 2nd onAdImpression");
                Log.e(TAG, "initRewardAds 2nd onAdImpression id " + rewardedAd.getAdUnitId());

                rewardedAd.setOnPaidEventListener(adValue -> {
                    QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(context, adValue, rewardedAd.getAdUnitId(), rewardedAd.getResponseInfo(), AdType.REWARDED);
                    try {
                        AppMetrica.reportExternalAdRevenue(adValue, rewardedAd);
                    } catch (Exception e) {
                    }
                });
                Admob.this.rewardedAd = rewardedAd;

                rewardedAd.setFullScreenContentCallback(new FullScreenContentCallback() {
                    @Override
                    public void onAdImpression() {
                        super.onAdImpression();
                        sendAdImpression(context);
                        callback.onAdImpression();
                    }
                });

            }

            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                callback.onAdFailedToLoad(loadAdError);
                Admob.this.rewardedAd = null;
            }
        });
    }

    public void getRewardInterstitial(Context context, String id, AdCallback callback) {
        if (AppPurchase.getInstance().isPurchased(context)) {
            return;
        }
        this.nativeId = id;

        RewardedInterstitialAd.load(context, id, getAdRequest(), new RewardedInterstitialAdLoadCallback() {
            @Override
            public void onAdLoaded(@NonNull RewardedInterstitialAd rewardedAd) {
                callback.onRewardAdLoaded(rewardedAd);

                Log.e(TAG, "getRewardInterstitial onAdImpression");
                Log.e(TAG, "getRewardInterstitial onAdImpression id " + rewardedAd.getAdUnitId());

                rewardedAd.setOnPaidEventListener(adValue -> {
                    QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(context, adValue, rewardedAd.getAdUnitId(), rewardedAd.getResponseInfo(), AdType.REWARDED);
                    try {
                        AppMetrica.reportExternalAdRevenue(adValue, rewardedAd);
                    } catch (Exception e) {
                    }
                });

                rewardedAd.setFullScreenContentCallback(new FullScreenContentCallback() {
                    @Override
                    public void onAdImpression() {
                        super.onAdImpression();
                        sendAdImpression(context);
                        callback.onAdImpression();

                    }
                });


            }

            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                callback.onAdFailedToLoad(loadAdError);
            }
        });
    }

    public RewardedAd getRewardedAd() {

        return rewardedAd;
    }

    // Add a flag to track if the method has been called
    private boolean isRewardAdCallInProgress = false;

    public void showRewardAds(final Activity context, final RewardCallback adCallback) {
        // Check if the method is already in progress


        if (isRewardAdCallInProgress) {
            Log.w(TAG, "showRewardAds already called, ignoring duplicate call");
            return;
        }

        // Set the flag to indicate the method is being processed
        isRewardAdCallInProgress = true;

        if (AppPurchase.getInstance().isPurchased(context)) {
            adCallback.onUserEarnedReward(new RewardItem() {
                @Override
                public int getAmount() {
                    return 1;
                }

                @NonNull
                @Override
                public String getType() {
                    return "";
                }
            });
            adCallback.onRewardedAdClosed();
            isRewardAdCallInProgress = false; // Reset flag for next call
            return;
        }

        AdLifecycleObserver adObserver = new AdLifecycleObserver(context, adCallback);
        ((AppCompatActivity) context).getLifecycle().addObserver(adObserver);

        // If already in RESUMED state, try showing ad immediately
        if (((AppCompatActivity) context).getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
            Log.d(TAG, "Activity already RESUMED, triggering ad show");
            showRewardAdInternal(context, adCallback);
        }
    }

    private void showRewardAdInternal(final Activity context, final RewardCallback adCallback) {
        if (isRewardAdCallInProgress) {
            Log.w(TAG, "showRewardAds already in progress, ignoring call");
            return;
        }
        isRewardAdCallInProgress = true;

        if (AppPurchase.getInstance().isPurchased(context)) {
            Log.d(TAG, "User has purchased, skipping ad");
            adCallback.onUserEarnedReward(new RewardItem() {
                @Override
                public int getAmount() {
                    return 1;
                }

                @NonNull
                @Override
                public String getType() {
                    return "";
                }
            });
            adCallback.onRewardedAdClosed();
            isRewardAdCallInProgress = false;
            return;
        }

        if (rewardedAd == null) {
            Log.w(TAG, "rewardedAd is null, initializing ad");
            initRewardAds(context, nativeId);
            // Reset flag in initRewardAds callback if asynchronous
        } else {
            Log.d("reward", "rewardedAd available, setting callbacks");
            rewardedAd.setFullScreenContentCallback(new FullScreenContentCallback() {
                @Override
                public void onAdDismissedFullScreenContent() {
                    super.onAdDismissedFullScreenContent();
                    Log.d("reward", "onAdDismissedFullScreenContent");
                    isRewardAdLoaded = false;
                    isRewardAdCallInProgress = false;
                    if (prepareLoadingRewardAdsDialog != null && prepareLoadingRewardAdsDialog.isShowing() && !context.isDestroyed()) {
                        prepareLoadingRewardAdsDialog.dismiss();
                    }
                    if (adCallback != null) {
                        adCallback.onRewardedAdClosed();
                    }
                    AppOpenManager.getInstance().setInterstitialShowing(false);
                }

                @Override
                public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                    super.onAdFailedToShowFullScreenContent(adError);
                    Log.d("reward", "onAdFailedToShowFullScreenContent");
//                    Log.e(TAG, "Ad failed to show: " + adError.getMessage());
                    isRewardAdLoaded = false;
                    isRewardAdCallInProgress = false;
                    if (prepareLoadingRewardAdsDialog != null && prepareLoadingRewardAdsDialog.isShowing() && !context.isDestroyed()) {
                        prepareLoadingRewardAdsDialog.dismiss();
                    }
                    if (adCallback != null) {
                        adCallback.onRewardedAdFailedToShow(adError.getCode());
                    }
                }

                @Override
                public void onAdShowedFullScreenContent() {
                    super.onAdShowedFullScreenContent();
                    Log.d(TAG, "Ad shown");
                    Log.d("reward", "onAdShowedFullScreenContent");
                    isRewardAdLoaded = true;
                    AppOpenManager.getInstance().setInterstitialShowing(true);
                    rewardedAd = null;
                }

                @Override
                public void onAdImpression() {
                    super.onAdImpression();

                    sendAdImpression(context);
                }

                @Override
                public void onAdClicked() {
                    super.onAdClicked();
                    Log.d("reward", "onAdClicked");
                    Log.d(TAG, "Ad clicked");
                    if (disableAdResumeWhenClickAds) {
                        AppOpenManager.getInstance().disableAdResumeByClickAction();
                    }
                    QtonzLogEventManager.logClickAdsEvent(context, rewardedAd.getAdUnitId());
                }
            });

            Log.i(TAG, "Showing rewarded ad, adUnitId=" + rewardedAd.getAdUnitId());
            rewardedAd.show(context, new OnUserEarnedRewardListener() {
                @Override
                public void onUserEarnedReward(@NonNull RewardItem rewardItem) {
                    Log.d("reward", "onUserEarnedReward");
                    Log.i(TAG, "User earned reward, type=" + rewardItem.getType() + ", amount=" + rewardItem.getAmount());
                    isRewardAdLoaded = false;
                    isRewardAdCallInProgress = false;
                    if (prepareLoadingRewardAdsDialog != null && prepareLoadingRewardAdsDialog.isShowing() && !context.isDestroyed()) {
                        prepareLoadingRewardAdsDialog.dismiss();
                    }
                    if (adCallback != null) {
                        adCallback.onUserEarnedReward(rewardItem);
                    }
                }
            });
        }
    }

    private class AdLifecycleObserver implements LifecycleObserver {
        private final Activity context;
        private final RewardCallback adCallback;

        AdLifecycleObserver(Activity context, RewardCallback adCallback) {
            this.context = context;
            this.adCallback = adCallback;
        }

        @OnLifecycleEvent(Lifecycle.Event.ON_RESUME)
        public void onResume() {
            Log.d(TAG, "Activity RESUMED, attempting to show ad");

            if (rewardedAd != null) {

                rewardedAd.setFullScreenContentCallback(new FullScreenContentCallback() {
                    @Override
                    public void onAdDismissedFullScreenContent() {
                        super.onAdDismissedFullScreenContent();
                        Log.d("reward", "onAdDismissedFullScreenContent");
                        isRewardAdLoaded = false;
                        isRewardAdCallInProgress = false;
                        if (prepareLoadingRewardAdsDialog != null && prepareLoadingRewardAdsDialog.isShowing() && !context.isDestroyed()) {
                            prepareLoadingRewardAdsDialog.dismiss();
                        }
                        if (adCallback != null) {
                            adCallback.onRewardedAdClosed();
                        }
                        AppOpenManager.getInstance().setInterstitialShowing(false);
                    }

                    @Override
                    public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                        super.onAdFailedToShowFullScreenContent(adError);
                        Log.d("reward", "onAdFailedToShowFullScreenContent");
//                    Log.e(TAG, "Ad failed to show: " + adError.getMessage());
                        isRewardAdLoaded = false;
                        isRewardAdCallInProgress = false;
                        if (prepareLoadingRewardAdsDialog != null && prepareLoadingRewardAdsDialog.isShowing() && !context.isDestroyed()) {
                            prepareLoadingRewardAdsDialog.dismiss();
                        }
                        if (adCallback != null) {
                            adCallback.onRewardedAdFailedToShow(adError.getCode());
                        }
                    }

                    @Override
                    public void onAdShowedFullScreenContent() {
                        super.onAdShowedFullScreenContent();
                        Log.d(TAG, "Ad shown");
                        Log.d("reward", "onAdShowedFullScreenContent");
                        isRewardAdLoaded = true;
                        AppOpenManager.getInstance().setInterstitialShowing(true);
                        rewardedAd = null;
                    }

                    @Override
                    public void onAdClicked() {
                        super.onAdClicked();
                        Log.d("reward", "onAdClicked");
                        Log.d(TAG, "Ad clicked");
                        if (disableAdResumeWhenClickAds) {
                            AppOpenManager.getInstance().disableAdResumeByClickAction();
                        }
                        QtonzLogEventManager.logClickAdsEvent(context, rewardedAd.getAdUnitId());
                    }
                });

                rewardedAd.show(context, new OnUserEarnedRewardListener() {
                    @Override
                    public void onUserEarnedReward(@NonNull RewardItem rewardItem) {
                        Log.d("reward", "onUserEarnedReward");
                        Log.i(TAG, "User earned reward, type=" + rewardItem.getType() + ", amount=" + rewardItem.getAmount());
                        isRewardAdLoaded = false;
                        if (prepareLoadingRewardAdsDialog != null && prepareLoadingRewardAdsDialog.isShowing() && !context.isDestroyed()) {
                            prepareLoadingRewardAdsDialog.dismiss();
                        }

                        if (adCallback != null) {
                            Log.d(TAG, "Calling onUserEarnedReward callback");
                            adCallback.onUserEarnedReward(rewardItem);
                        }
                        isRewardAdCallInProgress = false; // Reset flag after reward
                    }
                });
            }

        }

        @OnLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        public void onDestroy() {
            Log.d(TAG, "Activity DESTROYED, cleaning up");
            if (prepareLoadingRewardAdsDialog != null && prepareLoadingRewardAdsDialog.isShowing() && !context.isDestroyed()) {
                prepareLoadingRewardAdsDialog.dismiss();
            }
            // Remove observer to prevent memory leaks
            if (context instanceof AppCompatActivity) {
                ((AppCompatActivity) context).getLifecycle().removeObserver(this);
            }
        }
    }

    public void showRewardInterstitial(final Activity activity, RewardedInterstitialAd rewardedInterstitialAd, final RewardCallback adCallback) {
        if (AppPurchase.getInstance().isPurchased(activity)) {
            adCallback.onUserEarnedReward(new RewardItem() {
                @Override
                public int getAmount() {
                    return 1;
                }

                @NonNull
                @Override
                public String getType() {
                    return "";
                }
            });
            adCallback.onRewardedAdClosed();
            return;
        }
        if (rewardedInterstitialAd == null) {
            initRewardAds(activity, nativeId);
        } else {
            rewardedInterstitialAd.setFullScreenContentCallback(new FullScreenContentCallback() {
                @Override
                public void onAdDismissedFullScreenContent() {
                    super.onAdDismissedFullScreenContent();
                    if (adCallback != null) adCallback.onRewardedAdClosed();

                    AppOpenManager.getInstance().setInterstitialShowing(false);

                }

                @Override
                public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                    super.onAdFailedToShowFullScreenContent(adError);
//                    if (adCallback != null) adCallback.onRewardedAdFailedToShow(adError.getCode());
                }

                @Override
                public void onAdShowedFullScreenContent() {
                    super.onAdShowedFullScreenContent();

                    AppOpenManager.getInstance().setInterstitialShowing(true);

                }

                public void onAdClicked() {
                    super.onAdClicked();
                    QtonzLogEventManager.logClickAdsEvent(activity, rewardedAd.getAdUnitId());
                    if (disableAdResumeWhenClickAds)
                        AppOpenManager.getInstance().disableAdResumeByClickAction();
                }
            });

            rewardedInterstitialAd.show(activity, new OnUserEarnedRewardListener() {
                @Override
                public void onUserEarnedReward(@NonNull RewardItem rewardItem) {
                    if (adCallback != null) {
                        adCallback.onUserEarnedReward(rewardItem);
                    }
                }
            });
        }
    }

    public void showRewardAds(final Activity context, RewardedAd rewardedAd, final RewardCallback adCallback) {
        if (AppPurchase.getInstance().isPurchased(context)) {
            adCallback.onUserEarnedReward(new RewardItem() {
                @Override
                public int getAmount() {
                    return 1;
                }

                @NonNull
                @Override
                public String getType() {
                    return "";
                }
            });
            adCallback.onRewardedAdClosed();
            return;
        }
        if (rewardedAd == null) {
            initRewardAds(context, nativeId);
            return;
        } else {
            rewardedAd.setFullScreenContentCallback(new FullScreenContentCallback() {
                @Override
                public void onAdDismissedFullScreenContent() {
                    super.onAdDismissedFullScreenContent();
                    if (adCallback != null) adCallback.onRewardedAdClosed();


                    AppOpenManager.getInstance().setInterstitialShowing(false);

                }

                @Override
                public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                    super.onAdFailedToShowFullScreenContent(adError);
//                    if (adCallback != null) adCallback.onRewardedAdFailedToShow(adError.getCode());
                }

                @Override
                public void onAdShowedFullScreenContent() {
                    super.onAdShowedFullScreenContent();
                    AppOpenManager.getInstance().setInterstitialShowing(true);
                    initRewardAds(context, nativeId);
                }

                public void onAdClicked() {
                    super.onAdClicked();
                    if (disableAdResumeWhenClickAds)
                        AppOpenManager.getInstance().disableAdResumeByClickAction();
                    if (adCallback != null) {
                        adCallback.onAdClicked();
                    }
                    QtonzLogEventManager.logClickAdsEvent(context, rewardedAd.getAdUnitId());
                }
            });
            rewardedAd.show(context, new OnUserEarnedRewardListener() {
                @Override
                public void onUserEarnedReward(@NonNull RewardItem rewardItem) {
                    if (adCallback != null) {
                        adCallback.onUserEarnedReward(rewardItem);

                    }
                }
            });
        }
    }


    public QtonzAdAdapter getNativeRepeatAdapter(final Activity activity, String str, int i, int i2, RecyclerView.Adapter adapter, final QtonzAdPlacer.Listener listener, int i3, boolean isRepeting) {
        return new QtonzAdAdapter(getNativeRepeatAdapters(activity, str, i, i2, adapter, listener, i3, isRepeting));
    }

    public AdmobRecyclerAdapter getNativeRepeatAdapters(Activity activity, String str, int i, int i2, RecyclerView.Adapter adapter, QtonzAdPlacer.Listener listener, int i3, boolean isRepeting) {
        QtonzAdPlacerSettings aperoAdPlacerSettings = new QtonzAdPlacerSettings(i, i2);
        aperoAdPlacerSettings.setAdUnitId(str);
        aperoAdPlacerSettings.setListener(listener);
        if (isRepeting) {
            aperoAdPlacerSettings.setRepeatingInterval(i3);
        } else {
            aperoAdPlacerSettings.setFixedPosition(i3);
        }

        return new AdmobRecyclerAdapter(aperoAdPlacerSettings, adapter, activity);
    }


    @SuppressLint("HardwareIds")
    public String getDeviceId(Activity activity) {
        String android_id = Settings.Secure.getString(activity.getContentResolver(), Settings.Secure.ANDROID_ID);
        return md5(android_id).toUpperCase();
    }

    private String md5(final String s) {
        try {
            // Create MD5 Hash
            MessageDigest digest = MessageDigest.getInstance("MD5");
            digest.update(s.getBytes());
            byte messageDigest[] = digest.digest();

            // Create Hex String
            StringBuffer hexString = new StringBuffer();
            for (int i = 0; i < messageDigest.length; i++) {
                String h = Integer.toHexString(0xFF & messageDigest[i]);
                while (h.length() < 2) h = "0" + h;
                hexString.append(h);
            }
            return hexString.toString();

        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
        }
        return "";
    }

    PrepareLoadingRewardAdsDialog prepareLoadingRewardAdsDialog;
    boolean isRewardAdLoaded = false;
    boolean isRewardAdClose = false;


    // Add this to your class (as a field)
    private boolean isRewardAdCancelled = false;

    public void initLoadAndShowRewardAds(Context context, String id, RewardCallback callback) {
        isRewardAdClose = false;
        isRewardAdCancelled = false; // Reset cancel state

        if (AppPurchase.getInstance().isPurchased(context)) {
            callback.onUserEarnedReward(new RewardItem() {
                @Override
                public int getAmount() {
                    return 1;
                }

                @NonNull
                @Override
                public String getType() {
                    return "";
                }
            });
            callback.onRewardedAdClosed();

            return;
        }

        this.nativeId = id;


        // ✅ STEP 1: Otherwise load and show
        try {
            if (prepareLoadingRewardAdsDialog != null && prepareLoadingRewardAdsDialog.isShowing())
                prepareLoadingRewardAdsDialog.dismiss();

            prepareLoadingRewardAdsDialog = new PrepareLoadingRewardAdsDialog((Activity) context);
            prepareLoadingRewardAdsDialog.show();
            AppOpenManager.getInstance().setInterstitialShowing(true);
        } catch (Exception e) {
            callback.onUserEarnedReward(new RewardItem() {
                @Override
                public int getAmount() {
                    return 1;
                }

                @NonNull
                @Override
                public String getType() {
                    return "";
                }
            });
            callback.onRewardedAdClosed();
            return;
        }

        // ✅ STEP 2: If already loaded, just show it

        if (rewardedAd != null) {
            new Handler().postDelayed(() -> {
                if (prepareLoadingRewardAdsDialog != null && prepareLoadingRewardAdsDialog.isShowing() && !((Activity) context).isDestroyed()) {
                    prepareLoadingRewardAdsDialog.dismiss();
                }
                showRewardAds((Activity) context, callback);
            }, 2000);
            Log.d("RewardedAd", "Ad already loaded, showing directly");
            return;
        }


        // ⏱ Show close button after delay
        new Handler().postDelayed(() -> {
            if (!isRewardAdLoaded && prepareLoadingRewardAdsDialog != null && prepareLoadingRewardAdsDialog.iv_close != null) {
                prepareLoadingRewardAdsDialog.iv_close.setVisibility(View.VISIBLE);
            }
        }, 7000);

        // ❌ Close button logic
        if (prepareLoadingRewardAdsDialog != null && prepareLoadingRewardAdsDialog.iv_close != null) {
            prepareLoadingRewardAdsDialog.iv_close.setOnClickListener(view -> {
                isRewardAdCancelled = true;
                isRewardAdLoaded = false;
                prepareLoadingRewardAdsDialog.iv_close.setVisibility(View.GONE);

                if (prepareLoadingRewardAdsDialog != null && prepareLoadingRewardAdsDialog.isShowing() && !((Activity) context).isDestroyed()) {
                    prepareLoadingRewardAdsDialog.dismiss();
                }

                if (callback != null) {
                    callback.onRewardedAdFailedToShow(10);
                }
            });
        }

        // 📥 Load the reward ad
        RewardedAd.load(context, id, getAdRequest(), new RewardedAdLoadCallback() {
            @Override
            public void onAdLoaded(@NonNull RewardedAd rewardedAd) {
                Log.e("RewardedAd", "onAdLoaded");

                Log.e(TAG, "initLoadAndShowRewardAds onAdImpression");
                Log.e(TAG, "initLoadAndShowRewardAds onAdImpression id " + rewardedAd.getAdUnitId());

                // 📈 Paid tracking

                if (isRewardAdCancelled) {
                    Log.d("RewardedAd", "Ad loaded but user already cancelled.");
                    return;
                }

                rewardedAd.setOnPaidEventListener(adValue -> {
                    QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(
                            context, adValue, rewardedAd.getAdUnitId(),
                            rewardedAd.getResponseInfo(), AdType.REWARDED);
                    try {
                        AppMetrica.reportExternalAdRevenue(adValue, rewardedAd);
                    } catch (Exception e) {
                    }


                });
                isRewardAdLoaded = true;
                Admob.this.rewardedAd = rewardedAd;

                showRewardAds((Activity) context, callback);
            }

            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                Log.e("RewardedAd", "onAdFailedToLoad: " + loadAdError.getMessage());
                callback.onAdFailedToLoad();
                Admob.this.rewardedAd = null;
                isRewardAdLoaded = false;

                if (prepareLoadingRewardAdsDialog != null && prepareLoadingRewardAdsDialog.isShowing() && !((Activity) context).isDestroyed()) {
                    prepareLoadingRewardAdsDialog.dismiss();
                }

            }
        });
    }


    public void initLoadAndShowRewardAdsPriorityAlternate(Context context, String ID_NATIVE_PRIORITY, String ID_NATIVE_NORMAL, RewardCallback callback) {
        isRewardAdClose = false;
        if (AppPurchase.getInstance().isPurchased(context)) {
            callback.onUserEarnedReward(new RewardItem() {
                @Override
                public int getAmount() {
                    return 1;
                }

                @NonNull
                @Override
                public String getType() {
                    return "";
                }
            });
            callback.onRewardedAdClosed();
            return;
        }


        nativeId = ID_NATIVE_PRIORITY;

        try {
            if (prepareLoadingRewardAdsDialog != null && prepareLoadingRewardAdsDialog.isShowing())
                prepareLoadingRewardAdsDialog.dismiss();
            prepareLoadingRewardAdsDialog = new PrepareLoadingRewardAdsDialog((Activity) context);
            try {
                prepareLoadingRewardAdsDialog.show();

                AppOpenManager.getInstance().setInterstitialShowing(true);
            } catch (Exception e) {
                assert callback != null;
                callback.onUserEarnedReward(new RewardItem() {
                    @Override
                    public int getAmount() {
                        return 1;
                    }

                    @NonNull
                    @Override
                    public String getType() {
                        return "";
                    }
                });
                callback.onRewardedAdClosed();
                return;
            }
        } catch (Exception e) {
            prepareLoadingRewardAdsDialog = null;
            e.printStackTrace();
        }


        if (rewardedAd != null) {
            new Handler().postDelayed(() -> {
                if (prepareLoadingRewardAdsDialog != null && prepareLoadingRewardAdsDialog.isShowing() && !((Activity) context).isDestroyed()) {
                    prepareLoadingRewardAdsDialog.dismiss();
                }
                showRewardAds((Activity) context, callback);
            }, 2000);
            Log.d("RewardedAd", "Ad already loaded, showing directly");
            return;
        }

        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!isRewardAdLoaded) {
                    if (prepareLoadingRewardAdsDialog != null && prepareLoadingRewardAdsDialog.iv_close != null) {
                        prepareLoadingRewardAdsDialog.iv_close.setVisibility(View.VISIBLE);
                    }
                }
            }
        }, 7000);

        if (prepareLoadingRewardAdsDialog != null && prepareLoadingRewardAdsDialog.iv_close != null) {
            prepareLoadingRewardAdsDialog.iv_close.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    rewardedAd = null;
                    isRewardAdLoaded = true;
                    prepareLoadingRewardAdsDialog.iv_close.setVisibility(View.GONE);
                    if (prepareLoadingRewardAdsDialog != null && prepareLoadingRewardAdsDialog.isShowing() && !((Activity) context).isDestroyed())
                        prepareLoadingRewardAdsDialog.dismiss();
                    if (callback != null) {
                        callback.onUserEarnedReward(new RewardItem() {
                            @Override
                            public int getAmount() {
                                return 1;
                            }

                            @NonNull
                            @Override
                            public String getType() {
                                return "";
                            }
                        });
                        callback.onRewardedAdClosed();
                    }
                }
            });
        }

        RewardedAd.load(context, ID_NATIVE_PRIORITY, getAdRequest(), new RewardedAdLoadCallback() {
            @Override
            public void onAdLoaded(@NonNull RewardedAd rewardedAd) {
//                callback.onRewardAdLoaded(rewardedAd);
                Log.e("RewardedAd", "onAdLoaded");
                Log.e(TAG, "initLoadAndShowRewardAdsPriorityAlternate onAdImpression");
                Log.e(TAG, "initLoadAndShowRewardAdsPriorityAlternate onAdImpression id " + rewardedAd.getAdUnitId());

                rewardedAd.setOnPaidEventListener(adValue -> {
                    QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(context, adValue, rewardedAd.getAdUnitId(), rewardedAd.getResponseInfo(), AdType.REWARDED);
                    try {
                        AppMetrica.reportExternalAdRevenue(adValue, rewardedAd);
                    } catch (Exception e) {
                    }
                });
                isRewardAdLoaded = true;
                Admob.this.rewardedAd = rewardedAd;
                showRewardAds((Activity) context, callback);
            }

            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                Log.e("RewardedAd", "onRewardedAdFailedToShow -> high" + loadAdError.getMessage());
                Admob.this.rewardedAd = null;
                nativeId = ID_NATIVE_NORMAL;
                RewardedAd.load(context, ID_NATIVE_NORMAL, getAdRequest(), new RewardedAdLoadCallback() {
                    @Override
                    public void onAdLoaded(@NonNull RewardedAd rewardedAd) {
                        Log.e("RewardedAd", "onAdLoaded");

                        Log.e(TAG, "initLoadAndShowRewardAdsPriorityAlternate onAdFailedToLoad onAdImpression");
                        Log.e(TAG, "initLoadAndShowRewardAdsPriorityAlternate onAdFailedToLoad onAdImpression id " + rewardedAd.getAdUnitId());

                        rewardedAd.setOnPaidEventListener(adValue -> {
                            QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(context, adValue, rewardedAd.getAdUnitId(), rewardedAd.getResponseInfo(), AdType.REWARDED);

                            try {
                                AppMetrica.reportExternalAdRevenue(adValue, rewardedAd);
                            } catch (Exception e) {
                            }
                        });

                        isRewardAdLoaded = true;
                        Admob.this.rewardedAd = rewardedAd;

                        showRewardAds((Activity) context, callback);
                    }

                    @Override
                    public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                        callback.onAdFailedToLoad();
                        Log.e("RewardedAd", "onRewardedAdFailedToShow -> normal" + loadAdError.getMessage());
                        Admob.this.rewardedAd = null;
                        isRewardAdLoaded = false;
                        if (prepareLoadingRewardAdsDialog != null && prepareLoadingRewardAdsDialog.isShowing() && !((Activity) context).isDestroyed())
                            prepareLoadingRewardAdsDialog.dismiss();

                    }

                });
            }
        });
    }


    public void requestLoadBanner(Activity activity, String adunitId, String str2, AdCallback adCallback, Boolean bool, String str3, BannerSize bannerSize) {
        AdSize adSize = null;

        if (AppPurchase.getInstance().isPurchased(activity)) {
            adCallback.onAdFailedToLoad(new LoadAdError(101, "App isPurchased", "", null, null));
            return;
        }

        try {
            AdView adView = new AdView(activity);
            adView.setAdUnitId(adunitId);
            AdSize a3 = getAdSize(activity, bool, str3);
            int i = AnonymousClass59.f463a[bannerSize.ordinal()];
            if (i == 1) {
                adSize = getAdSize(activity, bool, str3);
            } else if (i == 2) {
                adSize = AdSize.FULL_BANNER;
            } else if (i == 3) {
                adSize = AdSize.LEADERBOARD;
            } else if (i == 4) {
                adSize = AdSize.LARGE_BANNER;
            } else if (i == 5) {
                adSize = AdSize.MEDIUM_RECTANGLE;
            } else {
                adView.setAdSize(a3);
                adView.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
                if (str2 != null && !str2.isEmpty()) {
                    adView.loadAd(adRequestNew(str2));
                }
                adView.setAdListener(new AnonymousClass30(adCallback, adView, adunitId));
                adView.loadAd(getAdRequest());
            }
            a3 = adSize;
            adView.setAdSize(a3);
            adView.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            if (str2 != null) {
                adView.loadAd(adRequestNew(str2));
            }
            adView.setAdListener(new AnonymousClass30(adCallback, adView, adunitId));
            adView.loadAd(getAdRequest());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private AdRequest adRequestNew(String str) {
        AdRequest.Builder builder = new AdRequest.Builder();
        Bundle bundle = new Bundle();

        if (!isTCFCheck().isEmpty()) {
            if (String.valueOf(isTCFCheck().charAt(0)).equals("0")) {
                bundle.putString("npa", "1");
            }
            bundle.putString("IABTCF_TCString", isTCFCheckString());
        }
        bundle.putString("collapsible", str);
        builder.addNetworkExtrasBundle(AdMobAdapter.class, bundle);
//        if (this.o) {
//            AdColonyBundleBuilder.setShowPrePopup(true);
//            AdColonyBundleBuilder.setShowPostPopup(true);
//            builder.addNetworkExtrasBundle(AdColonyAdapter.class, AdColonyBundleBuilder.build());
//        }
//        if (this.p) {
//            builder.addNetworkExtrasBundle(ApplovinAdapter.class, new AppLovinExtras.Builder().setMuteAudio(true).build());
//        }
        return builder.build();
    }


    static class AnonymousClass59 {


        static final int[] f463a;

        static {
            int[] iArr = new int[BannerSize.values().length];
            f463a = iArr;
            try {
                iArr[BannerSize.ADAPTIVE.ordinal()] = 1;
            } catch (NoSuchFieldError unused) {
            }
            try {
                f463a[BannerSize.FULL_BANNER.ordinal()] = 2;
            } catch (NoSuchFieldError unused2) {
            }
            try {
                f463a[BannerSize.LEADERBOARD.ordinal()] = 3;
            } catch (NoSuchFieldError unused3) {
            }
            try {
                f463a[BannerSize.LARGE_BANNER.ordinal()] = 4;
            } catch (NoSuchFieldError unused4) {
            }
            try {
                f463a[BannerSize.MEDIUM_RECTANGLE.ordinal()] = 5;
            } catch (NoSuchFieldError unused5) {
            }
        }
    }


    public final static int SPLASH_ADS = 0;
    public final static int RESUME_ADS = 1;
    private final static int BANNER_ADS = 2;
    private final static int INTERS_ADS = 3;
    private final static int REWARD_ADS = 4;
    private final static int NATIVE_ADS = 5;


    private class AnonymousClass30 extends AdListener {
        AdCallback adCallback;
        AdView adView;
        String adunitId;

        public AnonymousClass30(AdCallback adCallback, AdView adView, String adunitId) {
            this.adCallback = adCallback;
            this.adView = adView;
            this.adunitId = adunitId;
        }

        @Override
        public void onAdClicked() {
            super.onAdClicked();
            if (disableAdResumeWhenClickAds) {
                AppOpenManager.getInstance().disableAdResumeByClickAction();
            }
            AdCallback adCallback = this.adCallback;
            if (adCallback != null) {
                adCallback.onAdClicked();
                Log.d(TAG, "onAdClicked");
            }
            QtonzLogEventManager.logClickAdsEvent(context, this.adunitId);
        }

        @Override
        public void onAdFailedToLoad(LoadAdError loadAdError) {
            this.adCallback.onAdFailedToLoad(loadAdError);
        }

        @Override // com.google.android.gms.ads.AdListener
        public void onAdImpression() {
            super.onAdImpression();
            AdCallback adCallback = this.adCallback;
            if (adCallback != null) {
                adCallback.onAdImpression();
            }

        }

        @Override
        public void onAdLoaded() {
            Log.d(TAG, "Banner adapter class name: " + this.adView.getResponseInfo());
            this.adCallback.onBannerLoaded(this.adView);

        }
    }

    public String isTCFCheck() {
        String strr = context.getSharedPreferences(context.getPackageName() + "_preferences", 0).getString("IABTCF_PurposeConsents", "");
        return strr;
    }

    public String isTCFCheckString() {
        String IABTCF_TCString = context.getSharedPreferences(context.getPackageName() + "_preferences", 0).getString("IABTCF_TCString", "");
        return IABTCF_TCString;
    }


    /// /////////////// fb ads

    public void loadNativePriorityAlternateFB(final Activity activity, String ID_NATIVE_PRIORITY, final String ID_NATIVE_NORMAL, final int adLayout, final int fbLayout, final AdCallback adCallback) {
        loadNativeAdResultCallbackFB(activity, ID_NATIVE_PRIORITY, adLayout, fbLayout, new AdCallback() {

            @Override
            public void onAdClicked() {
                super.onAdClicked();
                adCallback.onAdClicked();
            }

            @Override
            public void onAdFailedToLoad(@Nullable LoadAdError apAdError) {
                super.onAdFailedToLoad(apAdError);
                Log.e(TAG, "onAdFailedToLoad: loadAdNativeLanguageAlternate priority - " + apAdError.getMessage());
                loadNativeAdResultCallbackFB(activity, ID_NATIVE_NORMAL, adLayout, fbLayout, new AdCallback() {
                    @Override
                    public void onAdFailedToLoad(@Nullable LoadAdError apAdError2) {
                        super.onAdFailedToLoad(apAdError2);
                        Log.e(TAG, "onAdFailedToLoad: loadAdNativeLanguageAlternate normal - " + apAdError2.getMessage());
                        adCallback.onAdFailedToLoad(apAdError2);
                    }

                    @Override
                    public void onNativeAdLoaded(ApNativeAd apNativeAd) {
                        super.onNativeAdLoaded(apNativeAd);
                        Log.d(TAG, "onNativeAdLoaded: loadAdNativeLanguageAlternate normal");
                        adCallback.onNativeAdLoaded(apNativeAd);
                    }

                    @Override
                    public void onAdClicked() {
                        super.onAdClicked();
                        Log.d(TAG, "onNativeAdLoaded: loadAdNativeLanguageAlternate normal onAdClicked");
                        adCallback.onAdClicked();

                    }
                });
            }

            @Override
            public void onNativeAdLoaded(ApNativeAd apNativeAd) {
                super.onNativeAdLoaded(apNativeAd);
                Log.d(TAG, "onNativeAdLoaded: loadAdNativeLanguageAlternate priority");
                adCallback.onNativeAdLoaded(apNativeAd);
            }
        });
    }


    public void loadNativeAdResultCallbackFB(Activity activity, String nativeId, final int adLayout, final int fbLayout, final AdCallback callback) {
        Admob.getInstance().loadNativeAd(activity, nativeId, new AdCallback() {
            @Override
            public void onAdClicked() {
                super.onAdClicked();
                callback.onAdClicked();
            }

            @Override
            public void onAdFailedToLoad(LoadAdError loadAdError) {
                super.onAdFailedToLoad(loadAdError);
                callback.onAdFailedToLoad(loadAdError);
            }

            @Override // com.ads.control.funtion.AdCallback
            public void onAdFailedToShow(AdError adError) {
                super.onAdFailedToShow(adError);
                callback.onAdFailedToShow(adError);
            }

            @Override
            public void onAdImpression() {
                super.onAdImpression();
                callback.onAdImpression();
            }

            @Override // com.ads.control.funtion.AdCallback
            public void onUnifiedNativeAdLoaded(NativeAd nativeAd) {
                super.onUnifiedNativeAdLoaded(nativeAd);
                try {
                    if (Objects.requireNonNull(nativeAd.getResponseInfo().getMediationAdapterClassName()).equalsIgnoreCase("com.google.ads.mediation.facebook.FacebookMediationAdapter")) {
                        callback.onNativeAdLoaded(new ApNativeAd(fbLayout, nativeAd));
                    } else {
                        callback.onNativeAdLoaded(new ApNativeAd(adLayout, nativeAd));
                    }
                } catch (Exception e) {
                    callback.onNativeAdLoaded(new ApNativeAd(adLayout, nativeAd));
                }


            }
        });
    }


    private void preLoadBanner(final Context mActivity, String id, final AdCallback callback, Boolean useInlineAdaptive, String inlineStyle) {
        try {


            AdView adView = new AdView(mActivity);
            adView.setAdUnitId(id);

            Log.e("preLoadBanner", " --> useInlineAdaptive " + useInlineAdaptive);
            Log.e("preLoadBanner", " --> inlineStyle " + inlineStyle);
            AdSize adSize = getAdSize(mActivity, useInlineAdaptive, inlineStyle);
            adView.setAdSize(adSize);
            adView.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            adView.setAdListener(new AdListener() {
                @Override
                public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                    if (callback != null) {
                        callback.onAdFailedToLoad(loadAdError);
                    }
                }


                @Override
                public void onAdLoaded() {
                    Log.d("preLoadBanner", "Banner adapter class name: " + adView.getResponseInfo());
                    adView.setOnPaidEventListener(adValue -> {
                        Log.d("preLoadBanner", "OnPaidEvent banner:" + adValue.getValueMicros());
                        Log.e("preLoadBanner", "loadBanner banner ID:" + adView.getAdUnitId());
                        QtonzAppFlyerLogEventManager.sendAdRevenueToAppsFlyer(context, adValue, adView.getAdUnitId(), adView.getResponseInfo(), AdType.BANNER);

                        try {
                            AppMetrica.reportExternalAdRevenue(adValue, adView);
                        } catch (Exception e) {
                        }
                    });

                    if (callback != null) {
                        callback.onAdLoaded();
                        callback.onBannerLoaded(adView);
                    }
                }

                @Override
                public void onAdClicked() {
                    super.onAdClicked();

                    QtonzLogEventManager.logClickAdsEvent(context, id);

                    if (disableAdResumeWhenClickAds)
                        AppOpenManager.getInstance().disableAdResumeByClickAction();
                    if (callback != null) {
                        callback.onAdClicked();
                        Log.d("preLoadBanner", "onAdClicked");
                    }

                }

                @Override
                public void onAdImpression() {
                    super.onAdImpression();
                    sendAdImpression(context);
                    if (callback != null) {
                        callback.onAdImpression();
                    }

                    Log.d("preLoadBanner", "onAdImpression banner:");
                    Log.e("preLoadBanner", "loadBanner banner id " + adView.getAdUnitId());

                }
            });

            adView.loadAd(getAdRequest());
        } catch (Exception e) {
        }
    }


    public void showBanner(ViewGroup adView, FrameLayout adContainer, ShimmerFrameLayout shimmer) {
        try {
            if (adView != null) {
                // Hide shimmer if showing
                if (shimmer != null) {
                    shimmer.stopShimmer();
                    shimmer.setVisibility(View.GONE);
                }
                adContainer.setVisibility(View.VISIBLE);

                // Clear old views and add banner
                adContainer.removeAllViews();
                adContainer.addView(adView);


                Log.d(TAG, "Preloaded banner shown");
            } else {
                Log.e(TAG, "No preloaded banner available");
                if (shimmer != null) {
                    shimmer.stopShimmer();
                    shimmer.setVisibility(View.GONE);
                }
                adContainer.setVisibility(View.GONE);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }


}
