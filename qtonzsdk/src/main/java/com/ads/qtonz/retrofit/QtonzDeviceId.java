package com.ads.qtonz.retrofit;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.UUID;

public class QtonzDeviceId {

    private static final String PREF_NAME = "qtonz_device_identity";
    private static final String KEY_DEVICE_ID = "qtonz_unique_id";

    public static synchronized String getId(Context context) {

        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);

        String deviceId = prefs.getString(KEY_DEVICE_ID, null);

        if (deviceId == null || deviceId.isEmpty()) {

            deviceId = UUID.randomUUID().toString();

            prefs.edit()
                    .putString(KEY_DEVICE_ID, deviceId)
                    .apply();
        }

        return deviceId;
    }
}
