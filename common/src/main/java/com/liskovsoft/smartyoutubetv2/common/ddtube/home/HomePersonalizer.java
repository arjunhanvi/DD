package com.liskovsoft.smartyoutubetv2.common.ddtube.home;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * DDTube Home: the local personalization rules. No model and no guessing, only what
 * was played on this TV and what was hidden: unfinished videos, the channels played
 * most, the last video finished or mostly watched, and nothing shown twice.
 *
 * <p>This is the seam for a better engine later: the feed ({@link HomeFeed}) asks these
 * questions and does not care how they are answered. Plain Java; unit-tested.
 */
public final class HomePersonalizer {
    /** Below this it was opened by mistake; above {@link #WATCHED_PERCENT} it is finished. */
    static final float STARTED_PERCENT = 3;
    static final float WATCHED_PERCENT = 90;
    /** A video must be watched this far to stand for the viewer's taste. */
    static final float SEED_PERCENT = 30;
    static final int CHANNEL_MIN_VIDEOS = 2;

    private HomePersonalizer() {
    }

    /** One play on this device. {@code source} is handed back untouched. */
    public static final class Play {
        final String videoId;
        final String channelId;
        final String channelName;
        final long positionMs;
        final long durationMs;
        final boolean isShort;
        final boolean isLive;
        public final Object source;

        public Play(String videoId, String channelId, String channelName, long positionMs, long durationMs,
                    boolean isShort, boolean isLive, Object source) {
            this.videoId = videoId;
            this.channelId = channelId;
            this.channelName = channelName;
            this.positionMs = positionMs;
            this.durationMs = durationMs;
            this.isShort = isShort;
            this.isLive = isLive;
            this.source = source;
        }

        public float percent() {
            return durationMs > 0 ? positionMs * 100f / durationMs : 0;
        }
    }

    public static final class Channel {
        public final String id;
        public final String name;
        final int videos;

        Channel(String id, String name, int videos) {
            this.id = id;
            this.name = name;
            this.videos = videos;
        }
    }

    /** Unfinished regular videos, most recent first. */
    public static List<Play> continueWatching(List<Play> newestFirst, Set<String> hidden, int max) {
        List<Play> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Play play : newestFirst) {
            if (result.size() >= max) {
                break;
            }
            float percent = play.percent();
            if (!seen.add(play.videoId) || play.isShort || play.isLive || hidden.contains(play.videoId)
                    || percent < STARTED_PERCENT || percent >= WATCHED_PERCENT) {
                continue;
            }
            result.add(play);
        }
        return result;
    }

    /** Everything else played here, most recent first. */
    public static List<Play> recentlyWatched(List<Play> newestFirst, Set<String> exclude, int max) {
        List<Play> result = new ArrayList<>();
        Set<String> seen = new HashSet<>(exclude);
        for (Play play : newestFirst) {
            if (result.size() >= max) {
                break;
            }
            if (seen.add(play.videoId)) {
                result.add(play);
            }
        }
        return result;
    }

    /** The channels with the most different videos played here; ties go to the more recent. */
    public static List<Channel> topChannels(List<Play> newestFirst, Set<String> hiddenChannels, int max) {
        Map<String, Integer> counts = new LinkedHashMap<>(); // insertion order = recency
        Map<String, String> names = new HashMap<>();
        Set<String> seen = new HashSet<>();
        for (Play play : newestFirst) {
            if (play.channelId == null || play.channelName == null || hiddenChannels.contains(play.channelId)
                    || !seen.add(play.videoId)) {
                continue;
            }
            Integer count = counts.get(play.channelId);
            counts.put(play.channelId, count == null ? 1 : count + 1);
            if (!names.containsKey(play.channelId)) {
                names.put(play.channelId, play.channelName);
            }
        }
        List<Channel> channels = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            if (entry.getValue() >= CHANNEL_MIN_VIDEOS) {
                channels.add(new Channel(entry.getKey(), names.get(entry.getKey()), entry.getValue()));
            }
        }
        Collections.sort(channels, (a, b) -> b.videos - a.videos); // stable: keeps recency on ties
        return channels.size() > max ? new ArrayList<>(channels.subList(0, max)) : channels;
    }

    /** The latest regular video watched far enough to recommend from, or null. */
    public static Play becauseYouWatched(List<Play> newestFirst, Set<String> hidden) {
        for (Play play : newestFirst) {
            if (!play.isShort && !play.isLive && !hidden.contains(play.videoId) && play.percent() >= SEED_PERCENT) {
                return play;
            }
        }
        return null;
    }

    /** Videos already finished here; they are not recommended again. */
    public static Set<String> watchedIds(List<Play> plays) {
        Set<String> result = new HashSet<>();
        for (Play play : plays) {
            if (play.percent() >= WATCHED_PERCENT) {
                result.add(play.videoId);
            }
        }
        return result;
    }

    /**
     * Keeps one Home load free of repeats: the first shelf to show a video owns it, and
     * the shelf's own later pages may contain it again without losing it.
     */
    public static final class Shelves {
        private final Map<String, Integer> mOwners = new HashMap<>();
        private final Set<String> mWatched;
        private final Set<String> mHiddenVideos;
        private final Set<String> mHiddenChannels;

        public Shelves(Set<String> watched, Set<String> hiddenVideos, Set<String> hiddenChannels) {
            mWatched = watched;
            mHiddenVideos = hiddenVideos;
            mHiddenChannels = hiddenChannels;
        }

        /** Reserves a video for a local shelf that may show watched videos on purpose. */
        public void claim(String videoId, int shelfId) {
            if (videoId != null && !mOwners.containsKey(videoId)) {
                mOwners.put(videoId, shelfId);
            }
        }

        public boolean accepts(String videoId, String channelId, float percentWatched, int shelfId) {
            if (channelId != null && mHiddenChannels.contains(channelId)) {
                return false;
            }
            if (videoId == null) {
                return true; // a playlist or channel card
            }
            if (mHiddenVideos.contains(videoId) || mWatched.contains(videoId) || percentWatched >= WATCHED_PERCENT) {
                return false;
            }
            Integer owner = mOwners.get(videoId);
            if (owner != null && owner != shelfId) {
                return false;
            }
            mOwners.put(videoId, shelfId);
            return true;
        }
    }
}
