package com.ads.qtonz.ads;

import android.text.TextUtils;
import android.widget.TextView;

public class TextViewUtils {
    public static void autoScroll(TextView textView) {
        textView.setFocusable(true);
        textView.setMaxLines(1);
        textView.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        textView.setSelected(true);
        textView.setSingleLine(true);
        textView.setFocusableInTouchMode(true);
    }
}