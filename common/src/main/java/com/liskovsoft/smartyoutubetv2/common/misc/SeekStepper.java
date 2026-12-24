package com.liskovsoft.smartyoutubetv2.common.misc;

/**
 * DDTube: the size of each LEFT/RIGHT seek step on the timeline.
 *
 * <ul>
 *     <li>A press moves one base step (5 s by default), however many are made.</li>
 *     <li>Holding the key scrubs at a rate, in seconds of video per second held. It
 *         starts at {@link #MIN_RATE} and eases up over {@link #RAMP_MS} to a top rate
 *         that depends on the video's length, so a clip and a film both stay
 *         controllable. Steps come from the time between key repeats, so a remote that
 *         repeats twice as fast does not seek twice as fast.</li>
 * </ul>
 * The previous rule multiplied the step per repeat and reached 60 s per repeat, about
 * twenty minutes of video per second held. Plain Java; unit-tested.
 */
public final class SeekStepper {
    public static final long DEFAULT_BASE_MS = 5_000;
    /** A longer pause between repeats (the first one, or a stutter) counts as this much. */
    static final long MAX_GAP_MS = 150;
    /** Seconds of video per second held, when the hold begins. */
    public static final double MIN_RATE = 10;
    /** The top rate never leaves this range. */
    static final double LOWEST_TOP_RATE = 20;
    static final double HIGHEST_TOP_RATE = 240;
    /** At the top rate, crossing the whole video takes about this long. */
    static final double SECONDS_TO_CROSS = 20;
    static final long RAMP_MS = 3_000;

    private long mLastStepMs = -1;
    private long mHeldMs;

    /**
     * The step for a key event at {@code nowMs} in a video of {@code durationMs}.
     *
     * @param held Android reports the key as repeating (it is being held)
     */
    public long nextStep(long baseMs, long nowMs, long durationMs, boolean held) {
        long gap = mLastStepMs >= 0 ? Math.max(0, Math.min(MAX_GAP_MS, nowMs - mLastStepMs)) : 0;
        mLastStepMs = nowMs;
        if (!held) {
            mHeldMs = 0;
            return baseMs > 0 ? baseMs : DEFAULT_BASE_MS;
        }
        mHeldMs += gap;
        double progress = Math.min(1d, mHeldMs / (double) RAMP_MS);
        double rate = MIN_RATE + (topRate(durationMs) - MIN_RATE) * progress * progress; // eases in
        return Math.round(gap * rate);
    }

    /** Fastest scrubbing for a video of this length, in seconds of video per second. */
    static double topRate(long durationMs) {
        double rate = durationMs > 0 ? durationMs / 1000d / SECONDS_TO_CROSS : LOWEST_TOP_RATE;
        return Math.max(LOWEST_TOP_RATE, Math.min(HIGHEST_TOP_RATE, rate));
    }

    /** Call when a seek ends (committed or cancelled). */
    public void reset() {
        mLastStepMs = -1;
        mHeldMs = 0;
    }

    /**
     * The step size setting: the old default was 10 s; DDTube's is 5 s. A stored 10 s
     * is the untouched old default and reads as 5 s; any other choice is kept.
     */
    public static long baseFromSetting(int settingMs) {
        if (settingMs <= 0 || settingMs == 10_000) {
            return DEFAULT_BASE_MS;
        }
        return settingMs;
    }

    /** Clamps {@code position + delta} to {@code [0, duration]}. */
    public static long clamp(long position, long delta, long duration) {
        long next = position + delta;
        if (next < 0) {
            return 0;
        }
        return duration > 0 && next > duration ? duration : next;
    }

    /** The seek readout, for example "0:33 → 0:58 (+0:25)". */
    public static String label(long fromMs, long toMs) {
        long delta = Math.round((toMs - fromMs) / 1000d);
        return time(fromMs / 1000) + " \u2192 " + time(toMs / 1000)
                + " (" + (delta < 0 ? "\u2212" : "+") + time(Math.abs(delta)) + ")";
    }

    private static String time(long seconds) {
        long h = seconds / 3600;
        long m = seconds / 60 % 60;
        long s = seconds % 60;
        return h > 0 ? String.format(java.util.Locale.US, "%d:%02d:%02d", h, m, s)
                : String.format(java.util.Locale.US, "%d:%02d", m, s);
    }
}
