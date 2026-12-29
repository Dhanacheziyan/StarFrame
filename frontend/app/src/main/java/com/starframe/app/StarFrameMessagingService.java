package com.starframe.app;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.google.gson.JsonObject;
import com.starframe.app.network.ApiClient;
import com.starframe.app.network.TokenManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Handles live Firebase Cloud Messaging (FCM) push notifications for StarFrame:
 * - New audition alerts (type: "audition")
 * - Appointment accepted (type: "appointment")
 * - New chat messages (type: "message")
 * - Verified credit tag requests (type: "credit")
 */
public class StarFrameMessagingService extends FirebaseMessagingService {

    public static final String CHANNEL_ID = "starframe_alerts";
    public static final String CHANNEL_NAME = "StarFrame Alerts";
    public static final String KEY_FCM_TOKEN = "fcm_device_token";
    public static final String EXTRA_NOTIFICATION_TYPE = "extra_notification_type";

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        getSharedPreferences(SplashActivity.PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putString(KEY_FCM_TOKEN, token)
                .apply();
        syncTokenToServer(this, token);
    }

    public static void syncTokenToServer(Context context, String token) {
        if (context == null || token == null || token.trim().isEmpty()) {
            return;
        }
        String jwt = TokenManager.getAccessToken(context);
        if (jwt == null || jwt.trim().isEmpty()) {
            return;
        }
        JsonObject body = new JsonObject();
        body.addProperty("token", token);
        body.addProperty("platform", "android");
        ApiClient.getService(context).registerDeviceToken(body).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(@NonNull Call<JsonObject> call, @NonNull Response<JsonObject> response) {
                // Token registered on server
            }

            @Override
            public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
                // Will retry on next app open
            }
        });
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);

        String title = "StarFrame";
        String body = "You have a new update.";
        String type = "audition";

        if (remoteMessage.getNotification() != null) {
            if (remoteMessage.getNotification().getTitle() != null) {
                title = remoteMessage.getNotification().getTitle();
            }
            if (remoteMessage.getNotification().getBody() != null) {
                body = remoteMessage.getNotification().getBody();
            }
        }

        if (remoteMessage.getData().containsKey("title")) {
            title = remoteMessage.getData().get("title");
        }
        if (remoteMessage.getData().containsKey("body")) {
            body = remoteMessage.getData().get("body");
        }
        if (remoteMessage.getData().containsKey("type")) {
            type = remoteMessage.getData().get("type");
        }

        showNotification(title, body, type);
    }

    private void showNotification(String title, String body, String type) {
        NotificationManager manager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Audition alerts, appointments, messages, and credit requests");
            manager.createNotificationChannel(channel);
        }

        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra(SplashActivity.EXTRA_START_DESTINATION, SplashActivity.DEST_HOME);
        intent.putExtra(EXTRA_NOTIFICATION_TYPE, type);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                (int) System.currentTimeMillis(),
                intent,
                flags
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_bell)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        manager.notify((int) (System.currentTimeMillis() & 0x7FFFFFFF), builder.build());
    }
}
