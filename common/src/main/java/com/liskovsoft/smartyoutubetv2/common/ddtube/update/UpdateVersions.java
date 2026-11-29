package com.liskovsoft.smartyoutubetv2.common.ddtube.update;

import java.util.ArrayList;
import java.util.List;

/**
 * DDTube updater: compares release versions such as "v2.4.2", "2.4.10" or "2.5.0-beta1".
 * Numeric parts are compared as numbers; with equal numbers a pre-release suffix sorts
 * before the plain release (2.5.0-beta1 &lt; 2.5.0). Plain Java so it is unit-tested.
 */
public final class UpdateVersions {
    private UpdateVersions() {
    }

    /** Strips a leading "v"/"V" and surrounding spaces; null stays null. */
    public static String normalize(String version) {
        if (version == null) {
            return null;
        }
        String v = version.trim();
        if (v.startsWith("v") || v.startsWith("V")) {
            v = v.substring(1);
        }
        return v;
    }

    /** True when the string has at least one numeric version part ("2", "2.4.2", "v3.0"). */
    public static boolean isValid(String version) {
        String v = normalize(version);
        return v != null && !v.isEmpty() && Character.isDigit(v.charAt(0));
    }

    /**
     * @return negative if a &lt; b, zero if equal, positive if a &gt; b.
     * @throws IllegalArgumentException if either is not a version
     */
    public static int compare(String a, String b) {
        if (!isValid(a) || !isValid(b)) {
            throw new IllegalArgumentException("Not a version: " + a + " / " + b);
        }
        String na = normalize(a);
        String nb = normalize(b);
        List<Integer> pa = numbers(core(na));
        List<Integer> pb = numbers(core(nb));
        int n = Math.max(pa.size(), pb.size());
        for (int i = 0; i < n; i++) {
            int x = i < pa.size() ? pa.get(i) : 0;
            int y = i < pb.size() ? pb.get(i) : 0;
            if (x != y) {
                return x < y ? -1 : 1;
            }
        }
        String sa = suffix(na);
        String sb = suffix(nb);
        if (sa.isEmpty() && sb.isEmpty()) {
            return 0;
        }
        if (sa.isEmpty()) {
            return 1; // release after its pre-releases
        }
        if (sb.isEmpty()) {
            return -1;
        }
        return Integer.signum(sa.compareTo(sb));
    }

    /** True when {@code latest} is newer than {@code installed}. */
    public static boolean isNewer(String latest, String installed) {
        return compare(latest, installed) > 0;
    }

    private static String core(String v) {
        int end = 0;
        while (end < v.length() && (Character.isDigit(v.charAt(end)) || v.charAt(end) == '.')) {
            end++;
        }
        return v.substring(0, end);
    }

    private static String suffix(String v) {
        String rest = v.substring(core(v).length());
        while (rest.startsWith("-") || rest.startsWith("+") || rest.startsWith("_")) {
            rest = rest.substring(1);
        }
        return rest;
    }

    private static List<Integer> numbers(String core) {
        List<Integer> result = new ArrayList<>();
        for (String part : core.split("\\.")) {
            if (part.isEmpty()) {
                continue;
            }
            try {
                result.add(Integer.parseInt(part));
            } catch (NumberFormatException e) {
                result.add(Integer.MAX_VALUE);
            }
        }
        return result;
    }
}
