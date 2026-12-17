package com.qtonz.module;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import com.ads.qtonz.admob.Admob;
import com.ads.qtonz.admob.AppOpenManager;
import com.ads.qtonz.ads.InterAdLoadShow;
import com.ads.qtonz.ads.PreloadInterAds;
import com.ads.qtonz.ads.QtonzAd;
import com.ads.qtonz.ads.SmartNativeAdLoader;
import com.ads.qtonz.ads.wrapper.ApInterstitialAd;
import com.ads.qtonz.ads.wrapper.ApNativeAd;
import com.ads.qtonz.funtion.AdCallback;
import com.ads.qtonz.funtion.RewardCallback;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.rewarded.RewardItem;
import com.google.android.gms.ads.rewarded.RewardedAd;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import kotlin.Unit;

public class MbitActivity extends AppCompatActivity {

    AppCompatButton btnLoadBannerAd;
    AppCompatButton btnLoadBannerAdCollapsing;
    AppCompatButton btnLoadNativeAd;
    AppCompatButton btnPreLoadLoadNativeAd;
    AppCompatButton btnPreLoadLoadInersial;
    AppCompatButton btnLoadLoadInersial;
    AppCompatButton btnPreLoadRewadAdShow;
    AppCompatButton btnthreeTapToInter;
    AppCompatButton btnNativeLarge;
    AppCompatButton btnListAdapter;

    private ApInterstitialAd mInterstitialAd;

    private RewardedAd rewardedAds;
    private boolean isEarn = false;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mbit);
        btnLoadBannerAdCollapsing = findViewById(R.id.btnLoadBannerAdCollapsing);
        btnLoadBannerAd = findViewById(R.id.btnLoadBannerAd);
        btnLoadNativeAd = findViewById(R.id.btnLoadNativeAd);
        btnPreLoadLoadNativeAd = findViewById(R.id.btnPreLoadLoadNativeAd);
        btnPreLoadLoadInersial = findViewById(R.id.btnPreLoadLoadInersial);
        btnLoadLoadInersial = findViewById(R.id.btnLoadLoadInersial);
        btnPreLoadRewadAdShow = findViewById(R.id.btnPreLoadRewadAdShow);
        btnthreeTapToInter = findViewById(R.id.btnthreeTapToInter);
        btnNativeLarge = findViewById(R.id.btnNativeLarge);
        btnListAdapter = findViewById(R.id.btnListAdapter);
        ArrayList<String> list = new ArrayList<>();
        list.add("QtonzApp.getApplication().intterialID");
        list.add("QtonzApp.getApplication().intterialID");

        PreloadInterAds.INSTANCE.loadInterAds(this, list, new AdCallback());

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

        preLoadNativeAd();
        preLoadIntersialAd();
        preRewardAdShow();
        List<String> adIds = Collections.singletonList(QtonzApp.getApplication().nativeId);
        SmartNativeAdLoader.INSTANCE.preloadAd(
                this,                                // Context
                adIds,   // List<String> ad IDs
                "nativeId",                           // Key
                new AdCallback() {                    // Callback
                    @Override
                    public void onNativeAdLoaded(ApNativeAd ad) {

                    }

                    @Override
                    public void onAdFailedToLoad(LoadAdError error) {

                    }

                    @Override
                    public void onAdClicked() {

                    }
                }
        );


        Intent intent = new Intent(MbitActivity.this, CustomLoadActivity.class);
        btnLoadBannerAd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                intent.putExtra("id", 1);
                startActivity(intent);
            }
        });

        btnLoadBannerAdCollapsing.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                intent.putExtra("id", 2);
                startActivity(intent);
            }
        });

        btnLoadNativeAd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                intent.putExtra("id", 3);
                startActivity(intent);
            }
        });
        btnPreLoadLoadNativeAd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                intent.putExtra("id", 4);
                startActivity(intent);
            }
        });
        btnPreLoadLoadInersial.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {

                PreloadInterAds.INSTANCE.showInterAd(MbitActivity.this, () -> {
                    Log.e("SmartInterAdLoader", "onNextAction: ");
                    intent.putExtra("id", 5);
                    startActivity(intent);
                    return Unit.INSTANCE;
                }, new AdCallback() {
                });

//                QtonzAd.getInstance().forceShowInterstitial(MbitActivity.this, mInterstitialAd, new AdCallback() {
//
//                    @Override
//                    public void onNextAction() {
//                        super.onNextAction();
//                        intent.putExtra("id", 5);
//                        startActivity(intent);
//                    }
//                }, true);


            }
        });

        btnLoadLoadInersial.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ArrayList<String> list = new ArrayList<>();
                list.add("QtonzApp.getApplication().intterialID");
                list.add("QtonzApp.getApplication().intterialID");
                InterAdLoadShow.INSTANCE.loadAndShowInterAd(MbitActivity.this, list, () -> {
                    intent.putExtra("id", 6);
                    startActivity(intent);
                    return Unit.INSTANCE;
                }, new AdCallback() {

                });
