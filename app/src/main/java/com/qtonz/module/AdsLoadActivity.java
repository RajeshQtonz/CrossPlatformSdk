package com.qtonz.module;

import androidx.appcompat.app.AppCompatActivity;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.ads.qtonz.admob.AppOpenManager;
import com.ads.qtonz.ads.BannerAds;
import com.ads.qtonz.ads.NativeAds;
import com.ads.qtonz.ads.QtonzAd;
import com.ads.qtonz.ads.SmartNativeAdLoader;
import com.ads.qtonz.funtion.AdCallback;
import com.ads.qtonz.funtion.BannerAdCallback;
import com.ads.qtonz.helper.BannerAdHelper;
import com.ads.qtonz.helper.BannerType;
import com.ads.qtonz.helper.banner.BannerAdConfig;
import com.ads.qtonz.helper.banner.param.BannerAdParam;
import com.ads.qtonz.util.AppConstant;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.LoadAdError;


import org.jetbrains.annotations.Nullable;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import static com.ads.qtonz.admob.Admob.BANNER_INLINE_LARGE_STYLE;
import static com.qtonz.module.QtonzApp.mApNativeAd;

import java.util.ArrayList;
import java.util.List;

public class AdsLoadActivity extends AppCompatActivity {

    int checkId = 0;

    ViewGroup banerView;
    FrameLayout fr_ads;
    FrameLayout fr_ads_banner;
    FrameLayout layoutAdNative;
    ShimmerFrameLayout shimmer_native;
    ShimmerFrameLayout shimmerContainerNative;
    TextView txtView;
    Button btnNext;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ads_load);


        banerView = findViewById(R.id.banerView);
        btnNext = findViewById(R.id.btnNext);

        fr_ads = findViewById(R.id.fr_ads);
        fr_ads_banner = findViewById(R.id.fr_ads_banner);
        shimmer_native = findViewById(R.id.shimmer_native);
        txtView = findViewById(R.id.txtView);
        shimmerContainerNative = findViewById(R.id.shimmerContainerNative);
        layoutAdNative = findViewById(R.id.layoutAdNative);
