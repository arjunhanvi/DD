package com.liskovsoft.smartyoutubetv2.common.misc;

import org.junit.Test;

import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.TimeZone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class MetadataFormatterTest {
    @Test
    public void handleAfterTheChannelNameIsDropped() {
        assertEquals("KhoslaRaghu", MetadataFormatter.normalize("KhoslaRaghu \u2022 @khoslaraghu2280", 0));
        assertEquals("MK \u2022 5M views", MetadataFormatter.normalize("MK \u2022 @mk \u2022 5M views", 0));
        assertEquals("@mk", MetadataFormatter.normalize("@mk", 0));
    }

    private static long day(String date) throws Exception {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return f.parse(date).getTime();
    }

    @Test
    public void compactsNumbersLikeYouTube() {
        assertEquals("999", MetadataFormatter.compactNumber(999));
        assertEquals("1K", MetadataFormatter.compactNumber(1_000));
        assertEquals("1.2K", MetadataFormatter.compactNumber(1_234));
        assertEquals("12K", MetadataFormatter.compactNumber(12_345));
        assertEquals("5M", MetadataFormatter.compactNumber(5_011_901));
        assertEquals("1.2M", MetadataFormatter.compactNumber(1_299_999));
        assertEquals("100M", MetadataFormatter.compactNumber(100_470_573));
        assertEquals("1.4B", MetadataFormatter.compactNumber(1_410_453_000L));
    }

    @Test
    public void compactsFullViewCounts() {
        assertEquals("5M views", MetadataFormatter.compactViews("5,011,901 views"));
        assertEquals("1 view", MetadataFormatter.compactViews("1 view"));
        assertEquals("7.9K watching", MetadataFormatter.compactViews("7,912 watching"));
        assertNull(MetadataFormatter.compactViews("1.2M views")); // already compact
        assertNull(MetadataFormatter.compactViews("Lofi Girl"));
    }

    @Test
    public void absoluteDatesBecomeAges() throws Exception {
        long now = day("2026-12-02");
        assertEquals("today", MetadataFormatter.relativeAge("Dec 2, 2026", now));
        assertEquals("1 day ago", MetadataFormatter.relativeAge("Dec 1, 2026", now));
        assertEquals("1 week ago", MetadataFormatter.relativeAge("Nov 25, 2026", now));
        assertEquals("1 month ago", MetadataFormatter.relativeAge("Oct 25, 2026", now));
        assertEquals("1 year ago", MetadataFormatter.relativeAge("Nov 30, 2025", now));
        assertNull(MetadataFormatter.relativeAge("3 days ago", now));
        assertNull(MetadataFormatter.relativeAge("Jan 3, 2027", now)); // future
    }

    @Test
    public void normalizesWholeLineAndKeepsOtherParts() throws Exception {
        long now = day("2026-12-02");
        assertEquals("StrawHatSkull • 5M views • 1 month ago",
                MetadataFormatter.normalize("StrawHatSkull • 5,011,901 views • Oct 25, 2026", now));
        assertEquals("Lofi Girl • 1.2M views • 3 days ago",
                MetadataFormatter.normalize("Lofi Girl • 1.2M views • 3 days ago", now));
        assertEquals("12M views \u2022 1 month ago",
                MetadataFormatter.normalize("12M views \u2022 Published on Oct 25, 2026", now));
        assertEquals("", MetadataFormatter.normalize("", now));
        assertNull(MetadataFormatter.normalize(null, now));
    }

    @Test
    public void cardLinesBecomeOneStyle() throws Exception {
        long now = day("2026-12-02");
        assertEquals("ABB Robotics \u2022 101K views \u2022 6 years ago",
                MetadataFormatter.normalize("ABB Robotics \u2022 101K \u2022 6y ago", now));
        assertEquals("Madhubanti Bagchi \u2022 319M views \u2022 1 year ago",
                MetadataFormatter.normalize("Madhubanti Bagchi   319M   1y ago", now));
        assertEquals("Arijit Singh \u2022 286M views \u2022 8 months ago",
                MetadataFormatter.normalize("Arijit Singh \u00a0 286M \u00a0 8mo ago", now));
        assertEquals("Sun Gemini \u2022 2 months ago",
                MetadataFormatter.normalize("Sun Gemini \u2022 2mo ago", now));
        assertEquals("Jitendar Mali 786 \u2022 756 views \u2022 1 hour ago",
                MetadataFormatter.normalize("Jitendar Mali 786 \u2022 756 \u2022 1 hour ago", now));
        // A channel name that looks like a count stays a name.
        assertEquals("100K \u2022 5 views", MetadataFormatter.normalize("100K \u2022 5 views", now));
    }

    @Test
    public void channelIsNotRepeatedWhereItIsShownSeparately() {
        assertEquals("8.1M views \u2022 2 weeks ago",
                MetadataFormatter.withoutChannel("Prox Editz \u2022 8.1M views \u2022 2 weeks ago", "Prox Editz"));
        assertEquals("", MetadataFormatter.withoutChannel("MK \u2022 @MK_VideoMaker", "MK"));
        assertNull(MetadataFormatter.withoutChannel(null, "MK"));
    }
}
