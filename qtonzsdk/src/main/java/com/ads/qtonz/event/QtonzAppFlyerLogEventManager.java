package com.ads.qtonz.event;

//import static com.appsflyer.internal.AFf1zSDK.AFInAppEventType;

import static com.ads.qtonz.event.QtonzAdjust.AD_REVENUE_ADMOB;

import android.content.Context;
import android.os.Bundle;
import android.util.Log;
//
//import com.adjust.sdk.Adjust;
//import com.adjust.sdk.AdjustAdRevenue;
//import com.adjust.sdk.AdjustEvent;
//import com.ads.qtonz.ads.QtonzAd;
//import com.ads.qtonz.config.QtonzAdConfig;
import com.ads.qtonz.funtion.AdType;
import com.ads.qtonz.helper.BannerAdHelper;
import com.ads.qtonz.util.AppUtil;
import com.ads.qtonz.util.SharePreferenceUtils;
import com.applovin.mediation.MaxAd;
//import com.appsflyer.AFAdRevenueData;
//import com.appsflyer.AFInAppEventParameterName;
//import com.appsflyer.AdRevenueScheme;
//import com.appsflyer.AppsFlyerLib;
//import com.appsflyer.MediationNetwork;

import com.appsflyer.AFAdRevenueData;
import com.appsflyer.AdRevenueScheme;
import com.appsflyer.AppsFlyerLib;
import com.appsflyer.MediationNetwork;
import com.facebook.appevents.AppEventsConstants;
import com.facebook.appevents.AppEventsLogger;
import com.google.android.gms.ads.AdValue;
import com.google.android.gms.ads.AdapterResponseInfo;
import com.google.android.gms.ads.ResponseInfo;
import com.google.android.gms.ads.appopen.AppOpenAd;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.nativead.NativeAd;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.tiktok.TikTokBusinessSdk;
import com.tiktok.appevents.base.TTAdRevenueEvent;
import com.tiktok.appevents.base.TTBaseEvent;
import com.tiktok.appevents.contents.TTContentsEventConstants;
import com.tiktok.appevents.contents.TTPurchaseEvent;

import org.json.JSONObject;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import io.appmetrica.analytics.AdRevenue;
import io.appmetrica.analytics.AppMetrica;
import io.appmetrica.analytics.Revenue;

public class QtonzAppFlyerLogEventManager {

    private static final String TAG = "AppFlayerLog";
    public static boolean enableAppsFlayer = false;


//        private static void logEventWithAds(Context context, float revenue, int precision, String adUnitId, String network, int mediationProvider, AdType adType) {
//
//            AFAdRevenueData adRevenueData = new AFAdRevenueData(
//                    network,       // monetizationNetwork
//                    MediationNetwork.GOOGLE_ADMOB, // mediationNetwork
//                    "USD",           // currencyIso4217Code
//                    revenue / 1000000.0       // revenue
//            );
//
//            Log.e("AppsFlyer", "QtonzLog --> adRevenueData --> " + new Gson().toJson(adRevenueData));
//
//            Map<String, Object> additionalParameters = new HashMap<>();
//            additionalParameters.put(AdRevenueScheme.COUNTRY, "US");
//            additionalParameters.put(AdRevenueScheme.AD_UNIT, adUnitId);
//            additionalParameters.put(AdRevenueScheme.AD_TYPE, adType.name());
//            additionalParameters.put(AdRevenueScheme.PLACEMENT, "place");
//
//
//            AppsFlyerLib.getInstance().logAdRevenue(adRevenueData, additionalParameters);
//
//        }