//        loadBannerAd();

        btnNext.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(AdsLoadActivity.this, LangugeActivity.class);
                startActivity(intent);
            }
        });

        checkId = getIntent().getIntExtra("id", 0);
        if (checkId == 1) {
            banerView.setVisibility(View.VISIBLE);
            fr_ads.setVisibility(View.GONE);
            QtonzAd.getInstance().loadAndShowIntersialAdHighFloor(this, QtonzApp.getApplication().bannerId, BANNER_INLINE_LARGE_STYLE, new AdCallback());
//            QtonzAd.getInstance().loadBannerLarge(this, QtonzApp.getApplication().bannerId, findViewById(R.id.banner_container), findViewById(R.id.shimmer_container_banner), new AdCallback());
//            QtonzAd.getInstance().reloadLoadBanner(this, QtonzApp.getApplication().bannerId,15,true,new AdCallback());


        } else if (checkId == 2) {
            fr_ads.setVisibility(View.GONE);
            banerView.setVisibility(View.VISIBLE);
//            QtonzAd.getInstance().showBanner(QtonzApp.getApplication().preloadBanner.getValue(), this);


//            loadBannerNew();

            ArrayList<String> list = new ArrayList<>();
            list.add("ca-app-pub-3940256099942544/9214589741sa");
            list.add("ca-app-pub-3940256099942544/9214589741sad");

            BannerAds.INSTANCE.loadBanner(
                    this,
                    fr_ads_banner,
                    "HOME",
                    list,
                    true,
                    BannerType.COLLAPSIBLE,
                    "bottom", new BannerAdCallback() {
                        @Override
                        public void onAdLoaded() {
                            BannerAdCallback.super.onAdLoaded();
                        }
                    }
            );


//
        } else if (checkId == 3) {
            banerView.setVisibility(View.GONE);
            fr_ads.setVisibility(View.VISIBLE);
//            QtonzAd.getInstance().loadNativeAd(this, QtonzApp.getApplication().nativeId, R.layout.native_medium, fr_ads, shimmer_native, new AdCallback() {
//                @Override
//                public void onAdFailedToLoad(@Nullable LoadAdError i) {
//                    super.onAdFailedToLoad(i);
//                    fr_ads.removeAllViews();
//                }
//
//                @Override
//                public void onAdFailedToShow(@Nullable AdError adError) {
//                    super.onAdFailedToShow(adError);
//                    fr_ads.removeAllViews();
//                }
//            });

            ArrayList<String> list = new ArrayList<>();
            list.add("ca-app-pub-3940256099942544/22476961102");
            list.add("ca-app-pub-3940256099942544/22476961103");

            NativeAds.Companion.getINSTANCE().loadNative(this, R.layout.native_large, fr_ads, "nativeId", list, true, new AdCallback());

        } else if (checkId == 4) {
            banerView.setVisibility(View.GONE);
            fr_ads.setVisibility(View.VISIBLE);
//            if (mApNativeAd != null) {
//                QtonzAd.getInstance().populateNativeAdView(this, mApNativeAd, fr_ads, shimmer_native);
//            }


            SmartNativeAdLoader.INSTANCE.showNativeAd(this, R.layout.native_medium, "nativeId", fr_ads, shimmer_native);
        } else if (checkId == 5) {
            txtView.setVisibility(View.VISIBLE);
            banerView.setVisibility(View.GONE);
            fr_ads.setVisibility(View.GONE);
        } else if (checkId == 6) {
            txtView.setVisibility(View.VISIBLE);
            banerView.setVisibility(View.GONE);
            fr_ads.setVisibility(View.GONE);
        } else if (checkId == 7) {
            txtView.setText("RewardAd Loded");
            txtView.setVisibility(View.VISIBLE);
            banerView.setVisibility(View.GONE);
            fr_ads.setVisibility(View.GONE);
        } else if (checkId == 8) {
            txtView.setText("three tap to Loded ad");
            txtView.setVisibility(View.VISIBLE);
            banerView.setVisibility(View.GONE);
            fr_ads.setVisibility(View.GONE);
        } else if (checkId == 9) {
            banerView.setVisibility(View.GONE);
            fr_ads.setVisibility(View.GONE);
            layoutAdNative.setVisibility(View.VISIBLE);

            QtonzAd.getInstance().loadNativeAd(this, QtonzApp.getApplication().nativeId, R.layout.native_large, layoutAdNative, shimmerContainerNative, new AdCallback() {
                @Override
                public void onAdFailedToLoad(@Nullable LoadAdError i) {
                    super.onAdFailedToLoad(i);
                    fr_ads.removeAllViews();
                }

                @Override
                public void onAdFailedToShow(@Nullable AdError adError) {
                    super.onAdFailedToShow(adError);
                    fr_ads.removeAllViews();
                }
            });


        }
    }

    private void loadBannerNew() {
        try {

            String json = "{\n" +
                    "  \"enable\": true,\n" +
                    "  \"is_collapsible\": true,\n" +
                    "  \"list_ads\": [\n" +
                    "    {\n" +
                    "      \"enable_ad\": false,\n" +
                    "      \"adunit\": \"ca-app-pub-5019989394447925/3698879883\"\n" +
                    "    },\n" +
                    "    {\n" +
                    "      \"enable_ad\": true,\n" +
                    "      \"adunit\": \"ca-app-pub-5019989394447925/9812135744\"\n" +
                    "    }\n" +
                    "  ]\n" +
                    "}";

            JSONObject obj = new JSONObject(json);

            boolean enable = obj.getBoolean("enable");
            boolean isCollapsible = obj.getBoolean("is_collapsible");

            JSONArray adArray = obj.getJSONArray("list_ads");

            // Collect all active (enabled = true) adunits
            ArrayList<String> activeAdUnits = new ArrayList<>();

            for (int i = 0; i < adArray.length(); i++) {
                JSONObject adObj = adArray.getJSONObject(i);

                boolean enableAd = adObj.getBoolean("enable_ad");
                String adUnit = adObj.getString("adunit");

                if (enableAd) {
                    activeAdUnits.add(adUnit);
                }
            }

            // If switching flag is OFF → stop loading
            if (!enable) {
                Log.d("ADS", "Main enable OFF — No ads loaded");
                return;
            }

            // No enabled adunit exists → stop loading
            if (activeAdUnits.isEmpty()) {
                Log.d("ADS", "No enabled adunits found in JSON");
                return;
            }

            // Start loading 1st adunit → fallback on fail
            if (isCollapsible) {
                loadCollapsibleWithFallback(this, activeAdUnits, 0);
            } else {
                loadNormalBannerWithFallback(this, activeAdUnits, 0);
            }


        } catch (JSONException e) {
            e.printStackTrace();
        }

    }

    private void loadCollapsibleWithFallback(Activity activity, List<String> adUnits, int index) {

        // If all adunits tried → stop loading
        if (index >= adUnits.size()) {
            Log.d("ADS", "All adunits failed");
            return;
        }

        String currentAdUnit = adUnits.get(index);

        Log.d("ADS", "Trying AdUnit: " + currentAdUnit);

        QtonzAd.getInstance().loadCollapsibleBanner(
                activity,
                currentAdUnit,
                AppConstant.CollapsibleGravity.BOTTOM,
                new AdCallback() {

                    @Override
                    public void onAdFailedToLoad(LoadAdError error) {
                        super.onAdFailedToLoad(error);
                        Log.d("ADS", "Failed → " + currentAdUnit);

                        // Try next adunit
                        loadCollapsibleWithFallback(activity, adUnits, index + 1);
                    }

                    @Override
                    public void onAdClicked() {
                        super.onAdClicked();
                    }
                }
        );
    }


    private void loadNormalBannerWithFallback(Activity activity, List<String> adUnits, int index) {

        // If all adunits tried → stop loading
        if (index >= adUnits.size()) {
            Log.d("ADS", "All adunits failed");
            return;
        }

        String currentAdUnit = adUnits.get(index);

        Log.d("ADS", "Trying AdUnit: " + currentAdUnit);

        QtonzAd.getInstance().loadBanner(
                activity,
                currentAdUnit,
                new AdCallback() {

                    @Override
                    public void onAdFailedToLoad(LoadAdError error) {
                        super.onAdFailedToLoad(error);
                        Log.d("ADS", "Failed → " + currentAdUnit);

                        // Try next adunit
                        loadCollapsibleWithFallback(activity, adUnits, index + 1);
                    }

                    @Override
                    public void onAdClicked() {
                        super.onAdClicked();
                    }
                }
        );
    }


    private final void loadBannerAd() {
        BannerAdHelper initBannerAd = initBannerAd();

        initBannerAd.setBannerContentView(fr_ads_banner).setTagForDebug("BANNER=>>>");
        initBannerAd.requestAds((BannerAdParam) BannerAdParam.Request.create());

        initBannerAd.registerAdListener(new AdCallback() {
            @Override // com.ads.control.funtion.AdCallback
            public void onBannerLoaded(ViewGroup viewGroup) {
                super.onBannerLoaded(viewGroup);

            }
        });
    }


    private BannerAdHelper initBannerAd() {
//        String asString = RemoteConfigKt.get(this.remoteConfig, AperoConstantsKt.banner_all_high_KEY).asString();
//        boolean asBoolean = RemoteConfigKt.get(this.remoteConfig, AperoConstantsKt.Banner_all_KEY).asBoolean();
//        if (Intrinsics.areEqual(asString, AperoAd.REQUEST_TYPE.ALTERNATE)) {
//            Log.d("BANNER_Perm", "banner ad 2id loading: ");
//            return new BannerAd2FloorHelper(this, this, new BannerAd2FloorConfig(BuildConfig.Banner_all, BuildConfig.Banner_all_high, asBoolean, true));
//        }
        Log.d("BANNER_Perm", "banner ad 1id loading: ");
        return new BannerAdHelper(this, this, new BannerAdConfig(QtonzApp.getApplication().bannerId, true, true));
    }


    @Override
    protected void onResume() {
        super.onResume();
        AppOpenManager.getInstance().enableAppResume();
//        QtonzAd.getInstance().loadBanner(this, QtonzApp.getApplication().bannerId,new AdCallback());
    }
}