package com.babadola.signature;
import android.content.Context; import android.view.WindowManager; import android.graphics.PixelFormat; import android.graphics.drawable.GradientDrawable; import android.view.Gravity; import android.content.Intent; import android.content.IntentFilter; import android.os.BatteryManager; import android.database.ContentObserver; import android.provider.MediaStore; import android.net.Uri; import android.media.session.MediaSessionManager; import android.media.session.MediaController; import android.media.MediaMetadata; import android.media.session.PlaybackState; import java.util.List; import java.util.ArrayList; import android.graphics.Bitmap; import android.graphics.Color; import android.view.View; import android.provider.Settings;
import android.graphics.*;
import android.graphics.drawable.BitmapDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ImageSpan; import android.text.style.StyleSpan; import android.graphics.Typeface;
import android.widget.TextView; import android.widget.Toast; import android.app.Application; import android.os.Handler; import android.os.Looper;
import de.robv.android.xposed.*;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
public class MainHook implements IXposedHookLoadPackage {
    static final List<TextView> pulseViews = new ArrayList<>();
    static boolean musicPlaying = false;
    static int musicColor = Color.WHITE;
    static boolean pulseUp = false;
    static String currentSong = "";
    static TextView islandView = null;
    static Bitmap circle;
    Bitmap getCircle(Context c) throws Exception {
        if (circle != null) return circle;
        Context m = c.createPackageContext("com.babadola.signature", 0);
        int id = m.getResources().getIdentifier("baba", "drawable", "com.babadola.signature");
        Bitmap src = BitmapFactory.decodeResource(m.getResources(), id);
        int s = Math.min(src.getWidth(), src.getHeight());
        Bitmap sq = Bitmap.createBitmap(src, (src.getWidth()-s)/2, (src.getHeight()-s)/2, s, s);
        circle = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(circle);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new BitmapShader(sq, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        cv.drawCircle(s/2f, s/2f, s/2f, p);
        Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(s*0.07f);
        ring.setColor(Color.RED);
        cv.drawCircle(s/2f, s/2f, s/2f - s*0.035f, ring);
        return circle;
    }
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam p) {
        // Keep each hook inside its own process. Unsupported packages are ignored.
        // 3.1.1 stability release: do not inject into Quickstep/Launcher.
        // Realme/OPlus launcher internals vary by firmware and previously caused
        // the launcher process to become unresponsive. Keep System UI hooks isolated.
        if ("com.android.launcher3".equals(p.packageName)
                || "com.oplus.launcher".equals(p.packageName)) {
            return;
        }
        if (!"com.android.systemui".equals(p.packageName)) return;
        XposedHelpers.findAndHookMethod(Application.class, "onCreate", new XC_MethodHook() {
            protected void afterHookedMethod(MethodHookParam param) {
                final Application app = (Application) param.thisObject;
                if (!app.getPackageName().equals("com.android.systemui")) return;
                new Handler(Looper.getMainLooper()).postDelayed(() ->
                    Toast.makeText(app, "بابا دولا وصل ", Toast.LENGTH_LONG).show(), 4000);
                final long[] lastShot = {0};
                final String[] lastSong = {""};
                new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                    public void run() {
                        try {
                            MediaSessionManager msm = (MediaSessionManager)
                                app.getSystemService(Context.MEDIA_SESSION_SERVICE);
                            List<MediaController> list = msm.getActiveSessions(null);
                            musicPlaying = false;
                            for (MediaController mc : list) {
                                PlaybackState ps = mc.getPlaybackState();
                                MediaMetadata md = mc.getMetadata();
                                if (ps != null && md != null
                                    && ps.getState() == PlaybackState.STATE_PLAYING) {
                                    musicPlaying = true;
                                    String title = md.getString(MediaMetadata.METADATA_KEY_TITLE);
                                    String artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST);
                                    if (title != null && !title.equals(lastSong[0])) {
                                        lastSong[0] = title;
                                        currentSong = title;
                                        try {
                                            Bitmap art = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
                                            if (art != null) {
                                                long r=0,g=0,b=0; int n=0;
                                                for (int x=0;x<art.getWidth();x+=Math.max(1,art.getWidth()/10))
                                                for (int y=0;y<art.getHeight();y+=Math.max(1,art.getHeight()/10)) {
                                                    int p=art.getPixel(x,y);
                                                    r+=Color.red(p); g+=Color.green(p); b+=Color.blue(p); n++;
                                                }
                                                if (n>0) musicColor = Color.rgb((int)(r/n),(int)(g/n),(int)(b/n));
                                            }
                                        } catch (Throwable e) {}
                                        Toast.makeText(app, "🎵 بابا دولا بيسمع: " + title
                                            + (artist != null ? " - " + artist : ""),
                                            Toast.LENGTH_LONG).show();
                                    }
                                    break;
                                }
                            }
                        } catch (Throwable e) {}
                        new Handler(Looper.getMainLooper()).postDelayed(this, 3000);
                    }
                }, 6000);
                new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                    public void run() {
                        pulseUp = !pulseUp;
                        try {
                            if (islandView != null) {
                                String disp = currentSong;
                                if (disp.length() > 22) disp = disp.substring(0, 22) + "…";
                                String want = musicPlaying ? "🎵 " + disp : "";
                                if (!want.equals(islandView.getText().toString()))
                                    islandView.setText(want); islandView.setVisibility(want.isEmpty() ? android.view.View.GONE : android.view.View.VISIBLE);
                                islandView.animate()
                                    .scaleX(musicPlaying && pulseUp ? 1.06f : 1f)
                                    .scaleY(musicPlaying && pulseUp ? 1.12f : 1f)
                                    .setDuration(280).start();
                            }
                        } catch (Throwable e) {}
                        for (TextView v : new ArrayList<>(pulseViews)) {
                            try {
                                if (musicPlaying) {
                                    if (v.getParent() instanceof android.view.ViewGroup)
                                        ((android.view.ViewGroup)v.getParent()).setClipChildren(false);
                                    v.animate().scaleX(pulseUp?1.25f:1f).scaleY(pulseUp?1.25f:1f)
                                        .alpha(pulseUp?1f:0.55f).setDuration(280).start();
                                    v.setTextColor(musicColor);
                                    try {
                                        View root = v.getRootView();
                                        if (root != null && root.getHeight() < 300)
                                            root.setBackgroundColor(Color.argb(140,
                                                Color.red(musicColor), Color.green(musicColor), Color.blue(musicColor)));
                                    } catch (Throwable e) {}
                                } else {
                                    v.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(200).start();
                                    try { View r=v.getRootView(); if (r!=null && r.getHeight()<300) r.setBackgroundColor(Color.TRANSPARENT); } catch (Throwable e) {}
                                }
                            } catch (Throwable e) {}
                        }
                        new Handler(Looper.getMainLooper()).postDelayed(this, 320);
                    }
                }, 7000);
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    try {
                        islandView = new TextView(app);
                        islandView.setText(""); islandView.setVisibility(android.view.View.GONE);
                        islandView.setTextColor(Color.WHITE);
                        islandView.setTextSize(13);
                        islandView.setGravity(Gravity.CENTER);
                        islandView.setSingleLine(true);
                        islandView.setMaxEms(16);
                        islandView.setEllipsize(android.text.TextUtils.TruncateAt.END);
                        islandView.setPadding(36, 14, 36, 14);
                        GradientDrawable bg = new GradientDrawable();
                        bg.setColor(Color.BLACK);
                        bg.setCornerRadius(60);
                        islandView.setBackground(bg);
                        WindowManager wm = (WindowManager) app.getSystemService(Context.WINDOW_SERVICE);
                        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                            WindowManager.LayoutParams.WRAP_CONTENT,
                            WindowManager.LayoutParams.WRAP_CONTENT,
                            2006,
                            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                                | 0,
                            PixelFormat.TRANSLUCENT);
                        lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
                        lp.y = 12;
                        wm.addView(islandView, lp);
                        islandView.setOnClickListener(v -> {
                            islandView.setVisibility(android.view.View.GONE);
                            islandView.postDelayed(() -> islandView.setVisibility(android.view.View.VISIBLE), 15000);
                        });
                    } catch (Throwable e) {}
                }, 8000);
                app.getContentResolver().registerContentObserver(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true,
                    new ContentObserver(new Handler(Looper.getMainLooper())) {
                        public void onChange(boolean self, Uri uri) {
                            long now = System.currentTimeMillis();
                            if (uri != null && uri.toString().contains("screenshot")
                                && now - lastShot[0] > 3000) {
                                lastShot[0] = now;
                                Toast.makeText(app, "اتصورت يا بابا دولا 📸", Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
            }
        });
        
        XposedHelpers.findAndHookMethod(TextView.class, "setText",
            CharSequence.class, TextView.BufferType.class, new XC_MethodHook() {
            protected void beforeHookedMethod(MethodHookParam param) {
                CharSequence s = (CharSequence) param.args[0];
                if (s == null) return;
                String t = s.toString().trim();
                TextView tv0 = (TextView) param.thisObject;
                String name = Settings.System.getString(tv0.getContext().getContentResolver(),"baba_name");
                if (name == null || name.isEmpty()) name = "بابا دولا";
                if (Settings.System.getInt(tv0.getContext().getContentResolver(),"baba_on",1)==0) return;
                boolean showPhoto = Settings.System.getInt(tv0.getContext().getContentResolver(),"baba_photo",1)==1;
                boolean statusEnabled = Settings.System.getInt(tv0.getContext().getContentResolver(),"baba_status",1)==1;
                boolean lockEnabled = Settings.System.getInt(tv0.getContext().getContentResolver(),"baba_lock",1)==1;
                if (t.contains("بابا دولا") || t.matches(".*[0-9٠-٩]{1,2}:[0-9٠-٩]{2}.*")) {
                    TextView nv = (TextView) param.thisObject;
                    if (!pulseViews.contains(nv)) pulseViews.add(nv);
                }
                if (t.matches("^[%٪]?[0-9٠-٩]{1,3}[%٪]$") || t.matches("^[%٪][0-9٠-٩]{1,3}$")) {
                    try {
                        TextView tv = (TextView) param.thisObject;
                        Intent bat = tv.getContext().registerReceiver(null,
                            new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                        int st = bat != null ? bat.getIntExtra(BatteryManager.EXTRA_STATUS, -1) : -1;
                        boolean charging = st == BatteryManager.BATTERY_STATUS_CHARGING
                            || st == BatteryManager.BATTERY_STATUS_FULL;
                        param.args[0] = t + (charging ? " ⚡" : " ");
                    } catch (Throwable e) { param.args[0] = t + " "; }
                    return;
                }
                boolean isDate = t.matches(".*(يناير|فبراير|مارس|أبريل|مايو|يونيو|يوليو|أغسطس|سبتمبر|أكتوبر|نوفمبر|ديسمبر|الاثنين|الثلاثاء|الأربعاء|الخميس|الجمعة|السبت|الأحد).*")
                    && t.length() < 40 && !t.contains(name);
                if (isDate) {
                    if (!lockEnabled) return;
                    try {
                        TextView tv = (TextView) param.thisObject;
                        int size = (int) (tv.getTextSize()*1.8f);
                        BitmapDrawable d = new BitmapDrawable(tv.getResources(), getCircle(tv.getContext()));
                        d.setBounds(0, 0, size, size);
                        SpannableStringBuilder b = new SpannableStringBuilder();
                        b.append("\uFFFC ").append(name).append("  •  ").append(t);
                        b.setSpan(new ImageSpan(d, ImageSpan.ALIGN_CENTER), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                        b.setSpan(new StyleSpan(Typeface.BOLD), 0, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                        param.args[0] = b;
                    } catch (Throwable e) { XposedBridge.log(e); }
                    return;
                }
                boolean isClock = t.matches("^[0-9٠-٩]{1,2}[:：][0-9٠-٩]{2}.*");
                if (!isClock || !statusEnabled || t.length() > 16 || t.contains(name)) return;
                try {
                    TextView tv = (TextView) param.thisObject;
                    int size = (int) (tv.getTextSize()*1.4f);
                    BitmapDrawable d = new BitmapDrawable(tv.getResources(), getCircle(tv.getContext()));
                    d.setBounds(0, 0, size, size);
                    SpannableStringBuilder b = new SpannableStringBuilder();
                    if (showPhoto) b.append("\uFFFC ");
                    b.append(name).append(" ").append(t);
                    if (showPhoto)
                        b.setSpan(new ImageSpan(d, ImageSpan.ALIGN_CENTER), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    b.setSpan(new StyleSpan(Typeface.BOLD), 0, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    param.args[0] = b;
                } catch (Throwable e) {
                    XposedBridge.log(e);
                    param.args[0] = t + "  " + name;
                }
            }
        });
    }

    void hookDialer(XC_LoadPackage.LoadPackageParam lpparam) {
        XposedHelpers.findAndHookMethod(android.app.Activity.class, "onResume",
            new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam param) {
                    final android.app.Activity a = (android.app.Activity) param.thisObject;
                    android.view.View decor = a.getWindow().getDecorView();
                    Runnable[] loop = new Runnable[1];
                    loop[0] = () -> { styleDialer(decor); decor.postDelayed(loop[0], 1000); };
                    decor.postDelayed(loop[0], 300);
                }
            });
    }
    void styleDialer(android.view.View v) {
        try {
            String name = "";
            try { name = v.getResources().getResourceEntryName(v.getId()); } catch (Exception e) {}
            if (name.contains("dialpad_key") || name.contains("keypad")) {
                android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
                bg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
                bg.setColor(android.graphics.Color.rgb(229,229,234));
                int inset = Math.max(0, (v.getWidth() - v.getHeight()) / 2);
                v.setBackground(new android.graphics.drawable.InsetDrawable(bg, inset, 6, inset, 6));
            }
            if (name.equals("dialpad_fab") && v.getWidth() < 400) {
                android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
                bg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
                bg.setColor(android.graphics.Color.rgb(52,199,89));
                v.setBackground(bg);
            }
            if (v instanceof android.widget.TextView)
                ((android.widget.TextView) v).setTextColor(android.graphics.Color.BLACK);
            if (v instanceof android.view.ViewGroup) {
                android.view.ViewGroup g = (android.view.ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) styleDialer(g.getChildAt(i));
            }
        } catch (Exception e) {}
    }

    void hookLauncher(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            Class<?> btv = XposedHelpers.findClass("com.android.launcher3.BubbleTextView", lpparam.classLoader);
            for (String mName : new String[]{"applyFromShortcutInfo","applyFromWorkspaceItem","applyFromApplicationInfo"})
            XposedBridge.hookAllMethods(btv, mName, new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam param) {
                    try {
                        android.view.View v = (android.view.View) param.thisObject;
                        Object tag = v.getTag();
                        if (tag == null) return;
                        Object comp = XposedHelpers.callMethod(tag, "getTargetComponent");
                        if (comp == null) return;
                        String pkg = ((android.content.ComponentName) comp).getPackageName();
                        android.graphics.drawable.Drawable icon =
                            v.getContext().getPackageManager().getApplicationIcon(pkg);
                        int size = 192;
                        android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888);
                        android.graphics.Canvas canvas = new android.graphics.Canvas(bmp);
                        android.graphics.Path path = new android.graphics.Path();
                        path.addRoundRect(new android.graphics.RectF(0, 0, size, size), size * 0.23f, size * 0.23f, android.graphics.Path.Direction.CW);
                        canvas.clipPath(path);
                        icon.setBounds(0, 0, size, size);
                        icon.draw(canvas);
                        android.graphics.drawable.Drawable nd = new android.graphics.drawable.BitmapDrawable(v.getResources(), bmp);
                        android.widget.TextView tv = (android.widget.TextView) v;
                        android.graphics.drawable.Drawable[] cd = tv.getCompoundDrawables();
                        int sz = cd[1] != null ? cd[1].getBounds().width() : 150;
                        if (sz <= 0) sz = 150;
                        nd.setBounds(0, 0, sz, sz);
                        tv.setCompoundDrawables(null, nd, null, null);
                    } catch (Exception e) {}
                }
            });
        } catch (Exception e) {}
    }

    void hookHomeBar(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            Class<?> launcher = XposedHelpers.findClass("com.android.launcher3.Launcher", lpparam.classLoader);
            XposedBridge.hookAllMethods(launcher, "onResume", new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam param) {
                    try {
                        android.app.Activity a = (android.app.Activity) param.thisObject;
                        android.view.ViewGroup decor = (android.view.ViewGroup) a.getWindow().getDecorView();
                        if (decor.findViewWithTag("baba_home_bar") != null) return;
                        float d = a.getResources().getDisplayMetrics().density;
                        android.view.View bar = new android.view.View(a);
                        bar.setTag("baba_home_bar");
                        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
                        g.setColor(android.graphics.Color.argb(235, 255, 255, 255));
                        g.setCornerRadius(10 * d);
                        g.setStroke((int) d, android.graphics.Color.argb(70, 0, 0, 0));
                        bar.setBackground(g);
                        bar.setElevation(20 * d);
                        android.widget.FrameLayout.LayoutParams p = new android.widget.FrameLayout.LayoutParams((int) (140 * d), (int) (5 * d));
                        p.gravity = android.view.Gravity.BOTTOM | android.view.Gravity.CENTER_HORIZONTAL;
                        p.bottomMargin = (int) (8 * d);
                        decor.addView(bar, p);
                    } catch (Exception e) {}
                }
            });
        } catch (Exception e) {}
    }
}
