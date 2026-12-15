package com.fsb.aistudyassistant.data.network;

import android.content.Context;

import com.fsb.aistudyassistant.config.ApiConfig;
import com.fsb.aistudyassistant.data.local.TokenManager;
import com.fsb.aistudyassistant.data.model.AuthResponse;
import com.fsb.aistudyassistant.data.model.RefreshRequest;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {
    private static ApiService apiService;
    private static TokenManager tokenManager;

    public static void init(Context context) {
        tokenManager = new TokenManager(context.getApplicationContext());

        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(HttpLoggingInterceptor.Level.BODY);

        OkHttpClient okHttpClient = new OkHttpClient.Builder()
                .addInterceptor(logging)
                .addInterceptor(chain -> {
                    Request original = chain.request();
                    String path = original.url().encodedPath();

                    if (path.contains("/api/auth/")) {
                        return chain.proceed(original);
                    }

                    String token = tokenManager.getAccessToken();
                    Request.Builder builder = original.newBuilder();
                    if (token != null && !token.isEmpty()) {
                        builder.header("Authorization", "Bearer " + token);
                    }
                    Response response = chain.proceed(builder.build());

                    if (response.code() == 401 && tokenManager.getRefreshToken() != null) {
                        synchronized (RetrofitClient.class) {
                            String currentToken = tokenManager.getAccessToken();
                            if (currentToken == null || currentToken.equals(token)) {
                                String refreshToken = tokenManager.getRefreshToken();
                                try {
                                    Retrofit refreshRetrofit = new Retrofit.Builder()
                                            .baseUrl(ApiConfig.BASE_URL)
                                            .addConverterFactory(GsonConverterFactory.create())
                                            .build();
                                    ApiService refreshApi = refreshRetrofit.create(ApiService.class);
                                    retrofit2.Response<AuthResponse> refreshRes =
                                            refreshApi.refreshToken(new RefreshRequest(refreshToken)).execute();
                                    if (refreshRes.isSuccessful() && refreshRes.body() != null) {
                                        tokenManager.saveTokens(refreshRes.body().getAccessToken(), refreshRes.body().getRefreshToken());
                                    } else {
                                        tokenManager.clear();
                                    }
                                } catch (Exception e) {
                                    tokenManager.clear();
                                }
                            }
                            String newToken = tokenManager.getAccessToken();
                            if (newToken != null && !newToken.isEmpty()) {
                                response.close();
                                Request newRequest = original.newBuilder()
                                        .header("Authorization", "Bearer " + newToken)
                                        .build();
                                return chain.proceed(newRequest);
                            }
                        }
                    }
                    return response;
                })
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(ApiConfig.BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        apiService = retrofit.create(ApiService.class);
    }

    public static ApiService getApi() {
        return apiService;
    }
}
