package com.liskovsoft.smartyoutubetv2.tv.presenter;

import androidx.leanback.widget.BaseGridView;
import androidx.leanback.widget.HorizontalGridView;
import androidx.leanback.widget.ListRowPresenter;
import androidx.leanback.widget.RowPresenter;
import androidx.leanback.widget.RowHeaderPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

public class CustomListRowPresenter extends ListRowPresenter {
    public CustomListRowPresenter() {
        super(ViewUtil.FOCUS_ZOOM_FACTOR, ViewUtil.FOCUS_DIMMER_ENABLED);
        setSelectEffectEnabled(ViewUtil.ROW_SELECT_EFFECT_ENABLED);
        // DDTube: no drop shadow under focused cards. Leanback's shadow overlay drew a
        // dark box around the card's transparent metadata area on focus (visible on
        // the emulator); the reference has a white outline and nothing else.
        setShadowEnabled(false);

        // DDTube: shelf headings from our own layout, with leanback's select
        // animation off. That animation fades the heading of every shelf that does not
        // hold focus, which is why headings rendered grey; the reference keeps them
        // white.
        setHeaderPresenter(new RowHeaderPresenter(R.layout.ddtube_row_header, false));
    }

    /**
     * DDTube: keep the focused card at the left edge of the shelf.
     *
     * <p>Leanback aligns the focused item near the middle of the row. With the shelf
     * cards at their measured 358dp, moving right scrolled the row so the previous
     * card slid under the navigation rail and was cut in half (seen on the emulator).
     * YouTube TV instead pins the focused card at the content edge and lets the rest
     * of the row follow. BOTH_EDGE keeps the first card from scrolling away and stops
     * the last cards from leaving empty space on the right.
     */
    @Override
    protected void initializeRowViewHolder(RowPresenter.ViewHolder holder) {
        super.initializeRowViewHolder(holder);

        HorizontalGridView grid = ((ListRowPresenter.ViewHolder) holder).getGridView();

        grid.setWindowAlignment(BaseGridView.WINDOW_ALIGN_BOTH_EDGE);
        grid.setWindowAlignmentOffsetPercent(0f);
        grid.setWindowAlignmentOffset(grid.getPaddingLeft());
        grid.setItemAlignmentOffsetPercent(0f);
        grid.setItemAlignmentOffset(0);
    }
}
