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
    public ShortsCardPresenter setShelfMode(boolean shelfMode) {
        super.setShelfMode(shelfMode);
        return this;
    }
}
