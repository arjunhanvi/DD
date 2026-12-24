package com.liskovsoft.smartyoutubetv2.tv.ui.browse.ddtube;

import androidx.annotation.Nullable;
import androidx.leanback.widget.Presenter;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.DDTubeData;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;
import io.reactivex.Observable;

import java.util.List;

/**
 * DDTube: Subscriptions, channel first - "Subscriptions - N" with the real count, a row
 * of subscribed channels, and the selected channel's videos below.
 */
public class SubscriptionsFragment extends DDTubePageFragment {
    private final java.util.Map<String, String> mAvatars = new java.util.HashMap<>();

    @Override
    protected Presenter createSelectorPresenter() {
        return new DDTubeSelectorPresenters.ChannelChipPresenter();
    }

    @Override
    protected void load() {
        if (!DDTubeData.isSigned()) {
            setHeader(null);
            showSignIn(getString(R.string.ddtube_subscriptions_signed_out));
            return;
        }
        loadSelector(DDTubeData.subscribedChannels(), channels -> {
            for (Video channel : channels) {
                mAvatars.put(channel.channelId, channel.cardImageUrl);
            }
            setHeader(getString(R.string.ddtube_subscriptions_header, channels.size()));
            if (channels.isEmpty()) {
                showEmpty(R.drawable.ddtube_nav_subscriptions, getString(R.string.ddtube_subscriptions_empty));
            } else {
                showSelector(channels, 0);
                loadMoreShelves();
            }
        });
    }

    @Nullable
    @Override
    protected Observable<List<DDTubeData.Shelf>> moreShelves() {
        return DDTubeData.subscriptionShelves(getString(R.string.ddtube_subscriptions_latest));
    }

    @Nullable
    @Override
    protected String iconFor(DDTubeData.Shelf shelf) {
        return shelf.channelId != null ? mAvatars.get(shelf.channelId) : null;
    }

    @Nullable
    @Override
    protected Observable<List<Video>> shelfFor(int index, Object item) {
        Video channel = (Video) item;
        return channel.channelId != null ? DDTubeData.channelVideos(channel.channelId) : null;
    }

    @Override
    protected CharSequence shelfTitleFor(int index, Object item) {
        return ((Video) item).getTitle();
    }

    @Override
    protected CharSequence emptyMessageFor(int index, Object item) {
        return getString(R.string.ddtube_channel_empty, ((Video) item).getTitle());
    }
}
