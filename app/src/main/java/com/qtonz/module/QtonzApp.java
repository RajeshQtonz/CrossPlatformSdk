package com.qtonz.module;

import android.util.Log;
import android.view.ViewGroup;

import com.ads.qtonz.admob.Admob;
import com.ads.qtonz.admob.AppOpenManager;
import com.ads.qtonz.ads.QtonzAd;
import com.ads.qtonz.ads.wrapper.ApNativeAd;
import com.ads.qtonz.application.AdsMultiDexApplication;
import com.ads.qtonz.billing.AppPurchase;
import com.ads.qtonz.config.AdjustConfig;
import com.ads.qtonz.config.QtonzAdConfig;
import com.ads.qtonz.retrofit.HouseAdsClient;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.FullScreenContentCallback;

import java.util.ArrayList;
import java.util.List;

import androidx.annotation.NonNull;
import androidx.lifecycle.MutableLiveData;

public class QtonzApp extends AdsMultiDexApplication {

    public static ApNativeAd mApNativeAd;

    public MutableLiveData<ApNativeAd> nativeAdsLanguage = new MutableLiveData<>();
    public MutableLiveData<ApNativeAd> nativeAdsLanguage2 = new MutableLiveData<>();
    public MutableLiveData<ViewGroup> preloadBanner = new MutableLiveData<>();


    public String intterialID = "ca-app-pub-3940256099942544/1033173712";
    public String bannerId = "ca-app-pub-3940256099942544/9214589741";
    public String nativeId = "ca-app-pub-3940256099942544/2247696110";
    public String bannerCollapsingId = "ca-app-pub-3940256099942544/2014213617";
    public String rewardAdID = "ca-app-pub-3940256099942544/5224354917";
    public String appopenResumeId = "ca-app-pub-3940256099942544/9257395921";

    private static QtonzApp context;
    public MutableLiveData<Boolean> isAdCloseSplash = new MutableLiveData<>();

    public static QtonzApp getApplication() {
        return context;
    }


    @Override
    public void onCreate() {
        super.onCreate();
        context = this;
        initAds();
        initBilling();
        AppOpenManager.getInstance().setEnableScreenContentCallback(true);
        AppOpenManager.getInstance().setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override
            public void onAdClicked() {
                super.onAdClicked();
                Log.e("ONREUMEAD", "==> onAdClicked");
            }

            @Override
            public void onAdDismissedFullScreenContent() {
                super.onAdDismissedFullScreenContent();
                Log.e("ONREUMEAD", "==> onAdDismissedFullScreenContent");
            }

            @Override
            public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                super.onAdFailedToShowFullScreenContent(adError);
                Log.e("ONREUMEAD", "==> onAdFailedToShowFullScreenContent");
            }

            @Override
            public void onAdImpression() {
                super.onAdImpression();
                Log.e("ONREUMEAD", "==> onAdImpression");
            }

            @Override
            public void onAdShowedFullScreenContent() {
                super.onAdShowedFullScreenContent();
                Log.e("ONREUMEAD", "==> onAdShowedFullScreenContent.");
            }
        });
    }

    private void initAds() {
//        String environment = BuildConfig.DEBUG ? QtonzAdConfig.ENVIRONMENT_DEVELOP : QtonzAdConfig.ENVIRONMENT_PRODUCTION;
        mQtonzAdConfig = new QtonzAdConfig(this, QtonzAdConfig.ENVIRONMENT_DEVELOP);
        AdjustConfig adjustConfig = new AdjustConfig(true, getString(R.string.adjust_token));

        mQtonzAdConfig.setAdjustConfig(adjustConfig);

        mQtonzAdConfig.setFacebookClientToken(getString(R.string.facebook_client_token));
        mQtonzAdConfig.setAdjustTokenTiktok(getString(R.string.tiktok_token));
        mQtonzAdConfig.setIdAdResume("ca-app-pub-3940256099942544/9257395921");
        mQtonzAdConfig.setAppFlayerDebug(true);
        mQtonzAdConfig.setAppFlayerToken("uPWDReXbYBs8CFP49yBa3H");

        QtonzAd.getInstance().init(this, mQtonzAdConfig);
        Admob.getInstance().setDisableAdResumeWhenClickAds(false);
        Admob.getInstance().setOpenActivityAfterShowInterAds(true);

//        AppPurchase.getInstance().setPurchase(true);
        AppOpenManager.getInstance().setAppResumeAdIdNormalFloor("ca-app-pub-3940256099942544/9257395921");
        AppOpenManager.getInstance().disableAppResumeWithActivity(SplashActivity.class);

        AppOpenManager.getInstance().setLoadAndShowAdAppopen(true);
        AppOpenManager.getInstance().setAppOpenTimeOut(8000L);

    }

    private void initBilling() {
        List<String> listIAP = new ArrayList<>();
        listIAP.add("android.test.purchased");
        List<String> listSub = new ArrayList<>();
        AppPurchase.getInstance().initBilling(this, listIAP, listSub);
    }
}
