package com.liskovsoft.smartyoutubetv2.common.misc;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DDTube: which caption track of a video best serves the language the user wants.
 * Captions written by people come first, then YouTube's transcript of the spoken language,
 * then a machine translation. Languages are compared whole, so "Malayalam" is never "Malay".
 * <p>
 * Track names look like "Tamil", "English (United Kingdom)", "Hindi - with songs";
 * YouTube's own end with "*": "Tamil (auto-generated)*" is a transcript, "Tamil*" a translation.
 */
public final class CaptionTrackPolicy {
    public static final String AUTO_MARKER = "*";
    private static final Pattern NAME = Pattern.compile("^(.*?)(?: \\(([^)]*)\\))?(?: - (.*))?$");
    private static final int NO_MATCH = -1;

    private CaptionTrackPolicy() {
    }

    public static boolean isAuto(String name) {
        return name != null && name.endsWith(AUTO_MARKER);
    }

    /** YouTube's transcript of the spoken language, as opposed to a translation. */
    public static boolean isTranscript(String name) {
        return isAuto(name) && !parse(name)[1].isEmpty();
    }

    /** The language alone: "english" for "English (United Kingdom) - commentary". */
    public static String language(String name) {
        return name == null ? null : parse(name)[0];
    }

    public static boolean isSameLanguage(String name1, String name2) {
        return name1 == null || name2 == null ? name1 == name2 : language(name1).equals(language(name2));
    }

    /** @return the index of the best track for the wanted one, or -1 if its language is missing */
    public static int findBest(List<String> names, String wanted) {
        int best = -1;
        int bestScore = NO_MATCH;
        for (int i = 0; i < names.size(); i++) {
            int score = score(names.get(i), wanted);
            if (score > bestScore) {
                best = i;
                bestScore = score;
            }
        }
        return best;
    }

    /**
     * Order in the captions menu: "off", YouTube's transcript, the given languages, the rest.
     *
     * @param languages names of the languages to list first, in lower case
     */
    public static int menuRank(String name, List<String> languages) {
        if (name == null) {
            return 0;
        }
        if (isTranscript(name)) {
            return 1;
        }
        int index = languages.indexOf(language(name));
        return index != -1 ? 2 + index : Integer.MAX_VALUE;
    }

    private static int score(String name, String wanted) {
        if (name == null || wanted == null || !isSameLanguage(name, wanted)) {
            return NO_MATCH;
        }
        String[] track = parse(name);
        String[] target = parse(wanted);
        if (isAuto(name)) {
            return track[1].isEmpty() ? 0 : 10; // a translation, or the transcript
        }
        int score = 20;
        // The wanted variant ("United Kingdom"); a transcript's "(auto-generated)" is none.
        String variant = isAuto(wanted) ? "" : target[1];
        if (track[1].equals(variant)) {
            score += 4;
        } else if (track[1].isEmpty()) {
            score += 2;
        }
        // The plain captions rather than a commentary, unless that is what was chosen.
        if (track[2].equals(isAuto(wanted) ? "" : target[2])) {
            score += 1;
        }
        return score;
    }

    /** @return language, variant (in brackets) and label (after the dash); lower case, never null */
    private static String[] parse(String name) {
        String plain = isAuto(name) ? name.substring(0, name.length() - 1) : name;
        Matcher matcher = NAME.matcher(plain.trim());
        if (!matcher.matches()) {
            return new String[]{normalize(plain), "", ""};
        }
        return new String[]{normalize(matcher.group(1)), normalize(matcher.group(2)), normalize(matcher.group(3))};
    }

    private static String normalize(String text) {
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
    }
}
