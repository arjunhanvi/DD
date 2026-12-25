package com.liskovsoft.smartyoutubetv2.tv.ui.browse.ddtube;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.leanback.app.BrowseSupportFragment;
import androidx.leanback.app.BrowseSupportFragment.MainFragmentAdapter;
import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.leanback.widget.HorizontalGridView;
import androidx.leanback.widget.ItemBridgeAdapter;
import androidx.leanback.widget.OnChildViewHolderSelectedListener;
import androidx.leanback.widget.Presenter;
import androidx.recyclerview.widget.RecyclerView;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.YTSignInPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.VideoActionPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.VideoMenuPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.presenter.ShortsCardPresenter;
import com.liskovsoft.smartyoutubetv2.tv.presenter.VideoCardPresenter;
import io.reactivex.Observable;
import io.reactivex.disposables.Disposable;

import java.util.List;

/**
 * DDTube: a page with a horizontal selector on top and a real video shelf for the
 * selected item below - the shared layout of Library (category tiles) and
 * Subscriptions (channel chips).
 *
 * <p>Hosted by the browse screen like any section page (it provides leanback's
 * MainFragmentAdapter). Data comes from the app's content service through
 * {@code DDTubeData}; while loading, signed out, empty or failed, the shelf area shows
 * an honest state with a real action instead of placeholder content.
 */
public abstract class DDTubePageFragment extends Fragment implements BrowseSupportFragment.MainFragmentAdapterProvider {
    private static final String TAG = "DDTubePage";
    private static final long SELECT_DEBOUNCE_MS = 350;

    private final MainFragmentAdapter<Fragment> mMainFragmentAdapter = new MainFragmentAdapter<Fragment>(this) {
        @Override
        public void setEntranceTransitionState(boolean state) {
            // no entrance transition
        }
    };

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private TextView mHeader;
    private HorizontalGridView mSelector;
    private TextView mShelfTitle;
    private HorizontalGridView mShelf;
    private androidx.leanback.widget.VerticalGridView mMore;
    private Disposable mMoreAction;
    private boolean mMoreLoaded;
    private View mState;
    private ImageView mStateIcon;
    private TextView mStateText;
    private Button mStateAction;
    private ProgressBar mProgress;

    private ArrayObjectAdapter mSelectorAdapter;
    private ArrayObjectAdapter mShelfAdapter;
    private Disposable mSelectorAction;
    private Disposable mShelfAction;
    private int mSelectedIndex = -1;
    private int mActiveIndex = -1;
    private Runnable mPendingSelect;

    @Override
    public MainFragmentAdapter<Fragment> getMainFragmentAdapter() {
        return mMainFragmentAdapter;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.ddtube_page, container, false);
        mHeader = root.findViewById(R.id.ddtube_page_header);
        mSelector = root.findViewById(R.id.ddtube_page_selector);
        mShelfTitle = root.findViewById(R.id.ddtube_page_shelf_title);
        mShelf = root.findViewById(R.id.ddtube_page_shelf);
        mState = root.findViewById(R.id.ddtube_page_state);
        mStateIcon = root.findViewById(R.id.ddtube_page_state_icon);
        mStateText = root.findViewById(R.id.ddtube_page_state_text);
        mStateAction = root.findViewById(R.id.ddtube_page_state_action);
        mProgress = root.findViewById(R.id.ddtube_page_progress);
        mMore = root.findViewById(R.id.ddtube_page_more);
        setupMoreRows(root);

        mSelector.setHorizontalSpacing(getResources().getDimensionPixelSize(R.dimen.ddtube_tile_gap));
        mShelf.setHorizontalSpacing(getResources().getDimensionPixelSize(R.dimen.ddtube_shelf_card_gap));
        // Keep the focused item at the left content edge, like the shelves on Home.
        for (HorizontalGridView grid : new HorizontalGridView[]{mSelector, mShelf}) {
            // Without an explicit row height a wrap_content leanback grid takes all the
            // remaining height (seen on the emulator: the state below was pushed off
            // screen).
            grid.setRowHeight(ViewGroup.LayoutParams.WRAP_CONTENT);
            grid.setWindowAlignment(HorizontalGridView.WINDOW_ALIGN_BOTH_EDGE);
            grid.setWindowAlignmentOffsetPercent(0);
            grid.setWindowAlignmentOffset(grid.getPaddingLeft());
            grid.setItemAlignmentOffsetPercent(0);
            grid.setItemAlignmentOffset(0);
        }

