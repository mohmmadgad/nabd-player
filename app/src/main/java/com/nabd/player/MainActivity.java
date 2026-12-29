package com.babadola.signature;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private EditText nameInput;
    private Switch photoSwitch;
    private Switch signatureSwitch;
    private Switch statusSwitch;
    private Switch lockSwitch;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("baba", MODE_PRIVATE);
        buildScreen();
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        root.setPadding(pad, dp(32), pad, pad);
        root.setBackgroundColor(0xFF303030);

        TextView title = new TextView(this);
        title.setText("بابا دولا");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(32);
        title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(72)));

        nameInput = new EditText(this);
        nameInput.setSingleLine(true);
        nameInput.setTextColor(0xFFFFFFFF);
        nameInput.setHintTextColor(0xFFBBBBBB);
        nameInput.setHint("الاسم اللي يظهر فوق");
        nameInput.setText(prefs.getString("name", "بابا دولا"));
        root.addView(nameInput, new LinearLayout.LayoutParams(-1, dp(56)));

        photoSwitch = new Switch(this);
        photoSwitch.setText("إظهار الصورة");
        photoSwitch.setTextColor(0xFFFFFFFF);
        photoSwitch.setChecked(prefs.getBoolean("photo", true));
        root.addView(photoSwitch);

        signatureSwitch = new Switch(this);
        signatureSwitch.setText("تشغيل التوقيع");
        signatureSwitch.setTextColor(0xFFFFFFFF);
        signatureSwitch.setChecked(prefs.getBoolean("on", true));
        root.addView(signatureSwitch);

        statusSwitch = new Switch(this);
        statusSwitch.setText("تخصيص شريط الحالة والساعة");
        statusSwitch.setTextColor(0xFFFFFFFF);
        statusSwitch.setChecked(prefs.getBoolean("status", true));
        root.addView(statusSwitch);

        lockSwitch = new Switch(this);
        lockSwitch.setText("تخصيص التاريخ على شاشة القفل");
        lockSwitch.setTextColor(0xFFFFFFFF);
        lockSwitch.setChecked(prefs.getBoolean("lock", true));
        root.addView(lockSwitch);

        Button save = new Button(this);
        save.setText("حفظ");
        save.setOnClickListener(v -> saveSettings());
        root.addView(save, buttonParams());

        Button control = new Button(this);
        control.setText("فتح مركز التحكم المخصص");
        control.setOnClickListener(v -> {
            try {
                startActivity(new Intent(MainActivity.this, ControlCenterActivity.class));
            } catch (Throwable e) {
                Toast.makeText(this, "تعذر فتح مركز التحكم: " + safeMessage(e),
                        Toast.LENGTH_LONG).show();
            }
        });
        root.addView(control, buttonParams());

        TextView note = new TextView(this);
        note.setTextColor(0xFFEEEEEE);
        note.setTextSize(13);
        note.setPadding(dp(8), dp(18), dp(8), dp(8));
        note.setText("ملاحظة: بعض تعديلات الواجهة تحتاج تفعيل نطاق التطبيق المناسب من LSPosed ثم إعادة تشغيل واجهة النظام.");
        root.addView(note);

        setContentView(root);
    }

    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(54));
        p.topMargin = dp(12);
        return p;
    }

    private void saveSettings() {
        try {
            String name = nameInput.getText() == null
                    ? "" : nameInput.getText().toString().trim();
            if (name.isEmpty()) name = "بابا دولا";

            boolean photo = photoSwitch.isChecked();
            boolean enabled = signatureSwitch.isChecked();
            boolean status = statusSwitch.isChecked();
            boolean lock = lockSwitch.isChecked();

            boolean saved = prefs.edit()
                    .putString("name", name)
                    .putBoolean("photo", photo)
                    .putBoolean("on", enabled)
                    .putBoolean("status", status)
                    .putBoolean("lock", lock)
                    .commit();

            if (!saved) {
                Toast.makeText(this, "تعذر حفظ الإعدادات. حاول مرة أخرى.",
                        Toast.LENGTH_LONG).show();
                return;
            }

            if (Settings.System.canWrite(this)) {
                applySystemSettings(name, photo, enabled, status, lock);
                Toast.makeText(this, "تم حفظ الإعدادات بنجاح.",
                        Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this,
                        "تم حفظ الإعدادات داخل التطبيق. اسمح بتعديل إعدادات النظام لتطبيقها على الواجهة.",
                        Toast.LENGTH_LONG).show();
                try {
                    Intent permission = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                            Uri.parse("package:" + getPackageName()));
                    startActivity(permission);
                } catch (Throwable e) {
                    Toast.makeText(this, "افتح صلاحية تعديل إعدادات النظام من إعدادات التطبيق.",
                            Toast.LENGTH_LONG).show();
                }
            }
        } catch (Throwable e) {
            Toast.makeText(this, "حصل خطأ أثناء الحفظ: " + safeMessage(e),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void applySystemSettings(String name, boolean photo, boolean enabled, boolean status, boolean lock) {
        try {
            Settings.System.putString(getContentResolver(), "baba_name", name);
            Settings.System.putInt(getContentResolver(), "baba_photo", photo ? 1 : 0);
            Settings.System.putInt(getContentResolver(), "baba_on", enabled ? 1 : 0);
            Settings.System.putInt(getContentResolver(), "baba_status", status ? 1 : 0);
            Settings.System.putInt(getContentResolver(), "baba_lock", lock ? 1 : 0);
        } catch (Throwable e) {
            Toast.makeText(this, "الإعدادات محفوظة، لكن تعذر تطبيقها على النظام: "
                    + safeMessage(e), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (prefs != null && Settings.System.canWrite(this)) {
            applySystemSettings(
                    prefs.getString("name", "بابا دولا"),
                    prefs.getBoolean("photo", true),
                    prefs.getBoolean("on", true),
                    prefs.getBoolean("status", true),
                    prefs.getBoolean("lock", true));
        }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private String safeMessage(Throwable e) {
        String m = e.getMessage();
        return m == null ? e.getClass().getSimpleName() : m;
    }
}
