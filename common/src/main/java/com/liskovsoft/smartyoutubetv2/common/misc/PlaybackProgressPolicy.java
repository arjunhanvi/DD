package com.liskovsoft.smartyoutubetv2.common.misc;

/** Decides when the player's position may replace the stored resume point of a video. */
public final class PlaybackProgressPolicy {
    private PlaybackProgressPolicy() {
    }

    /**
     * @param loaded      the video was ready at least once since its source was set
     * @param durationMs  as the player reports it; zero or less when unknown
     * @param hasResume   a resume point is already stored for this video
     */
    public static boolean canSave(boolean loaded, long durationMs, boolean hasResume) {
        return durationMs > 0 && (loaded || !hasResume);
    }
}
