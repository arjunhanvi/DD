package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.leanback.widget.HeaderItem;
import androidx.leanback.widget.ListRow;
import androidx.leanback.widget.PageRow;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.RowHeaderPresenter;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.misc.DDTubeFlags;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

public class IconHeaderItemPresenter extends RowHeaderPresenter {
    private static final String TAG = IconHeaderItemPresenter.class.getSimpleName();
    /** Below this select level the rail label is taken out of the draw pass entirely. */
    private static final float LABEL_VISIBILITY_THRESHOLD = 0.01f;
    /** Select level at which a row is treated as the current section. */
    private static final float PILL_THRESHOLD = 0.5f;
    private float mUnselectedAlpha;
    private final int mResId;
    private final String mIconUrl;
    private Drawable mDefaultIcon;

    public IconHeaderItemPresenter(int resId, String iconUrl) {
        mResId = resId;
        mIconUrl = iconUrl;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup viewGroup) {
        mUnselectedAlpha = viewGroup.getResources()
                .getFraction(R.fraction.lb_browse_header_unselect_alpha, 1, 1);
        LayoutInflater inflater = (LayoutInflater) viewGroup.getContext()
                .getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        mDefaultIcon = new ColorDrawable(ContextCompat.getColor(viewGroup.getContext(), R.color.lb_grey));

        View view = inflater.inflate(R.layout.icon_header_item, null);
        // DDTube: every entry spans the rail, so the selected pill has one width like
        // the account and Search pills. Inflated without a parent, the row had no
        // layout params and wrapped its content: on the emulator the Home pill ended
        // after its label while Music (with its separator) spanned the rail.
        view.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        // DDTube: no half-opacity for inactive entries. Inactive icons and labels are
        // bright white on black; only the selected pill changes colour.

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(Presenter.ViewHolder viewHolder, Object item) {
        HeaderItem headerItem;

        if (item instanceof PageRow) {
            headerItem = ((PageRow) item).getHeaderItem();
        } else {
            headerItem = ((ListRow) item).getHeaderItem();
        }

        View rootView = viewHolder.view;
        rootView.setFocusable(true);

        spanRail(rootView);

        ImageView iconView = rootView.findViewById(R.id.header_icon);
        if (iconView != null) {
            if (mIconUrl != null) {
                Glide.with(rootView.getContext())
                        .load(mIconUrl)
                        .apply(ViewUtil.glideOptions().error(mDefaultIcon))
                        .listener(mErrorListener)
                        .into(iconView);

                //ViewUtil.makeMonochrome(iconView);
            } else {
                Drawable icon = mResId > 0 ? ContextCompat.getDrawable(rootView.getContext(), mResId) : mDefaultIcon;
                iconView.setImageDrawable(icon);
            }
        }

        TextView label = rootView.findViewById(R.id.header_label);
        if (label != null) {
            label.setText(headerItem.getName());
        }

        // DDTube: separator above Music (end of Home / Shorts / Subscriptions /
        // Library), larger gap above Settings.
        long id = headerItem.getId();
        View divider = rootView.findViewById(R.id.ddtube_nav_divider);
        if (divider != null) {
            divider.setVisibility(id == com.liskovsoft.mediaserviceinterfaces.data.MediaGroup.TYPE_MUSIC ? View.VISIBLE : View.GONE);
        }
        View gap = rootView.findViewById(R.id.ddtube_nav_gap);
        if (gap != null) {
            gap.setVisibility(id == com.liskovsoft.mediaserviceinterfaces.data.MediaGroup.TYPE_SETTINGS ? View.VISIBLE : View.GONE);
        }

        // DDTube: a row can be bound before any focus event has fired, so the rail
        // state has to be applied here too. Without this the labels stay at their
        // inflated alpha of 1 and the rail never looks collapsed.
        if (DDTubeFlags.NAV_RAIL_ENABLED) {
            applyRailLabelState(rootView, sRailExpanded);
        }
    }

    /**
     * DDTube: shared expanded/collapsed state for the navigation rail.
     *
     * <p>Static because every section builds its own presenter instance, yet the rail
     * is one piece of UI whose state they must all agree on.
     */
    private static volatile boolean sRailExpanded;

    public static void setRailExpanded(boolean expanded) {
        sRailExpanded = expanded;
    }

    public static boolean isRailExpanded() {
        return sRailExpanded;
    }

    private static void applyRailLabelState(View rootView, boolean expanded) {
        View label = rootView.findViewById(R.id.header_label);

        if (label != null) {
            label.setAlpha(expanded ? 1f : 0f);
            label.setVisibility(expanded ? View.VISIBLE : View.INVISIBLE);
        }
    }

    @Override
    public void onUnbindViewHolder(Presenter.ViewHolder viewHolder) {
        // NOP
    }

    // TODO: This is a temporary fix. Remove me when leanback onCreateViewHolder no longer sets the
    // mUnselectAlpha, and also assumes the xml inflation will return a RowHeaderView.
    @Override
    protected void onSelectLevelChanged(RowHeaderPresenter.ViewHolder holder) {
        // DDTube: full opacity always (see onCreateViewHolder).
        holder.view.setAlpha(1f);
        spanRail(holder.view);

        // Kept on the row so refreshRail() can re-apply the pill when the rail opens
        // or closes without waiting for leanback to report a select-level change.
        rowOf(holder.view).setTag(R.id.header_icon, holder.getSelectLevel());

        // DDTube: drive the collapsible navigation rail from the same select level.
        if (DDTubeFlags.NAV_RAIL_ENABLED) {
            applyRailSelectLevel(holder.view, holder.getSelectLevel());
        }
    }

    /**
     * DDTube: YouTube TV-style rail. The icon column stays put while the label fades
     * in as the header gains focus.
     *
     * <p>Uses alpha plus VISIBLE/INVISIBLE deliberately -- never GONE, and never a
     * LayoutParams width change -- so expanding the rail costs no measure/layout pass
     * and cannot drop frames during D-pad navigation. The sidebar container is already
     * wide enough ({@code lb_browse_headers_width} is 270dp), so the revealed label
     * overlays the rows area instead of reflowing it, which is how the official app
     * behaves.
     */
    private void applyRailSelectLevel(View rootView, float selectLevel) {
        TextView label = rootView.findViewById(R.id.header_label);

        // Labels follow the rail's expanded state, not the per-row select level:
        // the rail is collapsed whenever focus is in the content, regardless of
        // which section happens to be selected.
        applyRailLabelState(rootView, sRailExpanded);

        // The near-white pill belongs to the EXPANDED rail. Drawn on the collapsed
        // icon column it would be clipped into a lopsided stub at the panel's right
        // edge; the reference shows the selected icon simply at full brightness there.
        View row = rowOf(rootView);
        applySelectedPillStatic(row, label, pillState(row, selectLevel));
    }

    /**
     * DDTube: re-applies label and pill state to every visible sidebar row.
     *
     * <p>Called by BrowseFragment when the rail opens or closes. Leanback only reports
     * select-level changes when focus moves between rows, not when the rail itself
     * changes state, so without this the rows would keep showing the previous state
     * until the user moved focus.
     */
    public static void refreshRail(androidx.leanback.widget.VerticalGridView grid) {
        if (grid == null) {
            return;
        }

        for (int i = 0; i < grid.getChildCount(); i++) {
            View child = grid.getChildAt(i);
            View row = child.findViewById(R.id.header_icon) != null
                    ? (View) child.findViewById(R.id.header_icon).getParent() : null;

            if (row == null) {
                continue;
            }

            applyRailLabelState(row, sRailExpanded);

            Object level = row.getTag(R.id.header_icon);
            float selectLevel = level instanceof Float ? (Float) level : 0f;

            applySelectedPillStatic(row, row.findViewById(R.id.header_label), pillState(row, selectLevel));
        }
    }

    /**
     * DDTube: draws the selected navigation row as a near-white pill with a dark icon
     * and label, per the reference screenshots.
     *
     * <p>Only a background drawable, a colour filter and a text colour change, so
     * nothing is re-measured as selection moves between rows.
     */
    /**
     * DDTube: leanback wraps each entry in a FrameLayout created without layout params,
     * so it wrapped its content and the selected pill stopped after the label. Widen
     * the wrapper once the grid has given it its own (GridLayoutManager) params; never
     * replace them - a foreign LayoutParams type crashes the grid's layout pass.
     */
    private static void spanRail(View root) {
        if (root.getParent() instanceof View) {
            View wrapper = (View) root.getParent();
            ViewGroup.LayoutParams lp = wrapper.getLayoutParams();
            if (lp != null && lp.width != ViewGroup.LayoutParams.MATCH_PARENT) {
                lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
                wrapper.setLayoutParams(lp);
            }
        }
    }

    /** The horizontal row inside an entry; the pill belongs on it, not on the root. */
    private static View rowOf(View root) {
        View row = root.findViewById(R.id.ddtube_nav_row);
        return row != null ? row : root;
    }

    private static final int PILL_NONE = 0;
    private static final int PILL_SELECTED = 1;
    private static final int PILL_CURRENT = 2;

    /**
     * DDTube: which pill a row shows. The focused section gets the white pill. When
     * focus is elsewhere in the rail (the account row or Search), the current section
     * keeps a dark pill so it stays clear where you are - leanback drops the selection
     * highlight as soon as its list loses focus.
     */
    private static int pillState(View row, float selectLevel) {
        if (!sRailExpanded) {
            return PILL_NONE;
        }
        if (selectLevel >= PILL_THRESHOLD) {
            return PILL_SELECTED;
        }
        View child = row;
        while (child.getParent() instanceof View
                && !(child.getParent() instanceof androidx.leanback.widget.VerticalGridView)) {
            child = (View) child.getParent();
        }
        if (child.getParent() instanceof androidx.leanback.widget.VerticalGridView) {
            androidx.leanback.widget.VerticalGridView grid = (androidx.leanback.widget.VerticalGridView) child.getParent();
            if (!grid.hasFocus() && grid.getSelectedPosition() == grid.getChildAdapterPosition(child)) {
                return PILL_CURRENT;
            }
        }
        return PILL_NONE;
    }

    private static void applySelectedPillStatic(View rootView, View labelView, int state) {
        TextView label = labelView instanceof TextView ? (TextView) labelView : null;
        Context context = rootView.getContext();

        rootView.setBackgroundResource(state == PILL_SELECTED ? R.drawable.ddtube_nav_selected_pill
                : state == PILL_CURRENT ? R.drawable.ddtube_nav_current_pill : 0);

        int tint = ContextCompat.getColor(context,
                state == PILL_SELECTED ? R.color.ddtube_background : R.color.ddtube_text_primary);

        ImageView icon = rootView.findViewById(R.id.header_icon);

        if (icon != null) {
            icon.setColorFilter(tint);
        }

        if (label != null) {
            label.setTextColor(tint);
        }
    }

    private final RequestListener<Drawable> mErrorListener = new RequestListener<Drawable>() {
        @Override
        public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {
            Log.e(TAG, "Glide load failed: " + e);
            return false;
        }

        @Override
        public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {
            return false;
        }
    };
}
