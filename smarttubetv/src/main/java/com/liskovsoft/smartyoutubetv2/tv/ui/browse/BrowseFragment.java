package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.leanback.app.BrowseSupportFragment;
import androidx.leanback.app.DDTubeRailBrowseSupportFragment;
import androidx.leanback.app.HeadersSupportFragment;
import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.leanback.widget.HeaderItem;
import androidx.leanback.widget.ListRowPresenter;
import androidx.leanback.widget.PageRow;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.PresenterSelector;
import androidx.leanback.widget.TitleHelper;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.misc.DDTubeFlags;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.ErrorFragmentData;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SplashPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.BrowseView;
import com.liskovsoft.smartyoutubetv2.common.misc.CrashRestorer;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.presenter.IconHeaderItemPresenter;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.dialog.ErrorDialogFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.headers.ExtendedHeadersSupportFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc.ProgressBarManager;

import java.util.HashMap;
import java.util.Map;

/*
 * Main class to show BrowseFragment with header and rows of videos
 */
public class BrowseFragment extends DDTubeRailBrowseSupportFragment implements BrowseView {
    private static final String TAG = BrowseFragment.class.getSimpleName();
    /** DDTube navigation rail. See {@link #setupNavRail()}. */
    private static final int NAV_RAIL_ANIM_MS = 200;
    private View mRowsContainer;
    private View mHeadersDock;
    private View mHeadersPanel;
    private View mTitleGroup;
    private boolean mNavRailReady;
    private int mNavRailCollapsedPx;
    private int mNavRailExpandedPx;
    private android.animation.ValueAnimator mNavRailAnimator;
    private Boolean mNavRailExpanded;
    private ArrayObjectAdapter mSectionRowAdapter;
    private BrowsePresenter mBrowsePresenter;
    private Map<Integer, BrowseSection> mSections;
    private BrowseSectionFragmentFactory mSectionFragmentFactory;
    private Handler mHandler;
    private ProgressBarManager mProgressBarManager;
    private boolean mIsFragmentCreated;
    private boolean mFocusOnContent;
    private CrashRestorer mCrashRestorer;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(null);

        if (getContext() == null) {
            return;
        }
        
        mCrashRestorer = new CrashRestorer(getContext(), savedInstanceState);
        mIsFragmentCreated = true;

        mSections = new HashMap<>();
        mHandler = new Handler();
        mBrowsePresenter = BrowsePresenter.instance(getContext());
        mBrowsePresenter.setView(this);
        mProgressBarManager = new ProgressBarManager();

        setupAdapter();
        setupFragmentFactory();
        setupUi();

        enableMainFragmentScaling(false);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        // Called when the activity is paused
        mCrashRestorer.persistHeaderIndex(outState, getSelectedPosition());
        mCrashRestorer.persistVideo(outState, mBrowsePresenter.getCurrentVideo());
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View root = super.onCreateView(inflater, container, savedInstanceState);

        mProgressBarManager.setRootView((ViewGroup) root);

        return root;
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        setupNavRail();

        setupEventListeners();

        prepareEntranceTransition();

        mBrowsePresenter.onViewInitialized();

