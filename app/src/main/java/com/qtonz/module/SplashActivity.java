package com.qtonz.module;


import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.view.ViewGroup;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.ads.qtonz.admob.Admob;
import com.ads.qtonz.admob.AdsConsentManager;
import com.ads.qtonz.admob.AppOpenManager;
import com.ads.qtonz.ads.QtonzAd;
import com.ads.qtonz.ads.SmartInterAdLoader;
import com.ads.qtonz.ads.TwoInterAdLoad;
import com.ads.qtonz.ads.wrapper.ApNativeAd;
import com.ads.qtonz.funtion.AdCallback;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.LoadAdError;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;

import kotlin.Unit;

@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {
    AdsConsentManager adsConsentManager;

    boolean isEnableUMP = true;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        Log.e("requestUMP", "Onspasl");

        String android_id = Settings.Secure.getString(this.getContentResolver(), Settings.Secure.ANDROID_ID);
        String deviceId = md5(android_id).toUpperCase();

//        if (isEnableUMP) {

        adsConsentManager = new AdsConsentManager(this);
//
//        adsConsentManager.requestUMP(
//                true, // enableDebug
//                deviceId, // testDevice
//                false, // resetData
//                canRequestAds -> {
//                    long callbackTime = System.currentTimeMillis();
//                    Log.d("AdsConsentManager", "UMP callback triggered: canRequestAds=" + canRequestAds + ", timestamp=" + callbackTime);
//                    runOnUiThread(() -> {
//                        Log.d("AdsConsentManager", "Running loadSplash on UI thread, timestamp=" + System.currentTimeMillis());
//                        loadSplash();
//                    });
//                }
//        );


        adsConsentManager.requestUMP(canRequestAds ->
                new Handler(Looper.getMainLooper()).postDelayed(
                        () -> loadSplash(),
                        5000
                )
        );

//            loadSplash();
//
//        } else {
//
//            QtonzAd.getInstance().initAdsNetwork();
//
//            loadSplash();
//
//        }

    }

    boolean isAdClicked = false;

    @Override
    protected void onStart() {
        super.onStart();
    }

    public String md5(final String s) {
        try {
            // Create MD5 Hash
            MessageDigest digest = java.security.MessageDigest
                    .getInstance("MD5");
            digest.update(s.getBytes());
            byte messageDigest[] = digest.digest();

            // Create Hex String
            StringBuffer hexString = new StringBuffer();
            for (int i = 0; i < messageDigest.length; i++) {
                String h = Integer.toHexString(0xFF & messageDigest[i]);
                while (h.length() < 2)
                    h = "0" + h;
                hexString.append(h);
            }
            return hexString.toString();

        } catch (NoSuchAlgorithmException e) {
        }
        return "";
    }

    private void loadSplash() {

        QtonzAd.getInstance().preloadLoadBanner(this, QtonzApp.getApplication().bannerId, new AdCallback() {
            @Override
            public void onBannerLoaded(ViewGroup viewGroup) {
                super.onBannerLoaded(viewGroup);
                QtonzApp.getApplication().preloadBanner.setValue(viewGroup);
            }
        });

        QtonzAd.getInstance().loadBanner(this, QtonzApp.getApplication().bannerId, new AdCallback() {
            @Override
            public void onAdClicked() {
                super.onAdClicked();
                isAdClicked = true;
            }
        });

        ArrayList<String> list = new ArrayList<>();
        list.add("ca-app-pub-3940256099942544/1033173712as");
        list.add("ca-app-pub-3940256099942544/1033173712sad");

        if (isDestroyed() || isFinishing()) return;

        SmartInterAdLoader.INSTANCE.loadAndShowSplash(
                this,
                list,
                15L,
                () -> {
                    startActivity(new Intent(SplashActivity.this, CrossPlatformMbitActivity.class));
                    finish();
                    return null;
                },
                new AdCallback() {

                    @Override
                    public void onAdLoaded() {
                        super.onAdLoaded();

                    }

                    @Override
                    public void onAdFailedToLoad(@Nullable LoadAdError i) {
                        super.onAdFailedToLoad(i);
                        Log.e("AdvertViewModel", "splash_inter_fail_to_load");
                    }

                    @Override
                    public void onAdImpression() {
                        super.onAdImpression();

                        Log.e("AdvertViewModel", "splash_inter_display");

                    }

                    @Override
                    public void onAdClosed() {
                        super.onAdClosed();

                        Log.e("AdvertViewModel", "splash_inter_close");

                    }
                }
        );

//
//        TwoInterAdLoad.INSTANCE.loadAndShowSplash(this, 15000,6000,list, () -> {
//            Log.e("SmartInterAdLoader", "onNextAction: ");
//            startActivity(new Intent(SplashActivity.this, MbitActivity.class));
//            finish();
//            return Unit.INSTANCE;
//        }, new AdCallback() {
//
//            @Override
//            public void onAdLoaded() {
//                super.onAdLoaded();
//                Log.e("SmartInterAdLoader", "onAdLoaded: call");
//            }
//
//            @Override
//            public void onAdFailedToLoad(@Nullable LoadAdError i) {
//                super.onAdFailedToLoad(i);
//                Log.e("SmartInterAdLoader", "onAdFailedToLoad: call");
//            }
//
//            @Override
//            public void onAdClosed() {
//                super.onAdClosed();
//                Log.e("SmartInterAdLoader", "onAdClosed: call");
//            }
//        });



/*        Handler handler = new Handler(Looper.getMainLooper());
//        Runnable runnable = () -> {
            ArrayList<String> list =new ArrayList<>();
            list.add("ca-app-pub-3940256099942544/9257395921");
            list.add("ca-app-pub-3940256099942544/6300978111");
            AppOpenManager.getInstance().loadOpenAppAdSplashFloor(this,"ca-app-pub-3940256099942544/9257395921","ca-app-pub-3940256099942544/6300978111",true,1000,30000,new AdCallback(){
                public void onNextAction() {
                    super.onNextAction();
                    Log.e("Qtonz-Studio", "onNextAction: ");
                    startActivity(new Intent(SplashActivity.this, MbitActivity.class));
                    finish();
                }

                @Override
                public void onAdSplashReady() {
                    super.onAdSplashReady();
                    Log.e("Qtonz-Studio", "onAdSplashReady: ");
//                    if (!isAdClicked) {
//                        showInteAds();
//                    }
                }

//            QtonzAd.getInstance().loadSplashInterstitialAds(SplashActivity.this, BuildConfig.ad_interstitial_splash, false, 25000, 1000, new AdCallback() {
//                @Override
//                public void onNextAction() {
//                    super.onNextAction();
//                    Log.e("Qtonz-Studio", "onNextAction: ");
//                    startActivity(new Intent(SplashActivity.this, MbitActivity.class));
//                    finish();
//                }
//
//                @Override
//                public void onAdSplashReady() {
//                    super.onAdSplashReady();
//                    Log.e("Qtonz-Studio", "onAdSplashReady: ");
//                    if (!isAdClicked) {
//                        showInteAds();
//                    }
//                }
//            });


        });
//        handler.postDelayed(runnable, 5000);*/
    }

    private void showInteAds() {
        Admob.getInstance().onShowSplash(SplashActivity.this, new AdCallback() {
            @Override
            public void onNextAction() {
                super.onNextAction();
                startActivity(new Intent(SplashActivity.this, MbitActivity.class));
                finish();
            }
        });
    }


    private void navigateToNextScreen() {
        if (isDestroyed() || isFinishing()) {
            return;
        }
        startActivity(new Intent(SplashActivity.this, LangugeActivity.class));
        finish();

    }

    public void preLoadNativeAd() {

        QtonzAd.getInstance().loadNativeAdResultCallback(this, QtonzApp.getApplication().nativeId, R.layout.native_large, new AdCallback() {
            @Override
            public void onNativeAdLoaded(ApNativeAd nativeAd) {
                super.onNativeAdLoaded(nativeAd);
                QtonzApp.getApplication().nativeAdsLanguage.setValue(nativeAd);
            }

            @Override
            public void onAdFailedToLoad(@org.jetbrains.annotations.Nullable LoadAdError i) {
                super.onAdFailedToLoad(i);

                QtonzApp.getApplication().nativeAdsLanguage = null;
            }

            @Override
            public void onAdFailedToShow(@org.jetbrains.annotations.Nullable AdError adError) {
                super.onAdFailedToShow(adError);
                QtonzApp.getApplication().nativeAdsLanguage = null;
            }
        });


        QtonzAd.getInstance().loadNativeAdResultCallback(this, QtonzApp.getApplication().nativeId, R.layout.native_large, new AdCallback() {
            @Override
            public void onNativeAdLoaded(ApNativeAd nativeAd) {
                super.onNativeAdLoaded(nativeAd);
                QtonzApp.getApplication().nativeAdsLanguage2.setValue(nativeAd);
            }

            @Override
            public void onAdFailedToLoad(@org.jetbrains.annotations.Nullable LoadAdError i) {
                super.onAdFailedToLoad(i);
                QtonzApp.getApplication().nativeAdsLanguage2 = null;
            }

            @Override
            public void onAdFailedToShow(@org.jetbrains.annotations.Nullable AdError adError) {
                super.onAdFailedToShow(adError);
                QtonzApp.getApplication().nativeAdsLanguage2 = null;
            }
        });

    }


    private void appOpenManger() {
        AppOpenManager.getInstance().loadOpenAppAdSplash(this, QtonzApp.getApplication().appopenResumeId, 1000, 20000, false, new AdCallback() {
            @Override
            public void onAdSplashReady() {
                super.onAdSplashReady();
                Log.e("EEEEEEE", "==> onAdSplashReady");
                if (isDestroyed() || isFinishing()) return;
                showAdsOpenAppSplash();

            }

            @Override
            public void onNextAction() {
                super.onNextAction();
                Log.e("EEEEEEE", "==> onNextAction");
                if (isDestroyed() || isFinishing()) return;
                startActivity(new Intent(SplashActivity.this, MbitActivity.class));
                finish();
            }
        });

    }

    private void showAdsOpenAppSplash() {
        AppOpenManager.getInstance().showAppOpenSplash(
                this,
                new AdCallback() {
                    @Override
                    public void onNextAction() {
                        super.onNextAction();
                        if (isDestroyed() || isFinishing()) return;
                        startActivity(new Intent(SplashActivity.this, MbitActivity.class));
                        finish();
                    }
                }
        );
    }


    @Override
    protected void onResume() {
        super.onResume();
        AppOpenManager.getInstance().disableAppResume();

//        if (isAdClicked) {
//            isAdClicked = false;
//            showInteAds();
//        }

    }

    @Override
    protected void onPause() {
        super.onPause();
        isAdClicked = true;
        Log.e("Qtonz-Studio", "onPause: ");
    }
}
