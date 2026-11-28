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
        view.setAlpha(mUnselectedAlpha); // Initialize icons to be at half-opacity.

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

        // DDTube: a row can be bound before any focus event has fired, so the rail
        // state has to be applied here too. Without this the labels stay at their
        // inflated alpha of 1 and the rail never looks collapsed.
        if (DDTubeFlags.NAV_RAIL_ENABLED) {
            applyRailLabelState(rootView, sRailExpanded);
        }

        applyDivider(rootView, headerItem.getId());
    }

    /**
     * DDTube: shared id of the one sidebar row that carries a divider above it.
     *
     * <p>Static for the same reason {@link #sRailExpanded} is: every section builds
     * its own presenter instance, but the divider is a property of the sidebar as a
     * whole. {@code BrowseFragment} recomputes it whenever the section list changes,
     * because the order is the user's to rearrange and a fixed position would land in
     * the wrong place for anyone who has.
     */
    private static volatile long sDividerSectionId = -1;

    public static void setDividerSectionId(long sectionId) {
        sDividerSectionId = sectionId;
    }

    private static void applyDivider(View rootView, long sectionId) {
        View divider = rootView.findViewById(R.id.ddtube_nav_divider);

        if (divider != null) {
            divider.setVisibility(sectionId == sDividerSectionId && sDividerSectionId != -1
                    ? View.VISIBLE : View.GONE);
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
        holder.view.setAlpha(mUnselectedAlpha + holder.getSelectLevel() *
                (1.0f - mUnselectedAlpha));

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

        applySelectedPill(rootView, label, selectLevel >= PILL_THRESHOLD);
    }

    /**
     * DDTube: draws the selected navigation row as a near-white pill with a dark icon
     * and label, per the reference screenshots.
     *
     * <p>Only a background drawable, a colour filter and a text colour change, so
     * nothing is re-measured as selection moves between rows.
     */
    private void applySelectedPill(View rootView, TextView label, boolean selected) {
        Context context = rootView.getContext();

        // Paint the row, never the root: the root also holds the divider and the gap
        // around it, and a pill drawn there would swallow both.
        View row = rootView.findViewById(R.id.ddtube_nav_row);
        View pillTarget = row != null ? row : rootView;

        pillTarget.setBackgroundResource(selected ? R.drawable.ddtube_nav_selected_pill : 0);

        int tint = ContextCompat.getColor(context,
                selected ? R.color.ddtube_background : R.color.ddtube_text_primary);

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
