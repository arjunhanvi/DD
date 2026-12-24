package com.liskovsoft.smartyoutubetv2.common.app.models.data;

import com.liskovsoft.mediaserviceinterfaces.ContentService;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;
import io.reactivex.Observable;

import android.content.Context;
import android.text.TextUtils;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.service.VideoStateService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Locale;

/**
 * DDTube: the data behind the Library and Subscriptions pages, from the same content
 * service every other section uses. Nothing here is invented: every list is what
 * YouTube returns for the current account, converted to the app's {@link Video}
 * model so the standard card presenters can draw it.
 */
public final class DDTubeData {
    /** Upper bound on continuation pages when counting subscribed channels. */
    private static final int MAX_CHANNEL_PAGES = 20;

    private DDTubeData() {
    }

    private static ContentService content() {
        return YouTubeServiceManager.instance().getContentService();
    }

    /**
     * Videos played on this device (VideoStateService), newest first, one card per
     * video, only entries that can be drawn as a card. Real local data; works signed out.
     */
    public static List<Video> recentLocalVideos(List<VideoStateService.State> states, int max) {
        List<Video> result = new ArrayList<>();
        if (states == null) {
            return result;
        }
        Set<String> seen = new HashSet<>();
        for (int i = states.size() - 1; i >= 0 && result.size() < max; i--) {
            VideoStateService.State state = states.get(i);
            Video video = state != null ? state.video : null;
            if (video == null || video.videoId == null || TextUtils.isEmpty(video.getTitle())
                    || !seen.add(video.videoId)) {
                continue;
            }
            Video copy = Video.from(video);
            copy.setGroup(null);
            // Stored entries carry full counts and absolute dates; show them in the
            // same "1.2M views • 3 days ago" style as everything else.
            if (copy.secondTitle != null) {
                copy.secondTitle = com.liskovsoft.smartyoutubetv2.common.misc.MetadataFormatter.normalize(
                        copy.secondTitle.toString(), System.currentTimeMillis());
            }
            result.add(copy);
        }
        return result;
    }

    /** {@link #recentLocalVideos} as a one-shot source for a page shelf. */
    public static Observable<List<Video>> localHistory(Context context, int max) {
        return Observable.just(recentLocalVideos(VideoStateService.instance(context).getStates(), max));
    }

    public static boolean isSigned() {
        return YouTubeServiceManager.instance().getSignInService().isSigned();
    }

    /** Watch history (most recent first, as YouTube returns it). */
    public static Observable<List<Video>> history() {
        return content().getHistoryObserve().map(DDTubeData::videosOf);
    }

    /**
     * One of the account's special playlists among the playlist rows - Watch later or
     * Liked videos. Matched on the row title YouTube sends (English and the playlist
     * ids' usual titles); empty if the account has no such row.
     */
    public static Observable<List<Video>> playlistRow(String... titleKeywords) {
        return content().getPlaylistRowsObserve().map(rows -> {
            if (rows != null) {
                for (MediaGroup row : rows) {
                    String title = row != null && row.getTitle() != null ? row.getTitle().toLowerCase(Locale.ROOT) : "";
                    for (String keyword : titleKeywords) {
                        if (title.contains(keyword)) {
                            return videosOf(row);
                        }
                    }
                }
            }
            return new ArrayList<>();
        });
    }

    public static Observable<List<Video>> watchLater() {
        return playlistRow("watch later", "later");
    }

    public static Observable<List<Video>> likedVideos() {
        return playlistRow("liked");
    }

    /** The account's playlists, as playlist cards. */
    public static Observable<List<Video>> playlists() {
        return content().getPlaylistsObserve().map(DDTubeData::videosOf);
    }

