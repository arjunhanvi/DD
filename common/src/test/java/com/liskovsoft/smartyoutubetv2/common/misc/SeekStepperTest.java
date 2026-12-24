package com.liskovsoft.smartyoutubetv2.common.misc;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SeekStepperTest {
    private static final long FIVE_MINUTES = 5 * 60_000;
    private static final long TWO_HOURS = 120 * 60_000;

    /** Position moved by holding the key for {@code heldMs}, with a repeat every {@code gapMs}. */
    private static long hold(long heldMs, long gapMs, long durationMs) {
        SeekStepper stepper = new SeekStepper();
        stepper.nextStep(5_000, 0, durationMs, false);
        long moved = 0;
        for (long t = gapMs; t <= heldMs; t += gapMs) {
            moved += stepper.nextStep(5_000, t, durationMs, true);
        }
        return moved;
    }

    @Test
    public void separatePressesAlwaysMoveOneBaseStep() {
        SeekStepper stepper = new SeekStepper();
        for (int i = 0; i < 20; i++) {
            assertEquals(5_000, stepper.nextStep(5_000, 1_000 + i * 90L, TWO_HOURS, false)); // however quick
        }
    }

    @Test
    public void holdingStartsGentlyAndStaysControlled() {
        // First half second of a hold: a few seconds of video, not minutes.
        assertTrue(hold(500, 50, TWO_HOURS) < 15_000);
        // Crossing a video by holding takes many seconds, short or long.
        assertTrue(hold(8_000, 50, FIVE_MINUTES) < FIVE_MINUTES);
        assertTrue(hold(20_000, 50, TWO_HOURS) < TWO_HOURS);
        // ... but a long video is still crossable.
        assertTrue(hold(45_000, 50, TWO_HOURS) > TWO_HOURS);
    }

    @Test
    public void speedDoesNotDependOnHowFastTheRemoteRepeats() {
        long slow = hold(4_000, 100, TWO_HOURS);
        long fast = hold(4_000, 25, TWO_HOURS);
        assertTrue(Math.abs(slow - fast) < slow * 0.05);
    }

    @Test
    public void topRateIsBounded() {
        assertEquals(20, SeekStepper.topRate(0), 0);
        assertEquals(20, SeekStepper.topRate(60_000), 0);
        assertEquals(240, SeekStepper.topRate(10 * TWO_HOURS), 0);
    }

    @Test
    public void aSlowRemoteStillScrubsInsteadOfJumping() {
        long moved = hold(4_000, 250, TWO_HOURS); // four repeats a second
        assertTrue(moved > 0 && moved < hold(4_000, 50, TWO_HOURS));
    }

    @Test
    public void releasingTheKeyReturnsToSingleSteps() {
        SeekStepper stepper = new SeekStepper();
        long t = 0;
        for (; t < 4_000; t += 50) {
            stepper.nextStep(5_000, t, TWO_HOURS, true);
        }
        assertEquals(5_000, stepper.nextStep(5_000, t + 60, TWO_HOURS, false));
        // The next hold starts gently again.
        assertTrue(stepper.nextStep(5_000, t + 110, TWO_HOURS, true) < 1_000);
    }

    @Test
    public void labelShowsCurrentTargetAndDifference() {
        assertEquals("0:33 \u2192 0:58 (+0:25)", SeekStepper.label(33_000, 58_000));
        assertEquals("1:02:05 \u2192 1:01:55 (\u22120:10)", SeekStepper.label(3_725_000, 3_715_000));
    }

    @Test
    public void oldTenSecondDefaultReadsAsFive() {
        assertEquals(5_000, SeekStepper.baseFromSetting(10_000));
        assertEquals(5_000, SeekStepper.baseFromSetting(0));
        assertEquals(15_000, SeekStepper.baseFromSetting(15_000));
    }

    @Test
    public void clampsToTimeline() {
        assertEquals(0, SeekStepper.clamp(2_000, -5_000, 60_000));
        assertEquals(60_000, SeekStepper.clamp(58_000, 5_000, 60_000));
        assertEquals(30_000, SeekStepper.clamp(25_000, 5_000, 60_000));
    }
}
