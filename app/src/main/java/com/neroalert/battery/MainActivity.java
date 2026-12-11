package com.neroalert.battery;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private static final int REQUEST_NOTIFICATIONS = 10;

    private SharedPreferences prefs;
    private TextView levelValue;
    private TextView statusText;
    private TextView permissionText;
    private TextView batteryNow;
    private SeekBar seekBar;
    private Button toggleButton;
    private BroadcastReceiver batteryReceiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences(AlertService.PREFS, MODE_PRIVATE);

        levelValue = (TextView) findViewById(R.id.level_value);
        statusText = (TextView) findViewById(R.id.status_text);
        permissionText = (TextView) findViewById(R.id.permission_text);
        batteryNow = (TextView) findViewById(R.id.battery_now);
        seekBar = (SeekBar) findViewById(R.id.level_seek);
        toggleButton = (Button) findViewById(R.id.toggle_button);

        seekBar.setMax(AlertService.MAX_THRESHOLD - AlertService.MIN_THRESHOLD);
        seekBar.setProgress(currentThreshold() - AlertService.MIN_THRESHOLD);
        levelValue.setText(String.valueOf(currentThreshold()));

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int value = progress + AlertService.MIN_THRESHOLD;
                levelValue.setText(String.valueOf(value));
                prefs.edit().putInt(AlertService.KEY_THRESHOLD, value).apply();
                if (prefs.getBoolean(AlertService.KEY_ENABLED, false)) {
                    startServiceCompat(new Intent(MainActivity.this, AlertService.class)
                            .setAction(AlertService.ACTION_START));
                }
                refreshUi();
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
            }
        });

        toggleButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (prefs.getBoolean(AlertService.KEY_ENABLED, false)) {
                    stopAlert();
                } else {
                    startAlert();
                }
                refreshUi();
            }
        });

        permissionText.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openOverlaySettings();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshUi();
        registerBatteryReceiver();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (batteryReceiver != null) {
            unregisterReceiver(batteryReceiver);
            batteryReceiver = null;
        }
    }

    private int currentThreshold() {
        return prefs.getInt(AlertService.KEY_THRESHOLD, AlertService.DEFAULT_THRESHOLD);
    }

    private void refreshUi() {
        boolean enabled = prefs.getBoolean(AlertService.KEY_ENABLED, false);
        int threshold = currentThreshold();

        statusText.setText(enabled
                ? getString(R.string.status_active, threshold)
                : getString(R.string.status_inactive));
        statusText.setTextColor(getResources().getColor(enabled ? R.color.signal : R.color.grey));

        toggleButton.setText(enabled ? R.string.action_disable : R.string.action_enable);

        if (needsOverlayPermission()) {
            permissionText.setVisibility(View.VISIBLE);
        } else {
            permissionText.setVisibility(View.GONE);
        }
    }

    private void startAlert() {
        if (needsOverlayPermission()) {
            Toast.makeText(this, R.string.permission_toast, Toast.LENGTH_LONG).show();
            openOverlaySettings();
            return;
        }

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                    REQUEST_NOTIFICATIONS);
        }

        prefs.edit().putBoolean(AlertService.KEY_ENABLED, true).apply();
        startServiceCompat(new Intent(this, AlertService.class).setAction(AlertService.ACTION_START));
        Toast.makeText(this, R.string.enabled_toast, Toast.LENGTH_SHORT).show();
    }

    private void stopAlert() {
        prefs.edit().putBoolean(AlertService.KEY_ENABLED, false).apply();
        stopService(new Intent(this, AlertService.class));
    }

    private void startServiceCompat(Intent intent) {
        if (Build.VERSION.SDK_INT >= 26) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
    }

    private boolean needsOverlayPermission() {
        return Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this);
    }

    private void openOverlaySettings() {
        if (Build.VERSION.SDK_INT < 23) {
            return;
        }
        try {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
        } catch (ActivityNotFoundException e) {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
        }
    }

    private void registerBatteryReceiver() {
        batteryReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                int percent = percentFrom(intent);
                if (percent >= 0) {
                    batteryNow.setText(getString(R.string.battery_now, percent));
                }
            }
        };
        Intent sticky = registerReceiver(batteryReceiver,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int percent = percentFrom(sticky);
        if (percent >= 0) {
            batteryNow.setText(getString(R.string.battery_now, percent));
        }
    }

    private int percentFrom(Intent intent) {
        if (intent == null) {
            return -1;
        }
        int level = intent.getIntExtra("level", -1);
        int scale = intent.getIntExtra("scale", 100);
        if (level < 0 || scale <= 0) {
            return -1;
        }
        return Math.round(level * 100f / scale);
    }
}