    /**
     * All subscribed channels, following continuations so the list - and therefore the
     * count shown - is the real one, up to {@link #MAX_CHANNEL_PAGES} pages.
     */
    public static Observable<List<Video>> subscribedChannels() {
        // Synchronous calls inside fromCallable: they run on RxHelper's background
        // scheduler and the result is delivered on the main thread.
        return com.liskovsoft.sharedutils.rx.RxHelper.fromCallable(() -> {
            MediaGroup page = content().getSubscribedChannels();
            List<Video> result = new ArrayList<>(videosOf(page));
            for (int i = 0; i < MAX_CHANNEL_PAGES && page != null && page.getNextPageKey() != null; i++) {
                MediaGroup next = content().continueGroup(page);
                if (next == null || next.isEmpty()) {
                    break;
                }
                result.addAll(videosOf(next));
                page = next;
            }
            return result;
        });
    }

    /** A titled horizontal row of videos (DDTube pages). */
    public static class Shelf {
        public final String title;
        public final List<Video> videos;
        /** The channel this row is about, or null. */
        public final String channelId;

        public Shelf(String title, List<Video> videos) {
            this(title, videos, null);
        }

        public Shelf(String title, List<Video> videos, String channelId) {
            this.title = title;
            this.videos = videos;
            this.channelId = channelId;
        }
    }

    private static final int SUBSCRIPTION_FEED_PAGES = 3;
    private static final int SUBSCRIPTION_CHANNEL_ROWS = 12;

    /**
     * DDTube: the rows under the channel chips on Subscriptions. The newest uploads
     * from all subscriptions first, then one row per channel (channels ordered by
     * their newest upload), built from the subscriptions feed itself - a few pages,
     * not one request per channel.
     */
    public static Observable<List<Shelf>> subscriptionShelves(String latestTitle) {
        return com.liskovsoft.sharedutils.rx.RxHelper.fromCallable(() -> {
            MediaGroup page = content().getSubscriptions();
            List<Video> feed = new ArrayList<>(videosOf(page));
            for (int i = 1; i < SUBSCRIPTION_FEED_PAGES && page != null && page.getNextPageKey() != null; i++) {
                MediaGroup next = content().continueGroup(page);
                if (next == null || next.isEmpty()) {
                    break;
                }
                feed.addAll(videosOf(next));
                page = next;
            }
            List<Shelf> shelves = new ArrayList<>();
            if (feed.isEmpty()) {
                return shelves;
            }
            shelves.add(new Shelf(latestTitle, feed.size() > 30 ? new ArrayList<>(feed.subList(0, 30)) : feed));
            shelves.addAll(channelShelves(feed, SUBSCRIPTION_CHANNEL_ROWS));
            return shelves;
        });
    }

    /**
     * One row per channel, in the order of each channel's newest upload in the feed.
     * Shorts stay in the "latest" row, which mixes shapes anyway.
     */
    static List<Shelf> channelShelves(List<Video> feed, int maxRows) {
        java.util.LinkedHashMap<String, Shelf> rows = new java.util.LinkedHashMap<>();
        for (Video video : feed) {
            String author = video.getAuthor();
            String key = video.channelId != null ? video.channelId : author;
            if (key == null || author == null || video.isShorts) {
                continue;
            }
            Shelf row = rows.get(key);
            if (row == null) {
                if (rows.size() >= maxRows) {
                    continue;
                }
                row = new Shelf(author, new ArrayList<>(), video.channelId);
                rows.put(key, row);
            }
            row.videos.add(video);
        }
        return new ArrayList<>(rows.values());
    }

    /** A channel's videos: the first non-empty row of its channel page (normally Videos). */
    public static Observable<List<Video>> channelVideos(String channelId) {
        return content().getChannelObserve(channelId).map(rows -> {
            if (rows != null) {
                for (MediaGroup row : rows) {
                    List<Video> videos = videosOf(row);
                    if (!videos.isEmpty()) {
                        return videos;
                    }
                }
            }
            return new ArrayList<>();
        });
    }

    public static List<Video> videosOf(MediaGroup group) {
        if (group == null || group.isEmpty()) {
            return new ArrayList<>();
        }
        VideoGroup videoGroup = VideoGroup.from(group);
        List<Video> videos = videoGroup.getVideos();
        return videos != null ? new ArrayList<>(videos) : new ArrayList<>();
    }
}
