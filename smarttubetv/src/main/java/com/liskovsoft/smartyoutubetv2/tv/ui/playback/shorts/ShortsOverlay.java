package com.liskovsoft.smartyoutubetv2.tv.ui.playback.shorts;

import android.content.Context;
import android.content.res.ColorStateList;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.bumptech.glide.Glide;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerUI;
import com.liskovsoft.smartyoutubetv2.common.misc.MetadataFormatter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

/**
 * DDTube: everything drawn around a playing Short, and the remote while one plays.
 *
 * <pre>
 *   information  |  the Short (full height)  |  actions, one above the other
 * </pre>
 * Both sides are placed from the real picture rectangle, so nothing covers the video,
 * whatever its shape. One of three places is selected:
 * <ul>
 *     <li>the video (where every Short starts): UP/DOWN change the Short, OK pauses,
 *         RIGHT goes to the actions, LEFT to the information;</li>
 *     <li>the actions: UP/DOWN move, OK runs, LEFT goes back to the video. They open on
 *         Comments, so a stray OK can neither like nor subscribe;</li>
 *     <li>the information: OK opens the full description, RIGHT goes back.</li>
 * </ul>
 * BACK is never taken: it leaves the Short.
 */
public final class ShortsOverlay {
    /** What the overlay needs from the player. */
    public interface Host {
        void runAction(int actionId);

        void openMenu();

        void playPrevious();

        void playNext();

        void togglePlay();
    }

    private enum Place { VIDEO, ACTIONS, INFO }

    private static final float PORTRAIT = 9f / 16f;

    private final Host mHost;
    private final Context mContext;
    private final ViewGroup mRoot;
    private final View mFrame;
    private final View mInfo;
    private final TextView mTitle;
    private final TextView mMeta;
    private final TextView mChannel;
    private final TextView mSubscribed;
    private final ImageView mInfoAvatar;
    private final LinearLayout mActions;
    private final TextView mLabel;
    private Place mPlace = Place.VIDEO;
    private boolean mActive;
    private String mVideoId;
    private int mVideoWidth;
    private int mVideoHeight;
    private View mLastAction;

    /** Returns null if the layout has no Shorts panel. */
    public static ShortsOverlay create(View playerRoot, Host host) {
        ViewGroup root = playerRoot.findViewById(R.id.ddtube_shorts_panel);
        return root != null ? new ShortsOverlay(root, host) : null;
    }

