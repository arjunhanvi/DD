/*
 * Copyright (C) 2014 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */
package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tooltips;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewGroup.LayoutParams;
import android.view.accessibility.AccessibilityEvent;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.leanback.R;
import androidx.leanback.widget.Action;
import androidx.leanback.widget.PlaybackControlsRow;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.PresenterSelector;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.PaddingAction;

/**
 * Displays primary and secondary controls for a {@link PlaybackControlsRow}.
 *
 * Binds to items of type {@link Action}.
 */
public class ControlButtonPresenterSelector extends PresenterSelector {
    private final ControlButtonPresenter mPrimaryPresenter =
            new ControlButtonPresenter(R.layout.lb_control_button_primary, false);
    private final ControlButtonPresenter mSecondaryPresenter =
            new ControlButtonPresenter(R.layout.lb_control_button_secondary, true);
    private final Presenter[] mPresenters = new Presenter[]{mPrimaryPresenter};

    public ControlButtonPresenterSelector(boolean tooltipsEnabled) {
        mPrimaryPresenter.tooltipsEnabled = mSecondaryPresenter.tooltipsEnabled = tooltipsEnabled;
    }

    /**
     * Returns the presenter for primary controls.
     */
    public Presenter getPrimaryPresenter() {
        return mPrimaryPresenter;
    }

    /**
     * Returns the presenter for secondary controls.
     */
    public Presenter getSecondaryPresenter() {
        return mSecondaryPresenter;
    }

    /**
     * Always returns the presenter for primary controls.
     */
    @Override
    public Presenter getPresenter(Object item) {
        return mPrimaryPresenter;
    }

    @Override
    public Presenter[] getPresenters() {
        return mPresenters;
    }

    static class ActionViewHolder extends Presenter.ViewHolder {
        ImageView mIcon;
        TextView mLabel;
        View mFocusableView;

        public ActionViewHolder(View view) {
            super(view);
            mIcon = (ImageView) view.findViewById(R.id.icon);
            mLabel = (TextView) view.findViewById(R.id.label);
            mFocusableView = view.findViewById(R.id.button);
        }
    }

    public static class ControlButtonPresenter extends Presenter {
        private int mLayoutResourceId;
        private boolean tooltipsEnabled;
        /** True for the smaller right-hand action group, false for the centre transport. */
        private final boolean mIsSecondary;

        ControlButtonPresenter(int layoutResourceId, boolean isSecondary) {
            mLayoutResourceId = layoutResourceId;
            mIsSecondary = isSecondary;
        }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(mLayoutResourceId, parent, false);
            return new ActionViewHolder(v);
        }

        // Used inside: com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.ControlBarPresenter.ViewHolder.bindControlToAction()
        // Restore focus: com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.ControlBar.onRequestFocusInDescendants()
        @Override
        public void onBindViewHolder(ViewHolder viewHolder, Object item) {
            Action action = (Action) item;
            ActionViewHolder vh = (ActionViewHolder) viewHolder;

            vh.mIcon.setImageDrawable(action.getIcon());
            if (action instanceof PaddingAction) {
                int padding = ((PaddingAction) action).getPadding();
                if (padding > 0) {
                    vh.mIcon.setPadding(padding, padding, padding, padding);
                }
            }
            if (vh.mLabel != null) {
                if (action.getIcon() == null) {
                    vh.mLabel.setText(action.getLabel1());
                } else {
                    vh.mLabel.setText(null);
                }
            }
            // DDTube: YouTube TV gives the play control its own, larger circle and
            // names the focused control underneath it. The size is applied on every
            // bind, not only for play/pause: ControlBarPresenter reuses view holders
            // by position, so a recycled view would otherwise keep the wrong size.
            applyControlSize(vh, action instanceof PlaybackControlsRow.PlayPauseAction, getImagePadding(action));
            applyFocusDecoration(vh, action);

            CharSequence contentDescription = TextUtils.isEmpty(action.getLabel2())
                    ? action.getLabel1() : action.getLabel2();
            if (!TextUtils.equals(vh.mFocusableView.getContentDescription(), contentDescription)) {
                vh.mFocusableView.setContentDescription(contentDescription);
                vh.mFocusableView.sendAccessibilityEvent(
                        AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED);

                // MOD: enable control tooltips
                // DDTube: not for controls that carry their own label under the
                // circle - the label already names the focused control, and the
                // tooltip helper installs its own focus listener over the one that
                // inverts the glyph. Play/pause re-attached it on every state change
                // (its description flips Play/Pause), so on the emulator the focused
                // play button drew a white glyph on a white circle under a duplicate
                // "Pause" tooltip.
                if (tooltipsEnabled && vh.mLabel == null) {
                    TooltipCompatHandler.setTooltipText(vh.mFocusableView, action.getLabel1());
                }
            }
        }

        @Override
        public void onUnbindViewHolder(ViewHolder viewHolder) {
            ActionViewHolder vh = (ActionViewHolder) viewHolder;
            vh.mIcon.setImageDrawable(null);
            if (vh.mLabel != null) {
                vh.mLabel.setText(null);
                vh.mLabel.setVisibility(View.INVISIBLE);
            }
            vh.mFocusableView.setContentDescription(null);
            vh.mFocusableView.setOnFocusChangeListener(null);
        }

