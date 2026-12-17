package com.ads.qtonz.adapternative;

import androidx.recyclerview.widget.RecyclerView;

import com.applovin.mediation.nativeAds.adPlacer.MaxRecyclerAdapter;

public class QtonzAdAdapter {
    private AdmobRecyclerAdapter admobRecyclerAdapter;
    private MaxRecyclerAdapter maxRecyclerAdapter;

    public QtonzAdAdapter(AdmobRecyclerAdapter admobRecyclerAdapter) {
        this.admobRecyclerAdapter = admobRecyclerAdapter;
    }

    public void destroy() {

        if (maxRecyclerAdapter != null) {
            maxRecyclerAdapter.destroy();
        }
    }

    public RecyclerView.Adapter getAdapter() {

        return admobRecyclerAdapter != null ? admobRecyclerAdapter : this.maxRecyclerAdapter;
    }

    public int getOriginalPosition(int i) {

        if (maxRecyclerAdapter != null) {
            return maxRecyclerAdapter.getOriginalPosition(i);
        }

        if (admobRecyclerAdapter != null) {
            return admobRecyclerAdapter.getOriginalPosition(i);
        }
        return 0;
    }

    public void loadAds() {

        if (maxRecyclerAdapter != null) {
            maxRecyclerAdapter.loadAds();
        }
    }

    public void notifyItemRemoved(int i) {

        if (maxRecyclerAdapter != null) {
            maxRecyclerAdapter.notifyItemRemoved(i);
        }
    }

    public void setCanRecyclable(boolean z) {

        if (admobRecyclerAdapter != null) {
            admobRecyclerAdapter.setCanRecyclable(z);
        }
    }

    public void setNativeFullScreen(boolean z) {
        if (admobRecyclerAdapter != null) {
            admobRecyclerAdapter.setNativeFullScreen(z);
        }
    }

    public QtonzAdAdapter(MaxRecyclerAdapter maxRecyclerAdapter) {
        this.maxRecyclerAdapter = maxRecyclerAdapter;
    }
}