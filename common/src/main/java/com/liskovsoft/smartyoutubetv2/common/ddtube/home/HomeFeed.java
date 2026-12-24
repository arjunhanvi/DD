package com.liskovsoft.smartyoutubetv2.common.ddtube.home;

import android.content.Context;
import com.liskovsoft.mediaserviceinterfaces.ContentService;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.DDTubeData;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.service.VideoStateService;
import com.liskovsoft.smartyoutubetv2.common.ddtube.home.HomePersonalizer.Channel;
import com.liskovsoft.smartyoutubetv2.common.ddtube.home.HomePersonalizer.Play;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;
import io.reactivex.Observable;
import io.reactivex.android.schedulers.AndroidSchedulers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * DDTube Home: YouTube's own Home rows with a personal layer from this TV.
 *
 * <p>Order: Continue watching; YouTube's first row (its recommendations); Because you
 * watched; more from the channels played most; Your subscriptions; Recently watched;
 * Your playlists; then the rest of YouTube's rows. A shelf without real data is left
 * out. One instance serves one load of Home.
 */
public final class HomeFeed {
    private static final int SHELF_MAX = 20;
    private static final int CHANNEL_SHELVES = 2;
    /** An extra shelf that takes longer than this is skipped so it cannot hold up Home. */
    private static final int EXTRA_TIMEOUT_SEC = 6;
    private final Context mContext;
    private final HomeSignals mSignals;
    private final List<Play> mPlays;
    private final HomePersonalizer.Shelves mShelves;

    public HomeFeed(Context context) {
        mContext = context;
        mSignals = HomeSignals.of(context);
        mPlays = loadPlays();
        mShelves = new HomePersonalizer.Shelves(
                HomePersonalizer.watchedIds(mPlays), mSignals.hiddenVideos(), mSignals.hiddenChannels());
    }

    public Observable<List<MediaGroup>> observe(Observable<List<MediaGroup>> service) {
        if (!mSignals.isPersonalShelvesEnabled()) {
            return service;
        }
        List<Play> unfinished = HomePersonalizer.continueWatching(mPlays, mSignals.hiddenVideos(), SHELF_MAX);
        MediaGroup continueWatching = played(R.string.ddtube_home_continue, unfinished);
        MediaGroup recentlyWatched = played(R.string.ddtube_home_recent,
                HomePersonalizer.recentlyWatched(mPlays, ids(unfinished), SHELF_MAX));

        AtomicBoolean extrasShown = new AtomicBoolean();
        Observable<List<MediaGroup>> rows = service.concatMap(groups -> {
            if (!hasVideos(groups) || !extrasShown.compareAndSet(false, true)) {
                return Observable.just(groups == null ? new ArrayList<MediaGroup>() : groups);
            }
            return Observable.concat(
                    Observable.<List<MediaGroup>>just(new ArrayList<>(groups.subList(0, 1))),
                    extras(recentlyWatched),
                    Observable.<List<MediaGroup>>just(new ArrayList<>(groups.subList(1, groups.size()))));
        });
        // Signed out, YouTube sometimes answers with no videos at all; these shelves do not need it.
        rows = rows.concatWith(Observable.defer(() ->
                extrasShown.compareAndSet(false, true) ? extras(recentlyWatched) : Observable.empty()));
        // Without YouTube (offline), what was played here is still worth showing.
        rows = rows.onErrorResumeNext((Throwable error) -> extrasShown.get() ? Observable.error(error)
                : Observable.concat(row(recentlyWatched), Observable.error(error)));
        return Observable.concat(row(continueWatching), rows);
    }

    private Observable<List<MediaGroup>> extras(MediaGroup recentlyWatched) {
        List<Observable<List<MediaGroup>>> shelves = new ArrayList<>();
        Play seed = HomePersonalizer.becauseYouWatched(mPlays, mSignals.hiddenVideos());
        if (seed != null) {
            shelves.add(guarded(related(seed)));
        }
        for (Channel channel : HomePersonalizer.topChannels(mPlays, mSignals.hiddenChannels(), CHANNEL_SHELVES)) {
            shelves.add(guarded(DDTubeData.channelVideos(channel.id)
                    .map(videos -> shelf(mContext.getString(R.string.ddtube_home_channel, channel.name), videos))));
        }
        if (DDTubeData.isSigned()) {
            shelves.add(guarded(content().getSubscriptionsObserve()
                    .map(group -> shelf(mContext.getString(R.string.ddtube_home_subscriptions), DDTubeData.videosOf(group)))));
        }
        shelves.add(row(recentlyWatched));
        if (DDTubeData.isSigned()) {
            shelves.add(guarded(DDTubeData.playlists()
                    .map(videos -> shelf(mContext.getString(R.string.ddtube_home_playlists), videos))));
        }
        // Fetched side by side, shown in this order.
        return Observable.concatEager(shelves).observeOn(AndroidSchedulers.mainThread());
    }

