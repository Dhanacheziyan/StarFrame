package com.starframe.app.network;

import android.content.Context;
import android.text.TextUtils;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Singleton Retrofit client configured for the StarFrame Django REST Framework backend.
 *
 * - Android Emulator: http://10.0.2.2:8000/api/
 * - Physical Phone (same Wi-Fi): http://<YOUR_PC_IP>:8000/api/
 * - Play Store Production: https://api.yourdomain.com/api/
 */
public final class ApiClient {

    public static final String BASE_URL = "http://10.206.60.69:8000/api/";

    private static volatile Retrofit retrofit;
    private static volatile StarFrameApiService apiService;

    private ApiClient() {
        // Utility class
    }

    public static StarFrameApiService getService(Context context) {
        if (apiService == null) {
            synchronized (ApiClient.class) {
                if (apiService == null) {
                    Context appContext = context.getApplicationContext();

                    OkHttpClient okHttpClient = new OkHttpClient.Builder()
                            .connectTimeout(20, TimeUnit.SECONDS)
                            .readTimeout(25, TimeUnit.SECONDS)
                            .writeTimeout(25, TimeUnit.SECONDS)
                            .addInterceptor(chain -> {
                                Request original = chain.request();
                                String token = TokenManager.getAccessToken(appContext);
                                Request.Builder builder = original.newBuilder()
                                        .header("Accept", "application/json");
                                if (!TextUtils.isEmpty(token)) {
                                    builder.header("Authorization", "Bearer " + token);
                                }
                                return chain.proceed(builder.build());
                            })
                            .build();

                    retrofit = new Retrofit.Builder()
                            .baseUrl(BASE_URL)
                            .client(okHttpClient)
                            .addConverterFactory(GsonConverterFactory.create())
                            .build();

                    apiService = retrofit.create(StarFrameApiService.class);
                }
            }
        }
        return apiService;
    }
}
