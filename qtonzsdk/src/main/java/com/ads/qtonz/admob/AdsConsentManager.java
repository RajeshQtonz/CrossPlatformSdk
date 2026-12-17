package com.ads.qtonz.admob;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.ads.qtonz.ads.QtonzAd;
import com.ads.qtonz.event.FirebaseAnalyticsUtil;
import com.ads.qtonz.funtion.UMPResultListener;
import com.google.android.ump.ConsentDebugSettings;
import com.google.android.ump.ConsentForm;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.FormError;
import com.google.android.ump.UserMessagingPlatform;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.unity3d.ads.metadata.MetaData;
import com.vungle.ads.VunglePrivacySettings;

import java.util.concurrent.atomic.AtomicBoolean;

public class AdsConsentManager {

    private static final String TAG = "AdsConsentManager";
    private ConsentInformation consentInformation;
    private final Activity activity;
    private final AtomicBoolean atomicBoolean = new AtomicBoolean(false);
    private boolean isConsentFormShowing = false;

    public AdsConsentManager(Activity activity) {
        this.activity = activity;
    }

    public static boolean getConsentResult(Context context) {
        String purposeConsents = context.getSharedPreferences(context.getPackageName() + "_preferences", 0)
                .getString("IABTCF_PurposeConsents", "");
        String tcString = context.getSharedPreferences(context.getPackageName() + "_preferences", 0)
                .getString("IABTCF_TCString", "");

        Log.d(TAG, "consentResult: " + purposeConsents);
        Log.d(TAG, "IABTCF_TCString: " + tcString);

        return !purposeConsents.isEmpty() ? String.valueOf(purposeConsents.charAt(0)).equals("1") : true;
    }

    public void requestUMP(UMPResultListener umpResultListener) {
        requestUMP(false, "", false, umpResultListener);
    }

    public void requestUMP(Boolean enableDebug, String testDevice, Boolean resetData, UMPResultListener umpResultListener) {
        Log.d(TAG, "Starting UMP request...");

        ConsentRequestParameters.Builder builder = new ConsentRequestParameters.Builder()
                .setTagForUnderAgeOfConsent(false);

        if (enableDebug) {
            ConsentDebugSettings debugSettings = new ConsentDebugSettings.Builder(activity)
                    .setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
                    .addTestDeviceHashedId(testDevice)
                    .build();
            builder.setConsentDebugSettings(debugSettings);
        }

        ConsentRequestParameters parameters = builder.build();
        consentInformation = UserMessagingPlatform.getConsentInformation(activity);

        if (resetData) {
            consentInformation.reset();
        }

        // Step 1: Request consent info update
        consentInformation.requestConsentInfoUpdate(
                activity,
                parameters,
                () -> {
                    Log.d(TAG, "Consent info update success.");
                    int status = consentInformation.getConsentStatus();
                    Log.d(TAG, "Current consent status: " + status);

                    // Step 2️⃣: Only show the form if consent is required
                    if (status == ConsentInformation.ConsentStatus.REQUIRED) {
                        Log.d(TAG, "Consent required — showing consent form...");
                        loadAndShowConsentForm(umpResultListener);
                    } else {
                        Log.d(TAG, "Consent already obtained or not required, skipping form.");
                        handleConsentResult();
                        finalizeConsentFlow(umpResultListener);
                    }
                    // Step 2: If form is required, show it
//                    if (consentInformation.isConsentFormAvailable()) {
//                        Log.d(TAG, "Consent form available, loading...");
//                        loadAndShowConsentForm(umpResultListener);
//                    } else {
//                        Log.d(TAG, "Consent form not required, proceeding...");
//                        finalizeConsentFlow(umpResultListener);
//                    }
                },
                (FormError error) -> {
                    Log.e(TAG, "Consent info update failed: " + error.getMessage());

                    Bundle bundle = new Bundle();
                    bundle.putInt("error_code", error.getErrorCode());
                    bundle.putString("error_msg", error.getMessage());
//                    FirebaseAnalyticsUtil.logEventTracking(activity, "ump_request_failed", bundle);

                    finalizeConsentFlow(umpResultListener);
                }
        );
    }

    private void loadAndShowConsentForm(UMPResultListener umpResultListener) {
        if (isConsentFormShowing) return; // Prevent duplicate form
        isConsentFormShowing = true;

        UserMessagingPlatform.loadConsentForm(
                activity,
                new UserMessagingPlatform.OnConsentFormLoadSuccessListener() {
                    @Override
                    public void onConsentFormLoadSuccess(@NonNull ConsentForm consentForm) {
                        Log.d(TAG, "Consent form loaded successfully.");
                        consentForm.show(activity, new ConsentForm.OnConsentFormDismissedListener() {
                            @Override
                            public void onConsentFormDismissed(@Nullable FormError formError) {
                                isConsentFormShowing = false;

                                if (formError != null) {
                                    Log.e(TAG, "Form dismissed with error: " + formError.getMessage());
                                } else {
                                    Log.d(TAG, "Form dismissed successfully.");
                                }

                                handleConsentResult();
                                finalizeConsentFlow(umpResultListener);
                            }
                        });
                    }
                },
                new UserMessagingPlatform.OnConsentFormLoadFailureListener() {
                    @Override
                    public void onConsentFormLoadFailure(FormError formError) {
                        Log.e(TAG, "Failed to load consent form: " + formError.getMessage());
                        isConsentFormShowing = false;
                        finalizeConsentFlow(umpResultListener);
                    }
                }
        );
    }

    private void handleConsentResult() {
        if (consentInformation.getConsentStatus() == ConsentInformation.ConsentStatus.OBTAINED) {
            FirebaseAnalytics.getInstance(activity).setAnalyticsCollectionEnabled(true);
            FirebaseAnalytics analytics = FirebaseAnalytics.getInstance(activity);
            analytics.setUserProperty("ad_personalization", "granted");
            analytics.setUserProperty("ad_user_data", "granted");
            updateAdNetworksConsent(true);
        } else {
            FirebaseAnalytics.getInstance(activity).setAnalyticsCollectionEnabled(true);
            updateAdNetworksConsent(false);
        }
    }

    private void updateAdNetworksConsent(boolean granted) {
        // Vungle
        VunglePrivacySettings.setGDPRStatus(granted, "v1.0.0");

        // Unity Ads
        MetaData gdprMetaData = new MetaData(activity);
        gdprMetaData.set("gdpr.consent", granted);
        gdprMetaData.commit();

        MetaData ccpaMetaData = new MetaData(activity);
        ccpaMetaData.set("privacy.consent", granted);
        ccpaMetaData.commit();

        Log.d(TAG, "Ad networks consent updated: " + granted);
    }

    private void finalizeConsentFlow(UMPResultListener umpResultListener) {
        if (!atomicBoolean.getAndSet(true)) {
            boolean consent = getConsentResult(activity);
            Log.d(TAG, "Finalizing consent flow. Consent granted: " + consent);

            Bundle bundle = new Bundle();
            bundle.putBoolean("consent", consent);
//            FirebaseAnalyticsUtil.logEventTracking(activity, "ump_consent_result", bundle);

            umpResultListener.onCheckUMPSuccess(consent);
            QtonzAd.getInstance().initAdsNetwork();
        }
    }

    public void showPrivacyOption(Activity activity, UMPResultListener umpResultListener) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity, (formError) -> {
            if (formError != null) {
                Log.e(TAG, "Error showing privacy options: " + formError.getMessage());
//                FirebaseAnalyticsUtil.logEventTracking(activity, "ump_consent_failed", new Bundle());
            }

            finalizeConsentFlow(umpResultListener);
        });
    }
}