        mSelectorAdapter = new ArrayObjectAdapter(createSelectorPresenter());
        mSelector.setAdapter(bridge(mSelectorAdapter, this::onSelectorClicked));
        mSelector.setOnChildViewHolderSelectedListener(new OnChildViewHolderSelectedListener() {
            @Override
            public void onChildViewHolderSelected(RecyclerView parent, RecyclerView.ViewHolder child, int position, int subposition) {
                onSelectorSelected(position);
            }
        });

        // DOWN from the selector enters the shelf (or the state's button); UP returns to
        // the selector. Leanback grids do not hand focus across sibling grids reliably.
        mSelector.setOnKeyInterceptListener(event -> {
            if (event.getAction() != android.view.KeyEvent.ACTION_DOWN
                    || event.getKeyCode() != android.view.KeyEvent.KEYCODE_DPAD_DOWN) {
                return false;
            }
            if (mShelf.getVisibility() == View.VISIBLE && mShelf.getChildCount() > 0) {
                return mShelf.requestFocus();
            }
            if (mState.getVisibility() == View.VISIBLE && mStateAction.getVisibility() == View.VISIBLE) {
                return mStateAction.requestFocus();
            }
            return false;
        });
        mShelf.setOnKeyInterceptListener(event -> {
            if (event.getAction() != android.view.KeyEvent.ACTION_DOWN) {
                return false;
            }
            if (event.getKeyCode() == android.view.KeyEvent.KEYCODE_DPAD_DOWN) {
                return mMore.getVisibility() == View.VISIBLE && mMore.getChildCount() > 0 && mMore.requestFocus();
            }
            return event.getKeyCode() == android.view.KeyEvent.KEYCODE_DPAD_UP
                    && mSelector.getVisibility() == View.VISIBLE && mSelector.requestFocus();
        });
        mStateAction.setOnKeyListener((v, keyCode, event) -> event.getAction() == android.view.KeyEvent.ACTION_DOWN
                && keyCode == android.view.KeyEvent.KEYCODE_DPAD_UP
                && mSelector.getVisibility() == View.VISIBLE && mSelector.requestFocus());

