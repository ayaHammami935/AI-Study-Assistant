package com.fsb.aistudyassistant;

import android.app.Application;
import com.fsb.aistudyassistant.data.network.RetrofitClient;

public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        RetrofitClient.init(this);
    }
}
