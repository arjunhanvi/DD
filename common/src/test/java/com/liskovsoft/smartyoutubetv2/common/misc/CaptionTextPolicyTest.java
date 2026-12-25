package com.liskovsoft.smartyoutubetv2.common.misc;

import com.google.android.exoplayer2.text.CaptionLines;
import com.google.android.exoplayer2.text.webvtt.WebvttMarkup;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;

/** Every character of a caption reaches the screen, in every language. */
public class CaptionTextPolicyTest {
    /** Pairs where the second line contains the first: the old code deleted it from there. */
    private static final String[][] LINES = {
            {"no", "nothing is known"},
            {"நான்", "நான் நாளை வருவேன்"},
            {"నేను", "నేను రేపు వస్తాను"},
            {"मैं", "मैं कल आऊँगा"},
            {"ഞാൻ", "ഞാൻ നാളെ വരും"},
            {"ನಾನು", "ನಾನು ನಾಳೆ ಬರುತ್ತೇನೆ"},
    };

    private static String show(String... cues) {
        return CaptionLines.join(Arrays.asList(cues));
    }

    @Test
    public void wordsOfTheLastCaptionAreNotDeletedFromTheNext() {
        for (String[] pair : LINES) {
            assertEquals(pair[0], show(pair[0]));
            assertEquals(pair[1], show(pair[1]));
            assertEquals(pair[0] + "\n" + pair[1], show(pair[0], pair[1]));
        }
    }

    @Test
    public void rollUpKeepsBothLinesAndRepeatsNone() {
        for (String[] pair : LINES) {
            String first = pair[0], second = pair[1];
            assertEquals(first, show("\n" + first));
            assertEquals(first, show(first + "\n"));
            assertEquals(first + "\n" + second, show(first + "\n" + second));
            assertEquals(first + "\n" + second, show(first + "\n", first + "\n" + second));
            assertEquals(first + "\n" + second + "\n!", show(first + "\n" + second, second + "\n!"));
        }
    }

    @Test
    public void aCaptionThatRepeatsItselfIsKept() {
        assertEquals("No!\nNo!", show("No!\nNo!"));
        assertEquals("", CaptionLines.join(Collections.<String>emptyList()));
        assertEquals("", show(" ", "\n", null));
    }

    @Test
    public void plainTextInEveryLanguageIsUnchanged() {
        for (String[] pair : LINES) {
            assertEquals(pair[0] + "\n" + pair[1], WebvttMarkup.normalize(pair[0] + "\n" + pair[1]));
        }
        String joiners = "ക്\u200Dഷ ಕ್\u200Cಷ";
        assertEquals(joiners, WebvttMarkup.normalize(joiners));
    }

    @Test
    public void signsThatLookLikeMarkupAreText() {
        assertEquals("Q&amp;A with R&amp;B", WebvttMarkup.normalize("Q&amp;A with R&B"));
        assertEquals("Tom &amp; Jerry", WebvttMarkup.normalize("Tom & Jerry"));
        assertEquals("I &lt;3 you, 5 &gt; 4", WebvttMarkup.normalize("I &lt;3 you, 5 > 4"));
        assertEquals("AT&amp;T; ok", WebvttMarkup.normalize("AT&T; ok"));
    }

    @Test
    public void entitiesAreDecodedAlsoWhenEncodedTwice() {
        assertEquals("don't \"go\"", WebvttMarkup.normalize("don&#39;t &quot;go&quot;"));
        assertEquals("don't", WebvttMarkup.normalize("don&amp;#39;t"));
        assertEquals("அ", WebvttMarkup.normalize("&#2949;"));
        assertEquals("ஆ", WebvttMarkup.normalize("&#x0B86;"));
        assertEquals("[ music ]", WebvttMarkup.normalize("[&nbsp;music&nbsp;]"));
    }

    @Test
    public void formattingIsMarkupNotText() {
        assertEquals("<i>hello</i>", WebvttMarkup.normalize("<i>hello</i>"));
        assertEquals("hello", WebvttMarkup.normalize("&lt;font color=\"#fff\"&gt;hello&lt;/font&gt;"));
        assertEquals("one<00:00:01.200><c> two</c>", WebvttMarkup.normalize("one<00:00:01.200><c> two</c>"));
        assertEquals("one\ntwo", WebvttMarkup.normalize("one&lt;br&gt;two"));
    }

    @Test
    public void translationIsMadeFromTheCreatorsCaptionsWhenThereAreAny() {
        String speech = "https://www.youtube.com/api/timedtext?v=1&caps=asr&kind=asr&lang=ta&fmt=vtt";
        String written = "https://www.youtube.com/api/timedtext?v=1&caps=asr&lang=ta-IN&name=x&fmt=vtt";
        String other = "https://www.youtube.com/api/timedtext?v=1&lang=en&fmt=vtt";
        String translated = speech + "&tlang=hi";
        assertEquals(written + "&tlang=hi", CaptionSources.bestSource(translated, Arrays.asList(other, written, speech, translated)));
        assertEquals(translated, CaptionSources.bestSource(translated, Arrays.asList(other, speech, translated)));
        assertEquals(speech, CaptionSources.bestSource(speech, Arrays.asList(written, speech)));
        assertEquals(written, CaptionSources.bestSource(written, Arrays.asList(written, speech)));
    }
}
