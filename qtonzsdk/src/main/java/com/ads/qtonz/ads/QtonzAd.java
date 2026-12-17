package com.ads.qtonz.ads;

import static com.ads.qtonz.event.QtonzAppFlyerLogEventManager.enableAppsFlayer;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.IntentSender;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.IntentSenderRequest;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

//import com.adjust.sdk.Adjust;
//import com.adjust.sdk.AdjustAttribution;
//import com.adjust.sdk.AdjustConfig;
//import com.adjust.sdk.AdjustEventFailure;
//import com.adjust.sdk.AdjustEventSuccess;
//import com.adjust.sdk.AdjustSessionFailure;
//import com.adjust.sdk.AdjustSessionSuccess;
//import com.adjust.sdk.LogLevel;
//import com.adjust.sdk.OnAttributionChangedListener;
//import com.adjust.sdk.OnEventTrackingFailedListener;
//import com.adjust.sdk.OnEventTrackingSucceededListener;
//import com.adjust.sdk.OnSessionTrackingFailedListener;
//import com.adjust.sdk.OnSessionTrackingSucceededListener;
import com.ads.qtonz.adapternative.QtonzAdAdapter;
import com.ads.qtonz.adapternative.QtonzAdPlacer;
import com.ads.qtonz.admob.Admob;
import com.ads.qtonz.admob.AppOpenManager;
import com.ads.qtonz.ads.wrapper.ApInterstitialAd;
import com.ads.qtonz.ads.wrapper.ApNativeAd;
import com.ads.qtonz.billing.AppPurchase;
import com.ads.qtonz.config.QtonzAdConfig;
import com.ads.qtonz.crossplatform.CrossInstallDetector;
import com.ads.qtonz.crossplatform.CrossInstallTracker;
import com.ads.qtonz.event.QtonzAdjust;
import com.ads.qtonz.funtion.AdCallback;
import com.ads.qtonz.funtion.RewardCallback;
import com.ads.qtonz.helper.banner.param.BannerSize;
import com.ads.qtonz.retrofit.ApiCallback;
import com.ads.qtonz.retrofit.ApiError;
import com.ads.qtonz.retrofit.HouseAdsClient;
import com.ads.qtonz.retrofit.InstallResult;
import com.ads.qtonz.retrofit.QtonzDeviceId;
import com.ads.qtonz.util.AppUtil;
import com.ads.qtonz.util.SharePreferenceUtils;
//import com.appsflyer.AppsFlyerConversionListener;
//import com.appsflyer.AppsFlyerLib;
//import com.appsflyer.attribution.AppsFlyerRequestListener;
import com.appsflyer.AppsFlyerConversionListener;
import com.appsflyer.AppsFlyerLib;

import com.appsflyer.attribution.AppsFlyerRequestListener;
import com.facebook.FacebookSdk;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.nativead.NativeAd;
import com.google.android.gms.ads.nativead.NativeAdView;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd;
import com.google.android.gms.tasks.Task;
import com.google.android.play.core.appupdate.AppUpdateInfo;
import com.google.android.play.core.appupdate.AppUpdateManager;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.google.android.play.core.appupdate.AppUpdateOptions;
import com.google.android.play.core.common.IntentSenderForResultStarter;
import com.google.android.play.core.install.InstallStateUpdatedListener;
import com.google.android.play.core.install.model.AppUpdateType;
import com.google.android.play.core.install.model.InstallStatus;
import com.google.android.play.core.install.model.UpdateAvailability;
import com.ads.qtonz.retrofit.HouseAds;
import com.tiktok.TikTokBusinessSdk;
import com.vungle.ads.InitializationListener;
import com.vungle.ads.VungleAds;
import com.vungle.ads.VungleError;

import java.util.Map;
import java.util.Objects;

import io.appmetrica.analytics.AppMetrica;
import io.appmetrica.analytics.AppMetricaConfig;


public class QtonzAd {
    public static final String TAG_ADJUST = "QtonzAdjust";
    public static final String TAG = "QtonzAd";
    private static volatile QtonzAd INSTANCE;
    public QtonzAdConfig adConfig;
    private QtonzInitCallback initCallback;
    private Boolean initAdSuccess = false;

    public Application context;

    public AppsFlyerLib appsFlyerLib;

    private Boolean isOrganic = false;


    public Boolean getOrganic() {
        return isOrganic;
    }

