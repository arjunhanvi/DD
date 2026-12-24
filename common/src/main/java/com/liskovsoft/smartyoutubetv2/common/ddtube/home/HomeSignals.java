package com.liskovsoft.smartyoutubetv2.common.ddtube.home;

import android.content.Context;
import android.content.SharedPreferences;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.service.VideoStateService;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * DDTube Home: what the viewer told Home on this TV - hidden videos and channels, and
 * where a reset happened. Stored on the device only; nothing is sent anywhere.
 */
public final class HomeSignals {
    private static final String HIDDEN_VIDEOS = "hidden_videos";
    private static final String HIDDEN_CHANNELS = "hidden_channels";
    private static final String FORGOTTEN = "forgotten_plays";
    private static final String PERSONAL_SHELVES = "personal_shelves";
    private final Context mContext;
    private final SharedPreferences mPrefs;

    private HomeSignals(Context context) {
        mContext = context.getApplicationContext();
        mPrefs = mContext.getSharedPreferences("ddtube_home", Context.MODE_PRIVATE);
    }

    public static HomeSignals of(Context context) {
        return new HomeSignals(context);
    }

    public boolean isPersonalShelvesEnabled() {
        return mPrefs.getBoolean(PERSONAL_SHELVES, true);
    }

    public void setPersonalShelvesEnabled(boolean enabled) {
        mPrefs.edit().putBoolean(PERSONAL_SHELVES, enabled).apply();
    }

    public Set<String> hiddenVideos() {
        return get(HIDDEN_VIDEOS);
    }

    public Set<String> hiddenChannels() {
        return get(HIDDEN_CHANNELS);
    }

    /** Plays from before the last reset: still in History, no longer used as signals. */
    Set<String> forgottenPlays() {
        return get(FORGOTTEN);
    }

    public void hideVideo(String videoId) {
        add(HIDDEN_VIDEOS, videoId);
    }

    public void hideChannel(String channelId) {
        add(HIDDEN_CHANNELS, channelId);
    }

    /** Playing a forgotten video again makes it count again. */
    public void onPlayed(String videoId) {
        Set<String> forgotten = get(FORGOTTEN);
        if (forgotten.contains(videoId)) {
            Set<String> copy = new HashSet<>(forgotten);
            copy.remove(videoId);
            mPrefs.edit().putStringSet(FORGOTTEN, copy).apply();
        }
    }

    /**
     * Starts Home's local personalization over. Watch history and resume positions are
     * kept; they just stop shaping Home.
     */
    public void reset() {
        Set<String> played = new HashSet<>();
        for (VideoStateService.State state : VideoStateService.instance(mContext).getStates()) {
            if (state != null && state.video != null && state.video.videoId != null) {
                played.add(state.video.videoId);
            }
        }
        mPrefs.edit().remove(HIDDEN_VIDEOS).remove(HIDDEN_CHANNELS).putStringSet(FORGOTTEN, played).apply();
    }

    private Set<String> get(String key) {
        // The returned set must not be modified (SharedPreferences contract).
        return mPrefs.getStringSet(key, Collections.emptySet());
    }

    private void add(String key, String value) {
        if (value != null) {
            Set<String> copy = new HashSet<>(get(key));
            copy.add(value);
            mPrefs.edit().putStringSet(key, copy).apply();
        }
    }
}
