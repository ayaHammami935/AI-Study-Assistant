package com.fsb.aistudyassistant.data.local;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

public class TokenManager {
    private final SharedPreferences prefs;

    public TokenManager(Context context) {
        try {
            MasterKey key = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build();
            prefs = EncryptedSharedPreferences.create(context, "secure_prefs", key,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
        } catch (Exception e) {
            throw new RuntimeException("Erreur stockage securise", e);
        }
    }

    public void saveTokens(String access, String refresh) {
        prefs.edit().putString("access", access).putString("refresh", refresh).apply();
    }
    public String getAccessToken()  { return prefs.getString("access", null); }
    public String getRefreshToken() { return prefs.getString("refresh", null); }
    public void clear() { prefs.edit().clear().apply(); }
}
