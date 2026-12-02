package com.liskovsoft.smartyoutubetv2.common.misc;

/**
 * DDTube: the size of each LEFT/RIGHT seek step on the timeline.
 *
 * <ul>
 *     <li>Separate presses always move one base step (5 s by default), however many
 *         are made and however quickly a person can press.</li>
 *     <li>Holding the key (Android repeats it every ~50 ms) accelerates gradually:
 *         every {@link #REPEATS_PER_LEVEL} repeats add one base step, up to
 *         {@link #MAX_MULTIPLIER} times the base.</li>
 * </ul>
 * The upstream rule multiplied the step by 1.5 for every second since the seek
 * started, so ordinary repeated presses grew to 30-60 s jumps. Plain Java; unit-tested.
 */
public final class SeekStepper {
    public static final long DEFAULT_BASE_MS = 5_000;
    /** Gaps up to this are key repeats from a held key, not separate presses. */
    public static final long HOLD_GAP_MS = 120;
    public static final int REPEATS_PER_LEVEL = 10;
    public static final int MAX_MULTIPLIER = 12;

    private long mLastStepMs = -1;
    private int mRepeats;

    /** The step for a key event at {@code nowMs}. */
    public long nextStep(long baseMs, long nowMs) {
        long base = baseMs > 0 ? baseMs : DEFAULT_BASE_MS;
        if (mLastStepMs >= 0 && nowMs - mLastStepMs <= HOLD_GAP_MS) {
            mRepeats++;
        } else {
            mRepeats = 0;
        }
        mLastStepMs = nowMs;
        int multiplier = Math.min(MAX_MULTIPLIER, 1 + mRepeats / REPEATS_PER_LEVEL);
        return base * multiplier;
    }

    /** Call when a seek ends (committed or cancelled). */
    public void reset() {
        mLastStepMs = -1;
        mRepeats = 0;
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
}