    private ShortsOverlay(ViewGroup root, Host host) {
        mHost = host;
        mRoot = root;
        mContext = root.getContext();
        mFrame = root.findViewById(R.id.ddtube_shorts_frame);
        mInfo = root.findViewById(R.id.ddtube_shorts_info);
        mTitle = root.findViewById(R.id.ddtube_shorts_title);
        mMeta = root.findViewById(R.id.ddtube_shorts_meta);
        mChannel = root.findViewById(R.id.ddtube_shorts_channel);
        mSubscribed = root.findViewById(R.id.ddtube_shorts_subscribed);
        mInfoAvatar = root.findViewById(R.id.ddtube_shorts_info_avatar);
        mActions = root.findViewById(R.id.ddtube_shorts_actions);
        mLabel = root.findViewById(R.id.ddtube_shorts_action_label);

        bind(R.id.ddtube_shorts_avatar, R.id.action_channel);
        bind(R.id.ddtube_shorts_subscribe, R.id.action_subscribe);
        bind(R.id.ddtube_shorts_like, R.id.action_thumbs_up);
        bind(R.id.ddtube_shorts_dislike, R.id.action_thumbs_down);
        bind(R.id.ddtube_shorts_comments, R.id.action_chat);
        bind(R.id.ddtube_shorts_save, R.id.action_playlist_add);
        bind(R.id.ddtube_shorts_more, 0);
        mInfo.setOnClickListener(v -> {
            mLastAction = v;
            mHost.runAction(R.id.action_info);
        });
        setFocusable(Place.VIDEO);
        mRoot.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol || b - t != ob - ot) {
                v.post(this::place);
            }
        });
    }

    private void bind(int viewId, int actionId) {
        ImageView view = mRoot.findViewById(viewId);
        view.setOnClickListener(v -> {
            mLastAction = v;
            if (actionId == 0) {
                mHost.openMenu();
            } else {
                mHost.runAction(actionId);
            }
        });
        view.setOnFocusChangeListener((v, hasFocus) -> showLabel(hasFocus ? v : null));
    }

    // ------------------------------------------------------------------ content

    public boolean isActive() {
        return mActive;
    }

    /** Shows the overlay for a Short and hides it for anything else. */
    public void setVideo(Video video) {
        mActive = video != null && video.isShorts;
        mRoot.setVisibility(mActive ? View.VISIBLE : View.GONE);
        if (!mActive) {
            mVideoId = null;
            return;
        }
        if (!Helpers.equals(video.videoId, mVideoId)) {
            // Later updates of the same Short (its metadata arriving) must not take
            // focus away from what the viewer is doing.
            mVideoId = video.videoId;
            mVideoWidth = 0;
            mVideoHeight = 0;
            mLastAction = null;
            setToggle(R.id.ddtube_shorts_like, false);
            setToggle(R.id.ddtube_shorts_dislike, false);
            setChannelIcon(null);
            select(Place.VIDEO);
        }
        mTitle.setText(video.getTitle());
        String channel = video.getAuthor();
        mChannel.setText(channel);
        CharSequence details = video.getSecondTitleFull();
        String meta = details != null ? MetadataFormatter.withoutChannel(
                MetadataFormatter.normalize(details.toString(), System.currentTimeMillis()), channel) : null;
        mMeta.setText(meta);
        mMeta.setVisibility(TextUtils.isEmpty(meta) ? View.GONE : View.VISIBLE);
        setSubscribed(video.isSubscribed);
        place();
    }

    /** The size of the picture, once the stream reports it. */
    public void setVideoSize(int width, int height) {
        mVideoWidth = width;
        mVideoHeight = height;
        place();
    }

    /** Shown in place of the title, for example when playback failed. */
    public void setMessage(String message) {
        if (mActive && message != null) {
            mTitle.setText(message);
        }
    }

    public void setButtonState(int buttonId, int state) {
        boolean on = state == PlayerUI.BUTTON_ON;
        if (buttonId == R.id.action_subscribe) {
            setSubscribed(on);
        } else if (buttonId == R.id.action_thumbs_up) {
            setToggle(R.id.ddtube_shorts_like, on);
        } else if (buttonId == R.id.action_thumbs_down) {
            setToggle(R.id.ddtube_shorts_dislike, on);
        }
    }

    public void setChannelIcon(String url) {
        for (ImageView view : new ImageView[]{mRoot.findViewById(R.id.ddtube_shorts_avatar), mInfoAvatar}) {
            if (url != null) {
                view.setImageTintList(null); // a photo is never tinted
                if (view != mInfoAvatar) {
                    view.setPadding(px(R.dimen.ddtube_shorts_photo_inset), px(R.dimen.ddtube_shorts_photo_inset),
                            px(R.dimen.ddtube_shorts_photo_inset), px(R.dimen.ddtube_shorts_photo_inset));
                }
                Glide.with(mContext).load(url).apply(ViewUtil.glideOptions()).circleCrop().into(view);
            } else {
                int inset = view != mInfoAvatar ? px(R.dimen.ddtube_shorts_action_inset) : 0;
                view.setPadding(inset, inset, inset, inset);
                view.setImageResource(R.drawable.ddtube_nav_avatar);
                view.setImageTintList(ContextCompat.getColorStateList(mContext, R.color.ddtube_content_on_surface));
            }
        }
    }

    private void setSubscribed(boolean subscribed) {
        ImageView button = mRoot.findViewById(R.id.ddtube_shorts_subscribe);
        button.setImageResource(subscribed ? R.drawable.ddtube_action_subscribed : R.drawable.ddtube_action_subscribe);
        button.setContentDescription(mContext.getString(subscribed ? R.string.ddtube_shorts_subscribed : R.string.ddtube_shorts_subscribe));
        setToggle(R.id.ddtube_shorts_subscribe, subscribed);
        mSubscribed.setVisibility(subscribed ? View.VISIBLE : View.GONE);
        if (button.isFocused()) {
            showLabel(button);
        }
    }

    /** An active state is DDTube yellow; the focus fill keeps a dark icon either way. */
    private void setToggle(int viewId, boolean on) {
        ImageView view = mRoot.findViewById(viewId);
        view.setImageTintList(on ? new ColorStateList(new int[][]{{android.R.attr.state_focused}, {}},
                new int[]{0xFF000000, ContextCompat.getColor(mContext, R.color.ddtube_brand_yellow)})
                : ContextCompat.getColorStateList(mContext, R.color.ddtube_content_on_surface));
    }

    // ------------------------------------------------------------------ layout

    /** Puts the outline on the picture and both sides next to it. */
    private void place() {
        int width = mRoot.getWidth();
        int height = mRoot.getHeight();
        if (!mActive || width == 0 || height == 0) {
            mRoot.setAlpha(0); // not laid out yet; nothing is drawn in the wrong place
            return;
        }
        mRoot.setAlpha(1);
        float aspect = mVideoWidth > 0 && mVideoHeight > 0 ? mVideoWidth / (float) mVideoHeight : PORTRAIT;
        int pictureWidth = Math.min(width, Math.round(height * aspect));
        int pictureHeight = Math.min(height, Math.round(width / aspect));
        int left = (width - pictureWidth) / 2;
        int gap = px(R.dimen.ddtube_shorts_side_gap);

        FrameLayout.LayoutParams frame = (FrameLayout.LayoutParams) mFrame.getLayoutParams();
        frame.width = pictureWidth;
        frame.height = pictureHeight;
        mFrame.setLayoutParams(frame);

        FrameLayout.LayoutParams actions = (FrameLayout.LayoutParams) mActions.getLayoutParams();
        actions.leftMargin = left + pictureWidth + gap;
        mActions.setLayoutParams(actions);

        int infoWidth = Math.min(px(R.dimen.ddtube_shorts_info_width), left - gap - px(R.dimen.ddtube_shorts_screen_edge));
        mInfo.setVisibility(infoWidth >= px(R.dimen.ddtube_shorts_info_min_width) ? View.VISIBLE : View.INVISIBLE);
        FrameLayout.LayoutParams info = (FrameLayout.LayoutParams) mInfo.getLayoutParams();
        info.width = Math.max(infoWidth, 0);
        info.leftMargin = left - gap - info.width;
        mInfo.setLayoutParams(info);
        updateFrame();
    }

    private void updateFrame() {
        mFrame.setVisibility(mActive && mPlace == Place.VIDEO ? View.VISIBLE : View.INVISIBLE);
    }

    /** Names the focused action beside its icon; nothing is labelled otherwise. */
    private void showLabel(View action) {
        if (action == null) {
            mLabel.setVisibility(View.INVISIBLE);
            return;
        }
        mLabel.setText(action.getContentDescription());
        mLabel.setVisibility(View.VISIBLE);
        mLabel.post(() -> {
            mLabel.setX(mActions.getLeft() + action.getRight() + px(R.dimen.ddtube_space_s));
            mLabel.setY(mActions.getTop() + action.getTop() + (action.getHeight() - mLabel.getHeight()) / 2f);
        });
    }

    private int px(int dimen) {
        return mContext.getResources().getDimensionPixelSize(dimen);
    }

    // ------------------------------------------------------------------ remote

    /** "Show the controls" for a Short means going to its actions. */
    public void focusActions() {
        select(Place.ACTIONS);
    }

    /** Back from Comments, Save or More: focus returns to the button that opened it. */
    public void restoreFocus() {
        View last = mLastAction;
        if (mActive && mPlace != Place.VIDEO && last != null && last.isShown()) {
            last.post(last::requestFocus);
        }
    }

    private void select(Place place) {
        if (place == Place.INFO && mInfo.getVisibility() != View.VISIBLE) {
            return;
        }
        mPlace = place;
        // Controls take focus only while they are the selected place. Android otherwise
        // focuses one on its own and an unasked-for OK would press it.
        setFocusable(place);
        View focused = mRoot.findFocus();
        if (focused != null && !focused.isFocusable()) {
            focused.clearFocus();
        }
        if (place == Place.ACTIONS) {
            mRoot.findViewById(R.id.ddtube_shorts_comments).requestFocus();
        } else if (place == Place.INFO) {
            mInfo.requestFocus();
        }
        updateFrame();
    }

    private void setFocusable(Place place) {
        mInfo.setFocusable(place == Place.INFO);
        for (int i = 0; i < mActions.getChildCount(); i++) {
            mActions.getChildAt(i).setFocusable(place == Place.ACTIONS);
        }
    }

    private void moveInActions(int step) {
        View focused = mActions.findFocus();
        int index = mActions.indexOfChild(focused);
        if (index < 0) {
            focusActions();
            return;
        }
        int next = Math.max(0, Math.min(mActions.getChildCount() - 1, index + step));
        mActions.getChildAt(next).requestFocus();
    }

    /** True if the key was used. Only call while a Short plays. */
    public boolean onKey(KeyEvent event) {
        if (!mActive) {
            return false;
        }
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        boolean pressed = down && event.getRepeatCount() == 0;
        switch (event.getKeyCode()) {
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
                boolean up = event.getKeyCode() == KeyEvent.KEYCODE_DPAD_UP;
                if (mPlace == Place.ACTIONS) {
                    if (down) {
                        moveInActions(up ? -1 : 1);
                    }
                } else if (pressed) {
                    if (up) {
                        mHost.playPrevious();
                    } else {
                        mHost.playNext();
                    }
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (pressed) {
                    if (mPlace == Place.VIDEO) {
                        select(Place.ACTIONS);
                    } else if (mPlace == Place.INFO) {
                        select(Place.VIDEO);
                    }
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (pressed) {
                    if (mPlace == Place.VIDEO) {
                        select(Place.INFO);
                    } else if (mPlace == Place.ACTIONS) {
                        select(Place.VIDEO);
                    }
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                if (pressed) {
                    View focused = mPlace == Place.VIDEO ? null : mRoot.findFocus();
                    if (focused != null) {
                        focused.performClick();
                    } else {
                        mHost.togglePlay();
                    }
                }
                return true;
            default:
                return false;
        }
    }
}
