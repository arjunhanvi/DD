package com.liskovsoft.smartyoutubetv2.common.ddtube.update;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * DDTube updater: the latest GitHub release as the updater needs it. Built from the
 * GitHub REST response (see {@link DDTubeUpdater}); nothing here is hardcoded.
 */
public final class UpdateRelease {
    /** The one asset the updater installs: the universal APK, never a "previous-..." copy. */
    public static final String UNIVERSAL_APK = "DDTube-universal.apk";

    public final String tagName;
    public final String versionName;
    public final String title;
    public final String notes;
    public final String pageUrl;
    public final boolean draft;
    public final boolean prerelease;
    public final List<Asset> assets;

    public static final class Asset {
        public final String name;
        public final long size;
        public final String downloadUrl;
        /** Lower-case hex SHA-256 from GitHub's "digest" field, or null when not provided. */
        public final String sha256;

        public Asset(String name, long size, String downloadUrl, String digest) {
            this.name = name;
            this.size = size;
            this.downloadUrl = downloadUrl;
            this.sha256 = parseSha256(digest);
        }
    }

    public UpdateRelease(String tagName, String title, String notes, String pageUrl,
                         boolean draft, boolean prerelease, List<Asset> assets) {
        this.tagName = tagName;
        this.versionName = UpdateVersions.normalize(tagName);
        this.title = title;
        this.notes = notes;
        this.pageUrl = pageUrl;
        this.draft = draft;
        this.prerelease = prerelease;
        this.assets = assets != null ? Collections.unmodifiableList(new ArrayList<>(assets)) : Collections.<Asset>emptyList();
    }

    /** The universal APK asset, or null when the release has none. */
    public Asset universalApk() {
        for (Asset asset : assets) {
            if (UNIVERSAL_APK.equalsIgnoreCase(asset.name) && asset.downloadUrl != null) {
                return asset;
            }
        }
        return null;
    }

    /**
     * Release notes as plain text for the TV screen: GitHub Markdown markers
     * (headings, quotes, bold/italic, inline code, list bullets, links) are removed.
     */
    public static String plainNotes(String markdown) {
        if (markdown == null) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (String raw : markdown.replace("\r\n", "\n").split("\n", -1)) {
            String line = raw.trim();
            while (line.startsWith(">")) {
                line = line.substring(1).trim();
            }
            while (line.startsWith("#")) {
                line = line.substring(1);
            }
            line = line.trim();
            if (line.startsWith("- ") || line.startsWith("* ")) {
                line = "\u2022 " + line.substring(2).trim();
            }
            line = line.replaceAll("\\[([^\\]]*)\\]\\([^)]*\\)", "$1"); // [text](url) -> text
            line = line.replace("**", "").replace("__", "").replace("`", "");
            out.append(line).append('\n');
        }
        return out.toString().replaceAll("\n{3,}", "\n\n").trim();
    }

    /** "sha256:abc..." to "abc..." (lower case); anything else to null. */
    static String parseSha256(String digest) {
        if (digest == null) {
            return null;
        }
        String d = digest.trim();
        if (d.regionMatches(true, 0, "sha256:", 0, 7)) {
            d = d.substring(7);
        } else {
            return null;
        }
        d = d.toLowerCase(java.util.Locale.ROOT);
        if (d.length() != 64) {
            return null;
        }
        for (int i = 0; i < d.length(); i++) {
            char c = d.charAt(i);
            if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'))) {
                return null;
            }
        }
        return d;
    }
}
