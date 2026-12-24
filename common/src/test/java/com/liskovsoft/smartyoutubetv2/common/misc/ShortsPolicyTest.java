package com.liskovsoft.smartyoutubetv2.common.misc;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ShortsPolicyTest {
    @Test
    public void portraitUpToThreeMinutesIsAShortFromAnyEntryPoint() {
        assertTrue(ShortsPolicy.isShort(false, 1080, 1920, 45_000, false));
        assertTrue(ShortsPolicy.isShort(false, 1080, 1920, 180_000, false));
        assertFalse(ShortsPolicy.isShort(false, 1080, 1920, 600_000, false));
    }

    @Test
    public void aWideVideoIsNeverAShortEvenIfAListSaysSo() {
        assertFalse(ShortsPolicy.isShort(true, 1920, 1080, 30_000, false));
        assertFalse(ShortsPolicy.isShort(true, 640, 480, 30_000, false));
    }

    @Test
    public void squareNeedsTheFlag() {
        assertTrue(ShortsPolicy.isShort(true, 1080, 1080, 30_000, false));
        assertFalse(ShortsPolicy.isShort(false, 1080, 1080, 30_000, false));
    }

    @Test
    public void unknownSizeKeepsTheHintAndUnknownLengthNeedsIt() {
        assertTrue(ShortsPolicy.isShort(true, 0, 0, 0, false));
        assertFalse(ShortsPolicy.isShort(false, 0, 0, 0, false));
        assertFalse(ShortsPolicy.isShort(false, 1080, 1920, 0, false));
    }

    @Test
    public void liveIsNeverAShort() {
        assertFalse(ShortsPolicy.isShort(true, 1080, 1920, 30_000, true));
    }
}
