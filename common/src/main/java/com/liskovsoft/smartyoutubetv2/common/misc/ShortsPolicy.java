package com.liskovsoft.smartyoutubetv2.common.misc;

/**
 * DDTube: is this video a Short? The one rule every entry point uses.
 *
 * <p>Lists only hint (a flag that some of them omit and others guess), so the stream
 * has the last word: a wide picture is never a Short, a portrait one of at most three
 * minutes always is. Row names play no part. Plain Java; unit-tested.
 */
public final class ShortsPolicy {
    /** YouTube's limit for Shorts, plus rounding. */
    public static final long MAX_DURATION_MS = 3 * 60 * 1000 + 1000;
    /** Pictures up to this much wider than tall still count as square. */
    private static final float SQUARE_TOLERANCE = 1.05f;

    private ShortsPolicy() {
    }

    /**
     * @param flagged the list or the service marked it as a Short
     * @param width picture size, 0 while unknown
     * @param durationMs 0 or less while unknown
     */
    public static boolean isShort(boolean flagged, int width, int height, long durationMs, boolean live) {
        if (live) {
            return false;
        }
        if (width <= 0 || height <= 0) {
            return flagged;
        }
        if (width > height * SQUARE_TOLERANCE) {
            return false;
        }
        boolean portrait = height > width * SQUARE_TOLERANCE;
        if (portrait && durationMs > 0) {
            return flagged || durationMs <= MAX_DURATION_MS;
        }
        return flagged; // square, or length unknown: only the flag can tell
    }
}
