package com.liskovsoft.smartyoutubetv2.common.misc;

/**
 * DDTube: which audio language setting applies.
 *
 * <p>An empty setting means "original audio". Upstream started every install on the
 * device language instead, so a TV set to English counted as "the user wants English"
 * and got English auto-dubs of foreign videos. Plain Java; unit-tested.
 */
public final class AudioTrackPolicy {
    /** The setting value for the creator's original audio. */
    public static final String ORIGINAL = "";

    private AudioTrackPolicy() {
    }

    /**
     * @param stored saved setting, or null if never saved
     * @param deviceLanguage the language upstream used as the default
     * @param migrated true once this install has been moved to the new default
     */
    public static String resolve(String stored, String deviceLanguage, boolean migrated) {
        if (stored == null) {
            return ORIGINAL;
        }
        // Before the move, "same as the device" is the untouched old default.
        if (!migrated && stored.equalsIgnoreCase(deviceLanguage)) {
            return ORIGINAL;
        }
        return stored;
    }

    /** True only when the user chose a language to listen in. */
    public static boolean isLanguageChosen(String setting) {
        return setting != null && !setting.isEmpty();
    }
}
