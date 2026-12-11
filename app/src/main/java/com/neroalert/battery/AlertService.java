package com.neroalert.battery;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

public class AlertService extends Service {

    public static final String PREFS = "nero_alert_prefs";
    public static final String KEY_THRESHOLD = "threshold";
    public static final String KEY_ENABLED = "enabled";

    public static final int MIN_THRESHOLD = 1;
    public static final int MAX_THRESHOLD = 50;
    public static final int DEFAULT_THRESHOLD = 15;

    public static final String ACTION_START = "com.neroalert.battery.action.START";
    public static final String ACTION_STOP = "com.neroalert.battery.action.STOP";

    private static final String CHANNEL_ID = "nero_alert_channel";
    private static final int NOTIFICATION_ID = 1001;

    private OverlayManager overlayManager;
    private SharedPreferences prefs;

    private int threshold = DEFAULT_THRESHOLD;
    private int currentPercent = -1;
    private int shownPercent = -1;
    private int dismissedPercent = -1;
    private String lastNotificationText = "";

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || !Intent.ACTION_BATTERY_CHANGED.equals(intent.getAction())) {
                return;
            }
            int level = intent.getIntExtra("level", -1);
            int scale = intent.getIntExtra("scale", 100);
            if (level < 0 || scale <= 0) {
                return;
            }
            onBatteryPercent(Math.round(level * 100f / scale));
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        overlayManager = new OverlayManager(this);
        registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        startAsForeground();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            prefs.edit().putBoolean(KEY_ENABLED, false).apply();
            stopSelf();
            return START_NOT_STICKY;
        }

        prefs.edit().putBoolean(KEY_ENABLED, true).apply();
        threshold = prefs.getInt(KEY_THRESHOLD, DEFAULT_THRESHOLD);
        startAsForeground();
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        try {
            unregisterReceiver(batteryReceiver);
        } catch (IllegalArgumentException ignored) {
            // Receiver was not registered.
        }
        if (overlayManager != null) {
            overlayManager.hide();
        }
        super.onDestroy();
    }

    private void onBatteryPercent(int percent) {
        currentPercent = percent;
        threshold = prefs.getInt(KEY_THRESHOLD, DEFAULT_THRESHOLD);

        if (percent > threshold) {
            dismissedPercent = -1;
            shownPercent = -1;
            if (overlayManager.isShowing()) {
                overlayManager.hide();
            }
        }

        updateNotification(percent);

        if (percent <= threshold && percent != dismissedPercent) {
            if (!overlayManager.isShowing()) {
                boolean shown = overlayManager.show(percent, threshold);
                if (shown) {
                    shownPercent = percent;
                }
            } else if (shownPercent != percent) {
                overlayManager.updatePercent(percent);
                shownPercent = percent;
            }
        }
    }

    private void startAsForeground() {
        Notification notification = buildNotification();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    private Notification buildNotification() {
        Intent openIntent = new Intent(this, MainActivity.class);
        openIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        int pendingFlags = Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, openIntent, pendingFlags);

        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager manager =
                    (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                    getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW);
            channel.setShowBadge(false);
            manager.createNotificationChannel(channel);
            builder = new Notification.Builder(this, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(this);
        }

        builder.setSmallIcon(R.drawable.ic_stat_battery)
                .setContentTitle(getString(R.string.notification_title))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(pendingIntent);

        if (Build.VERSION.SDK_INT >= 16) {
            builder.setPriority(Notification.PRIORITY_LOW);
        }

        builder.setContentText(notificationText());
        lastNotificationText = notificationText();
        return builder.build();
    }

    private String notificationText() {
        if (currentPercent >= 0) {
            return getString(R.string.notification_text, threshold, currentPercent);
        }
        return getString(R.string.notification_text_simple, threshold);
    }

    private void updateNotification(int percent) {
        String text = getString(R.string.notification_text, threshold, percent);
        if (text.equals(lastNotificationText)) {
            return;
        }
        lastNotificationText = text;
        NotificationManager manager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= 26) {
            builder = new Notification.Builder(this, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(this);
        }
        Intent openIntent = new Intent(this, MainActivity.class);
        openIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        int pendingFlags = Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, openIntent, pendingFlags);
        builder.setSmallIcon(R.drawable.ic_stat_battery)
                .setContentTitle(getString(R.string.notification_title))
                .setContentText(text)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(pendingIntent);
        if (Build.VERSION.SDK_INT >= 16) {
            builder.setPriority(Notification.PRIORITY_LOW);
        }
        manager.notify(NOTIFICATION_ID, builder.build());
    }
}
