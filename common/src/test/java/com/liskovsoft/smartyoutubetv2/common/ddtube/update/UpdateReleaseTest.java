package com.liskovsoft.smartyoutubetv2.common.ddtube.update;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class UpdateReleaseTest {
    private static final String SHA = "1fa1af4293ebeb95f6e1dbe7558ff77bbfc5acb0ad2c2749b4b0b4eff8a070ca";

    @Test
    public void picksTheUniversalApkNotAPreviousCopy() {
        UpdateRelease release = new UpdateRelease("v2.4.2", "DDTube 2.4.2", "", null, false, false, Arrays.asList(
                new UpdateRelease.Asset("previous-715f2f3-DDTube-universal.apk", 1, "https://x/prev", null),
                new UpdateRelease.Asset("DDTube-arm64-v8a.apk", 2, "https://x/arm", null),
                new UpdateRelease.Asset("DDTube-universal.apk", 3, "https://x/universal", "sha256:" + SHA)));
        UpdateRelease.Asset apk = release.universalApk();
        assertEquals("https://x/universal", apk.downloadUrl);
        assertEquals(SHA, apk.sha256);
        assertEquals("2.4.2", release.versionName);
    }

    @Test
    public void noUniversalApk() {
        UpdateRelease release = new UpdateRelease("v2.4.2", null, null, null, false, false,
                Collections.singletonList(new UpdateRelease.Asset("DDTube-x86.apk", 1, "https://x/x86", null)));
        assertNull(release.universalApk());
    }

    @Test
    public void parsesGitHubDigest() {
        assertEquals(SHA, UpdateRelease.parseSha256("sha256:" + SHA.toUpperCase()));
        assertNull(UpdateRelease.parseSha256(null));
        assertNull(UpdateRelease.parseSha256("md5:abc"));
        assertNull(UpdateRelease.parseSha256("sha256:xyz"));
    }

    @Test
    public void notesBecomePlainText() {
        String md = "> **Updated** with `code` and a [link](https://example.com)\r\n## Heading\n- item one\n\n\n\nend";
        assertEquals("Updated with code and a link\nHeading\n• item one\n\nend", UpdateRelease.plainNotes(md));
        assertEquals("", UpdateRelease.plainNotes(null));
    }
}