    public static synchronized QtonzAd getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new QtonzAd();
        }
        return INSTANCE;
    }

    public QtonzAdConfig getAdConfig() {
        return adConfig;
    }

    public void setCountClickToShowAds(int countClickToShowAds) {
        Admob.getInstance().setNumToShowAds(countClickToShowAds);
    }

    public void setCountClickToShowAds(int countClickToShowAds, int currentClicked) {
        Admob.getInstance().setNumToShowAds(countClickToShowAds, currentClicked);
    }

    public void setIncreseClickCount() {
        Admob.getInstance().currentClicked++;
    }

    private static String qtonzDeviceId;

    public void init(Application context, QtonzAdConfig adConfig) {
        if (adConfig == null) {
            throw new RuntimeException("Cant not set GamAdConfig null");
        }
        qtonzDeviceId = QtonzDeviceId.getId(context);
        this.context = context;
        this.adConfig = adConfig;
        AppUtil.VARIANT_DEV = adConfig.isVariantDev();
        if (adConfig.isEnableAdjust()) {
            QtonzAdjust.enableAdjust = true;
            setupAdjust(adConfig.isVariantDev(), adConfig.getAdjustConfig().getAdjustToken());
        }
        setupTikTok(adConfig, context);
        setupAppFalyer(adConfig, context);
        liftofInit(adConfig, context);
        setupAppMetric(adConfig, context);

        Admob.getInstance().init(context, adConfig.getListDeviceTest(), adConfig.getAdjustTokenTiktok(), adConfig.getAppFlayerToken());
        if (adConfig.isEnableAdResume()) {
//            AppOpenManager.getInstance().setAppResumeAdId(adConfig.getIdAdResume());
            AppOpenManager.getInstance().init(adConfig.getApplication(), adConfig.getIdAdResume());
        }

        FacebookSdk.setClientToken(adConfig.getFacebookClientToken());
        FacebookSdk.sdkInitialize(context);

        CrossInstallTracker.INSTANCE.initialize(context);

        CrossInstallDetector.INSTANCE.init(context, event ->
                Log.d("CrossInstallDetector", "Installed: " + event.getTargetApp()
                        + ", ad: " + event.getAdId()
                        + ", placement: " + event.getPlacement())
        );

        HouseAds.INSTANCE.init(context, "com.tribora.family.locator", "ak_659242372528848630fd73ac48e42c57dd45250e49af684c");
    }

    private void setupAppMetric(QtonzAdConfig adConfig, Application context) {
        // this appmetric int
        if (!adConfig.getAPPMETRIC_API_KEY().isEmpty()) {
            AppMetricaConfig config = AppMetricaConfig.newConfigBuilder(adConfig.getAPPMETRIC_API_KEY()).build();
            AppMetrica.activate(context, config);
        }
    }

    private void liftofInit(QtonzAdConfig adConfig, Application context) {
        if (!Objects.equals(adConfig.getLiftofAppId(), "")) {
            VungleAds.init(context, adConfig.getLiftofAppId(), new InitializationListener() {
                @Override
                public void onSuccess() {
                    Log.d(TAG, "Vungle SDK init onSuccess()");
                }

                @Override
                public void onError(@NonNull VungleError vungleError) {
                    Log.d(TAG, "onError():" + vungleError.getErrorMessage());
                }
            });
        }
    }


    private void setupTikTok(QtonzAdConfig adConfig, Application context) {

        String appId = adConfig.getAdjustTokenTiktok();

        if (appId == null || appId.trim().isEmpty()) {
            Log.e(TAG, "TikTok App ID is empty");
            return;
        }

        TikTokBusinessSdk.TTConfig ttConfig =
                new TikTokBusinessSdk.TTConfig(context);

        ttConfig.setAppId(appId);

        if (adConfig.isAppFlayerDebug()) {
            ttConfig.setLogLevel(TikTokBusinessSdk.LogLevel.DEBUG);
        }

        TikTokBusinessSdk.initializeSdk(
                ttConfig,
                new TikTokBusinessSdk.TTInitCallback() {

                    @Override
                    public void success() {
                        Log.d(TAG, "TikTok SDK init success");

                        TikTokBusinessSdk.startTrack();

                        Log.d(TAG,
                                "TikTok SDK Initialized: "
                                        + TikTokBusinessSdk.isInitialized());
                    }

                    @Override
                    public void fail(int code, @Nullable String msg) {
                        Log.e(TAG,
                                "TikTok SDK init failed: "
                                        + code + " " + msg);
                    }
                }
        );
    }

    private void setupAppFalyer(QtonzAdConfig adConfig, Application context) {


        AppsFlyerConversionListener conversionListener = new AppsFlyerConversionListener() {

            @Override
            public void onConversionDataSuccess(Map<String, Object> conversionDataMap) {

                Log.d("AppsFlyerLib", "========== CONVERSION DATA ==========");

                if (conversionDataMap == null) {
                    Log.e("AppsFlyerLib", "Conversion data is null");
                    return;
                }

                // Print all attribution data
                for (String attrName : conversionDataMap.keySet()) {
                    Log.d("AppsFlyerLib",
                            attrName + " = " + conversionDataMap.get(attrName));
                }

                String status = String.valueOf(
                        conversionDataMap.get("af_status"));

                String mediaSource = String.valueOf(
                        conversionDataMap.get("media_source"));

                String campaign = String.valueOf(
                        conversionDataMap.get("campaign"));

                String sourceApp = String.valueOf(
                        conversionDataMap.get("af_sub1"));

                String targetApp = String.valueOf(
                        conversionDataMap.get("af_sub2"));

                String adId = String.valueOf(
                        conversionDataMap.get("af_sub3"));

                String placement = String.valueOf(
                        conversionDataMap.get("af_sub4"));

                String clickId = String.valueOf(
                        conversionDataMap.get("af_sub5"));

                String firstLaunch = String.valueOf(
                        conversionDataMap.get("is_first_launch"));

                Log.d("AppsFlyerLib", "Status: " + status);
                Log.d("AppsFlyerLib", "Media Source: " + mediaSource);
                Log.d("AppsFlyerLib", "Campaign: " + campaign);
                Log.d("AppsFlyerLib", "Source App: " + sourceApp);
                Log.d("AppsFlyerLib", "Target App: " + targetApp);
                Log.d("AppsFlyerLib", "Ad ID: " + adId);
                Log.d("AppsFlyerLib", "Placement: " + placement);
                Log.d("AppsFlyerLib", "Click ID: " + clickId);
                Log.d("AppsFlyerLib", "First Launch: " + firstLaunch);

                String installReferrer = conversionDataMap.get("gp_referrer") != null
                        ? conversionDataMap.get("gp_referrer").toString()
                        : null;
                Log.d("AppsFlyerLib", "installReferrer: " + installReferrer);

                callInstallApi(
                        context,
                        installReferrer,
                        adId,
                        qtonzDeviceId
                );


                if ("Non-organic".equalsIgnoreCase(status)) {

                    Log.d("AppsFlyerLib", "NON-ORGANIC INSTALL");

                    if ("true".equalsIgnoreCase(firstLaunch)) {

                        Log.d("AppsFlyerLib", "FIRST LAUNCH");

                        if ("qtonz_cross_promo".equalsIgnoreCase(mediaSource)) {

                            Log.d("AppsFlyerLib", "========== QTONZ CROSS INSTALL ==========");

                            Log.d("AppsFlyerLib", "Source App: " + sourceApp);
                            Log.d("AppsFlyerLib", "Target App: " + targetApp);
                            Log.d("AppsFlyerLib", "Ad ID: " + adId);
                            Log.d("AppsFlyerLib", "Placement: " + placement);
                            Log.d("AppsFlyerLib", "Click ID: " + clickId);

                        } else {

                            Log.d("AppsFlyerLib",
                                    "Other Non-organic Install: " + mediaSource);
                        }

                    } else {

                        Log.d("AppsFlyerLib",
                                "Non-organic but not first launch");
                    }

                } else if ("Organic".equalsIgnoreCase(status)) {

                    Log.d("AppsFlyerLib", "ORGANIC INSTALL");

                } else {

                    Log.d("AppsFlyerLib", "Unknown Install Status: " + status);
                }

                Log.d("AppsFlyerLib", "======================================");
            }

            @Override
            public void onConversionDataFail(String errorMessage) {

                Log.e("AppsFlyerLib",
                        "Error getting conversion data: " + errorMessage);
            }

            @Override
            public void onAppOpenAttribution(Map<String, String> map) {

                Log.d("AppsFlyerLib",
                        "onAppOpenAttribution: " + map);
            }

            @Override
            public void onAttributionFailure(String errorMessage) {

                Log.e("AppsFlyerLib",
                        "Error onAttributionFailure: " + errorMessage);
            }
        };


//        AppsFlyerConversionListener conversionListener = new AppsFlyerConversionListener() {
//            @Override
//            public void onConversionDataSuccess(Map<String, Object> conversionDataMap) {
//                for (String attrName : conversionDataMap.keySet())
//                    Log.d("AppsFlyerLib", "Conversion attribute: " + attrName + " = " + conversionDataMap.get(attrName));
//                String status = Objects.requireNonNull(conversionDataMap.get("af_status")).toString();
//                if (status.equals("Non-organic")) {
//                    if (Objects.requireNonNull(conversionDataMap.get("is_first_launch")).toString().equals("true")) {
//                        Log.d("AppsFlyerLib", "Conversion: First Launch");
//                    } else {
//                        Log.d("AppsFlyerLib", "Conversion: Not First Launch");
//                    }
//                } else {
//                    Log.d("AppsFlyerLib", "Conversion: This is an organic install.");
//                }
//            }
//
//            @Override
//            public void onConversionDataFail(String errorMessage) {
//                Log.d("AppsFlyerLib", "error getting conversion data: " + errorMessage);
//            }
//
//            @Override
//            public void onAppOpenAttribution(Map<String, String> map) {
//                Log.d("AppsFlyerLib", "onAppOpenAttribution: This is fake call.");
//            }
//
//            @Override
//            public void onAttributionFailure(String errorMessage) {
//                Log.d("AppsFlyerLib", "error onAttributionFailure : " + errorMessage);
//
//            }
//        };

        appsFlyerLib = AppsFlyerLib.getInstance();
        appsFlyerLib.init(adConfig.getAppFlayerToken(), conversionListener, context);


        appsFlyerLib.start(context, adConfig.getAppFlayerToken(), new AppsFlyerRequestListener() {
            @Override
            public void onSuccess() {
                Log.d("AppsFlyerLib", "Launch sent successfully, got 200 response code from server");
            }

            @Override
            public void onError(int i, @NonNull String s) {
                Log.d("AppsFlyerLib", "Launch failed to be sent:\n" +
                        "Error code: " + i + "\n"
                        + "Error description: " + s);
            }
        });

        if (adConfig.isAppFlayerDebug()) {
            enableAppsFlayer = true;
            appsFlyerLib.setDebugLog(true);
        }
    }

    public void initAdsNetwork() {
        Admob.getInstance().init(context, adConfig.getListDeviceTest(), adConfig.getAdjustTokenTiktok(), adConfig.getAppFlayerToken());
        if (adConfig.isEnableAdResume()) {
//            AppOpenManager.getInstance().setAppResumeAdId(adConfig.getIdAdResume());
            AppOpenManager.getInstance().init(adConfig.getApplication(), adConfig.getIdAdResume());
        }

    }

    public void setInitCallback(QtonzInitCallback initCallback) {
        this.initCallback = initCallback;
        if (initAdSuccess)
            initCallback.initAdSuccess();
    }

    private void setupAdjust(Boolean buildDebug, String adjustToken) {
 /*       Log.d(TAG_ADJUST, "Attribution: buildDebug " + buildDebug);
//        String environment = buildDebug ? AdjustConfig.ENVIRONMENT_SANDBOX : AdjustConfig.ENVIRONMENT_PRODUCTION;
        String environment = buildDebug ? AdjustConfig.ENVIRONMENT_SANDBOX : AdjustConfig.ENVIRONMENT_PRODUCTION;
        Log.d(TAG_ADJUST, "Attribution: environment" + environment);

        AdjustConfig config = new AdjustConfig(adConfig.getApplication(), adjustToken, environment);

        // Change the log level.
        config.setLogLevel(LogLevel.VERBOSE);
        config.enablePreinstallTracking();
        config.setOnAttributionChangedListener(new OnAttributionChangedListener() {
            @Override
            public void onAttributionChanged(AdjustAttribution attribution) {

                isOrganic = "Organic".equals(attribution.trackerName) ||
                        (attribution.network != null && attribution.network.equalsIgnoreCase("organic"));

                Log.d(TAG_ADJUST, "Attribution callback called!");
                Log.d(TAG_ADJUST, "Attribution: " + attribution.toString());
            }
        });

        // Set event success tracking delegate.
        config.setOnEventTrackingSucceededListener(new OnEventTrackingSucceededListener() {
            @Override
            public void onEventTrackingSucceeded(AdjustEventSuccess adjustEventSuccess) {
                Log.d(TAG_ADJUST, "Event success callback called!");
                Log.d(TAG_ADJUST, "Event success data: " + adjustEventSuccess.toString());
            }


        });
        // Set event failure tracking delegate.
        config.setOnEventTrackingFailedListener(new OnEventTrackingFailedListener() {
            @Override
            public void onEventTrackingFailed(AdjustEventFailure adjustEventFailure) {
                Log.d(TAG_ADJUST, "Event failure callback called!");
                Log.d(TAG_ADJUST, "Event failure data: " + adjustEventFailure.toString());
            }


        });

        // Set session success tracking delegate.
        config.setOnSessionTrackingSucceededListener(new OnSessionTrackingSucceededListener() {
            @Override
            public void onSessionTrackingSucceeded(AdjustSessionSuccess adjustSessionSuccess) {
                Log.d(TAG_ADJUST, "Session success callback called!");
                Log.d(TAG_ADJUST, "Session success data: " + adjustSessionSuccess.toString());
            }


        });

        // Set session failure tracking delegate.
        config.setOnSessionTrackingFailedListener(new OnSessionTrackingFailedListener() {
            @Override
            public void onSessionTrackingFailed(AdjustSessionFailure adjustSessionFailure) {
                Log.d(TAG_ADJUST, "Session failure callback called!");
                Log.d(TAG_ADJUST, "Session failure data: " + adjustSessionFailure.toString());
            }


        });
        config.enableSendingInBackground();
        Adjust.initSdk(config);
        adConfig.getApplication().registerActivityLifecycleCallbacks(new AdjustLifecycleCallbacks());*/
    }

