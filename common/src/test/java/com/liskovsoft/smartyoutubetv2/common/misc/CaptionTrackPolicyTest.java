package com.liskovsoft.smartyoutubetv2.common.misc;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CaptionTrackPolicyTest {
    private static final String[] LANGUAGES = {"English", "Tamil", "Telugu", "Hindi", "Malayalam", "Kannada"};

    private static String best(String wanted, String... names) {
        int index = CaptionTrackPolicy.findBest(Arrays.asList(names), wanted);
        return index == -1 ? null : names[index];
    }

    @Test
    public void captionsWrittenByPeopleBeatAutomaticOnesInEveryLanguage() {
        for (String language : LANGUAGES) {
            String[] names = {language + "*", language + " (auto-generated)*", "French", language};
            assertEquals(language, best(language, names));
            assertEquals(language, best(language + "*", names));
            assertEquals(language, best(language + " (auto-generated)*", names));
        }
    }

    @Test
    public void transcriptBeatsTranslation() {
        for (String language : LANGUAGES) {
            assertEquals(language + " (auto-generated)*",
                    best(language, "French", language + "*", language + " (auto-generated)*"));
            assertEquals(language + "*", best(language, "French", language + "*", "French (auto-generated)*"));
        }
    }

    @Test
    public void malayalamIsNotMalay() {
        assertEquals("Malayalam*", best("Malayalam", "Malay", "Malay*", "Malayalam*"));
        assertEquals("Malay*", best("Malay", "Malayalam", "Malayalam*", "Malay*"));
        assertEquals(null, best("Malayalam", "Malay", "Malay*"));
        assertFalse(CaptionTrackPolicy.isSameLanguage("Malayalam", "Malay"));
    }

    @Test
    public void theWantedVariantComesFirstAndAnotherOneIsBetterThanAMachine() {
        String[] names = {"English*", "English (United States)", "English", "English (United Kingdom)"};
        assertEquals("English (United Kingdom)", best("English (United Kingdom)", names));
        assertEquals("English", best("English", names));
        assertEquals("English", best("English (auto-generated)*", names));
        assertEquals("English (United States)", best("English", "English*", "English (United States)"));
    }

    @Test
    public void aLabelledTrackIsUsedOnlyIfItIsTheChoiceOrTheOnlyOne() {
        assertEquals("Tamil", best("Tamil", "Tamil - Songs only", "Tamil"));
        assertEquals("Tamil - Songs only", best("Tamil - Songs only", "Tamil - Songs only", "Tamil"));
        assertEquals("Tamil - Songs only", best("Tamil", "Tamil*", "Tamil - Songs only"));
    }

    @Test
    public void noLanguageMeansNoCaptions() {
        assertEquals(null, best("Kannada", "Tamil", "Tamil (auto-generated)*"));
        assertEquals(-1, CaptionTrackPolicy.findBest(Collections.singletonList(null), "Tamil"));
        assertTrue(CaptionTrackPolicy.isSameLanguage(null, null));
        assertFalse(CaptionTrackPolicy.isSameLanguage(null, "Tamil"));
    }

    @Test
    public void menuListsTheTranscriptThenTheUsersLanguages() {
        List<String> languages = Arrays.asList("english", "tamil");
        assertEquals(0, CaptionTrackPolicy.menuRank(null, languages));
        assertEquals(1, CaptionTrackPolicy.menuRank("Telugu (auto-generated)*", languages));
        assertEquals(3, CaptionTrackPolicy.menuRank("Tamil*", languages));
        assertEquals(Integer.MAX_VALUE, CaptionTrackPolicy.menuRank("French*", languages));
    }
}
