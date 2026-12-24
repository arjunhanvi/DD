package com.liskovsoft.smartyoutubetv2.common.misc;

/**
 * DDTube: how many automatic recoveries one video gets before the player stops and says
 * so. Real progress refills it; without a limit a dead stream reloaded for ever.
 * Plain Java; unit-tested.
 */
public final class RetryBudget {
    public static final int MAX_ATTEMPTS = 6;
    /** Playing this far past the last failure means the recovery worked. */
    static final long PROGRESS_MS = 10_000;

    private String mVideoId;
    private long mFailedAtMs;
    private int mAttempts;

    /** True if another automatic recovery is allowed for a failure at this position. */
    public boolean tryAgain(String videoId, long positionMs) {
        boolean sameVideo = videoId != null && videoId.equals(mVideoId);
        if (!sameVideo || positionMs - mFailedAtMs >= PROGRESS_MS) {
            mAttempts = 0;
        }
        mVideoId = videoId;
        mFailedAtMs = positionMs;
        return ++mAttempts <= MAX_ATTEMPTS;
    }

    /** The user asked to try again. */
    public void reset() {
        mVideoId = null;
        mAttempts = 0;
    }
}
