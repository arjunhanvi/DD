package com.liskovsoft.smartyoutubetv2.common.misc;

import com.liskovsoft.mediaserviceinterfaces.data.MediaSubtitle;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DDTube: the caption tracks offered for a video, each loaded from its best source.
 * <p>
 * YouTube's machine translations are listed as made from the automatic transcript. If somebody
 * wrote captions in the spoken language, the translation is made from those instead: it can only
 * be as good as the text it starts from.
 */
public final class CaptionSources {
    /** The languages DDTube is used in: English, Tamil, Telugu, Hindi, Malayalam, Kannada. */
    public static final List<String> LANGUAGES = Collections.unmodifiableList(Arrays.asList("en", "ta", "te", "hi", "ml", "kn"));
    private static final Pattern LANGUAGE = Pattern.compile("[?&]lang=([^&]+)");
    private static final Pattern TRANSLATION = Pattern.compile("[?&]tlang=([^&]+)");

    private CaptionSources() {
    }

    /** @return a new list; the given one is left as it is */
    public static List<MediaSubtitle> prepare(List<MediaSubtitle> subtitles) {
        if (subtitles == null) {
            return null;
        }
        List<MediaSubtitle> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        List<String> urls = new ArrayList<>();
        for (MediaSubtitle subtitle : subtitles) {
            urls.add(subtitle.getBaseUrl());
        }
        for (MediaSubtitle subtitle : subtitles) {
            String url = bestSource(subtitle.getBaseUrl(), urls);
            if (url == null || !seen.add(url)) {
                continue; // the transcript, listed once more as its own translation
            }
            String name = subtitle.getName();
            if (name != null && isTranslation(url)) {
                // "Chinese (Traditional)": brackets are left to mean "transcript" or a region
                name = name.replace(" (", " \u2013 ").replace(")", "");
            }
            result.add(new Track(subtitle, url, name));
        }
        addMissingTranslations(result);
        return result;
    }

    /**
     * YouTube's list of translations is not the same in every answer: at times it has 18 languages,
     * at times all of them. The languages used here are offered whenever there is any translation.
     */
    private static void addMissingTranslations(List<MediaSubtitle> tracks) {
        MediaSubtitle sample = null;
        Set<String> offered = new HashSet<>();
        for (MediaSubtitle track : tracks) {
            String translation = find(TRANSLATION, track.getBaseUrl());
            if (translation != null) {
                sample = track;
                offered.add(translation);
            }
        }
        if (sample == null) {
            return;
        }
        offered.add(languageOf(sample.getBaseUrl()));
        for (String code : LANGUAGES) {
            if (offered.add(code)) {
                String url = TRANSLATION.matcher(sample.getBaseUrl()).replaceFirst("&tlang=" + code);
                String name = new Locale(code).getDisplayLanguage() + CaptionTrackPolicy.AUTO_MARKER;
                tracks.add(new Track(sample, url, name));
            }
        }
    }

    /** The address to load a track from, given the addresses of all tracks of the video. */
    static String bestSource(String url, List<String> all) {
        if (url == null || !isTranscript(url) || !isTranslation(url)) {
            return url;
        }
        String spoken = languageOf(url);
        for (String candidate : all) {
            if (candidate != null && !isTranscript(candidate) && !isTranslation(candidate)
                    && spoken != null && spoken.equals(languageOf(candidate))) {
                return candidate + "&tlang=" + find(TRANSLATION, url);
            }
        }
        return url;
    }

    private static boolean isTranscript(String url) {
        return url.contains("kind=asr");
    }

    private static boolean isTranslation(String url) {
        return find(TRANSLATION, url) != null;
    }

    /** The language without its region: "en" for "en-GB". */
    private static String languageOf(String url) {
        String language = find(LANGUAGE, url);
        return language == null ? null : language.split("[-_]|%2D")[0].toLowerCase(Locale.ROOT);
    }

    private static String find(Pattern pattern, String url) {
        Matcher matcher = pattern.matcher(url);
        return matcher.find() ? matcher.group(1) : null;
    }

    private static final class Track implements MediaSubtitle {
        private final MediaSubtitle mSource;
        private final String mUrl;
        private final String mName;

        Track(MediaSubtitle source, String url, String name) {
            mSource = source;
            mUrl = url;
            mName = name;
        }

        @Override
        public String getBaseUrl() {
            return mUrl;
        }

        @Override
        public String getName() {
            return mName;
        }

        @Override
        public boolean isTranslatable() {
            return mSource.isTranslatable();
        }

        @Override
        public String getLanguageCode() {
            return mSource.getLanguageCode();
        }

        @Override
        public String getVssId() {
            return mSource.getVssId();
        }

        @Override
        public String getMimeType() {
            return mSource.getMimeType();
        }

        @Override
        public String getCodecs() {
            return mSource.getCodecs();
        }

        @Override
        public String getType() {
            return mSource.getType();
        }
    }
}
