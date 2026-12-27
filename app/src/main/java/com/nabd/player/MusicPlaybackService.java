package com.nabd.player;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.support.v4.media.MediaMetadataCompat;
import android.support.v4.media.session.MediaSessionCompat;
import android.support.v4.media.session.PlaybackStateCompat;

import androidx.core.app.NotificationCompat;
import androidx.media.app.NotificationCompat.MediaStyle;

public class MusicPlaybackService extends Service {
    public static final String ACTION_PLAY = "com.nabd.player.PLAY";
    public static final String ACTION_PAUSE = "com.nabd.player.PAUSE";
    public static final String ACTION_TOGGLE = "com.nabd.player.TOGGLE";
    public static final String ACTION_STOP = "com.nabd.player.STOP";
    public static final String EXTRA_URI = "track_uri";
    public static final String EXTRA_TITLE = "track_title";
    public static final String EXTRA_ARTIST = "track_artist";
    private static final String CHANNEL = "nabd_music_playback";
    private static final int NOTIFICATION_ID = 4301;

    private MediaPlayer player;
    private MediaSessionCompat session;
    private String title = "نبض بلاير", artist = "تشغيل الموسيقى";
    private Uri currentUri;

    @Override public void onCreate() {
        super.onCreate();
        createChannel();
        session = new MediaSessionCompat(this, "NabdPlayerSession");
        session.setCallback(new MediaSessionCompat.Callback() {
            @Override public void onPlay() { startCurrent(); }
            @Override public void onPause() { pauseCurrent(); }
            @Override public void onStop() { stopSelf(); }
        });
        session.setFlags(MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS | MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS);
        session.setActive(true);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_NOT_STICKY;
        String action = intent.getAction();
        if (ACTION_PLAY.equals(action)) {
            String raw = intent.getStringExtra(EXTRA_URI);
            if (raw != null) {
                currentUri = Uri.parse(raw);
                title = intent.getStringExtra(EXTRA_TITLE) == null ? "بدون اسم" : intent.getStringExtra(EXTRA_TITLE);
                artist = intent.getStringExtra(EXTRA_ARTIST) == null ? "فنان غير معروف" : intent.getStringExtra(EXTRA_ARTIST);
                prepareAndPlay();
            }
        } else if (ACTION_TOGGLE.equals(action)) {
            if (player != null && player.isPlaying()) pauseCurrent(); else startCurrent();
        } else if (ACTION_PAUSE.equals(action)) pauseCurrent();
        else if (ACTION_STOP.equals(action)) { stopSelf(); return START_NOT_STICKY; }
        return START_NOT_STICKY;
    }

    private void prepareAndPlay() {
        releasePlayer();
        try {
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            player.setDataSource(this, currentUri);
            player.setOnPreparedListener(mp -> { mp.start(); updateSession(true); showNotification(); });
            player.setOnCompletionListener(mp -> { updateSession(false); stopForeground(false); });
            player.setOnErrorListener((mp, what, extra) -> { stopSelf(); return true; });
            startForeground(NOTIFICATION_ID, buildNotification(false));
            player.prepareAsync();
        } catch (Exception e) { stopSelf(); }
    }

    private void startCurrent() {
        if (player == null) { if (currentUri != null) prepareAndPlay(); return; }
        try { if (!player.isPlaying()) player.start(); updateSession(true); showNotification(); } catch (Exception ignored) { }
    }
    private void pauseCurrent() {
        if (player != null) { try { if (player.isPlaying()) player.pause(); } catch (Exception ignored) { } }
        updateSession(false); showNotification();
    }
    private void updateSession(boolean playing) {
        if (session == null) return;
        long actions = PlaybackStateCompat.ACTION_PLAY | PlaybackStateCompat.ACTION_PAUSE
                | PlaybackStateCompat.ACTION_PLAY_PAUSE | PlaybackStateCompat.ACTION_STOP;
        session.setMetadata(new MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, title)
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, artist)
                .build());
        int position = 0;
        try { if (player != null) position = player.getCurrentPosition(); } catch (IllegalStateException ignored) { }
        session.setPlaybackState(new PlaybackStateCompat.Builder()
                .setActions(actions)
                .setState(playing ? PlaybackStateCompat.STATE_PLAYING : PlaybackStateCompat.STATE_PAUSED,
                        position, playing ? 1f : 0f)
                .build());
    }
    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "Nabd Player playback", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("إشعار التحكم في تشغيل الموسيقى");
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }
    private PendingIntent actionIntent(String action, int request) {
        Intent i = new Intent(this, MusicPlaybackService.class).setAction(action);
        return PendingIntent.getService(this, request, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
    private Notification buildNotification(boolean playing) {
        Intent open = new Intent(this, MusicLibraryActivity.class);
        PendingIntent content = PendingIntent.getActivity(this, 10, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder b = new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_media_play).setContentTitle(title).setContentText(artist)
                .setContentIntent(content).setOngoing(playing).setOnlyAlertOnce(true)
                .addAction(android.R.drawable.ic_media_pause, "إيقاف مؤقت", actionIntent(ACTION_PAUSE, 11))
                .addAction(android.R.drawable.ic_media_play, "تشغيل", actionIntent(ACTION_TOGGLE, 12))
                .setStyle(new MediaStyle().setMediaSession(session.getSessionToken()).setShowActionsInCompactView(0, 1));
        return b.build();
    }
    private void showNotification() {
        boolean playing = player != null && player.isPlaying();
        getSystemService(NotificationManager.class).notify(NOTIFICATION_ID, buildNotification(playing));
    }
    private void releasePlayer() { if (player != null) { try { player.reset(); player.release(); } catch (Exception ignored) { } player = null; } }
    @Override public void onDestroy() {
        releasePlayer();
        if (session != null) { session.setActive(false); session.release(); }
        stopForeground(true);
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
