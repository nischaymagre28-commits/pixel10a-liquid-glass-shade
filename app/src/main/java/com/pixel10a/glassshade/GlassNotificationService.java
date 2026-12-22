package com.pixel10a.glassshade;

import android.app.Notification;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Reads live Android notifications and active MediaSession playback info for Glass Shade.
 */
public class GlassNotificationService extends NotificationListenerService {
    public static class NotifItem {
        public final String key;
        public final String pkg;
        public final String appName;
        public final String title;
        public final String text;
        public final long postTime;
        public final boolean clearable;
        public final Drawable appIcon;
        public final StatusBarNotification raw;

        NotifItem(StatusBarNotification sbn, String appName, Drawable appIcon, String title, String text) {
            this.raw = sbn;
            this.key = sbn.getKey();
            this.pkg = sbn.getPackageName();
            this.appName = appName;
            this.title = title;
            this.text = text;
            this.postTime = sbn.getPostTime();
            this.clearable = sbn.isClearable();
            this.appIcon = appIcon;
        }
    }

    public static class MediaInfo {
        public final String title;
        public final String artist;
        public final Bitmap art;
        public final boolean playing;
        public final MediaController controller;

        MediaInfo(String title, String artist, Bitmap art, boolean playing, MediaController controller) {
            this.title = title;
            this.artist = artist;
            this.art = art;
            this.playing = playing;
            this.controller = controller;
        }
    }

    public interface UpdateListener {
        void onShadeDataUpdated();
    }

    private static volatile GlassNotificationService instance;
    private static WeakReference<UpdateListener> listenerRef;

    public static boolean isConnected() {
        return instance != null;
    }

    public static GlassNotificationService getInstance() {
        return instance;
    }

    public static void setListener(UpdateListener l) {
        listenerRef = l == null ? null : new WeakReference<>(l);
    }

    private static void notifyUi() {
        UpdateListener l = listenerRef == null ? null : listenerRef.get();
        if (l != null) {
            l.onShadeDataUpdated();
        }
    }

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        instance = this;
        notifyUi();
    }

    @Override
    public void onListenerDisconnected() {
        super.onListenerDisconnected();
        if (instance == this) instance = null;
        notifyUi();
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        notifyUi();
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        notifyUi();
    }

    public List<NotifItem> getNotificationsList(Context ctx) {
        List<NotifItem> list = new ArrayList<>();
        StatusBarNotification[] active;
        try {
            active = getActiveNotifications();
        } catch (Throwable t) {
            return list;
        }
        if (active == null) return list;

        Arrays.sort(active, Comparator.comparingLong(StatusBarNotification::getPostTime).reversed());
        PackageManager pm = ctx.getPackageManager();

        for (StatusBarNotification sbn : active) {
            if (sbn == null || sbn.getNotification() == null) continue;
            // Skip group summary duplicates
            if ((sbn.getNotification().flags & Notification.FLAG_GROUP_SUMMARY) != 0) continue;
            // Skip our own ongoing notifications if any
            if (ctx.getPackageName().equals(sbn.getPackageName()) && sbn.isOngoing()) continue;

            Bundle extras = sbn.getNotification().extras;
            String title = safeStr(extras.getCharSequence(Notification.EXTRA_TITLE));
            String text = safeStr(extras.getCharSequence(Notification.EXTRA_BIG_TEXT));
            if (TextUtils.isEmpty(text)) {
                text = safeStr(extras.getCharSequence(Notification.EXTRA_TEXT));
            }
            if (TextUtils.isEmpty(title) && TextUtils.isEmpty(text)) continue;

            String appName = sbn.getPackageName();
            Drawable iconDrawable = null;
            try {
                ApplicationInfo ai = pm.getApplicationInfo(sbn.getPackageName(), 0);
                appName = pm.getApplicationLabel(ai).toString();
                iconDrawable = pm.getApplicationIcon(ai);
            } catch (Throwable ignored) {
                try {
                    Icon small = sbn.getNotification().getSmallIcon();
                    if (small != null) iconDrawable = small.loadDrawable(ctx);
                } catch (Throwable ignored2) {}
            }
            list.add(new NotifItem(sbn, appName, iconDrawable, title, text));
            if (list.size() >= 18) break;
        }
        return list;
    }

    public MediaInfo getActiveMedia(Context ctx) {
        try {
            MediaSessionManager msm = (MediaSessionManager) ctx.getSystemService(Context.MEDIA_SESSION_SERVICE);
            if (msm == null) return null;
            ComponentName cn = new ComponentName(ctx, GlassNotificationService.class);
            List<MediaController> controllers = msm.getActiveSessions(cn);
            if (controllers == null || controllers.isEmpty()) return null;

            MediaController chosen = controllers.get(0);
            for (MediaController mc : controllers) {
                PlaybackState ps = mc.getPlaybackState();
                if (ps != null && ps.getState() == PlaybackState.STATE_PLAYING) {
                    chosen = mc;
                    break;
                }
            }
            MediaMetadata md = chosen.getMetadata();
            if (md == null) return null;
            String title = md.getString(MediaMetadata.METADATA_KEY_TITLE);
            if (TextUtils.isEmpty(title)) return null;
            String artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST);
            if (TextUtils.isEmpty(artist)) artist = md.getString(MediaMetadata.METADATA_KEY_ALBUM);
            Bitmap art = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
            if (art == null) art = md.getBitmap(MediaMetadata.METADATA_KEY_ART);
            PlaybackState ps = chosen.getPlaybackState();
            boolean playing = ps != null && ps.getState() == PlaybackState.STATE_PLAYING;
            return new MediaInfo(title, artist == null ? "" : artist, art, playing, chosen);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public void dismissNotification(String key) {
        try {
            cancelNotification(key);
        } catch (Throwable ignored) {}
    }

    public void dismissAll() {
        try {
            cancelAllNotifications();
        } catch (Throwable ignored) {}
    }

    private static String safeStr(CharSequence cs) {
        return cs == null ? "" : cs.toString().trim();
    }
}
