package com.liskovsoft.smartyoutubetv2.tv.ui.browse.ddtube;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.leanback.widget.Presenter;
import com.bumptech.glide.Glide;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

/** DDTube: presenters for the Library category tiles and the Subscriptions channel chips. */
final class DDTubeSelectorPresenters {
    private DDTubeSelectorPresenters() {
    }

    /** A Library category: navigation, not content - its shelf comes from real data. */
    static final class Category {
        final int titleRes;
        final int iconRes;

        Category(int titleRes, int iconRes) {
            this.titleRes = titleRes;
            this.iconRes = iconRes;
        }
    }

    static final class CategoryTilePresenter extends Presenter {
        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.ddtube_category_tile, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(ViewHolder viewHolder, Object item) {
            Category category = (Category) item;
            ImageView icon = viewHolder.view.findViewById(R.id.ddtube_tile_icon);
            TextView label = viewHolder.view.findViewById(R.id.ddtube_tile_label);
            icon.setImageDrawable(ContextCompat.getDrawable(viewHolder.view.getContext(), category.iconRes));
            label.setText(category.titleRes);
        }

        @Override
        public void onUnbindViewHolder(ViewHolder viewHolder) {
            // nothing to release
        }
    }

    static final class ChannelChipPresenter extends Presenter {
        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.ddtube_channel_chip, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(ViewHolder viewHolder, Object item) {
            Video channel = (Video) item;
            ImageView avatar = viewHolder.view.findViewById(R.id.ddtube_chip_avatar);
            TextView name = viewHolder.view.findViewById(R.id.ddtube_chip_name);
            name.setText(channel.getTitle());
            String url = channel.cardImageUrl;
            if (url != null) {
                Glide.with(viewHolder.view.getContext())
                        .load(url)
                        .apply(ViewUtil.glideOptions())
                        .circleCrop()
                        .into(avatar);
            } else {
                avatar.setImageResource(R.drawable.ddtube_nav_avatar);
            }
        }

        @Override
        public void onUnbindViewHolder(ViewHolder viewHolder) {
            ImageView avatar = viewHolder.view.findViewById(R.id.ddtube_chip_avatar);
            avatar.setImageDrawable(null);
        }
    }
}