        return root;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mMainFragmentAdapter.getFragmentHost().notifyViewCreated(mMainFragmentAdapter);
        mMainFragmentAdapter.getFragmentHost().notifyDataReady(mMainFragmentAdapter);
        load();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        RxHelper.disposeActions(mSelectorAction, mShelfAction, mMoreAction);
        mHandler.removeCallbacksAndMessages(null);
    }

    // ------------------------------------------------------------------ for subclasses

    /** Presenter for the selector items (tiles or channel chips). */
    protected abstract Presenter createSelectorPresenter();

    /** Start loading: call {@link #showSelector} (or a state) when ready. */
    protected abstract void load();

    /** The shelf for selector item {@code index}; null for none. */
    @Nullable
    protected abstract Observable<List<Video>> shelfFor(int index, Object item);

    /** Shelf heading for the selected item. */
    protected abstract CharSequence shelfTitleFor(int index, Object item);

    /** Message when the selected item's shelf is empty. */
    protected abstract CharSequence emptyMessageFor(int index, Object item);

    protected void setHeader(@Nullable CharSequence header) {
        mHeader.setText(header);
        mHeader.setVisibility(header != null ? View.VISIBLE : View.GONE);
    }

    protected void showSelector(List<?> items, int initialIndex) {
        mSelectorAdapter.clear();
        mSelectorAdapter.addAll(0, items);
        mSelector.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
        if (!items.isEmpty()) {
            int[] place = sPlaces.get(getClass());
            int index = Math.max(0, Math.min(place != null ? place[0] : initialIndex, items.size() - 1));
            mSelector.setSelectedPosition(index);
            loadShelf(index);
        }
    }

    protected void loadSelector(Observable<List<Video>> source, OnSelectorLoaded callback) {
        showProgress(true);
        RxHelper.disposeActions(mSelectorAction);
        final boolean[] delivered = {false};
        mSelectorAction = source.subscribe(
                items -> {
                    delivered[0] = true;
                    showProgress(false);
                    callback.onLoaded(items);
                },
                error -> {
                    showProgress(false);
                    showError(this::load);
                },
                () -> {
                    // The content service completes without a value when there is
                    // nothing (for example signed out); that is an empty list.
                    if (!delivered[0]) {
                        showProgress(false);
                        callback.onLoaded(new java.util.ArrayList<>());
                    }
                });
    }

    protected interface OnSelectorLoaded {
        void onLoaded(List<Video> items);
    }

    protected void showSignIn(CharSequence message) {
        hideShelf();
        showState(R.drawable.ddtube_nav_avatar, message, getString(R.string.ddtube_page_sign_in),
                v -> YTSignInPresenter.instance(getContext()).start());
    }

    protected void showEmpty(int iconRes, CharSequence message) {
        hideShelf();
        showState(iconRes, message, null, null);
    }

    protected void showError(Runnable retry) {
        hideShelf();
        showState(R.drawable.ddtube_nav_library, getString(R.string.ddtube_page_error),
                getString(R.string.ddtube_page_retry), v -> retry.run());
    }

    // ------------------------------------------------------------------ selector and shelf

    /** Where each page was left: selected category or channel, and the card in its shelf. */
    private static final java.util.Map<Class<?>, int[]> sPlaces = new java.util.HashMap<>();

    @Override
    public void onPause() {
        super.onPause();
        if (mActiveIndex >= 0) {
            sPlaces.put(getClass(), new int[]{mActiveIndex, Math.max(0, mShelf.getSelectedPosition())});
        }
    }

    private void onSelectorSelected(int position) {
        mSelectedIndex = position;
        if (mPendingSelect != null) {
            mHandler.removeCallbacks(mPendingSelect);
        }
        // Debounced, so moving across the selector does not fire a request per step.
        mPendingSelect = () -> {
            if (mSelectedIndex == position && position != mActiveIndex) {
                loadShelf(position);
            }
        };
        mHandler.postDelayed(mPendingSelect, SELECT_DEBOUNCE_MS);
    }

    /** OK on a selector item moves focus into its shelf (loading it first if needed). */
    private void onSelectorClicked(Object item, View view) {
        int position = mSelectorAdapter.indexOf(item);
        if (position != mActiveIndex) {
            loadShelf(position);
        } else if (mShelf.getVisibility() == View.VISIBLE) {
            mShelf.requestFocus();
        }
    }

    private void loadShelf(int position) {
        if (position < 0 || position >= mSelectorAdapter.size()) {
            return;
        }
        Object item = mSelectorAdapter.get(position);
        mActiveIndex = position;
        markActive(position);

        Observable<List<Video>> source = shelfFor(position, item);
        if (source == null) {
            return;
        }

        RxHelper.disposeActions(mShelfAction);
        hideState();
        showProgress(true);
        final boolean[] delivered = {false};
        mShelfAction = source.subscribe(
                videos -> {
                    delivered[0] = true;
                    showProgress(false);
                    if (position != mActiveIndex) {
                        return;
                    }
                    if (videos == null || videos.isEmpty()) {
                        showEmpty(R.drawable.ddtube_nav_library, emptyMessageFor(position, item));
                    } else {
                        showShelf(shelfTitleFor(position, item), videos);
                    }
                },
                error -> {
                    showProgress(false);
                    if (position == mActiveIndex) {
                        showError(() -> loadShelf(position));
                    }
                },
                () -> {
                    if (!delivered[0] && position == mActiveIndex) {
                        showProgress(false);
                        showEmpty(R.drawable.ddtube_nav_library, emptyMessageFor(position, item));
                    }
                });
    }

    private void markActive(int position) {
        for (int i = 0; i < mSelector.getChildCount(); i++) {
            View child = mSelector.getChildAt(i);
            child.setActivated(mSelector.getChildAdapterPosition(child) == position);
        }
    }

    private void showShelf(CharSequence title, List<Video> videos) {
        hideState();
        boolean shorts = !videos.isEmpty();
        for (int i = 0; i < Math.min(8, videos.size()); i++) {
            if (!videos.get(i).isShorts) {
                shorts = false;
                break;
            }
        }
        Presenter cards = shorts ? new ShortsCardPresenter().setShelfMode(true) : new VideoCardPresenter().setShelfMode(true);
        mShelfAdapter = new ArrayObjectAdapter(cards);
        mShelfAdapter.addAll(0, videos);
        mShelf.setAdapter(bridge(mShelfAdapter, this::onVideoClicked));
        mShelfTitle.setText(title);
        mShelfTitle.setVisibility(title != null ? View.VISIBLE : View.GONE);
        mShelf.setVisibility(View.VISIBLE);
        int[] place = sPlaces.get(getClass());
        boolean returning = place != null && place[0] == mActiveIndex && place[1] < videos.size();
        mShelf.setSelectedPosition(returning ? place[1] : 0);
    }

    private void hideShelf() {
        mShelfTitle.setVisibility(View.GONE);
        mShelf.setVisibility(View.GONE);
    }

    private void onVideoClicked(Object item, View view) {
        if (item instanceof Video) {
            open((Video) item);
        }
    }

    /** Whether a long press on a card opens the video menu. */
    protected boolean hasMenu() {
        return true;
    }

    /** OK on a card. */
    protected void open(Video video) {
        VideoActionPresenter.instance(getContext()).apply(video);
    }

    // ------------------------------------------------------------------ states

    protected void showState(int iconRes, CharSequence message, @Nullable CharSequence action, @Nullable View.OnClickListener onAction) {
        mStateIcon.setImageDrawable(ContextCompat.getDrawable(requireContext(), iconRes));
        mStateText.setText(message);
        if (action != null) {
            mStateAction.setText(action);
            mStateAction.setOnClickListener(onAction);
            mStateAction.setVisibility(View.VISIBLE);
        } else {
            mStateAction.setVisibility(View.GONE);
        }
        mState.setVisibility(View.VISIBLE);
        // A page with nothing to select (signed out, no subscriptions): the empty
        // selector must not hold focus; the state's button takes it if focus was here.
        if (mSelectorAdapter.size() == 0) {
            boolean hadFocus = getView() != null && getView().hasFocus();
            mSelector.setVisibility(View.GONE);
            if (hadFocus && mStateAction.getVisibility() == View.VISIBLE) {
                mStateAction.requestFocus();
            }
        }
    }

    private void hideState() {
        // Access just given, or a retry that worked: the button with focus goes away. Hand
        // focus on first, or Android would move it to the sidebar and open that.
        if (mState.hasFocus() && mSelector.getVisibility() == View.VISIBLE) {
            mSelector.requestFocus();
        }
        mState.setVisibility(View.GONE);
    }

    private void showProgress(boolean show) {
        mProgress.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    // ------------------------------------------------------------------ more rows

    /** Optional rows below the shelf, loaded once with the page. */
    @Nullable
    protected Observable<List<com.liskovsoft.smartyoutubetv2.common.app.models.data.DDTubeData.Shelf>> moreShelves() {
        return null;
    }

    /** Call once the selector is shown; loads moreShelves() a single time. */
    protected void loadMoreShelves() {
        Observable<List<com.liskovsoft.smartyoutubetv2.common.app.models.data.DDTubeData.Shelf>> source = moreShelves();
        if (source == null || mMoreLoaded) {
            return;
        }
        mMoreLoaded = true;
        RxHelper.disposeActions(mMoreAction);
        mMoreAction = source.subscribe(shelves -> {
            if (shelves != null) {
                showMoreShelves(shelves);
            }
        }, error -> mMoreLoaded = false);
    }

    /** The rows below the shelf; an empty list removes them. */
    protected void showMoreShelves(List<com.liskovsoft.smartyoutubetv2.common.app.models.data.DDTubeData.Shelf> shelves) {
        if (mMore == null) {
            return;
        }
        ArrayObjectAdapter rows = new ArrayObjectAdapter(new ShelfRowPresenter());
        rows.addAll(0, shelves);
        mMore.setAdapter(new ItemBridgeAdapter(rows));
        mMore.setVisibility(shelves.isEmpty() ? View.GONE : View.VISIBLE);
    }

    /** A picture in front of a row's title (a channel's avatar), or null. */
    @Nullable
    protected String iconFor(com.liskovsoft.smartyoutubetv2.common.app.models.data.DDTubeData.Shelf shelf) {
        return null;
    }

    private View[] mUpperViews;

    private void setupMoreRows(View root) {
        mUpperViews = new View[]{mHeader, mSelector, mShelfTitle, mShelf};
        mMore.setWindowAlignment(androidx.leanback.widget.VerticalGridView.WINDOW_ALIGN_LOW_EDGE);
        mMore.setWindowAlignmentOffsetPercent(0);
        mMore.setWindowAlignmentOffset(0);
        mMore.setItemAlignmentOffsetPercent(0);
        mMore.setItemAlignmentOffset(0);
        // UP from the first row unfolds the page and returns to the main shelf.
        mMore.setOnKeyInterceptListener(event -> {
            if (event.getAction() == android.view.KeyEvent.ACTION_DOWN
                    && event.getKeyCode() == android.view.KeyEvent.KEYCODE_DPAD_UP
                    && mMore.getSelectedPosition() <= 0) {
                setUpperVisible(true);
                return mShelf.getVisibility() == View.VISIBLE ? mShelf.requestFocus() : mSelector.requestFocus();
            }
            return false;
        });
        root.getViewTreeObserver().addOnGlobalFocusChangeListener((oldFocus, newFocus) -> {
            if (newFocus != null && isInside(newFocus, mMore)) {
                setUpperVisible(false);
            }
        });
    }

    private final java.util.Map<View, Integer> mUpperVisibility = new java.util.HashMap<>();

    private void setUpperVisible(boolean visible) {
        if (!visible) {
            if (!mUpperVisibility.isEmpty()) {
                return;
            }
            for (View view : mUpperViews) {
                mUpperVisibility.put(view, view.getVisibility());
                view.setVisibility(View.GONE);
            }
        } else {
            for (View view : mUpperViews) {
                Integer old = mUpperVisibility.get(view);
                if (old != null) {
                    view.setVisibility(old);
                }
            }
            mUpperVisibility.clear();
        }
    }

    private static boolean isInside(View view, View parent) {
        for (View v = view; v != null; v = v.getParent() instanceof View ? (View) v.getParent() : null) {
            if (v == parent) {
                return true;
            }
        }
        return false;
    }

    /** One titled horizontal row of cards, styled like the main shelf. */
    private class ShelfRowPresenter extends Presenter {
        // The rows share their cards: a new row reuses the views of the one that scrolled away.
        private final RecyclerView.RecycledViewPool mCardPool = new RecyclerView.RecycledViewPool();
        private final Presenter mCardPresenter = new VideoCardPresenter().setShelfMode(true);
        private static final int CARDS_KEPT = 12;

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent) {
            android.content.Context context = parent.getContext();
            android.widget.LinearLayout row = new android.widget.LinearLayout(context);
            row.setOrientation(android.widget.LinearLayout.VERTICAL);
            row.setClipChildren(false);
            row.setClipToPadding(false);
            row.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            int start = getResources().getDimensionPixelSize(R.dimen.ddtube_page_start);
            TextView title = new TextView(context);
            title.setTextColor(ContextCompat.getColor(context, R.color.ddtube_on_surface));
            title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, getResources().getDimension(R.dimen.ddtube_text_section));
            title.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
            title.setSingleLine(true);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            android.widget.LinearLayout.LayoutParams tlp = new android.widget.LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tlp.setMarginStart(start);
            tlp.topMargin = getResources().getDimensionPixelSize(R.dimen.ddtube_space_m);
            android.widget.LinearLayout header = new android.widget.LinearLayout(context);
            header.setGravity(android.view.Gravity.CENTER_VERTICAL);
            ImageView icon = new ImageView(context);
            int size = getResources().getDimensionPixelSize(R.dimen.ddtube_shorts_info_avatar);
            android.widget.LinearLayout.LayoutParams ilp = new android.widget.LinearLayout.LayoutParams(size, size);
            ilp.setMarginEnd(getResources().getDimensionPixelSize(R.dimen.ddtube_space_s));
            header.addView(icon, ilp);
            header.addView(title);
            row.addView(header, tlp);
            HorizontalGridView grid = new HorizontalGridView(context);
            mCardPool.setMaxRecycledViews(0, CARDS_KEPT); // one presenter, so one view type: 0
            grid.setRecycledViewPool(mCardPool);
            grid.setPadding(start, 0, start, 0);
            grid.setClipChildren(false);
            grid.setClipToPadding(false);
            grid.setHorizontalSpacing(getResources().getDimensionPixelSize(R.dimen.ddtube_shelf_card_gap));
            grid.setRowHeight(ViewGroup.LayoutParams.WRAP_CONTENT);
            grid.setWindowAlignment(HorizontalGridView.WINDOW_ALIGN_BOTH_EDGE);
            grid.setWindowAlignmentOffsetPercent(0);
            grid.setWindowAlignmentOffset(start);
            grid.setItemAlignmentOffsetPercent(0);
            grid.setItemAlignmentOffset(0);
            android.widget.LinearLayout.LayoutParams glp = new android.widget.LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            glp.topMargin = getResources().getDimensionPixelSize(R.dimen.ddtube_space_s);
            row.addView(grid, glp);
            return new ViewHolder(row);
        }

        @Override
        public void onBindViewHolder(ViewHolder viewHolder, Object item) {
            com.liskovsoft.smartyoutubetv2.common.app.models.data.DDTubeData.Shelf shelf =
                    (com.liskovsoft.smartyoutubetv2.common.app.models.data.DDTubeData.Shelf) item;
            android.widget.LinearLayout row = (android.widget.LinearLayout) viewHolder.view;
            ViewGroup header = (ViewGroup) row.getChildAt(0);
            ((TextView) header.getChildAt(1)).setText(shelf.title);
            ImageView icon = (ImageView) header.getChildAt(0);
            String iconUrl = iconFor(shelf);
            icon.setVisibility(iconUrl != null ? View.VISIBLE : View.GONE);
            if (iconUrl != null) {
                com.bumptech.glide.Glide.with(icon.getContext()).load(iconUrl)
                        .apply(com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil.glideOptions()).circleCrop().into(icon);
            }
            HorizontalGridView grid = (HorizontalGridView) row.getChildAt(1);
            ArrayObjectAdapter cards = new ArrayObjectAdapter(mCardPresenter);
            cards.addAll(0, shelf.videos);
            grid.setAdapter(bridge(cards, DDTubePageFragment.this::onVideoClicked));
        }

        @Override
        public void onUnbindViewHolder(ViewHolder viewHolder) {
            HorizontalGridView grid = (HorizontalGridView) ((android.widget.LinearLayout) viewHolder.view).getChildAt(1);
            grid.setAdapter(null);
        }
    }

    // ------------------------------------------------------------------ adapter glue

    private interface OnItemClicked {
        void onClicked(Object item, View view);
    }

    private ItemBridgeAdapter bridge(ArrayObjectAdapter adapter, OnItemClicked onClicked) {
        ItemBridgeAdapter bridge = new ItemBridgeAdapter(adapter);
        bridge.setAdapterListener(new ItemBridgeAdapter.AdapterListener() {
            @Override
            public void onBind(ItemBridgeAdapter.ViewHolder viewHolder) {
                View view = viewHolder.getViewHolder().view;
                Object item = viewHolder.getItem();
                view.setOnClickListener(v -> onClicked.onClicked(item, v));
                if (item instanceof Video && hasMenu()) {
                    view.setOnLongClickListener(v -> {
                        VideoMenuPresenter.instance(getContext()).showMenu((Video) item);
                        return true;
                    });
                }
                if (adapter == mSelectorAdapter) {
                    view.setActivated(adapter.indexOf(item) == mActiveIndex);
                } else {
                    // Video cards show their title and metadata only when activated;
                    // a leanback row activates them, this stand-alone shelf must too.
                    view.setActivated(true);
                    // The focus outline follows the selected state, which leanback rows
                    // set on the focused card.
                    view.setOnFocusChangeListener((v, hasFocus) -> v.setSelected(hasFocus));
                    view.setSelected(view.hasFocus());
                }
            }
        });
        return bridge;
    }
}
