package com.liskovsoft.smartyoutubetv2.common.ddtube.home;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem;

import java.util.List;

/** DDTube Home: a shelf put together on the device. It has no further pages. */
public final class HomeShelf implements MediaGroup {
    private final String mTitle;
    private final List<MediaItem> mItems;
    /** Continue watching and Recently watched exist to show videos already played. */
    final boolean showsPlayed;

    HomeShelf(String title, List<MediaItem> items, boolean showsPlayed) {
        mTitle = title;
        mItems = items;
        this.showsPlayed = showsPlayed;
    }

    @Override
    public int getType() {
        return MediaGroup.TYPE_HOME;
    }

    @Override
    public List<MediaItem> getMediaItems() {
        return mItems;
    }

    @Override
    public String getTitle() {
        return mTitle;
    }

    @Override
    public String getChannelId() {
        return null;
    }

    @Override
    public String getParams() {
        return null;
    }

    @Override
    public String getReloadPageKey() {
        return null;
    }

    @Override
    public String getNextPageKey() {
        return null;
    }

    @Override
    public String getChannelUrl() {
        return null;
    }

    @Override
    public boolean isEmpty() {
        return mItems == null || mItems.isEmpty();
    }
}
