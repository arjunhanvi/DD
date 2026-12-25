package com.liskovsoft.smartyoutubetv2.common.misc;

import com.liskovsoft.mediaserviceinterfaces.data.MediaSubtitle;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class CaptionSourcesTest {
    private static final String BASE = "https://www.youtube.com/api/timedtext?v=1";
    private static final String SPEECH = BASE + "&kind=asr&lang=en&fmt=vtt";
    private static final String WRITTEN = BASE + "&lang=en&fmt=vtt";

    @Test
    public void translationsAreMadeFromWrittenCaptionsAndNoLanguageIsMissing() {
        List<MediaSubtitle> tracks = CaptionSources.prepare(Arrays.asList(
                track("English", WRITTEN), track("English (auto-generated)*", SPEECH),
                track("English*", SPEECH), track("Hindi*", SPEECH + "&tlang=hi"),
                track("Chinese (Traditional)*", SPEECH + "&tlang=zh-Hant")));
        List<String> urls = new ArrayList<>();
        Set<String> names = new HashSet<>();
        for (MediaSubtitle track : tracks) {
            urls.add(track.getBaseUrl());
            names.add(track.getName());
        }
        assertEquals(Arrays.asList(WRITTEN, SPEECH, WRITTEN + "&tlang=hi", WRITTEN + "&tlang=zh-Hant",
                WRITTEN + "&tlang=ta", WRITTEN + "&tlang=te", WRITTEN + "&tlang=ml", WRITTEN + "&tlang=kn"), urls);
        assertTrue(names.contains("Chinese \u2013 Traditional*"));
        assertEquals(8, names.size());
    }

    @Test
    public void nothingIsAddedWhereYouTubeTranslatesNothing() {
        assertEquals(1, CaptionSources.prepare(Collections.singletonList(track("English", WRITTEN))).size());
        assertEquals(0, CaptionSources.prepare(new ArrayList<>()).size());
        assertNull(CaptionSources.prepare(null));
    }

    private static MediaSubtitle track(String name, String url) {
        return new MediaSubtitle() {
            @Override
            public String getBaseUrl() {
                return url;
            }

            @Override
            public boolean isTranslatable() {
                return true;
            }

            @Override
            public String getLanguageCode() {
                return null;
            }

            @Override
            public String getVssId() {
                return null;
            }

            @Override
            public String getName() {
                return name;
            }

            @Override
            public String getMimeType() {
                return "text/vtt";
            }

            @Override
            public String getCodecs() {
                return "wvtt";
            }

            @Override
            public String getType() {
                return null;
            }
        };
    }
}