//    private static final class AdjustLifecycleCallbacks implements Application.ActivityLifecycleCallbacks {
//        @Override
//        public void onActivityResumed(Activity activity) {
//            Adjust.onResume();
//        }
//
//        @Override
//        public void onActivityPaused(Activity activity) {
//            Adjust.onPause();
//        }
//
//        @Override
//        public void onActivityStopped(Activity activity) {
//        }
//
//        @Override
//        public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
//        }
//
//        @Override
//        public void onActivityDestroyed(Activity activity) {
//        }
//
//        @Override
//        public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
//        }
//
//        @Override
//        public void onActivityStarted(Activity activity) {
//        }
//    }

    public void requestLoadBanner(Activity activity, String id, String gravity, BannerSize bannerSize, AdCallback adCallback) {
//        if (this.f490a.getMediationProvider() == 0) {

        Log.e("requestLoadBanner", " =>");
        Admob.getInstance().requestLoadBanner(activity, id, gravity, adCallback, Boolean.FALSE, Admob.BANNER_INLINE_LARGE_STYLE, bannerSize);
//        } else {
//            AppLovin.getInstance().requestLoadBanner(activity, str, adCallback);
//        }
    }


    public void loadBanner(Activity mActivity, String id) {
        Admob.getInstance().loadBanner(mActivity, id);
    }

    public void loadBanner(Activity mActivity, String id, AdCallback adCallback) {
        Admob.getInstance().loadBanner(mActivity, id, adCallback);
    }


    public void loadBannerService(Context mActivity, FrameLayout adContainer, ShimmerFrameLayout containerShimmer, String id, AdCallback adCallback) {
        Admob.getInstance().loadBannerService(mActivity, adContainer, containerShimmer, id, adCallback);
    }

    public void loadBannerSplash(Activity mActivity, FrameLayout adContainer, ShimmerFrameLayout containerShimmer, String id, AdCallback adCallback) {
        Admob.getInstance().loadBannerSplash(mActivity, adContainer, containerShimmer, id, adCallback);
    }

    public void loadBannerLarge(Activity mActivity, String id, FrameLayout adContainer, ShimmerFrameLayout containerShimmer, AdCallback adCallback) {
        Admob.getInstance().loadBannerLarge(mActivity, id, adContainer, containerShimmer, adCallback);
    }


    public void reloadLoadBanner(Activity mActivity, String id, int timeInSecond, boolean isReload, AdCallback adCallback) {
        Admob.getInstance().reloadBanner(mActivity, id, adCallback, timeInSecond, isReload);
    }

    public void loadCollapsibleBanner(Activity activity, String id, String gravity, AdCallback adCallback) {
        Admob.getInstance().loadCollapsibleBanner(activity, id, gravity, adCallback);
    }

    public void loadCollapsibleBannerFragment(Activity activity, String id, View rootView, String gravity, AdCallback adCallback) {
        Admob.getInstance().loadCollapsibleBannerFragment(activity, id, rootView, gravity, adCallback);
    }

    public void loadCollapsibleBannerSizeMedium(Activity activity, String id, String gravity, AdSize sizeBanner, AdCallback adCallback) {
        Admob.getInstance().loadCollapsibleBannerSizeMedium(activity, id, gravity, sizeBanner, adCallback);
    }

    public void loadBannerFragment(Activity mActivity, String id, View rootView) {
        Admob.getInstance().loadBannerFragment(mActivity, id, rootView);
    }

    public void loadBannerFragment(Activity mActivity, String id, View rootView, AdCallback adCallback) {
        Admob.getInstance().loadBannerFragment(mActivity, id, rootView, adCallback);
    }

    public void loadInlineBanner(Activity mActivity, String idBanner, String inlineStyle) {
        Admob.getInstance().loadInlineBanner(mActivity, idBanner, inlineStyle);
    }

    public void loadInlineBanner(Activity mActivity, String idBanner, String inlineStyle, AdCallback adCallback) {
        Admob.getInstance().loadInlineBanner(mActivity, idBanner, inlineStyle, adCallback);
    }

    public void loadBannerInlineFragment(Activity mActivity, String idBanner, View rootView, String inlineStyle) {
        Admob.getInstance().loadInlineBannerFragment(mActivity, idBanner, rootView, inlineStyle);
    }

    public void loadBannerInlineFragment(Activity mActivity, String idBanner, View rootView, String inlineStyle, AdCallback adCallback) {
        Admob.getInstance().loadInlineBannerFragment(mActivity, idBanner, rootView, inlineStyle, adCallback);
    }

    public void loadSplashInterstitialAds(Context context, String id, boolean isSpaslReady, long timeOut, long timeDelay, AdCallback adListener) {
        Admob.getInstance().loadSplashInterstitialAds(context, id, timeOut, timeDelay, isSpaslReady, adListener);
    }

    public void loadSplashInterstitialAdsAlterntive(Context context, String highId, String normalId, long timeOut, boolean isSpaslReady, long timeDelay, AdCallback adListener) {
        Admob.getInstance().loadSplashInterstitialAdsAlterntive(context, highId, normalId, timeOut, timeDelay, isSpaslReady, adListener);
    }

    public void onCheckShowSplashWhenFail(AppCompatActivity activity, AdCallback callback, int timeDelay) {
        Admob.getInstance().onCheckShowSplashWhenFail(activity, callback, timeDelay);
    }


    public ApInterstitialAd getInterstitialAds(Context context, String id, AdCallback adListener) {
        ApInterstitialAd apInterstitialAd = new ApInterstitialAd();
        Admob.getInstance().getInterstitialAds(context, id, new AdCallback() {
            @Override
            public void onInterstitialLoad(@Nullable InterstitialAd interstitialAd) {
                super.onInterstitialLoad(interstitialAd);
                apInterstitialAd.setInterstitialAd(interstitialAd);
                adListener.onApInterstitialLoad(apInterstitialAd);
            }

            @Override
            public void onAdFailedToLoad(@Nullable LoadAdError i) {
                super.onAdFailedToLoad(i);
                Log.d(TAG, "Admob onAdFailedToLoad");
                adListener.onAdFailedToLoad(i);
            }

            @Override
            public void onAdFailedToShow(@Nullable AdError adError) {
                super.onAdFailedToShow(adError);
                Log.d(TAG, "Admob onAdFailedToShow");
                adListener.onAdFailedToShow(adError);
            }

        });
        return apInterstitialAd;
    }