//                QtonzAd.getInstance().loadAndShowIntersialAd(MbitActivity.this, QtonzApp.getApplication().intterialID, new AdCallback() {
//                    @Override
//                    public void onNextAction() {
//                        super.onNextAction();
//                        intent.putExtra("id", 6);
//                        startActivity(intent);
//                    }
//
//                    @Override
//                    public void onAdFailedToShow(@androidx.annotation.Nullable AdError adError) {
//                        super.onAdFailedToShow(adError);
//                        intent.putExtra("id", 6);
//                        startActivity(intent);
//                    }
//                });
            }
        });

        btnPreLoadRewadAdShow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                isEarn = false;
                QtonzAd.getInstance().initLoadAndShowRewardAds(MbitActivity.this, QtonzApp.getApplication().rewardAdID, new RewardCallback() {
                    @Override
                    public void onUserEarnedReward(RewardItem var1) {
                        isEarn = true;
                    }

                    @Override
                    public void onRewardedAdClosed() {
                        if (isEarn) {
                            intent.putExtra("id", 7);
                            startActivity(intent);
                        }
                    }

                    @Override
                    public void onRewardedAdFailedToShow(int codeError) {

                    }

                    @Override
                    public void onAdClicked() {

                    }

                    @Override
                    public void onAdFailedToLoad() {

                    }
                });

            }
        });

        btnthreeTapToInter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (mInterstitialAd != null) {
                    QtonzAd.getInstance().showintersialTime(MbitActivity.this, mInterstitialAd, new AdCallback() {
                        @Override
                        public void onNextAction() {
                            super.onNextAction();
                            Log.e("KKKKKKKKK", "==>" + "onNextAction");
                            intent.putExtra("id", 8);
                            startActivity(intent);
                        }

                    });
                } else {
                    intent.putExtra("id", 8);
                    startActivity(intent);
                }

            }
        });
        btnNativeLarge.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                intent.putExtra("id", 9);
                startActivity(intent);
            }
        });
        btnListAdapter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent1 = new Intent(MbitActivity.this, SimpleListActivity.class);
                intent1.putExtra("id", 9);
                startActivity(intent1);
            }
        });

    }

    private void preRewardAdShow() {
        QtonzAd.getInstance().initRewardAds(this, QtonzApp.getApplication().rewardAdID, new AdCallback() {
            @Override
            public void onRewardAdLoaded(RewardedAd rewardedAd) {
                super.onRewardAdLoaded(rewardedAd);
                rewardedAds = rewardedAd;
                Toast.makeText(MbitActivity.this, "Ads Reward Ready", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void preLoadIntersialAd() {

        QtonzAd.getInstance().getInterstitialAds(MbitActivity.this, QtonzApp.getApplication().intterialID, new AdCallback() {
            @Override
            public void onApInterstitialLoad(@Nullable ApInterstitialAd apInterstitialAd) {
                super.onApInterstitialLoad(apInterstitialAd);
                mInterstitialAd = apInterstitialAd;
                Toast.makeText(MbitActivity.this, "Ads Ready", Toast.LENGTH_SHORT).show();
            }
        });
    }

    public void preLoadNativeAd() {

        QtonzAd.getInstance().loadNativeAdResultCallback(this, QtonzApp.getApplication().nativeId, R.layout.native_rating, new AdCallback() {
            @Override
            public void onNativeAdLoaded(ApNativeAd nativeAd) {
                super.onNativeAdLoaded(nativeAd);
                QtonzApp.mApNativeAd = nativeAd;
            }

            @Override
            public void onAdFailedToLoad(@Nullable LoadAdError i) {
                super.onAdFailedToLoad(i);
                QtonzApp.mApNativeAd = null;
            }

            @Override
            public void onAdFailedToShow(@Nullable AdError adError) {
                super.onAdFailedToShow(adError);

                QtonzApp.mApNativeAd = null;
            }
        });

    }

    @Override
    protected void onResume() {
        super.onResume();
        AppOpenManager.getInstance().enableAppResume();
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        AppOpenManager.getInstance().disableAdResumeByClickAction();
    }
}