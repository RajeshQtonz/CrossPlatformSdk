package com.qtonz.module;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import com.ads.qtonz.admob.AppOpenManager;
import com.ads.qtonz.ads.InterAdLoadShow;
import com.ads.qtonz.funtion.AdCallback;

import java.util.ArrayList;

import kotlin.Unit;

public class CrossPlatformMbitActivity extends AppCompatActivity {


    private boolean isEarn = false;

    Button btnBanner;
    Button btnNativeAdsLarge;
    Button btnNativeAdsMedim;
    Button btnNativeAdsFull;
    Button btnNativeAdsSmall;
    Button btnInterAdLoadShow;
    Intent intent;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cross_platform);

        intent = new Intent(CrossPlatformMbitActivity.this, CustomLoadActivity.class);
        findViewId();
        clickListner();

    }

    private void clickListner() {
        btnBanner.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                intent.putExtra("id", 1);
                startActivity(intent);

            }
        });
        btnNativeAdsLarge.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                intent.putExtra("id", 2);
                startActivity(intent);

            }
        });
        btnNativeAdsMedim.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                intent.putExtra("id", 3);
                startActivity(intent);

            }
        });
        btnNativeAdsFull.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                intent.putExtra("id", 4);
                startActivity(intent);

            }
        });
        btnNativeAdsSmall.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                intent.putExtra("id", 5);
                startActivity(intent);

            }
        });

        btnInterAdLoadShow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ArrayList<String> list = new ArrayList<>();
                list.add("QtonzApp.getApplication().intterialID");
                list.add("QtonzApp.getApplication().intterialID");
                InterAdLoadShow.INSTANCE.loadAndShowInterAd(CrossPlatformMbitActivity.this, list, () -> {
                    intent.putExtra("id", 6);
                    startActivity(intent);
                    return Unit.INSTANCE;
                }, new AdCallback() {

                });

            }
        });
    }

    private void findViewId() {
        btnBanner = findViewById(R.id.btnBanner);
        btnNativeAdsLarge = findViewById(R.id.btnNativeAdsLarge);
        btnNativeAdsMedim = findViewById(R.id.btnNativeAdsMedim);
        btnNativeAdsFull = findViewById(R.id.btnNativeAdsFull);
        btnNativeAdsSmall = findViewById(R.id.btnNativeAdsSmall);
        btnInterAdLoadShow = findViewById(R.id.btnInterAdLoadShow   );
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