//    public ApInterstitialAd getInterstitialAds(Context context, String id, AdCallback adListener) {
//        ApInterstitialAd apInterstitialAd = new ApInterstitialAd();
//        Admob.getInstance().getInterstitialAds(context, id, new AdCallback() {
//            @Override
//            public void onInterstitialLoad(@Nullable InterstitialAd interstitialAd) {
//                super.onInterstitialLoad(interstitialAd);
//                apInterstitialAd.setInterstitialAd(interstitialAd);
//                adListener.onApInterstitialLoad(apInterstitialAd);
//
//            }
//
//
//            @Override
//            public void onAdFailedToLoad(@Nullable LoadAdError i) {
//                super.onAdFailedToLoad(i);
//                Log.d(TAG, "Admob onAdFailedToLoad");
//                adListener.onAdFailedToLoad(i);
//                if (!Admob.getInstance().openActivityAfterShowInterAds) {
//                    adListener.onNextAction();
//                }
//            }
//
//            @Override
//            public void onAdFailedToShow(@Nullable AdError adError) {
//                super.onAdFailedToShow(adError);
//                Log.d(TAG, "Admob onAdFailedToShow");
//                adListener.onAdFailedToShow(adError);
//                if (!Admob.getInstance().openActivityAfterShowInterAds) {
//                    adListener.onNextAction();
//                }
//
//            }
//
//            @Override
//            public void onAdClosed() {
//                super.onAdClosed();
//                Log.d(TAG, "Admob onAdClosed");
//                adListener.onAdClosed();
//                apInterstitialAd.setInterstitialAd(null);
//
//            }
//        });
//
//        return apInterstitialAd;
//    }

    public void forceShowInterstitial(@NonNull Context context, ApInterstitialAd mInterstitialAd,
                                      @NonNull final AdCallback callback, boolean shouldReloadAds) {
        if (System.currentTimeMillis() - SharePreferenceUtils.getLastImpressionInterstitialTime(context)
                < QtonzAd.getInstance().adConfig.getIntervalInterstitialAd() * 1000L
        ) {
            callback.onNextAction();
            return;
        }
        if (AppPurchase.getInstance().isPurchased(context)) {
            Log.e(TAG, "forceShowInterstitial ==> isPurchased ");
            callback.onNextAction();
            return;
        }

        if (mInterstitialAd == null || mInterstitialAd.isNotReady()) {
            callback.onNextAction();
            return;
        }
        AdCallback adCallback = new AdCallback() {
            @Override
            public void onAdClosed() {
                super.onAdClosed();
                callback.onAdClosed();
                if (shouldReloadAds) {
                    Admob.getInstance().getInterstitialAds(context, mInterstitialAd.getInterstitialAd().getAdUnitId(), new AdCallback() {
                        @Override
                        public void onInterstitialLoad(@Nullable InterstitialAd interstitialAd) {
                            super.onInterstitialLoad(interstitialAd);
                            mInterstitialAd.setInterstitialAd(interstitialAd);
                            callback.onInterstitialLoad(mInterstitialAd.getInterstitialAd());
                        }

                        @Override
                        public void onAdFailedToLoad(@Nullable LoadAdError i) {
                            super.onAdFailedToLoad(i);
                            mInterstitialAd.setInterstitialAd(null);
                            callback.onAdFailedToLoad(i);
                        }

                        @Override
                        public void onAdFailedToShow(@Nullable AdError adError) {
                            super.onAdFailedToShow(adError);
                            callback.onAdFailedToShow(adError);
                        }

                    });
                } else {
                    mInterstitialAd.setInterstitialAd(null);
                }
            }

            @Override
            public void onNextAction() {
                super.onNextAction();
                callback.onNextAction();
            }

            @Override
            public void onAdFailedToShow(@Nullable AdError adError) {
                super.onAdFailedToShow(adError);
                callback.onAdFailedToShow(adError);
                if (shouldReloadAds) {
                    Admob.getInstance().getInterstitialAds(context, mInterstitialAd.getInterstitialAd().getAdUnitId(), new AdCallback() {
                        @Override
                        public void onInterstitialLoad(@Nullable InterstitialAd interstitialAd) {
                            super.onInterstitialLoad(interstitialAd);
                            mInterstitialAd.setInterstitialAd(interstitialAd);
                            callback.onInterstitialLoad(mInterstitialAd.getInterstitialAd());
                        }

                        @Override
                        public void onAdFailedToLoad(@Nullable LoadAdError i) {
                            super.onAdFailedToLoad(i);
                            callback.onAdFailedToLoad(i);
                        }

                        @Override
                        public void onAdFailedToShow(@Nullable AdError adError) {
                            super.onAdFailedToShow(adError);
                            callback.onAdFailedToShow(adError);
                        }

                    });
                } else {
                    mInterstitialAd.setInterstitialAd(null);
                }
            }

            @Override
            public void onAdClicked() {
                super.onAdClicked();
                callback.onAdClicked();
            }

            @Override
            public void onInterstitialShow() {
                super.onInterstitialShow();
                callback.onInterstitialShow();
            }
        };
        Admob.getInstance().forceShowInterstitial(context, mInterstitialAd.getInterstitialAd(), adCallback);
    }

    public void showintersialClickCount(Context context, ApInterstitialAd mInterstitialAd, AdCallback callback) {

        AdCallback adCallback = new AdCallback() {
            @Override
            public void onAdClosed() {
                super.onAdClosed();
                Log.e("showintersialClickCount", "onAdClosed");
                callback.onAdClosed();
                Admob.getInstance().getInterstitialAds(context, mInterstitialAd.getInterstitialAd().getAdUnitId(), new AdCallback() {
                    @Override
                    public void onInterstitialLoad(@Nullable InterstitialAd interstitialAd) {
                        super.onInterstitialLoad(interstitialAd);
                        mInterstitialAd.setInterstitialAd(interstitialAd);
                        callback.onInterstitialLoad(mInterstitialAd.getInterstitialAd());
                    }

                    @Override
                    public void onAdFailedToLoad(@Nullable LoadAdError i) {
                        super.onAdFailedToLoad(i);
                        mInterstitialAd.setInterstitialAd(null);
                        callback.onAdFailedToLoad(i);
                    }

                    @Override
                    public void onAdFailedToShow(@Nullable AdError adError) {
                        super.onAdFailedToShow(adError);
                        callback.onAdFailedToShow(adError);
                    }

                });

            }

            @Override
            public void onNextAction() {
                super.onNextAction();
                Log.e("showintersialClickCount", "onNextAction");
                callback.onNextAction();
            }

            @Override
            public void onAdFailedToShow(@Nullable AdError adError) {
                super.onAdFailedToShow(adError);
                callback.onAdFailedToShow(adError);
                Log.e("showintersialClickCount", "onAdFailedToShow");

                Admob.getInstance().getInterstitialAds(context, mInterstitialAd.getInterstitialAd().getAdUnitId(), new AdCallback() {
                    @Override
                    public void onInterstitialLoad(@Nullable InterstitialAd interstitialAd) {
                        super.onInterstitialLoad(interstitialAd);
                        mInterstitialAd.setInterstitialAd(interstitialAd);
                        callback.onInterstitialLoad(mInterstitialAd.getInterstitialAd());
                    }

                    @Override
                    public void onAdFailedToLoad(@Nullable LoadAdError i) {
                        super.onAdFailedToLoad(i);
                        callback.onAdFailedToLoad(i);
                    }

                    @Override
                    public void onAdFailedToShow(@Nullable AdError adError) {
                        super.onAdFailedToShow(adError);
                        callback.onAdFailedToShow(adError);
                    }

                });

            }

            @Override
            public void onAdClicked() {
                super.onAdClicked();
                callback.onAdClicked();
                Log.e("showintersialClickCount", "onAdClicked");
            }

            @Override
            public void onInterstitialShow() {
                super.onInterstitialShow();
                callback.onInterstitialShow();
                Log.e("showintersialClickCount", "onInterstitialShow");
            }
        };


        Admob.getInstance().showClickCount(context, mInterstitialAd.getInterstitialAd(), adCallback);
    }


    public void showintersialTime(Context context, ApInterstitialAd mInterstitialAd, AdCallback callback) {

        AdCallback adCallback = new AdCallback() {
            @Override
            public void onAdClosed() {
                super.onAdClosed();
                Log.e("showintersialClickCount", "onAdClosed");
                callback.onAdClosed();
                Admob.getInstance().getInterstitialAds(context, mInterstitialAd.getInterstitialAd().getAdUnitId(), new AdCallback() {
                    @Override
                    public void onInterstitialLoad(@Nullable InterstitialAd interstitialAd) {
                        super.onInterstitialLoad(interstitialAd);
                        mInterstitialAd.setInterstitialAd(interstitialAd);
                        callback.onInterstitialLoad(mInterstitialAd.getInterstitialAd());
                    }

                    @Override
                    public void onAdFailedToLoad(@Nullable LoadAdError i) {
                        super.onAdFailedToLoad(i);
                        mInterstitialAd.setInterstitialAd(null);
                        callback.onAdFailedToLoad(i);
                    }

                    @Override
                    public void onAdFailedToShow(@Nullable AdError adError) {
                        super.onAdFailedToShow(adError);
                        callback.onAdFailedToShow(adError);
                    }

                });

            }

            @Override
            public void onNextAction() {
                super.onNextAction();
                Log.e("showintersialClickCount", "onNextAction");
                callback.onNextAction();
            }

            @Override
            public void onAdFailedToShow(@Nullable AdError adError) {
                super.onAdFailedToShow(adError);
                callback.onAdFailedToShow(adError);
                Log.e("showintersialClickCount", "onAdFailedToShow");

                Admob.getInstance().getInterstitialAds(context, mInterstitialAd.getInterstitialAd().getAdUnitId(), new AdCallback() {
                    @Override
                    public void onInterstitialLoad(@Nullable InterstitialAd interstitialAd) {
                        super.onInterstitialLoad(interstitialAd);
                        mInterstitialAd.setInterstitialAd(interstitialAd);
                        callback.onInterstitialLoad(mInterstitialAd.getInterstitialAd());
                    }

                    @Override
                    public void onAdFailedToLoad(@Nullable LoadAdError i) {
                        super.onAdFailedToLoad(i);
                        callback.onAdFailedToLoad(i);
                    }

                    @Override
                    public void onAdFailedToShow(@Nullable AdError adError) {
                        super.onAdFailedToShow(adError);
                        callback.onAdFailedToShow(adError);
                    }

                });

            }

            @Override
            public void onAdClicked() {
                super.onAdClicked();
                callback.onAdClicked();
                Log.e("showintersialClickCount", "onAdClicked");
            }

            @Override
            public void onInterstitialShow() {
                super.onInterstitialShow();
                callback.onInterstitialShow();
                Log.e("showintersialClickCount", "onInterstitialShow");
            }
        };
        Admob.getInstance().showintersialTime(context, mInterstitialAd.getInterstitialAd(), adCallback);
    }


    public void loadAndShowIntersialAd(Context context, String id, AdCallback callback) {
        Log.e("intersial", "==> a");
        Admob.getInstance().directLoadAndInterstitial(context, id, callback);
    }

    public void loadAndShowIntersialAdHighFloor(Context context, String highId, String id, AdCallback callback) {
        Admob.getInstance().directLoadAndInterstitialHighFloor(context, highId, id, callback);
    }


    public void loadNativeAdResultCallback(final Activity activity, String id, int layoutCustomNative, AdCallback callback) {
        Admob.getInstance().loadNativeAd(((Context) activity), id, new AdCallback() {
            @Override
            public void onUnifiedNativeAdLoaded(@NonNull NativeAd unifiedNativeAd) {
                super.onUnifiedNativeAdLoaded(unifiedNativeAd);
                callback.onNativeAdLoaded(new ApNativeAd(layoutCustomNative, unifiedNativeAd));
            }

            @Override
            public void onAdFailedToLoad(@Nullable LoadAdError i) {
                super.onAdFailedToLoad(i);
                callback.onAdFailedToLoad(i);
            }

            @Override
            public void onAdImpression() {
                super.onAdImpression();
                callback.onAdImpression();
            }

            @Override
            public void onAdFailedToShow(@Nullable AdError adError) {
                super.onAdFailedToShow(adError);
                callback.onAdFailedToShow(adError);
            }

            @Override
            public void onAdClicked() {
                super.onAdClicked();
                callback.onAdClicked();
            }
        });
    }


    public void loadNativeAdResultCallbackService(final Context activity, String id, int layoutCustomNative, AdCallback callback) {
        Admob.getInstance().loadNativeAd(activity, id, new AdCallback() {
            @Override
            public void onUnifiedNativeAdLoaded(@NonNull NativeAd unifiedNativeAd) {
                super.onUnifiedNativeAdLoaded(unifiedNativeAd);
                callback.onNativeAdLoaded(new ApNativeAd(layoutCustomNative, unifiedNativeAd));
            }

            @Override
            public void onAdFailedToLoad(@Nullable LoadAdError i) {
                super.onAdFailedToLoad(i);
                callback.onAdFailedToLoad(i);
            }

            @Override
            public void onAdFailedToShow(@Nullable AdError adError) {
                super.onAdFailedToShow(adError);
                callback.onAdFailedToShow(adError);
            }

            @Override
            public void onAdClicked() {
                super.onAdClicked();
                callback.onAdClicked();
            }
        });
    }


    public void loadNativeAdResultCallbackFb(final Activity activity, String id, int admobLayout, int fbLayout, AdCallback callback) {
        Admob.getInstance().loadNativeAd(((Context) activity), id, new AdCallback() {
            @Override
            public void onUnifiedNativeAdLoaded(@NonNull NativeAd unifiedNativeAd) {
                super.onUnifiedNativeAdLoaded(unifiedNativeAd);
                try {
                    if (Objects.requireNonNull(unifiedNativeAd.getResponseInfo().getMediationAdapterClassName()).equalsIgnoreCase("com.google.ads.mediation.facebook.FacebookMediationAdapter")) {
                        callback.onNativeAdLoaded(new ApNativeAd(fbLayout, unifiedNativeAd));
                    } else {
                        callback.onNativeAdLoaded(new ApNativeAd(admobLayout, unifiedNativeAd));
                    }
                } catch (Exception e) {
                    callback.onNativeAdLoaded(new ApNativeAd(admobLayout, unifiedNativeAd));
                }
            }

            @Override
            public void onAdFailedToLoad(@Nullable LoadAdError i) {
                super.onAdFailedToLoad(i);
                callback.onAdFailedToLoad(i);
            }


            @Override
            public void onAdFailedToShow(@Nullable AdError adError) {
                super.onAdFailedToShow(adError);
                callback.onAdFailedToShow(adError);
            }

            @Override
            public void onAdClicked() {
                super.onAdClicked();
                callback.onAdClicked();
            }
        });
    }


    public void loadNativeAdsFullScreen(final Activity activity, String id, int layoutCustomNative, AdCallback callback) {
        Admob.getInstance().loadNativeAdsFullScreen(((Context) activity), id, new AdCallback() {
            @Override
            public void onUnifiedNativeAdLoaded(@NonNull NativeAd unifiedNativeAd) {
                super.onUnifiedNativeAdLoaded(unifiedNativeAd);
                callback.onNativeAdLoaded(new ApNativeAd(layoutCustomNative, unifiedNativeAd));
            }

            @Override
            public void onAdFailedToLoad(@Nullable LoadAdError i) {
                super.onAdFailedToLoad(i);
                callback.onAdFailedToLoad(i);
            }

            @Override
            public void onAdFailedToShow(@Nullable AdError adError) {
                super.onAdFailedToShow(adError);
                callback.onAdFailedToShow(adError);
            }

            @Override
            public void onAdClicked() {
                super.onAdClicked();
                callback.onAdClicked();
            }
        });
    }


    public void loadNativeAdsFullScreenFb(final Activity activity, String id, int adMobLayout, int fbLayout, AdCallback callback) {
        Admob.getInstance().loadNativeAdsFullScreen(((Context) activity), id, new AdCallback() {
            @Override
            public void onUnifiedNativeAdLoaded(@NonNull NativeAd unifiedNativeAd) {
                super.onUnifiedNativeAdLoaded(unifiedNativeAd);
                try {
                    if (Objects.requireNonNull(unifiedNativeAd.getResponseInfo().getMediationAdapterClassName()).equalsIgnoreCase("com.google.ads.mediation.facebook.FacebookMediationAdapter")) {
                        callback.onNativeAdLoaded(new ApNativeAd(fbLayout, unifiedNativeAd));
                    } else {
                        callback.onNativeAdLoaded(new ApNativeAd(adMobLayout, unifiedNativeAd));
                    }
                } catch (Exception e) {
                    callback.onNativeAdLoaded(new ApNativeAd(adMobLayout, unifiedNativeAd));
                }

//                callback.onNativeAdLoaded(new ApNativeAd(layoutCustomNative, unifiedNativeAd));
            }

            @Override
            public void onAdFailedToLoad(@Nullable LoadAdError i) {
                super.onAdFailedToLoad(i);
                callback.onAdFailedToLoad(i);
            }

            @Override
            public void onAdFailedToShow(@Nullable AdError adError) {
                super.onAdFailedToShow(adError);
                callback.onAdFailedToShow(adError);
            }

            @Override
            public void onAdClicked() {
                super.onAdClicked();
                callback.onAdClicked();
            }
        });
    }


    public void loadNativeAd(final Activity activity, String id, int layoutCustomNative, FrameLayout adPlaceHolder, ShimmerFrameLayout containerShimmerLoading, AdCallback callback) {
        Admob.getInstance().loadNativeAd(((Context) activity), id, new AdCallback() {
            @Override
            public void onUnifiedNativeAdLoaded(@NonNull NativeAd unifiedNativeAd) {
                super.onUnifiedNativeAdLoaded(unifiedNativeAd);

                Log.e("FFFFF", "onUnifiedNativeAdLoaded: " + unifiedNativeAd.getResponseInfo());
                Log.e("FFFFF", "onUnifiedNativeAdLoaded: " + unifiedNativeAd.getResponseInfo());

                callback.onNativeAdLoaded(new ApNativeAd(layoutCustomNative, unifiedNativeAd));
                populateNativeAdView(activity, new ApNativeAd(layoutCustomNative, unifiedNativeAd), adPlaceHolder, containerShimmerLoading);
            }

            @Override
            public void onAdImpression() {
                super.onAdImpression();
                callback.onAdImpression();
            }

            @Override
            public void onAdFailedToLoad(@Nullable LoadAdError i) {
                super.onAdFailedToLoad(i);
                callback.onAdFailedToLoad(i);
            }

            @Override
            public void onAdFailedToShow(@Nullable AdError adError) {
                super.onAdFailedToShow(adError);
                callback.onAdFailedToShow(adError);
            }

            @Override
            public void onAdClicked() {
                super.onAdClicked();
                callback.onAdClicked();
            }
        });
    }


    public void loadNativePrioritySameTime(Activity activity, String ID_NATIVE_PRIORITY, String ID_NATIVE_NORMAL, int layout, final AdCallback adCallback) {
        Admob.getInstance().loadNativePrioritySameTime(activity, ID_NATIVE_PRIORITY, ID_NATIVE_NORMAL, layout, adCallback);
    }

    public void loadNative3Alternate(Activity activity, String ID_NATIVE_PRIORITY, String ID_NATIVE_MEDIUM, String ID_NATIVE_NORMAL, int layout, AdCallback callback) {
        Admob.getInstance().loadNative3Alternate(activity, ID_NATIVE_PRIORITY, ID_NATIVE_MEDIUM, ID_NATIVE_NORMAL, layout, callback);
    }

    public void loadNativePriorityAlternate(final Activity activity, String ID_NATIVE_PRIORITY, final String ID_NATIVE_NORMAL, final int layout, final AdCallback adCallback) {
        Admob.getInstance().loadNativePriorityAlternate(activity, ID_NATIVE_PRIORITY, ID_NATIVE_NORMAL, layout, adCallback);
    }


    public void loadNativePriorityAlternateFb(final Activity activity, String ID_NATIVE_PRIORITY, final String ID_NATIVE_NORMAL, final int adLayout, final int fbLayout, final AdCallback adCallback) {
        Admob.getInstance().loadNativePriorityAlternateFB(activity, ID_NATIVE_PRIORITY, ID_NATIVE_NORMAL, adLayout, fbLayout, adCallback);
    }

    public void loadNative3SameTime(Activity activity, String ID_NATIVE_PRIORITY, String ID_NATIVE_MEDIUM, String ID_NATIVE_NORMAL, int layout, final AdCallback adCallback) {
        Admob.getInstance().loadNative3SameTime(activity, ID_NATIVE_PRIORITY, ID_NATIVE_MEDIUM, ID_NATIVE_NORMAL, layout, adCallback);
    }

    public QtonzAdAdapter getNativeRepeatAdapter(final Activity activity, String str, int i, int i2, RecyclerView.Adapter adapter, final QtonzAdPlacer.Listener listener, int i3, boolean isRepeting) {
        return Admob.getInstance().getNativeRepeatAdapter(activity, str, i, i2, adapter, listener, i3, isRepeting);
    }


    public void populateNativeAdView(Activity activity, ApNativeAd apNativeAd, FrameLayout adPlaceHolder, ShimmerFrameLayout containerShimmerLoading) {
        try {
            if (apNativeAd.getAdmobNativeAd() == null && apNativeAd.getNativeView() == null) {
                containerShimmerLoading.setVisibility(View.GONE);
                return;
            }
            @SuppressLint("InflateParams")
            NativeAdView adView = (NativeAdView) LayoutInflater.from(activity).inflate(apNativeAd.getLayoutCustomNative(), null);
            containerShimmerLoading.stopShimmer();
            containerShimmerLoading.setVisibility(View.GONE);
            adPlaceHolder.setVisibility(View.VISIBLE);
            Admob.getInstance().populateUnifiedNativeAdView(apNativeAd.getAdmobNativeAd(), adView);
            adPlaceHolder.removeAllViews();
            adPlaceHolder.addView(adView);
        } catch (Exception e) {

        }
    }

    public void populateNativeAdViewService(Context activity, ApNativeAd apNativeAd, FrameLayout adPlaceHolder, ShimmerFrameLayout containerShimmerLoading) {
        try {
            if (apNativeAd.getAdmobNativeAd() == null && apNativeAd.getNativeView() == null) {
                containerShimmerLoading.setVisibility(View.GONE);
                return;
            }
            @SuppressLint("InflateParams") NativeAdView adView = (NativeAdView) LayoutInflater.from(activity).inflate(apNativeAd.getLayoutCustomNative(), null);
            containerShimmerLoading.stopShimmer();
            containerShimmerLoading.setVisibility(View.GONE);
            adPlaceHolder.setVisibility(View.VISIBLE);
            Admob.getInstance().populateUnifiedNativeAdView(apNativeAd.getAdmobNativeAd(), adView);
            adPlaceHolder.removeAllViews();
            adPlaceHolder.addView(adView);
        } catch (Exception e) {

        }
    }

    public void initRewardAds(Context context, String id) {
        Admob.getInstance().initRewardAds(context, id);
    }

    public void initRewardAds(Context context, String id, AdCallback callback) {
        Admob.getInstance().initRewardAds(context, id, callback);
    }

    public void getRewardInterstitial(Context context, String id, AdCallback callback) {
        Admob.getInstance().getRewardInterstitial(context, id, callback);
    }

    public void showRewardInterstitial(Activity activity, RewardedInterstitialAd rewardedInterstitialAd, RewardCallback adCallback) {
        Admob.getInstance().showRewardInterstitial(activity, rewardedInterstitialAd, adCallback);
    }

    public void showRewardAds(Activity context, RewardCallback adCallback) {
        Admob.getInstance().showRewardAds(context, adCallback);
    }

    public void showRewardAds(Activity context, RewardedAd rewardedAd, RewardCallback adCallback) {
        Admob.getInstance().showRewardAds(context, rewardedAd, adCallback);
    }

    public void initLoadAndShowRewardAds(Context context, String id, RewardCallback callback) {
        Admob.getInstance().initLoadAndShowRewardAds(context, id, callback);
    }

    public void initLoadAndShowRewardAdsPriorityAlternate(Context context, String ID_NATIVE_PRIORITY, final String ID_NATIVE_NORMAL, RewardCallback callback) {
        Admob.getInstance().initLoadAndShowRewardAdsPriorityAlternate(context, ID_NATIVE_PRIORITY, ID_NATIVE_NORMAL, callback);
    }


    AppCompatActivity activity;
    private AppUpdateManager appUpdateManager;
    boolean flexiblecheck = false;
    ActivityResultLauncher<IntentSenderRequest> updateLauncher;

    public void appUpdateDilog(AppCompatActivity context, boolean flexiblecheck, ActivityResultLauncher<IntentSenderRequest> updateLauncher) {
        this.activity = context;
        this.flexiblecheck = flexiblecheck;
        this.updateLauncher = updateLauncher;
        appUpdateManager = AppUpdateManagerFactory.create(activity);
        checkUpdate();
    }

    private final IntentSenderForResultStarter updateResultStarter =
            new IntentSenderForResultStarter() {
                @Override
                public void startIntentSenderForResult(@NonNull IntentSender intent, int i, @Nullable Intent fillInIntent, int flagsMask, int flagsValues, int i3, @Nullable Bundle bundle) throws IntentSender.SendIntentException {
                    IntentSenderRequest request = new IntentSenderRequest.Builder(intent)
                            .setFillInIntent(fillInIntent)
                            .setFlags(flagsValues, flagsMask)
                            .build();
                    // launch updateLauncher
                    updateLauncher.launch(request);
                }


            };

