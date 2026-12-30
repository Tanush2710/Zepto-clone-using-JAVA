package com.example.zepto;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.*;

public final class Offers extends FirebaseMessagingService {
    private static final String CHANNEL = "offers";

    static boolean available(Context context) {
        return !FirebaseApp.getApps(context).isEmpty();
    }

    static boolean enabled(Context context) {
        return context.getSharedPreferences(CHANNEL, MODE_PRIVATE).getBoolean("subscribed", false);
    }

    static void subscribe(MainActivity app, boolean enable) {
        if (!available(app)) return;
        FirebaseMessaging fcm = FirebaseMessaging.getInstance();
        if (enable) fcm.setAutoInitEnabled(true);
        if (!enable) {
            app.getSharedPreferences(CHANNEL, MODE_PRIVATE).edit().putBoolean("subscribed", false).apply();
            app.refresh();
        }
        (enable ? fcm.subscribeToTopic(CHANNEL) : fcm.unsubscribeFromTopic(CHANNEL))
                .addOnCompleteListener(task -> {
                    if (!enable || !task.isSuccessful()) fcm.setAutoInitEnabled(false);
                    if (task.isSuccessful()) app.getSharedPreferences(CHANNEL, MODE_PRIVATE)
                            .edit().putBoolean("subscribed", enable).apply();
                    if (!app.isDestroyed() && !app.isFinishing()) {
                        app.message(task.isSuccessful() ? enable ? "Offers enabled" : "Offers disabled"
                                : "Could not sync notification settings. Check your connection.");
                        app.refresh();
                    }
                });
    }

    @Override public void onNewToken(String token) {
        if (enabled(this)) FirebaseMessaging.getInstance().subscribeToTopic(CHANNEL);
    }

    @Override public void onMessageReceived(RemoteMessage message) {
        if (!enabled(this)) return;
        String title = message.getData().get("title");
        String body = message.getData().get("body");
        if (message.getNotification() != null) {
            title = message.getNotification().getTitle();
            body = message.getNotification().getBody();
        }
        if (body != null) post(this, title == null ? "Zest" : title, body);
    }

    static void post(Context context, String title, String body) {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(
                new NotificationChannel(CHANNEL, "Grocery offers", NotificationManager.IMPORTANCE_DEFAULT));
        Intent shop = new Intent(context, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent tap = PendingIntent.getActivity(context, 0, shop,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        manager.notify(101, new NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.bag).setColor(Ui.PURPLE).setContentTitle(title)
                .setContentText(body).setContentIntent(tap).setAutoCancel(true).build());
    }
}
