package com.nabd.player;

import android.Manifest;
import android.app.Activity;
import android.content.ContentUris;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Locale;

public class MusicLibraryActivity extends Activity {
    private static final int REQUEST_AUDIO = 410;
    private final ArrayList<Track> tracks = new ArrayList<>();
    private MediaPlayer player;
    private TextView nowTitle;
    private TextView nowArtist;
    private TextView countLabel;
    private Button playButton;
    private LinearLayout trackContainer;
    private int currentIndex = -1;
    private boolean prepared = false;

    private static class Track {
        long id;
        String title;
        String artist;
        long duration;
        Uri uri;
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(12, 12, 16));
        getWindow().setNavigationBarColor(Color.rgb(12, 12, 16));
        buildScreen();
        checkPermissionAndLoad();
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setTextSize(15);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setPadding(dp(18), dp(11), dp(18), dp(11));
        b.setBackgroundColor(Color.rgb(238, 99, 16));
        return b;
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(18), dp(18), dp(24));
        root.setBackgroundColor(Color.rgb(12, 12, 16));
        scroll.addView(root);

        TextView back = text("‹   رجوع إلى نبض بلاير", 15, Color.rgb(255, 145, 75), true);
        back.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        back.setPadding(0, 0, 0, dp(16));
        back.setOnClickListener(v -> finish());
        root.addView(back, new LinearLayout.LayoutParams(-1, dp(42)));

        TextView title = text("مكتبتي الموسيقية", 27, Color.WHITE, true);
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(48)));
        TextView subtitle = text("الأغاني المحفوظة على هاتفك", 14, Color.LTGRAY, false);
        root.addView(subtitle, new LinearLayout.LayoutParams(-1, dp(32)));

        countLabel = text("جارٍ البحث عن الأغاني…", 13, Color.rgb(255, 155, 90), false);
        root.addView(countLabel, new LinearLayout.LayoutParams(-1, dp(38)));

        LinearLayout playerCard = new LinearLayout(this);
        playerCard.setOrientation(LinearLayout.VERTICAL);
        playerCard.setPadding(dp(16), dp(15), dp(16), dp(15));
        playerCard.setBackgroundColor(Color.rgb(30, 27, 29));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.topMargin = dp(10);
        root.addView(playerCard, cardParams);

        nowTitle = text("اختر أغنية لتشغيلها", 18, Color.WHITE, true);
        playerCard.addView(nowTitle, new LinearLayout.LayoutParams(-1, dp(36)));
        nowArtist = text("نبض بلاير", 13, Color.LTGRAY, false);
        playerCard.addView(nowArtist, new LinearLayout.LayoutParams(-1, dp(28)));

        LinearLayout controls = new LinearLayout(this);
        controls.setGravity(Gravity.CENTER);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        Button previous = button("السابق");
        playButton = button("تشغيل");
        Button next = button("التالي");
        LinearLayout.LayoutParams controlParams = new LinearLayout.LayoutParams(0, dp(48), 1);
        controls.addView(previous, controlParams);
        LinearLayout.LayoutParams playParams = new LinearLayout.LayoutParams(0, dp(48), 1);
        playParams.setMargins(dp(8), 0, dp(8), 0);
        controls.addView(playButton, playParams);
        controls.addView(next, controlParams);
        playerCard.addView(controls);
        previous.setOnClickListener(v -> playAt(currentIndex - 1));
        next.setOnClickListener(v -> playAt(currentIndex + 1));
        playButton.setOnClickListener(v -> togglePlayback());

        TextView listTitle = text("كل الأغاني", 20, Color.WHITE, true);
        LinearLayout.LayoutParams listTitleParams = new LinearLayout.LayoutParams(-1, dp(52));
        listTitleParams.topMargin = dp(18);
        root.addView(listTitle, listTitleParams);

        trackContainer = new LinearLayout(this);
        trackContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(trackContainer, new LinearLayout.LayoutParams(-1, -2));
        setContentView(scroll);
    }

    private void checkPermissionAndLoad() {
        String permission = Build.VERSION.SDK_INT >= 33
                ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{permission}, REQUEST_AUDIO);
        } else {
            loadTracks();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQUEST_AUDIO) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) loadTracks();
            else countLabel.setText("لازم تسمح بالوصول للصوت لعرض أغانيك.");
        }
    }

    private void loadTracks() {
        tracks.clear();
        Uri collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        String[] projection = {
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.DURATION
        };
        String selection = MediaStore.Audio.Media.IS_MUSIC + " != 0";
        String sort = MediaStore.Audio.Media.TITLE + " COLLATE NOCASE ASC";
        try (Cursor cursor = getContentResolver().query(collection, projection, selection, null, sort)) {
            if (cursor != null) {
                int idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);
                int titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE);
                int artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST);
                int durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION);
                while (cursor.moveToNext()) {
                    Track track = new Track();
                    track.id = cursor.getLong(idCol);
                    track.title = cursor.getString(titleCol);
                    track.artist = cursor.getString(artistCol);
                    track.duration = cursor.getLong(durationCol);
                    track.uri = ContentUris.withAppendedId(collection, track.id);
                    tracks.add(track);
                }
            }
        } catch (Exception e) {
            countLabel.setText("تعذر قراءة مكتبة الصوت: " + e.getMessage());
            return;
        }
        countLabel.setText("تم العثور على " + tracks.size() + " أغنية");
        trackContainer.removeAllViews();
        if (tracks.isEmpty()) {
            TextView empty = text("لم نعثر على ملفات موسيقى. أضف ملفات صوتية إلى الهاتف ثم أعد فتح المكتبة.", 14, Color.LTGRAY, false);
            empty.setPadding(dp(8), dp(20), dp(8), dp(20));
            trackContainer.addView(empty);
            return;
        }
        for (int i = 0; i < tracks.size(); i++) addTrackRow(i);
    }

    private void addTrackRow(int index) {
        Track track = tracks.get(index);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(14), dp(10), dp(14), dp(10));
        row.setBackgroundColor(index % 2 == 0 ? Color.rgb(26, 25, 30) : Color.rgb(18, 18, 23));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(5);
        trackContainer.addView(row, params);
        TextView name = text(track.title == null ? "بدون اسم" : track.title, 15, Color.WHITE, true);
        row.addView(name, new LinearLayout.LayoutParams(-1, dp(30)));
        String artist = track.artist == null || track.artist.trim().isEmpty() ? "فنان غير معروف" : track.artist;
        TextView details = text(artist + "  •  " + formatDuration(track.duration), 12, Color.LTGRAY, false);
        row.addView(details, new LinearLayout.LayoutParams(-1, dp(24)));
        row.setOnClickListener(v -> playAt(index));
    }

    private String formatDuration(long millis) {
        long seconds = millis / 1000;
        return String.format(Locale.getDefault(), "%02d:%02d", seconds / 60, seconds % 60);
    }

    private void playAt(int index) {
        if (tracks.isEmpty()) return;
        if (index < 0) index = tracks.size() - 1;
        if (index >= tracks.size()) index = 0;
        currentIndex = index;
        Track track = tracks.get(index);
        releasePlayer();
        nowTitle.setText(track.title == null ? "بدون اسم" : track.title);
        nowArtist.setText(track.artist == null ? "فنان غير معروف" : track.artist);
        playButton.setText("تحميل…");
        player = new MediaPlayer();
        prepared = false;
        try {
            player.setDataSource(this, track.uri);
            player.setOnPreparedListener(mp -> {
                prepared = true;
                mp.start();
                playButton.setText("إيقاف مؤقت");
            });
            player.setOnCompletionListener(mp -> playAt(currentIndex + 1));
            player.setOnErrorListener((mp, what, extra) -> {
                playButton.setText("تشغيل");
                Toast.makeText(this, "تعذر تشغيل هذا الملف الصوتي", Toast.LENGTH_SHORT).show();
                return true;
            });
            player.prepareAsync();
        } catch (IOException | IllegalArgumentException e) {
            playButton.setText("تشغيل");
            Toast.makeText(this, "تعذر فتح الملف الصوتي", Toast.LENGTH_SHORT).show();
        }
    }

    private void togglePlayback() {
        if (player == null || !prepared) {
            if (currentIndex >= 0) playAt(currentIndex);
            else if (!tracks.isEmpty()) playAt(0);
            return;
        }
        if (player.isPlaying()) {
            player.pause();
            playButton.setText("استكمال");
        } else {
            player.start();
            playButton.setText("إيقاف مؤقت");
        }
    }

    private void releasePlayer() {
        prepared = false;
        if (player != null) {
            try { player.stop(); } catch (Exception ignored) { }
            player.release();
            player = null;
        }
    }

    @Override
    protected void onDestroy() {
        releasePlayer();
        super.onDestroy();
    }
}