    /** YouTube's own related videos for something actually watched here. */
    private Observable<MediaGroup> related(Play seed) {
        String title = ((Video) seed.source).getTitle();
        return YouTubeServiceManager.instance().getMediaItemService().getMetadataObserve(seed.videoId).map(metadata -> {
            List<Video> videos = new ArrayList<>();
            if (metadata.getSuggestions() != null) {
                for (MediaGroup group : metadata.getSuggestions()) {
                    for (Video video : DDTubeData.videosOf(group)) {
                        if (video.videoId != null && !video.isShorts) {
                            videos.add(video);
                        }
                    }
                    if (videos.size() >= 4) {
                        break;
                    }
                    videos.clear();
                }
            }
            return shelf(mContext.getString(R.string.ddtube_home_because, title), videos);
        });
    }

    /**
     * Drops what should not be on a shelf: hidden, already watched, or already on
     * another one. Called for every page of every Home row.
     */
    public void filter(VideoGroup group) {
        boolean showsPlayed = group.getMediaGroup() instanceof HomeShelf && ((HomeShelf) group.getMediaGroup()).showsPlayed;
        for (Video video : new ArrayList<>(group.getVideos())) {
            if (showsPlayed) {
                mShelves.claim(video.videoId, group.getId());
            } else if (!mShelves.accepts(video.videoId, video.channelId, video.percentWatched, group.getId())) {
                group.remove(video);
            }
        }
    }

    // ------------------------------------------------------------------ building blocks

    private List<Play> loadPlays() {
        List<Play> plays = new ArrayList<>();
        Set<String> forgotten = mSignals.forgottenPlays();
        List<VideoStateService.State> states = new ArrayList<>(VideoStateService.instance(mContext).getStates());
        for (int i = states.size() - 1; i >= 0; i--) {
            VideoStateService.State state = states.get(i);
            Video video = state != null ? state.video : null;
            if (video == null || video.videoId == null || video.getTitle() == null || forgotten.contains(video.videoId)) {
                continue;
            }
            plays.add(new Play(video.videoId, video.channelId, video.getAuthor(), state.positionMs, state.durationMs,
                    video.isShorts, video.isLive, video));
        }
        return plays;
    }

    private MediaGroup played(int titleRes, List<Play> plays) {
        List<MediaItem> items = new ArrayList<>();
        for (Play play : plays) {
            Video copy = Video.from((Video) play.source);
            copy.percentWatched = play.percent();
            items.add(copy.toMediaItem());
        }
        return new HomeShelf(mContext.getString(titleRes), items, true);
    }

    private static MediaGroup shelf(String title, List<Video> videos) {
        List<MediaItem> items = new ArrayList<>();
        for (Video video : videos) {
            if (items.size() >= SHELF_MAX) {
                break;
            }
            items.add(video.mediaItem != null ? video.mediaItem : video.toMediaItem());
        }
        return new HomeShelf(title, items, false);
    }

    private static Observable<List<MediaGroup>> row(MediaGroup group) {
        return group.isEmpty() ? Observable.empty() : Observable.just(new ArrayList<>(Collections.singletonList(group)));
    }

    private static Observable<List<MediaGroup>> guarded(Observable<MediaGroup> source) {
        return source.take(1)
                .timeout(EXTRA_TIMEOUT_SEC, TimeUnit.SECONDS)
                .concatMap(HomeFeed::row)
                .onErrorResumeNext(Observable.empty());
    }

    private static boolean hasVideos(List<MediaGroup> groups) {
        if (groups != null) {
            for (MediaGroup group : groups) {
                if (group != null && !group.isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Set<String> ids(List<Play> plays) {
        Set<String> result = new HashSet<>();
        for (Play play : plays) {
            result.add(play.videoId);
        }
        return result;
    }

    private static ContentService content() {
        return YouTubeServiceManager.instance().getContentService();
    }
}