        // Restore state after crash
        mCrashRestorer.restoreHeader((idx, video) -> {
            selectSection(idx, true);
            selectSectionItem(video);
        });
        mCrashRestorer.restorePlayback();
    }

    @Override
    public HeadersSupportFragment onCreateHeadersSupportFragment() {
        return new ExtendedHeadersSupportFragment();
    }

    private void setupEventListeners() {
        getHeadersSupportFragment().setOnHeaderClickedListener(
                (viewHolder, row) -> {
                    long headerId = row.getHeaderItem().getId();
                    int newPosition = indexOf(headerId);

                    if (getHeadersSupportFragment().getSelectedPosition() != newPosition) {
                        // touch screen support
                        getHeadersSupportFragment().setSelectedPosition(newPosition);
                    } else {
                        // update section when clicked or pressed
                        mBrowsePresenter.onSectionFocused((int) headerId);
                        startHeadersTransitionSafe(false);
                    }
                }
        );

        ((ExtendedHeadersSupportFragment) getHeadersSupportFragment()).setOnHeaderLongPressedListener(
                (viewHolder, row) -> {
                    long headerId = row.getHeaderItem().getId();

                    mBrowsePresenter.onSectionLongPressed((int) headerId);
                }
        );

        setOnSearchClickedListener(view -> SearchPresenter.instance(getContext()).startSearch(null));
    }

    private void setupFragmentFactory() {
        mSectionFragmentFactory = new BrowseSectionFragmentFactory(
                (row) -> {
                    focusOnContentIfNeeded();
                    mBrowsePresenter.onSectionFocused(getSelectedHeaderId());
                }
        );

        getMainFragmentRegistry().registerFragment(PageRow.class, mSectionFragmentFactory);
    }

    private int indexOf(long headerId) {
        for (int i = 0; i < mSectionRowAdapter.size(); i++) {
            PageRow row = (PageRow) mSectionRowAdapter.get(i);
            HeaderItem header = row.getHeaderItem();
            if (header.getId() == headerId) {
                return i;
            }
        }

        return 0;
    }

    private void setupAdapter() {
        // Map category results from the database to ListRow objects.
        // This Adapter is used to render the MainFragment sidebar labels.
        mSectionRowAdapter = new ArrayObjectAdapter(new ListRowPresenter());
        setAdapter(mSectionRowAdapter);
    }

    private void setupUi() {
        if (getContext() == null) {
            return;
        }

        setHeadersState(HEADERS_ENABLED);
        setHeadersTransitionOnBackEnabled(true);

        int brandColorRes = Helpers.getThemeAttr(getContext(), R.attr.brandColor);
        int brandAccentColorRes = Helpers.getThemeAttr(getContext(), R.attr.brandAccentColor);

        updateBadge();

        // This title replaces badge in case one is null
        //setTitle(getString(R.string.browse_title));

        // Set fastLane (or headers) background color
        setBrandColor(ContextCompat.getColor(getContext(), brandColorRes));

        // Set search icon color.
        setSearchAffordanceColor(ContextCompat.getColor(getContext(), brandAccentColorRes));

        setHeaderPresenterSelector(new PresenterSelector() {
            private final Map<Integer, Presenter> mPresenterMap = new HashMap<>();

            @Override
            public Presenter getPresenter(Object o) {
                Presenter presenter = mPresenterMap.get(o.hashCode());

                if (presenter == null) {
                    presenter = new IconHeaderItemPresenter(getHeaderResId(o), getIconUrl(o));
                    mPresenterMap.put(o.hashCode(), presenter);
                }

                return presenter;
            }

            private int getHeaderResId(Object o) {
                if (o instanceof PageRow) {
                    return ((SectionHeaderItem) ((PageRow) o).getHeaderItem()).getResId();
                }

                return -1;
            }

            private String getIconUrl(Object o) {
                if (o instanceof PageRow) {
                    return ((SectionHeaderItem) ((PageRow) o).getHeaderItem()).getIconUrl();
                }

                return null;
            }
        });
    }

    private int getSelectedHeaderId() {
        if (getSelectedPosition() >= mSectionRowAdapter.size()) {
            return -1;
        }

        return (int) ((PageRow) mSectionRowAdapter.get(getSelectedPosition())).getHeaderItem().getId();
    }
    
    public void updateErrorIfEmpty(ErrorFragmentData data) {
        mHandler.postDelayed(() -> showErrorIfEmpty(data), 500); // need delay because header may be not updated
    }

    @Override
    public void showError(ErrorFragmentData data) {
        replaceMainFragment(new ErrorDialogFragment(data));
    }

    private void showErrorIfEmpty(ErrorFragmentData data) {
        if (isEmpty()) {
            replaceMainFragment(new ErrorDialogFragment(data));
        }
    }

    private void replaceMainFragment(Fragment fragment) {
        //Object mainFragment = Helpers.getField(this,"mMainFragment");
        Fragment mainFragment = getMainFragment();

        if (mainFragment != null && fragment != null && mainFragment != fragment) {
            Helpers.setField(this, "mMainFragment", fragment);

            FragmentTransaction ft = getChildFragmentManager().beginTransaction();
            ft.replace(R.id.scale_frame, fragment);
            //mFocusOnContent = !isShowingHeaders(); // Fix focus lost when error fragment shown and sidebar is hidden
            mFocusOnContent = hasFocus(); // Maintain focus
            ft.runOnCommit(this::focusOnContentIfNeeded);
            ft.commitAllowingStateLoss(); // FIX: "Can not perform this action after onSaveInstanceState"
        }
    }

    @Override
    public void addSection(int index, BrowseSection section) {
        if (section == null) {
            return;
        }

        if (mSections.get(section.getId()) != null && (index == -1 || indexOf(section.getId()) == index)) {
            return;
        }

        removeSection(section);

        mSections.put(section.getId(), section);
        createHeader(index, section);
    }

    @Override
    public void removeSection(BrowseSection section) {
        if (section == null) {
            return;
        }

        mSections.remove(section.getId());
        removeHeader(section);
    }

    @Override
    public void removeAllSections() {
        mSections.clear();
        mSectionRowAdapter.clear();
    }

    @Override
    public void updateSection(VideoGroup group) {
        restoreMainFragment();

        mSectionFragmentFactory.updateCurrentFragment(group);

        fixInvisibleSearchOrb();
    }

    @Override
    public void updateSection(SettingsGroup group) {
        restoreMainFragment();

        mSectionFragmentFactory.updateCurrentFragment(group);
    }

    @Override
    public void selectSection(int index, boolean focusOnContent) {
        if (index >= 0 && mSectionRowAdapter.size() > 0) {
            mFocusOnContent = focusOnContent; // focus after header transition

            // Fix refresh current section
            if (getSelectedPosition() == index) {
                // update section manually
                // headers transition event not fired on the same index
                focusOnContentIfNeeded();
                mBrowsePresenter.onSectionFocused(getSelectedHeaderId());
            }

            // Need select again if current header is removed previously (can't check for it right now)
            // Fallback to the last section if index above size
            setSelectedPosition(index < mSectionRowAdapter.size() ? index : mSectionRowAdapter.size() - 1, false);
        }
    }

    @Override
    public void focusOnContent() {
        startHeadersTransitionSafe(false);
        if (getMainFragment() != null && getMainFragment().getView() != null) {
            getMainFragment().getView().requestFocus();
        }
    }

    /**
     * Usually called after header transition or fragment transaction
     */
    private void focusOnContentIfNeeded() {
        if (mFocusOnContent) {
            focusOnContent();
            mFocusOnContent = false;
        }
    }

    private boolean hasFocus() {
        if (getMainFragment() == null || getMainFragment().getView() == null) {
            return false;
        }

        return getMainFragment().getView().hasFocus();
    }

    @Override
    public void selectSectionItem(int index) {
        if (index >= 0) {
            mSectionFragmentFactory.setCurrentFragmentItemIndex(index);
        }
    }

    @Override
    public void selectSectionItem(Video item) {
        if (item != null) {
            mSectionFragmentFactory.selectCurrentFragmentItem(item);
        }
    }

    /**
     * Fix: IllegalStateException: "Can not perform this action after onSaveInstanceState"
     */
    /**
     * DDTube: YouTube TV-style navigation rail.
     *
     * <p>The reference screenshots show the sidebar collapsed to an icon column with
     * content starting at roughly 8% of the screen width, and expanded with labels and
     * content starting at roughly 27%. Crucially the content <b>shifts right</b> on
     * expand; the panel does not overlay it.
     *
     * <p>Leanback cannot express that natively: its sidebar is either fully shown or
     * slid entirely off screen, and the rows' indent comes from a single theme value.
     * So the collapse transition is suppressed (the rail stays on screen, rows keep the
     * collapsed indent from {@code browseRowsMarginStart}) and the shift is produced by
     * translating the rows container instead.
     *
     * <p>Using translationX rather than a margin change is deliberate: translation is a
     * draw-time transform, so expanding costs no measure or layout pass on a container
     * holding every visible shelf. Labels cross-fade over the same interval.
     */
    private void setupNavRail() {
        if (!DDTubeFlags.NAV_RAIL_ENABLED) {
            return;
        }

        View root = getView();

        if (root == null) {
            return;
        }

        mRowsContainer = root.findViewById(androidx.leanback.R.id.scale_frame);
        mHeadersDock = root.findViewById(androidx.leanback.R.id.browse_headers_dock);
        mHeadersPanel = root.findViewById(androidx.leanback.R.id.browse_headers_root);

        if (mRowsContainer == null || mHeadersDock == null) {
            return;
        }

        // The headers panel belongs to a child fragment whose view is created after
        // this fragment's onActivityCreated - measured on the emulator, it was null
        // here on every launch, so the rail was never wired up and only its XML
        // width ever applied. Retry on the next layout pass until it exists.
        if (mHeadersPanel == null) {
            final View rootView = root;
            rootView.getViewTreeObserver().addOnGlobalLayoutListener(
                    new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
                        @Override
                        public void onGlobalLayout() {
                            if (rootView.findViewById(androidx.leanback.R.id.browse_headers_root) != null) {
                                rootView.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                                setupNavRail();
                            }
                        }
                    });
            return;
        }

        if (mNavRailReady) {
            return;
        }

        mNavRailReady = true;

        mTitleGroup = root.findViewById(androidx.leanback.R.id.browse_title_group);
        installNavRailFocusRouting(root);

        mNavRailCollapsedPx = getResources().getDimensionPixelSize(R.dimen.ddtube_nav_rail_collapsed_width);
        mNavRailExpandedPx = getResources().getDimensionPixelSize(R.dimen.ddtube_nav_rail_expanded_width);

        // A global focus listener rather than per-view listeners: header rows are
        // recycled, and this survives recycling and section changes.
        root.getViewTreeObserver().addOnGlobalFocusChangeListener(
                (oldFocus, newFocus) -> applyNavRailState(isInsideHeaders(newFocus), true));

        applyNavRailState(false, false);
    }

    @Override
    protected boolean isNavRailEnabled() {
        return DDTubeFlags.NAV_RAIL_ENABLED;
    }

    private boolean isInsideHeaders(View view) {
        if (view == null || mHeadersDock == null) {
            return false;
        }

        if (view == mHeadersDock) {
            return true;
        }

        for (android.view.ViewParent p = view.getParent(); p != null; p = p.getParent()) {
            if (p == mHeadersDock) {
                return true;
            }
        }

        return false;
    }

    /**
     * The single owner of rail state.
     *
     * <p>Collapsed: the headers panel is narrowed to the icon column, and the rows sit
     * immediately to its right at browseRowsMarginStart. Expanded: the panel widens
     * to reveal the labels and the rows move right by exactly the same amount, so the
     * rail never overlays the content - which is what the reference shows, and what
     * the 2.4.1 build got wrong.
     *
     * <p>The panel is resized rather than slid. Leanback's own slide moves the icons
     * off screen, because they sit at the left of each row. Resizing clips from the
     * right instead, so the icons stay put and the labels are revealed as it widens.
     * The header rows keep their full width inside the panel, so widening the panel
     * changes a clip rectangle rather than re-measuring every row.
     */
    private void applyNavRailState(boolean expanded, boolean animate) {
        if (mRowsContainer == null || mHeadersPanel == null) {
            return;
        }

        if (mNavRailExpanded != null && mNavRailExpanded == expanded) {
            return;
        }

        mNavRailExpanded = expanded;

        // Publish first, so header rows bound during the transition agree with it.
        IconHeaderItemPresenter.setRailExpanded(expanded);

        final int fromWidth = mHeadersPanel.getLayoutParams().width > 0
                ? mHeadersPanel.getLayoutParams().width : mNavRailCollapsedPx;
        final int toWidth = expanded ? mNavRailExpandedPx : mNavRailCollapsedPx;
        final float toShift = expanded ? mNavRailExpandedPx - mNavRailCollapsedPx : 0f;

        if (mNavRailAnimator != null) {
            mNavRailAnimator.cancel();
        }

        if (!animate) {
            setHeadersPanelWidth(toWidth);
            mRowsContainer.setTranslationX(toShift);
            if (mTitleGroup != null) {
                mTitleGroup.setTranslationX(toShift);
            }
            IconHeaderItemPresenter.refreshRail(getHeadersGrid());
            return;
        }

        final float fromShift = mRowsContainer.getTranslationX();

        mNavRailAnimator = android.animation.ValueAnimator.ofFloat(0f, 1f);
        mNavRailAnimator.setDuration(getResources().getInteger(R.integer.ddtube_motion_normal));
        mNavRailAnimator.setInterpolator(new android.view.animation.DecelerateInterpolator());
        mNavRailAnimator.addUpdateListener(a -> {
            float t = (float) a.getAnimatedValue();
            setHeadersPanelWidth((int) (fromWidth + (toWidth - fromWidth) * t));
            float shift = fromShift + (toShift - fromShift) * t;
            mRowsContainer.setTranslationX(shift);
            if (mTitleGroup != null) {
                mTitleGroup.setTranslationX(shift);
            }
        });
        mNavRailAnimator.start();

        // Labels and the selected pill switch at the start of the transition, so the
        // pill never paints half-clipped across the narrow rail.
        IconHeaderItemPresenter.refreshRail(getHeadersGrid());
    }

    /**
     * Routes D-pad focus around a rail that is always on screen.
     *
     * <p>Leanback's own focus search assumes that if the headers are showing, focus is
     * already in them: LEFT from the first card returns the card itself, and DOWN from
     * the title bar jumps into the headers. Both were measured on the emulator - LEFT
     * from the first card simply did nothing. With the rail permanently on screen:
     *
     * <ul>
     *     <li>LEFT from the content goes to the rail;</li>
     *     <li>DOWN from the title bar goes to the content, not the rail.</li>
     * </ul>
     *
     * <p>Everything else is delegated to leanback's listener untouched.
     */
    private void installNavRailFocusRouting(View root) {
        final androidx.leanback.widget.BrowseFrameLayout frame =
                root.findViewById(androidx.leanback.R.id.browse_frame);

        if (frame == null) {
            return;
        }

        final androidx.leanback.widget.BrowseFrameLayout.OnFocusSearchListener leanback =
                frame.getOnFocusSearchListener();

        // LEFT at the first card of a row never reaches focus search at all: leanback's
        // GridLayoutManager returns the focused card itself for PREV_ITEM unless the
        // row sets PF_FOCUS_OUT_FRONT, which ListRow rows do not. Measured on the
        // emulator: focus stayed on the first card through repeated LEFT presses.
        // The frame's dispatch listener sees keys no child consumed, so LEFT is
        // intercepted there - only when the card really is at position 0 of its row,
        // so a scrolled row still scrolls back instead of jumping to the rail.
        frame.setOnDispatchKeyListener((v, keyCode, event) -> {
            if (keyCode != android.view.KeyEvent.KEYCODE_DPAD_LEFT
                    || event.getAction() != android.view.KeyEvent.ACTION_DOWN) {
                return false;
            }

            View focused = frame.findFocus();

            if (focused == null || isInsideHeaders(focused) || !isAtRowStart(focused)) {
                return false;
            }

            androidx.leanback.widget.VerticalGridView grid = getHeadersGrid();

            return grid != null && grid.getChildCount() > 0 && grid.requestFocus();
        });

        frame.setOnFocusSearchListener((focused, direction) -> {
            View title = getTitleView();
            boolean inTitle = title != null && title.hasFocus();
            boolean inHeaders = isInsideHeaders(focused);

            if (direction == View.FOCUS_LEFT && !inHeaders && !inTitle) {
                androidx.leanback.widget.VerticalGridView grid = getHeadersGrid();
                if (grid != null && grid.getChildCount() > 0) {
                    return grid;
                }
            }

            if (direction == View.FOCUS_DOWN && inTitle && mRowsContainer != null) {
                return mRowsContainer;
            }

            return leanback != null ? leanback.onFocusSearch(focused, direction) : null;
        });
    }

    /**
     * True when the focused view is the first item of the horizontal row it sits in,
     * or when it is in the content but no row grid encloses it and nothing focusable
     * lies to its left (vertical grid sections such as Subscriptions).
     */
    private boolean isAtRowStart(View focused) {
        if (mRowsContainer == null || !isDescendant(focused, mRowsContainer)) {
            return false;
        }

        for (android.view.ViewParent p = focused.getParent(); p instanceof View; p = p.getParent()) {
            if (p instanceof androidx.leanback.widget.HorizontalGridView) {
                return ((androidx.leanback.widget.HorizontalGridView) p).getSelectedPosition() == 0;
            }
            if (p == mRowsContainer) {
                break;
            }
        }

        return android.view.FocusFinder.getInstance()
                .findNextFocus((android.view.ViewGroup) mRowsContainer, focused, View.FOCUS_LEFT) == null;
    }

    private static boolean isDescendant(View view, View ancestor) {
        for (android.view.ViewParent p = view.getParent(); p != null; p = p.getParent()) {
            if (p == ancestor) {
                return true;
            }
        }
        return false;
    }

    private void setHeadersPanelWidth(int width) {
        android.view.ViewGroup.LayoutParams lp = mHeadersPanel.getLayoutParams();

        if (lp.width != width) {
            lp.width = width;
            mHeadersPanel.setLayoutParams(lp);
        }
    }

    private androidx.leanback.widget.VerticalGridView getHeadersGrid() {
        HeadersSupportFragment headers = getHeadersSupportFragment();
        return headers != null ? headers.getVerticalGridView() : null;
    }

    private void startHeadersTransitionSafe(boolean withHeaders) {
        // Fix: IllegalStateException: "Can not perform this action after onSaveInstanceState"
        if (!Utils.checkActivity(getActivity())) {
            return;
        }

        // DDTube: keep the navigation rail on screen.
        //
        // Leanback's model is binary: the sidebar is either fully shown or slid
        // completely off screen. The official TV app instead keeps a permanent icon
        // rail that only widens on focus. Suppressing the collapse leaves the headers
        // permanently "shown", so the rows keep their browseRowsMarginStart indent and
        // the rail stays visible; IconHeaderItemPresenter then fades the labels in and
        // out from the focus select level, which is what produces the collapsed and
        // expanded looks without any layout pass.
        //
        // Expanding only requests focus, never a fragment transition, so this also
        // removes the transition entirely from D-pad navigation.
        if (DDTubeFlags.NAV_RAIL_ENABLED && !withHeaders) {
            return;
        }

        try {
            startHeadersTransition(withHeaders);
        } catch (IllegalStateException e) {
            // NOP
        }
    }

    /**
     * Restore after the error fragment
     */
    private void restoreMainFragment() {
        Fragment currentFragment = mSectionFragmentFactory.getCurrentFragment();

        if (currentFragment != null) {
            replaceMainFragment(currentFragment);
        }
    }

    private void createHeader(int index, BrowseSection header) {
        HeaderItem headerItem = new SectionHeaderItem(header);

        PageRow pageRow = new PageRow(headerItem);
        if (index == -1 || mSectionRowAdapter.size() < index) {
            mSectionRowAdapter.add(pageRow); // add to the end
        } else {
            mSectionRowAdapter.add(index, pageRow);
        }
    }

    private void removeHeader(BrowseSection header) {
        Object foundHeader = null;

        for (Object item : mSectionRowAdapter.unmodifiableList()) {
            if (((PageRow) item).getHeaderItem().getId() == header.getId()) {
                foundHeader = item;
                break;
            }
        }

        if (foundHeader != null) {
            mSectionRowAdapter.remove(foundHeader);
        }
    }

    @Override
    public void clearSection(BrowseSection section) {
        mSectionFragmentFactory.clearCurrentFragment();
    }

    @Override
    public void onDestroyView() {
        mSectionFragmentFactory.cleanup();

        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mBrowsePresenter.onViewDestroyed();
    }

    @Override
    public void onPause() {
        super.onPause();

        if (!mIsFragmentCreated) {
            mBrowsePresenter.onViewPaused();
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        if (!mIsFragmentCreated) {
            mBrowsePresenter.onViewResumed();
        }

        mIsFragmentCreated = false;
    }

    /**
     * Fix suddenly invisible search orb<br/>
     * Could happen on topmost category when the page partially scrolled<br/>
     * More info: {@link TitleHelper}
     */
    private void fixInvisibleSearchOrb() {
        if (isShowingTitle() && getTitleView() != null && getTitleView().getVisibility() != View.VISIBLE) {
            getTitleView().setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void showProgressBar(boolean show) {
        Runnable callback;

        if (show) {
            callback = mProgressBarManager::show;
        } else {
            callback = mProgressBarManager::hide;
        }

        // Essential. Need to run on the main thread.
        new Handler(Looper.getMainLooper()).post(callback);
    }

    @Override
    public boolean isProgressBarShowing() {
        return mProgressBarManager.isShowing();
    }

    @Override
    public boolean isEmpty() {
        return mSectionFragmentFactory == null || mSectionFragmentFactory.isEmpty();
    }

    @Override
    public void updateBadge() {
        if (getContext() == null) {
            return;
        }

        SplashPresenter splashPresenter = SplashPresenter.instance(getContext());

        if (splashPresenter == null) {
            return;
        }

        int appLogoRes = Helpers.getThemeAttr(getContext(), R.attr.appLogo);

        Drawable bridgeIcon = Utils.getDrawable(getContext(), splashPresenter.getBridgePackageName(), "app_icon");

        // Top right corner logo
        setBadgeDrawable(bridgeIcon != null ? bridgeIcon : appLogoRes > 0 ? ContextCompat.getDrawable(getContext(), appLogoRes) : null);
    }
}