    public static void trackAdImpression(Context context, AdValue adValue, ResponseInfo responseInfo, String adUnitId, String adFormat) {
        if (adValue == null || responseInfo == null) {
            Log.w("AdImpressionTracker", "adValue or responseInfo is null, skipping impression tracking");
            return;
        }
        try {
            String mediationProvider = "Admob";
            double micros = (double) adValue.getValueMicros();
            double valueToSum = micros / 1_000_000.0;
            int precisionType = adValue.getPrecisionType();
            String network = responseInfo.getMediationAdapterClassName();

            String sourceName = "";
            try {
                if (responseInfo.getLoadedAdapterResponseInfo() != null) {
                    sourceName = responseInfo.getLoadedAdapterResponseInfo().getAdSourceName();
                }
            } catch (Exception e) {
                // ignore
            }
            // this function not use my friend becuse u have remove this code

// please see
            // --- 2️⃣ Facebook Ad Impression Event ---
            Bundle bundle = new Bundle();
            bundle.putDouble("micros", micros);
            bundle.putString("currency", adValue.getCurrencyCode());
            bundle.putInt("precision", precisionType);
            bundle.putString("adunitid", adUnitId);
            bundle.putString("network", network);
            bundle.putString("ad_platform", mediationProvider);
            bundle.putString("ad_format", adFormat);
            bundle.putString("ad_source", sourceName);
            bundle.putDouble("display_value", valueToSum);
            bundle.putString(AppEventsConstants.EVENT_PARAM_CURRENCY, adValue.getCurrencyCode());

            AppEventsLogger.newLogger(context).logEvent(AppEventsConstants.EVENT_NAME_AD_IMPRESSION, valueToSum, bundle);

            Log.d("AdImpressionTracker", "✅ Ad impression logged: " + network + " / " + adFormat);

        } catch (Exception e) {
            Log.e("AdImpressionTracker", "❌ Error tracking ad impression", e);
        }
    }


    public static void sendAdImpression(Context context) {
        AppsFlyerLib.getInstance().logEvent(context, "ad_impr", new LinkedHashMap());
        FirebaseAnalyticsUtil.logCustAppRevanu(context, "ad_impr");
    }

    public static void sendAdRevenueToAppsFlyer(Context context, AdValue adValue, String adUnitId, ResponseInfo mediationAdapterClassName, AdType adType) {

        double valueMicros = adValue.getValueMicros() / 1000000.0d;
        String monetizationNetwork = mediationAdapterClassName.getLoadedAdapterResponseInfo().getAdSourceName();
        if (monetizationNetwork == null) {
            monetizationNetwork = "";
        }


        AFAdRevenueData aFAdRevenueData = new AFAdRevenueData(monetizationNetwork, MediationNetwork.GOOGLE_ADMOB, adValue.getCurrencyCode(), valueMicros);

        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap();
        linkedHashMap.put(AdRevenueScheme.AD_UNIT, adUnitId);
        linkedHashMap.put(AdRevenueScheme.AD_TYPE, adType.name());
        linkedHashMap.put(AdRevenueScheme.PLACEMENT, "place");
        AppsFlyerLib.getInstance().logAdRevenue(aFAdRevenueData, linkedHashMap);

        AppsFlyerLib.getInstance().logEvent(context,"cust_af_ad_revenue", new LinkedHashMap());
        FirebaseAnalyticsUtil.logCustAppRevanu(context,"cust_af_ad_revenue");


        // any issue
        // becuse we have same lib all code my friend
        // curency code same use in caller id my frd

        sendAdrevnueAllPlatforms(context, adValue, adUnitId, mediationAdapterClassName, adType);
        trackAdImpression(context, adValue, mediationAdapterClassName, adUnitId, adType.name());


//
//        QtonzLogEventManager.logPaidAdImpression(context,
//                adValue,
//                adUnitId,
//                mediationAdapterClassName.getMediationAdapterClassName(), AdType.NATIVE,mediationAdapterClassName.getLoadedAdapterResponseInfo());

    }


