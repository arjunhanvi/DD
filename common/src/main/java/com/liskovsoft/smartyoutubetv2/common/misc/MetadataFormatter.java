package com.liskovsoft.smartyoutubetv2.common.misc;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DDTube: one metadata style everywhere - {@code Channel • 1.2M views • 3 days ago}.
 *
 * <p>Some sources (the device's own playback history in particular) carry full counts
 * and absolute dates ("5,011,901 views", "Oct 25, 2026"). This rewrites only those two
 * forms and leaves every other part as it is; nothing is added or guessed. Plain Java;
 * unit-tested.
 */
public final class MetadataFormatter {
    public static final String SEPARATOR = " \u2022 ";
    private static final Pattern FULL_VIEWS = Pattern.compile("^([\\d.,\\u00a0 ]+)\\s+(views?|watching)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern BARE_COUNT = Pattern.compile("^\\d+(?:[.,]\\d+)?[KMB]$");
    private static final Pattern SHORT_AGE = Pattern.compile("^(\\d+)\\s*(y|yr|mo|w|d|h|min|m|s)\\s+ago$", Pattern.CASE_INSENSITIVE);
    private static final String[] DATE_FORMATS = {"MMM d, yyyy", "MMMM d, yyyy", "d MMM yyyy"};

    private static final long DAY_MS = 86_400_000L;
    private static final int MAX_CACHED = 300;
    /** Lines already rewritten today: a card is bound again each time it scrolls into view. */
    private static final Map<String, String> sCache = new LinkedHashMap<String, String>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
            return size() > MAX_CACHED;
        }
    };
    private static long sCacheDay = -1;
    private static SimpleDateFormat[] sDateParsers;

    private MetadataFormatter() {
    }

    /** Rewrites full view counts and absolute dates inside a "a • b • c" line. */
    public static String normalize(String line, long nowMs) {
        if (line == null || line.isEmpty()) {
            return line;
        }
        synchronized (sCache) {
            if (sCacheDay != nowMs / DAY_MS) { // ages count in whole days
                sCacheDay = nowMs / DAY_MS;
                sCache.clear();
            }
            String result = sCache.get(line);
            if (result == null) {
                result = normalizeUncached(line, nowMs);
                sCache.put(line, result);
            }
            return result;
        }
    }

    private static String normalizeUncached(String line, long nowMs) {
        // Bullets, middle dots and wide gaps (music cards use spaces) all separate parts.
        // Music cards separate parts with " \u00a0 " (space, no-break space, space).
        String[] parts = line.split("[\\s\u00a0]*[\u2022\u00b7][\\s\u00a0]*|[\\s\u00a0]{2,}");
        List<String> out = new ArrayList<>();
        for (String part : parts) {
            String p = part.replace('\u00a0', ' ').trim();
            if (p.startsWith("Published on ")) {
                p = p.substring("Published on ".length());
            }
            if (p.isEmpty()) {
                continue;
            }
            // The channel is already named: its handle only repeats it.
            if (!out.isEmpty() && p.startsWith("@") && p.indexOf(' ') < 0) {
                continue;
            }
            String views = compactViews(p);
            if (views != null) {
                out.add(views);
                continue;
            }
            String age = relativeAge(p, nowMs);
            if (age != null) {
                out.add(age);
                continue;
            }
            String shortAge = expandShortAge(p);
            if (shortAge != null) {
                out.add(shortAge);
                continue;
            }
            // A bare compact count after the channel name is a view count: "101K".
            if (!out.isEmpty() && (BARE_COUNT.matcher(p).matches() || isPlainCountBeforeAge(parts, part))) {
                out.add(p + " views");
                continue;
            }
            out.add(p);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < out.size(); i++) {
            if (i > 0) {
                sb.append(SEPARATOR);
            }
            sb.append(out.get(i));
        }
        return sb.toString();
    }

    /** A normalized line without the channel name and handle, where they are shown separately. */
    public static String withoutChannel(String line, String channel) {
        if (line == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (String part : line.split(Pattern.quote(SEPARATOR))) {
            if (part.isEmpty() || part.startsWith("@") || part.equalsIgnoreCase(channel)) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(SEPARATOR);
            }
            sb.append(part);
        }
        return sb.toString();
    }

    /** "756" followed by an age ("1 hour ago") is a view count too. */
    private static boolean isPlainCountBeforeAge(String[] parts, String part) {
        if (!part.trim().matches("\\d{1,3}")) {
            return false;
        }
        for (int i = 0; i < parts.length - 1; i++) {
            if (parts[i] == part) {
                String next = parts[i + 1].replace('\u00a0', ' ').trim();
                return next.endsWith(" ago") || next.endsWith("ago");
            }
        }
        return false;
    }

    /** "6y ago" -> "6 years ago", "2mo ago" -> "2 months ago"; null if not that form. */
    public static String expandShortAge(String text) {
        Matcher m = SHORT_AGE.matcher(text.trim());
        if (!m.matches()) {
            return null;
        }
        long n = Long.parseLong(m.group(1));
        String unit;
        switch (m.group(2).toLowerCase(java.util.Locale.ROOT)) {
            case "y": case "yr": unit = "year"; break;
            case "mo": unit = "month"; break;
            case "w": unit = "week"; break;
            case "d": unit = "day"; break;
            case "h": unit = "hour"; break;
            case "min": case "m": unit = "minute"; break;
            default: unit = "second"; break;
        }
        return n + " " + unit + (n == 1 ? "" : "s") + " ago";
    }

    /** "5,011,901 views" to "5M views"; null when the text is not a full count. */
    public static String compactViews(String text) {
        Matcher m = FULL_VIEWS.matcher(text.trim());
        if (!m.matches()) {
            return null;
        }
        String digits = m.group(1).replaceAll("[^0-9]", "");
        if (digits.isEmpty() || digits.length() > 15) {
            return null;
        }
        long count = Long.parseLong(digits);
        String unit = m.group(2).toLowerCase(Locale.ROOT);
        if ("view".equals(unit) || "views".equals(unit)) {
            unit = count == 1 ? "view" : "views";
        }
        return compactNumber(count) + " " + unit;
    }

    /** 999 -> "999", 1234 -> "1.2K", 12345 -> "12K", 5011901 -> "5M", 1.2e9 -> "1.2B". */
    public static String compactNumber(long n) {
        if (n < 1_000) {
            return String.valueOf(n);
        }
        if (n < 1_000_000) {
            return scaled(n, 1_000) + "K";
        }
        if (n < 1_000_000_000) {
            return scaled(n, 1_000_000) + "M";
        }
        return scaled(n, 1_000_000_000) + "B";
    }

    private static String scaled(long n, long unit) {
        if (n < 10 * unit) {
            long tenths = (n * 10) / unit; // truncate, as YouTube does
            return tenths % 10 == 0 ? String.valueOf(tenths / 10) : (tenths / 10) + "." + (tenths % 10);
        }
        return String.valueOf(n / unit);
    }

    /** "Oct 25, 2026" -> "1 month ago" relative to {@code nowMs}; null if not a date. */
    public static String relativeAge(String text, long nowMs) {
        Date date = parseDate(text.trim());
        if (date == null) {
            return null;
        }
        long days = daysBetween(date.getTime(), nowMs);
        if (days < 0) {
            return null; // a future date is not an age
        }
        if (days == 0) {
            return "today";
        }
        if (days < 7) {
            return plural(days, "day");
        }
        if (days < 30) {
            return plural(days / 7, "week");
        }
        if (days < 365) {
            return plural(Math.max(1, days / 30), "month");
        }
        return plural(days / 365, "year");
    }

    private static String plural(long n, String unit) {
        return n + " " + unit + (n == 1 ? "" : "s") + " ago";
    }

    /** Every accepted date ends in a four-digit year; a parser is slow to build. */
    private static boolean mayBeDate(String text) {
        int length = text.length();
        if (length < 10 || length > 18) { // "1 May 2026" to "September 30, 2026"
            return false;
        }
        for (int i = length - 4; i < length; i++) {
            if (text.charAt(i) < '0' || text.charAt(i) > '9') {
                return false;
            }
        }
        return text.charAt(length - 5) == ' ';
    }

    /** Kept, because building one costs far more than using it. Not thread-safe: see {@link #parseDate}. */
    private static SimpleDateFormat[] dateParsers() {
        if (sDateParsers == null) {
            SimpleDateFormat[] parsers = new SimpleDateFormat[DATE_FORMATS.length];
            for (int i = 0; i < parsers.length; i++) {
                parsers[i] = new SimpleDateFormat(DATE_FORMATS[i], Locale.ENGLISH);
                parsers[i].setLenient(false);
                parsers[i].setTimeZone(TimeZone.getTimeZone("UTC"));
            }
            sDateParsers = parsers;
        }
        return sDateParsers;
    }

    private static Date parseDate(String text) {
        if (!mayBeDate(text)) {
            return null;
        }
        synchronized (sCache) {
            return parseWithKeptParsers(text);
        }
    }

    private static Date parseWithKeptParsers(String text) {
        for (SimpleDateFormat parser : dateParsers()) {
            try {
                Date date = parser.parse(text);
                if (date != null && parser.format(date).equalsIgnoreCase(text)) {
                    return date;
                }
            } catch (ParseException e) {
                // try the next form
            }
        }
        return null;
    }

    private static long daysBetween(long fromMs, long toMs) {
        Calendar from = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        from.setTimeInMillis(fromMs);
        Calendar to = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        to.setTimeInMillis(toMs);
        long fromDay = from.getTimeInMillis() / 86_400_000L;
        long toDay = to.getTimeInMillis() / 86_400_000L;
        return toDay - fromDay;
    }
}