        /**
         * DDTube: sizes the control's circle.
         *
         * <p>The play control is the one action YouTube TV singles out, so it gets a
         * larger disc than its neighbours. Everything else gets its group's size: the
         * centre transport group is larger than the right-hand action group.
         */
        /**
         * DDTube: the inset an action asks for when its icon is an image rather than a
         * glyph - the loaded channel avatar (ChannelAction sets a 3 px padding once
         * Glide has delivered it). Returns -1 for ordinary glyphs.
         */
        private static int getImagePadding(Action action) {
            if (action instanceof PaddingAction && ((PaddingAction) action).getPadding() > 0) {
                return ((PaddingAction) action).getPadding();
            }
            return -1;
        }

        private void applyControlSize(ActionViewHolder vh, boolean isPlayPause, int imagePadding) {
            Context context = vh.view.getContext();

            int sizeRes;
            int insetRes;

            if (isPlayPause) {
                sizeRes = com.liskovsoft.smartyoutubetv2.tv.R.dimen.ddtube_control_button_size_play;
                insetRes = com.liskovsoft.smartyoutubetv2.tv.R.dimen.ddtube_control_icon_inset_play;
            } else if (mIsSecondary) {
                sizeRes = com.liskovsoft.smartyoutubetv2.tv.R.dimen.ddtube_control_button_size_small;
                insetRes = com.liskovsoft.smartyoutubetv2.tv.R.dimen.ddtube_control_icon_inset_small;
            } else {
                sizeRes = com.liskovsoft.smartyoutubetv2.tv.R.dimen.ddtube_control_button_size;
                insetRes = com.liskovsoft.smartyoutubetv2.tv.R.dimen.ddtube_control_icon_inset;
            }

            int size = context.getResources().getDimensionPixelSize(sizeRes);
            int inset = context.getResources().getDimensionPixelSize(insetRes);

            LayoutParams params = vh.mFocusableView.getLayoutParams();

            if (params != null && (params.width != size || params.height != size)) {
                params.width = size;
                params.height = size;
                vh.mFocusableView.setLayoutParams(params);
            }
            // The glyph is laid over the circle at the circle's size; see
            // lb_control_button_secondary.xml for why it cannot be match_parent.
            LayoutParams iconParams = vh.mIcon.getLayoutParams();
            if (iconParams != null && (iconParams.width != size || iconParams.height != size)) {
                iconParams.width = size;
                iconParams.height = size;
                vh.mIcon.setLayoutParams(iconParams);
            }

            // A glyph gets the group's inset. An image (the channel avatar) gets the
            // small padding its action asked for, so it fills the circle the way the
            // reference shows the avatar, instead of shrinking to glyph size.
            int padding = imagePadding >= 0 ? imagePadding : inset;
            if (vh.mIcon.getPaddingLeft() != padding) {
                vh.mIcon.setPadding(padding, padding, padding, padding);
            }
        }

        /**
         * DDTube: inverts the glyph and reveals the label while the control holds focus.
         *
         * <p>The circle flips to near-white through a background selector, but a
         * selector cannot reach the icon, which is a sibling ImageView, nor the label,
         * which has to appear rather than change colour. Both are driven from this one
         * focus callback so they can never disagree.
         */
        private void applyFocusDecoration(final ActionViewHolder vh, Action action) {
            CharSequence label = TextUtils.isEmpty(action.getLabel1())
                    ? action.getLabel2() : action.getLabel1();

            if (vh.mLabel != null) {
                // Set unconditionally. The label is laid out at all times and merely
                // hidden, so the control row keeps a constant height as focus moves
                // along it instead of nudging the timeline up and down.
                vh.mLabel.setText(label);
            }

            // An image icon (the channel avatar) is never tinted: a colour filter
            // would turn the photo into a dark silhouette on the white focus circle.
            final boolean tintOnFocus = getImagePadding(action) < 0;
            applyFocusState(vh, vh.mFocusableView.hasFocus(), tintOnFocus);

            vh.mFocusableView.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                @Override
                public void onFocusChange(View v, boolean hasFocus) {
                    applyFocusState(vh, hasFocus, tintOnFocus);
                }
            });
        }

        private static void applyFocusState(ActionViewHolder vh, boolean hasFocus, boolean tintOnFocus) {
            Context context = vh.view.getContext();

            // Tint only while focused, and clear it otherwise rather than forcing
            // white. Toggle actions -- thumbs up, thumbs down, repeat, shuffle --
            // carry their activated state as a colour baked into the drawable by
            // PlaybackControlsRow.getIconHighlightColor(). Overwriting that with a
            // flat white would make an active like indistinguishable from an
            // inactive one.
            if (hasFocus && tintOnFocus) {
                vh.mIcon.setColorFilter(ContextCompat.getColor(
                        context, com.liskovsoft.smartyoutubetv2.tv.R.color.ddtube_background));
            } else {
                vh.mIcon.clearColorFilter();
            }

            if (vh.mLabel != null) {
                boolean show = hasFocus && !TextUtils.isEmpty(vh.mLabel.getText());
                vh.mLabel.setVisibility(show ? View.VISIBLE : View.INVISIBLE);
            }
        }

        @Override
        public void setOnClickListener(ViewHolder viewHolder,
                                       View.OnClickListener listener) {
            ((ActionViewHolder) viewHolder).mFocusableView.setOnClickListener(listener);
        }

        public void setOnLongClickListener(ViewHolder viewHolder,
                                       View.OnLongClickListener listener) {
            ((ActionViewHolder) viewHolder).mFocusableView.setOnLongClickListener(listener);
        }
    }
}