    private static void sendAdrevnueAllPlatforms(Context context, AdValue adValue, String adUnitId, ResponseInfo mediationAdapterClassName, AdType adType) {


        double revenue = adValue.getValueMicros() / 1_000_000.0;
        String currency = adValue.getCurrencyCode();

        // Invalid data mat bhejo (coverage/abnormal-rate criteria ke liye)
        if (revenue <= 0.0 || currency == null || currency.isEmpty()) return;

        // Auction jeetne wala network (AdMob mediation me actual network ka naam)
        String adNetwork = "unknown";
        if (mediationAdapterClassName != null) {
            AdapterResponseInfo adapterInfo = mediationAdapterClassName.getLoadedAdapterResponseInfo();
            if (adapterInfo != null) {
                String name = adapterInfo.getAdSourceName();
                if (name != null && !name.trim().isEmpty()) {
                    adNetwork = name;
                }
            }
        }

        try {
            // ====== YE BLOCK DOC SE MATCH KARNA HAI ======
            TTBaseEvent event = TTBaseEvent.newBuilder("Impression_level_ad_revenue")   // verify
                    .addProperty("revenue", revenue)                 // verify key
                    .addProperty("currency", currency)               // verify key
                    .addProperty("ad_format", adType.name())         // verify key
                    .addProperty("ad_network", adNetwork)            // verify key
                    .addProperty("mediation", "admob")               // verify key
                    .build();
            TikTokBusinessSdk.trackTTEvent(event);
            // =============================================
        } catch (Exception e) {
            Log.e(TAG, "TikTok ad revenue report failed", e);
        }

//        try {
//
//            // this is event for appmetric tiktok and fb
//            //please check
//            //okay my friend
//
//            double micros = (double) adValue.getValueMicros();
//            double value = micros / 1000;
//            ///  this value is perfect or not
//
//            // --- Determine AppMetrica AdType ---
//            io.appmetrica.analytics.AdType adType1 = io.appmetrica.analytics.AdType.BANNER;
//            switch (adType) {
//                case REWARDED:
//                    adType1 = io.appmetrica.analytics.AdType.REWARDED;
//                    break;
//                case INTERSTITIAL:
//                    adType1 = io.appmetrica.analytics.AdType.INTERSTITIAL;
//                    break;
//                case NATIVE:
//                    adType1 = io.appmetrica.analytics.AdType.NATIVE;
//                    break;
//                case APP_OPEN:
//                    adType1 = io.appmetrica.analytics.AdType.APP_OPEN;
//                    break;
//                default:
//                    adType1 = io.appmetrica.analytics.AdType.BANNER;
//            }
//
//            // --- Currency ---
//            Currency currency = Currency.getInstance(adValue.getCurrencyCode());
//            String currencyCode = adValue.getCurrencyCode();
//
//            // =====================================================
//            // 1️⃣  APP METRICA REVENUE REPORT
//            // =====================================================
//
//            String monetizationNetwork = mediationAdapterClassName != null ? mediationAdapterClassName.getMediationAdapterClassName() : null;
//            if (monetizationNetwork == null) {
//                monetizationNetwork = "";
//            }
////            AdRevenue revenue = AdRevenue.newBuilder(value, currency)
////                    .withAdNetwork(monetizationNetwork)
////                    .withAdUnitId(adUnitId)
////                    .withAdType(adType1)
////                    .build();
////            AppMetrica.reportAdRevenue(revenue);
//
//            // =====================================================
//            // 2️⃣  FACEBOOK APP EVENTS PURCHASE EVENT
//            // =====================================================
//            String mediationProvider = "Admob";
//            int precisionType = adValue.getPrecisionType();
//            String network = monetizationNetwork;
//            String sourceName = "";
//            try {
//                sourceName = mediationAdapterClassName.getLoadedAdapterResponseInfo().getAdSourceName();
//            } catch (Exception ignored) {
//            }
//
//            Bundle fbBundle = new Bundle();
//            fbBundle.putDouble("micros", micros);
//            fbBundle.putString("currency", currencyCode);
//            fbBundle.putInt("precision", precisionType);
//            fbBundle.putString("adunitid", adUnitId);
//            fbBundle.putString("network", network);
//            fbBundle.putString("ad_platform", mediationProvider);
//            fbBundle.putString("ad_format", adType.toString());
//            fbBundle.putString("ad_source", sourceName);
//
//            BigDecimal amount = BigDecimal.valueOf(value);
//            Currency fbCurrency = Currency.getInstance(currencyCode);
//            AppEventsLogger.newLogger(context).logPurchase(amount, fbCurrency, fbBundle);
//            //this part is ok my friend
//
//            // =====================================================
//            // 3️⃣  TIKTOK BUSINESS SDK REVENUE EVENT
//            // =====================================================
//
//
//            try {
//                JSONObject adRevenueJson = new JSONObject();
//                adRevenueJson.put("value", adValue.getValueMicros());
//                adRevenueJson.put("currency_code", currencyCode);
//                adRevenueJson.put("precision", precisionType);
//                adRevenueJson.put("ad_unit_id", adUnitId);
//                adRevenueJson.put("ad_source_name", sourceName);
//                adRevenueJson.put("ad_source_id", "");
//                adRevenueJson.put("ad_source_instance_name", network);
//                adRevenueJson.put("ad_source_instance_id", "");
//                adRevenueJson.put("mediation_group_name", "");
//                adRevenueJson.put("mediation_ab_test_name", "");
//                adRevenueJson.put("mediation_ab_test_variant", "");
//                adRevenueJson.put("device_ad_mediation_platform", "admob_sdk");
//                adRevenueJson.put("ad_format", adType.toString());
//
//                Log.e(TAG, "TT AdRevenue JSON -> " + adRevenueJson.toString());
//
//                TTBaseEvent adRevenueInfo = TTAdRevenueEvent.newBuilder(adRevenueJson).build();
//                TikTokBusinessSdk.trackTTEvent(adRevenueInfo);
//                // this two line comment ?
//                // no my friend
//                // i think same evnt my friedn
//                // I will send 2 tiktok events
//                ///  ok my friend
//                //please build and send it back to me
//                //i think everything is ok
//
//                // ok my friend 5 minit we will new build send
//                //Thank you my friend
//                // discconnect
//
//                BigDecimal valueMicros = new BigDecimal(adValue.getValueMicros());
//                BigDecimal valueInCurrency = valueMicros.divide(new BigDecimal(1_000_000), 3, RoundingMode.HALF_UP);
//                TTBaseEvent purchaseInfo = TTPurchaseEvent.newBuilder()
//                        .setContentType(adType.toString())
//                        .setContentId(adUnitId)
//                        .setCurrency(TTContentsEventConstants.Currency.USD)
//                        .setValue(valueInCurrency.doubleValue())
//                        .build();
//                TikTokBusinessSdk.trackTTEvent(purchaseInfo);
//
//            } catch (Exception e) {
//                Log.e(TAG, "Error tracking TikTok ad revenue: " + e.getMessage());
//                e.printStackTrace();
//            }
//
//            Log.d(TAG, "✅ Revenue reported to AppMetrica, Facebook, TikTok");
//
//            Log.d("RevenueTrack", "✅ Revenue reported to AppMetrica, Facebook, TikTok");
//
//        } catch (Exception e) {
//            Log.e("RevenueTrack", "Error reporting revenue", e);
//        }
//        //everything is fine my friend
//        // so will new apk send
    }


//    private static void sendAdrevnueAppMetrica(Context context,AdValue adValue, String adUnitId, String mediationAdapterClassName, AdType adType) {
//
//
//        double value = adValue.getValueMicros() / 1_000_000.0;
//        io.appmetrica.analytics.AdType adType1 = io.appmetrica.analytics.AdType.BANNER;
//        switch (adType) {
//            case REWARDED:
//                adType1 = io.appmetrica.analytics.AdType.REWARDED;
//                break;
//            case INTERSTITIAL:
//                adType1 = io.appmetrica.analytics.AdType.INTERSTITIAL;
//                break;
//            case NATIVE:
//                adType1 = io.appmetrica.analytics.AdType.NATIVE;
//                break;
//            case APP_OPEN:
//                adType1 = io.appmetrica.analytics.AdType.APP_OPEN;
//                break;
//            default:
//                adType1 = io.appmetrica.analytics.AdType.BANNER;
//        }
//        // Get currency code from AdValue (e.g. "USD", "INR")
//        Currency currency = Currency.getInstance(adValue.getCurrencyCode());
//
//        // Create AppMetrica revenue object
//        AdRevenue revenue = AdRevenue.newBuilder(value, currency)
//                .withAdNetwork(mediationAdapterClassName)
//                .withAdUnitId(adUnitId)
//                .withAdType(adType1)
//                .build();
//        // Send to AppMetrica
//        AppMetrica.reportAdRevenue(revenue);
//
//
//
//        // --- FACEBOOK EVENT LOGGING ---
//
//        double micros = (double) adValue.getValueMicros();
//        String mediationProvider = "Admob";
//        int precisionType = adValue.getPrecisionType();
//        String network = mediationAdapterClassName;
//
//
//        // Facebook Event bundle
//        Bundle fbBundle = new Bundle();
//        fbBundle.putDouble("micros", micros);
//        fbBundle.putString("currency", adValue.getCurrencyCode());
//        fbBundle.putInt("precision", precisionType);
//        fbBundle.putString("adunitid", adUnitId);
//        fbBundle.putString("network", network);
//        fbBundle.putString("ad_platform", mediationProvider);
//        fbBundle.putString("ad_format", adType.toString());
//        fbBundle.putString("ad_source", mediationAdapterClassName);
//
//        BigDecimal amount = BigDecimal.valueOf(micros / 1_000_000.0);
//        Currency fbCurrency = Currency.getInstance(adValue.getCurrencyCode());
//
//        // Log Facebook Purchase event
//        AppEventsLogger.newLogger(context).logPurchase(amount, fbCurrency, fbBundle);
//
//
//
//    }

    
/*
    private static final int MAX_RETRY_ATTEMPTS = 3;

    public static void sendAdRevenueToAppsFlyer(AdValue adValue, String adUnitId, String mediationAdapterClassName, AdType adType) {
        if (QtonzAd.getInstance().adConfig.getAppFlayerToken() != null) {
            double revenue = adValue.getValueMicros() / 1000000.0; // Convert micros to dollars

            String monetizationNetwork = "AdMob"; // Default to AdMob
            MediationNetwork mediationNetwork = MediationNetwork.GOOGLE_ADMOB; // Default mediation network

            if (mediationAdapterClassName != null && mediationAdapterClassName.toLowerCase().contains("applovin")) {
                monetizationNetwork = "AppLovin";
                mediationNetwork = MediationNetwork.GOOGLE_ADMOB;
            }

            AFAdRevenueData adRevenueData = new AFAdRevenueData(
                    monetizationNetwork,
                    mediationNetwork,
                    "USD",
                    revenue
            );

            Map<String, Object> additionalParameters = new HashMap<>();
            additionalParameters.put(AdRevenueScheme.COUNTRY, "US");
            additionalParameters.put(AdRevenueScheme.AD_UNIT, adUnitId);
            additionalParameters.put(AdRevenueScheme.AD_TYPE, adType.name());
            additionalParameters.put(AdRevenueScheme.PLACEMENT, "place");

            try {
                AppsFlyerLib.getInstance().logAdRevenue(adRevenueData, additionalParameters);
                Log.e("AppsFlyer", "Ad revenue sent: " + revenue + " USD, AdUnit: " + adUnitId + ", Network: " + monetizationNetwork);
            } catch (Exception e) {
                Log.e("AppsFlyer", "Error sending ad revenue to AppsFlyer: " + e.getMessage());
                // Retry mechanism (can be improved with exponential backoff)
                for (int i = 0; i < MAX_RETRY_ATTEMPTS; i++) {
                    try {
                        Thread.sleep(1000); // Delay before retry
                        AppsFlyerLib.getInstance().logAdRevenue(adRevenueData, additionalParameters);
                        Log.e("AppsFlyer", "Ad revenue sent after retry: " + revenue + " USD, AdUnit: " + adUnitId);
                        break;
                    } catch (Exception retryException) {
                        Log.e("AppsFlyer", "Retry failed: " + retryException.getMessage());
                    }
                }
            }
        }
    }
*/

/*    public static void sendAdRevenueToAppsFlyer(AdValue adValue, String adUnitId, String mediationAdapterClassName, AdType adType) {
        if (QtonzAd.getInstance().adConfig.getAppFlayerToken() != null) {
            double revenue = adValue.getValueMicros() / 1000000.0; // Convert micros to dollars

            String monetizationNetwork = "AdMob"; // Default to AdMob
            MediationNetwork mediationNetwork = MediationNetwork.GOOGLE_ADMOB; // Default mediation network

            // Check if the ad is from AppLovin (mediated through AdMob)
            if (mediationAdapterClassName != null && mediationAdapterClassName.toLowerCase().contains("applovin")) {
                monetizationNetwork = "AppLovin";
                mediationNetwork = MediationNetwork.GOOGLE_ADMOB; // Still mediated via AdMob
            }

            AFAdRevenueData adRevenueData = new AFAdRevenueData(
                    monetizationNetwork,    // "AdMob" or "AppLovin"
                    mediationNetwork,       // MediationNetwork.GOOGLE_ADMOB
                    "USD",                  // currencyIso4217Code
                    revenue                 // revenue
            );
//
//            AFAdRevenueData adRevenueData = new AFAdRevenueData(
//                    network,                  // monetizationNetwork
//                    MediationNetwork.GOOGLE_ADMOB, // mediationNetwork (assuming AdMob mediation)
//                    "USD",                    // currencyIso4217Code
//                    revenue                   // revenue
//            );

            Map<String, Object> additionalParameters = new HashMap<>();
            additionalParameters.put(AdRevenueScheme.COUNTRY, "US");
            additionalParameters.put(AdRevenueScheme.AD_UNIT, adUnitId);
            additionalParameters.put(AdRevenueScheme.AD_TYPE, adType.name());
            additionalParameters.put(AdRevenueScheme.PLACEMENT, "place");

            AppsFlyerLib.getInstance().logAdRevenue(adRevenueData, additionalParameters);
            Log.e("AppsFlyer", "Ad revenue sent: " + revenue + " USD, AdUnit: " + adUnitId + ", Network: " + monetizationNetwork);
        }
    }*/

}
