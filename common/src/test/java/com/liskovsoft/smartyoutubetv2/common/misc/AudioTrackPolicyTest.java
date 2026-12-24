package com.liskovsoft.smartyoutubetv2.common.misc;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AudioTrackPolicyTest {
    @Test
    public void newInstallPlaysOriginalWhateverTheDeviceLanguage() {
        assertEquals("", AudioTrackPolicy.resolve(null, "en", false));
        assertFalse(AudioTrackPolicy.isLanguageChosen(AudioTrackPolicy.resolve(null, "en", true)));
    }

    @Test
    public void oldDeviceLanguageDefaultMovesToOriginalOnce() {
        assertEquals("", AudioTrackPolicy.resolve("en", "en", false));
        // Chosen after the move: kept, even if it equals the device language.
        assertEquals("en", AudioTrackPolicy.resolve("en", "en", true));
    }

    @Test
    public void aDifferentLanguageWasAChoiceAndIsKept() {
        assertEquals("ta", AudioTrackPolicy.resolve("ta", "en", false));
        assertTrue(AudioTrackPolicy.isLanguageChosen("ta"));
    }
}
