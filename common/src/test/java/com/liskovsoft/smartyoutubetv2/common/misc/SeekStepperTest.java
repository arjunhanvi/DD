package com.liskovsoft.smartyoutubetv2.common.misc;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class SeekStepperTest {
    @Test
    public void separatePressesAlwaysMoveOneBaseStep() {
        SeekStepper stepper = new SeekStepper();
        long t = 1_000;
        for (int i = 0; i < 20; i++) {
            assertEquals(5_000, stepper.nextStep(5_000, t));
            t += 400; // a person pressing quickly
        }
    }

    @Test
    public void holdingAcceleratesGraduallyAndIsCapped() {
        SeekStepper stepper = new SeekStepper();
        long t = 0;
        assertEquals(5_000, stepper.nextStep(5_000, t));
        long last = 0;
        for (int i = 1; i <= 200; i++) {
            t += 50; // key repeat
            long step = stepper.nextStep(5_000, t);
            if (i < SeekStepper.REPEATS_PER_LEVEL) {
                assertEquals(5_000, step);
            }
            if (i == SeekStepper.REPEATS_PER_LEVEL) {
                assertEquals(10_000, step);
            }
            last = step;
        }
        assertEquals(5_000L * SeekStepper.MAX_MULTIPLIER, last);
    }

    @Test
    public void releasingTheKeyResetsAcceleration() {
        SeekStepper stepper = new SeekStepper();
        long t = 0;
        for (int i = 0; i < 40; i++) {
            stepper.nextStep(5_000, t);
            t += 50;
        }
        assertEquals(5_000, stepper.nextStep(5_000, t + 500));
    }

    @Test
    public void resetStartsOver() {
        SeekStepper stepper = new SeekStepper();
        for (int i = 0; i < 40; i++) {
            stepper.nextStep(5_000, i * 50L);
        }
        stepper.reset();
        assertEquals(5_000, stepper.nextStep(5_000, 40 * 50L + 10));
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
