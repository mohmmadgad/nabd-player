package com.babadola.signature;

import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

public class ControlCenterActivity extends Activity {
    private boolean torchEnabled = false;
    private CameraManager cameraManager;
    private String cameraId;

    private GradientDrawable tileBackground(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(22));
        return d;
    }

    private TextView makeTile(String label, boolean active, View.OnClickListener listener) {
        TextView tile = new TextView(this);
        tile.setText(label);
        tile.setTextColor(Color.WHITE);
        tile.setTextSize(25);
        tile.setGravity(Gravity.CENTER);
        tile.setBackground(tileBackground(active ? Color.rgb(10, 132, 255) : 0xFF3A3A3C));
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = 0;
        lp.height = dp(76);
        lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        lp.setMargins(dp(5), dp(5), dp(5), dp(5));
        tile.setLayoutParams(lp);
        tile.setOnClickListener(listener);
        return tile;
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            getWindow().setStatusBarColor(Color.TRANSPARENT);
            getWindow().setNavigationBarColor(0xFF1C1C1E);

            LinearLayout root = new LinearLayout(this);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setPadding(dp(16), dp(28), dp(16), dp(20));
            root.setBackgroundColor(0xFF1C1C1E);

            TextView heading = new TextView(this);
            heading.setText("مركز التحكم");
            heading.setTextColor(Color.WHITE);
            heading.setTextSize(24);
            heading.setGravity(Gravity.CENTER);
            root.addView(heading, new LinearLayout.LayoutParams(-1, dp(52)));

            GridLayout grid = new GridLayout(this);
            grid.setColumnCount(2);

            WifiManager wifi = (WifiManager) getApplicationContext()
                    .getSystemService(Context.WIFI_SERVICE);
            boolean wifiOn = false;
            try {
                wifiOn = wifi != null && wifi.isWifiEnabled();
            } catch (Throwable ignored) { }

            BluetoothAdapter bluetooth = null;
            boolean bluetoothOn = false;
            try {
                bluetooth = BluetoothAdapter.getDefaultAdapter();
                bluetoothOn = bluetooth != null && bluetooth.isEnabled();
            } catch (Throwable ignored) { }

            boolean airplaneOn = false;
            try {
                airplaneOn = Settings.Global.getInt(getContentResolver(),
                        Settings.Global.AIRPLANE_MODE_ON, 0) != 0;
            } catch (Throwable ignored) { }

            grid.addView(makeTile("✈️", airplaneOn,
                    v -> launchSettings(Settings.ACTION_AIRPLANE_MODE_SETTINGS)));
            grid.addView(makeTile("📶", wifiOn,
                    v -> launchSettings(Settings.ACTION_WIFI_SETTINGS)));
            grid.addView(makeTile("ᛒ", bluetoothOn,
                    v -> launchSettings(Settings.ACTION_BLUETOOTH_SETTINGS)));

            grid.addView(makeTile("🔦", false, v -> toggleTorch((TextView) v)));
            grid.addView(makeTile("🌙", false,
                    v -> launchSettings("android.settings.ZEN_MODE_SETTINGS")));
            grid.addView(makeTile("📷", false, v -> {
                try {
                    Intent i = new Intent("android.media.action.IMAGE_CAPTURE");
                    if (i.resolveActivity(getPackageManager()) != null) startActivity(i);
                    else showMessage("تطبيق الكاميرا غير متاح");
                } catch (Throwable e) {
                    showMessage("تعذر فتح الكاميرا");
                }
            }));
            grid.addView(makeTile("⏰", false,
                    v -> launchSettings("android.intent.action.SHOW_ALARMS")));
            grid.addView(makeTile("🧮", false, v -> {
                try {
                    Intent i = getPackageManager()
                            .getLaunchIntentForPackage("com.google.android.calculator");
                    if (i == null) i = getPackageManager()
                            .getLaunchIntentForPackage("com.android.calculator2");
                    if (i != null) startActivity(i);
                    else showMessage("تطبيق الآلة الحاسبة غير موجود");
                } catch (Throwable e) {
                    showMessage("تعذر فتح الآلة الحاسبة");
                }
            }));
            root.addView(grid);

            AudioManager audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);

            TextView brightnessLabel = makeLabel("☀️  السطوع");
            root.addView(brightnessLabel);
            SeekBar brightness = new SeekBar(this);
            brightness.setMax(255);
            try {
                brightness.setProgress(Settings.System.getInt(getContentResolver(),
                        Settings.System.SCREEN_BRIGHTNESS));
            } catch (Throwable ignored) { }
            brightness.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                    if (!fromUser) return;
                    if (!Settings.System.canWrite(ControlCenterActivity.this)) {
                        showMessage("اسمح للتطبيق بتعديل إعدادات النظام أولاً");
                        return;
                    }
                    try {
                        Settings.System.putInt(getContentResolver(),
                                Settings.System.SCREEN_BRIGHTNESS, Math.max(value, 10));
                    } catch (Throwable e) {
                        showMessage("تعذر تغيير السطوع");
                    }
                }
                public void onStartTrackingTouch(SeekBar bar) { }
                public void onStopTrackingTouch(SeekBar bar) { }
            });
            root.addView(brightness);

            TextView volumeLabel = makeLabel("🔊  الصوت");
            root.addView(volumeLabel);
            SeekBar volume = new SeekBar(this);
            try {
                if (audio != null) {
                    volume.setMax(audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
                    volume.setProgress(audio.getStreamVolume(AudioManager.STREAM_MUSIC));
                }
            } catch (Throwable ignored) { }
            volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                    if (fromUser && audio != null) {
                        try {
                            audio.setStreamVolume(AudioManager.STREAM_MUSIC, value, 0);
                        } catch (Throwable e) {
                            showMessage("تعذر تغيير مستوى الصوت");
                        }
                    }
                }
                public void onStartTrackingTouch(SeekBar bar) { }
                public void onStopTrackingTouch(SeekBar bar) { }
            });
            root.addView(volume);

            TextView close = makeLabel("اضغط هنا لإغلاق مركز التحكم");
            close.setGravity(Gravity.CENTER);
            close.setPadding(0, dp(18), 0, dp(8));
            close.setOnClickListener(v -> finish());
            root.addView(close);

            setContentView(root);
        } catch (Throwable e) {
            Toast.makeText(this, "تعذر تشغيل مركز التحكم: " + safeMessage(e),
                    Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void toggleTorch(TextView tile) {
        try {
            if (cameraManager == null) {
                cameraManager = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
                String[] ids = cameraManager.getCameraIdList();
                if (ids.length == 0) {
                    showMessage("الفلاش غير متاح");
                    return;
                }
                cameraId = ids[0];
            }
            torchEnabled = !torchEnabled;
            cameraManager.setTorchMode(cameraId, torchEnabled);
            tile.setBackground(tileBackground(torchEnabled
                    ? Color.rgb(10, 132, 255) : 0xFF3A3A3C));
        } catch (Throwable e) {
            torchEnabled = false;
            showMessage("تعذر تشغيل الفلاش على هذا الجهاز");
        }
    }

    private void launchSettings(String action) {
        try {
            Intent i = new Intent(action);
            if (i.resolveActivity(getPackageManager()) != null) startActivity(i);
            else showMessage("الإعداد غير متاح على هذا الجهاز");
        } catch (Throwable e) {
            showMessage("تعذر فتح الإعداد");
        }
    }

    private TextView makeLabel(String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextColor(Color.WHITE);
        label.setTextSize(17);
        label.setPadding(dp(8), dp(18), dp(8), dp(6));
        return label;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void showMessage(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private String safeMessage(Throwable e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }
}
