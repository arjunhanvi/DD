package com.liskovsoft.smartyoutubetv2.common.misc;

import android.os.Handler;
import android.os.Looper;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;

/**
 * DDTube: starts the stream lookup for a video before it is opened.
 *
 * <p>Opening a video spends most of its wait on one request: the stream URLs
 * ("format info"). The service keeps the last answer cached by video id, so asking
 * for it while a card rests under the focus makes the click start from the cache.
 * The lookup fires only after the focus has rested for {@link #DWELL_MS}, so moving
 * across a row does not send a request per card, and each video is asked once.
 */
public final class StartPrefetcher {
    static final long DWELL_MS = 700;
    private static Handler sHandler;
    private static Runnable sPending;
    private static String sLastVideoId;

    private StartPrefetcher() {
    }

    /** A card got focus. Live streams, channels and playlists are skipped. */
    public static void onFocused(Video video) {
        if (sHandler == null) {
            sHandler = new Handler(Looper.getMainLooper());
        }
        if (sPending != null) {
            sHandler.removeCallbacks(sPending);
            sPending = null;
        }
        if (!shouldPrefetch(video == null ? null : video.videoId, video != null && video.isLive, sLastVideoId)) {
            return;
        }
        final Video target = video;
        sPending = () -> {
            sPending = null;
            sLastVideoId = target.videoId;
            MediaServiceManager.instance().loadFormatInfo(target, formatInfo -> {});
        };
        sHandler.postDelayed(sPending, DWELL_MS);
    }

    /** Pure decision, unit-tested. */
    static boolean shouldPrefetch(String videoId, boolean isLive, String lastVideoId) {
        return videoId != null && !videoId.isEmpty() && !isLive && !videoId.equals(lastVideoId);
    }
}
