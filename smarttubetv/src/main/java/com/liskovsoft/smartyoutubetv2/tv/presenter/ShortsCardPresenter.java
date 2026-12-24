package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.content.Context;
import android.util.Pair;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper;

public class ShortsCardPresenter extends VideoCardPresenter {
    @Override
    protected Pair<Integer, Integer> getCardDimensPx(Context context) {
        if (isShelfMode()) {
            // DDTube: a Shorts shelf shows about five and a half 9:16 cards at 1920 px,
            // fixed size, the half card signalling that the row scrolls. See dimens.xml.
            float scale = MainUIData.instance(context).getVideoGridScale();
            return new Pair<>(
                    (int) (context.getResources().getDimensionPixelSize(R.dimen.ddtube_shorts_shelf_card_width) * scale),
                    (int) (context.getResources().getDimensionPixelSize(R.dimen.ddtube_shorts_shelf_card_height) * scale));
        }

        return GridFragmentHelper.getCardDimensPx(context, R.dimen.shorts_card_width, R.dimen.shorts_card_height, MainUIData.instance(context).getVideoGridScale());
    }

    @Override
    public void onBindViewHolder(androidx.leanback.widget.Presenter.ViewHolder viewHolder, Object item) {
        super.onBindViewHolder(viewHolder, item);

        // DDTube: Shorts art is shown full-bleed, without the "SHORTS" text badge the
        // upstream card painted over the corner of every image. The 9:16 shape already
        // says what it is. Live and new-content badges are kept.
        if (item instanceof com.liskovsoft.smartyoutubetv2.common.app.models.data.Video) {
            com.liskovsoft.smartyoutubetv2.common.app.models.data.Video video =
                    (com.liskovsoft.smartyoutubetv2.common.app.models.data.Video) item;
            com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview.ComplexImageCardView card =
                    (com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview.ComplexImageCardView) viewHolder.view;
            if (video.isShorts && !video.isLive && !video.hasNewContent) {
                card.setBadgeText(null);
            }
            // One line of metadata under a Short: the title carries it.
            card.setContentLinesNum(1);
        }
    }

    /**
     * DDTube: the ordinary thumbnail of a Short is a landscape picture with black bars.
     * YouTube keeps the upright original under "oar2" (original aspect ratio).
     */
    @Override
    protected String getImageUrl(com.liskovsoft.smartyoutubetv2.common.app.models.data.Video video) {
        String url = video.cardImageUrl;
        boolean landscape = url != null && url.contains("ytimg.com/vi") && url.contains("default.");
        return video.isShorts && video.videoId != null && landscape
                ? "https://i.ytimg.com/vi/" + video.videoId + "/oar2.jpg" : super.getImageUrl(video);
    }

    @Override
    public ShortsCardPresenter setShelfMode(boolean shelfMode) {
        super.setShelfMode(shelfMode);
        return this;
    }
}
