package com.liskovsoft.smartyoutubetv2.common.misc;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PlaybackProgressPolicyTest {
    @Test
    public void aFailedLoadNeverTouchesTheResumePoint() {
        assertFalse(PlaybackProgressPolicy.canSave(false, -1, true));
        assertFalse(PlaybackProgressPolicy.canSave(false, 558_000, true));
    }

    @Test
    public void aVideoThatNeverLoadedIsNotRecorded() {
        assertFalse(PlaybackProgressPolicy.canSave(false, -1, false));
        assertFalse(PlaybackProgressPolicy.canSave(false, 0, false));
    }

    @Test
    public void aLoadedVideoIsSaved() {
        assertTrue(PlaybackProgressPolicy.canSave(true, 558_000, true));
        assertTrue(PlaybackProgressPolicy.canSave(true, 558_000, false));
        assertTrue(PlaybackProgressPolicy.canSave(false, 558_000, false));
    }

    @Test
    public void anUnknownDurationIsNeverSavedAsWatched() {
        assertFalse(PlaybackProgressPolicy.canSave(true, -1, true));
    }
}