//    private final ActivityResultLauncher<IntentSenderRequest> updateLauncher =
//            activity.registerForActivityResult(
//                    new ActivityResultContracts.StartIntentSenderForResult(),
//                    result -> {
//                        if (result.getData() == null) return;
//                        if (result.getResultCode() == 65) {
//                            Toast.makeText(activity, "Downloading started", Toast.LENGTH_SHORT).show();
//                            if (result.getResultCode() != Activity.RESULT_OK) {
//                                Toast.makeText(activity, "Downloading failed", Toast.LENGTH_SHORT).show();
//                            }
//                        }
//                    }
//            );

    private final InstallStateUpdatedListener listener = state -> {
        if (state.installStatus() == InstallStatus.DOWNLOADING) {
            long bytesDownloaded = state.bytesDownloaded();
            long totalBytesToDownload = state.totalBytesToDownload();
            // Handle download progress if needed
        }

        if (state.installStatus() == InstallStatus.DOWNLOADED) {
            if (appUpdateManager != null) {
                appUpdateManager.completeUpdate();
            }
        }
    };


    private void checkUpdate() {
        Task<AppUpdateInfo> appUpdateInfoTask = appUpdateManager != null ? appUpdateManager.getAppUpdateInfo() : null;

        int ischeck;
        if (flexiblecheck) {
            ischeck = AppUpdateType.FLEXIBLE;
        } else {
            ischeck = AppUpdateType.IMMEDIATE;
        }

        if (appUpdateInfoTask != null) {
            appUpdateInfoTask.addOnSuccessListener(appUpdateInfo -> {
                if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE && appUpdateInfo.isUpdateTypeAllowed(ischeck)) {
                    Log.e("Update Dialog", " --> checkUpdate --> if");

                    try {
                        Log.d("Update", " --> No Update available 12 213 123");
//                        MyApplication.getInstance().setIsShowCheckForUpdateDialog(true);

                        if (appUpdateManager != null) {
                            appUpdateManager.startUpdateFlowForResult(
                                    appUpdateInfo,
                                    updateResultStarter,
                                    AppUpdateOptions.newBuilder(ischeck).build(),
                                    65
                            );
                        }
                    } catch (IntentSender.SendIntentException exception) {
                        Log.e("Update Dialog", " --> checkUpdate --> IntentSender.SendIntentException --> ERROR = " + exception);
                        Toast.makeText(
                                activity,
                                "Somthing Wrong",
                                Toast.LENGTH_SHORT
                        ).show();
                    } catch (Exception e) {
                        Log.e("Update Dialog", " --> checkUpdate --> ERROR = " + e);
                    }
                } else {
                    Log.e("Update", " --> No Update available");
                }
            }).addOnFailureListener(e ->
                    Log.e("Update Dialog,", " --> checkUpdate --> Failed = " + e.getMessage())
            );

            appUpdateManager.registerListener(listener);
        }
    }

    public void showBanner(ViewGroup adView, Activity context) {
        Admob.getInstance().showBanner(adView, context);
    }

    public void preloadLoadBanner(Context mActivity, String id, AdCallback adCallback) {
        Admob.getInstance().preLoadBanner(mActivity, id, adCallback);
    }

    private static void callInstallApi(
            Context context,
            String installReferrer,
            String clickId,
            String deviceId
    ) {

        Log.d(TAG, "Calling HouseAds Install API");

        HouseAdsClient.INSTANCE.sendInstall(
                installReferrer,
                clickId,
                deviceId,
                new ApiCallback<InstallResult>() {

                    @Override
                    public void onSuccess(InstallResult result) {

                        Log.d(TAG, "INSTALL API SUCCESS: " + result);

                    }

                    @Override
                    public void onError(ApiError error) {

                        Log.e(TAG, "INSTALL API FAILED: "
                                + error.getCode()
                                + " - " + error.getMessage());
                    }
                }
        );
    }

}
