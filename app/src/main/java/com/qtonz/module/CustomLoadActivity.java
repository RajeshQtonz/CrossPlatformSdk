package com.qtonz.module;

import static com.ads.qtonz.admob.Admob.BANNER_INLINE_LARGE_STYLE;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.ads.qtonz.admob.AppOpenManager;
import com.ads.qtonz.ads.BannerAds;
import com.ads.qtonz.ads.InterAdLoadShow;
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

import java.util.ArrayList;
import java.util.List;

import kotlin.Unit;

public class CustomLoadActivity extends AppCompatActivity {

    int checkId = 0;

    FrameLayout fr_ads;
    FrameLayout fr_ads_banner;



//    TextView txtView;
//    Button btnNext;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_custom_load);


        fr_ads = findViewById(R.id.fr_ads);
        fr_ads_banner = findViewById(R.id.fr_ads_banner);
//        loadBannerAd();

//        btnNext.setOnClickListener(new View.OnClickListener() {
//            @Override
//            public void onClick(View view) {
//                Intent intent = new Intent(CustomLoadActivity.this, LangugeActivity.class);
//                startActivity(intent);
//            }
//        });

        checkId = getIntent().getIntExtra("id", 0);
        if (checkId == 1) {
            fr_ads.setVisibility(View.GONE);
            fr_ads_banner.setVisibility(View.VISIBLE);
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

        } else if (checkId == 2) {
            fr_ads.setVisibility(View.VISIBLE);
            fr_ads_banner.setVisibility(View.GONE);
            ArrayList<String> list = new ArrayList<>();
            list.add("ca-app-pub-3940256099942544/22476961102");
            list.add("ca-app-pub-3940256099942544/22476961103");

            NativeAds.Companion.getINSTANCE().loadNative(this, R.layout.native_large, fr_ads, "nativeId", list, true, new AdCallback());


//
        } else if (checkId == 3) {
            fr_ads.setVisibility(View.VISIBLE);
            fr_ads_banner.setVisibility(View.GONE);
            ArrayList<String> list = new ArrayList<>();
            list.add("ca-app-pub-3940256099942544/22476961102");
            list.add("ca-app-pub-3940256099942544/22476961103");

            NativeAds.Companion.getINSTANCE().loadNative(this, R.layout.native_medum_new, fr_ads, "nativeId", list, true, new AdCallback());





        } else if (checkId == 4) {
            fr_ads.setVisibility(View.VISIBLE);
            fr_ads_banner.setVisibility(View.GONE);
            ArrayList<String> list = new ArrayList<>();
            list.add("ca-app-pub-3940256099942544/22476961102");
            list.add("ca-app-pub-3940256099942544/22476961103");

            NativeAds.Companion.getINSTANCE().loadNative(this, R.layout.native_full_screen, fr_ads, "nativeId", list, true, new AdCallback());

        } else if (checkId == 5) {
            fr_ads.setVisibility(View.VISIBLE);
            fr_ads_banner.setVisibility(View.GONE);
            ArrayList<String> list = new ArrayList<>();
            list.add("ca-app-pub-3940256099942544/22476961102");
            list.add("ca-app-pub-3940256099942544/22476961103");
            NativeAds.Companion.getINSTANCE().loadNative(this, R.layout.native_medium, fr_ads, "nativeId", list, true, new AdCallback());

            fr_ads.setVisibility(View.GONE);
        } else if (checkId == 6) {
            fr_ads.setVisibility(View.GONE);
        } else if (checkId == 7) {

            fr_ads.setVisibility(View.GONE);
        } else if (checkId == 8) {

            fr_ads.setVisibility(View.GONE);
        } else if (checkId == 9) {
            fr_ads.setVisibility(View.GONE);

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