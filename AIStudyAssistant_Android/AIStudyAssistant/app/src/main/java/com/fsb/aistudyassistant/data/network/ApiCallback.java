
package com.fsb.aistudyassistant.data.network;

import org.json.JSONObject;

import java.io.IOException;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public abstract class ApiCallback<T> implements Callback<T> {

    public abstract void onSuccess(T body);

    public void onError(String message) { }

    @Override
    public void onResponse(Call<T> call, Response<T> response) {

        if (response.isSuccessful()) {
            onSuccess(response.body());
            return;
        }

        // Lire le message d'erreur envoyé par Spring Boot
        String errorMessage = null;

        if (response.errorBody() != null) {
            try {
                String errorJson = response.errorBody().string();
                JSONObject jsonObject = new JSONObject(errorJson);
                errorMessage = jsonObject.optString("error", null);

                if (errorMessage != null && errorMessage.isEmpty()) {
                    errorMessage = null;
                }

            } catch (Exception e) {
                errorMessage = null;
            }
        }

        // Gestion des erreurs
        if (response.code() == 429) {
            onError("Trop de requetes IA, attends une minute (429)");

        } else if (errorMessage != null) {
            onError(errorMessage);

        } else if (response.code() == 401) {
            onError("Session expiree. Veuillez vous reconnecter.");

        } else {
            onError("Erreur serveur (" + response.code() + ")");
        }
    }

    @Override
    public void onFailure(Call<T> call, Throwable t) {
        onError("Erreur reseau : " + t.getMessage());
    }
}

