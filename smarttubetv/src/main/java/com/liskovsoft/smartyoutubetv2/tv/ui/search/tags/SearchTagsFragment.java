package com.liskovsoft.smartyoutubetv2.tv.ui.search.tags;

import android.os.Bundle;
import com.liskovsoft.smartyoutubetv2.common.misc.DDTubeFlags;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import androidx.core.content.ContextCompat;
import android.view.ViewGroup;
import android.view.KeyEvent;
import android.view.View;
import android.speech.SpeechRecognizer;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.leanback.widget.HeaderItem;
import androidx.leanback.widget.ListRow;
import androidx.leanback.widget.ObjectAdapter;
import androidx.leanback.widget.Presenter;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.service.VideoStateService;
import com.liskovsoft.smartyoutubetv2.common.app.models.search.MediaServiceSearchTagProvider;
import com.liskovsoft.smartyoutubetv2.common.app.models.search.vineyard.Tag;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter;
import com.liskovsoft.smartyoutubetv2.common.misc.CrashRestorer;
import com.liskovsoft.smartyoutubetv2.common.prefs.SearchData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter;
import com.liskovsoft.smartyoutubetv2.tv.presenter.ShortsCardPresenter;
import com.liskovsoft.smartyoutubetv2.tv.presenter.VideoCardPresenter;
import com.liskovsoft.smartyoutubetv2.tv.presenter.base.OnItemLongPressedListener;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.vineyard.SearchTagsFragmentBase;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SearchTagsFragment extends SearchTagsFragmentBase {
    private static final String TAG = SearchTagsFragment.class.getSimpleName();
    private SearchPresenter mSearchPresenter;
    private Map<Integer, VideoGroupObjectAdapter> mSearchGroupAdapters;
    private static final int RECENT_VIDEOS_GROUP_ID = "ddtube_recent_videos".hashCode();
    private static final int RECENT_VIDEOS_MAX = 20;
    private String mSearchQuery;
    private String mNewQuery;
    private VideoCardPresenter mCardPresenter;
    private ShortsCardPresenter mShortsPresenter;
    private SearchData mSearchData;
    private boolean mIsFragmentCreated;
    private CrashRestorer mCrashRestorer;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(null); // Real restore takes place in the presenter

        if (getContext() == null) {
            throw new IllegalStateException("Can't create SearchTagsFragment: the context is null");
        }

        mCrashRestorer = new CrashRestorer(getContext(), savedInstanceState);
        mIsFragmentCreated = true;
        mSearchPresenter = SearchPresenter.instance(getContext());
        mSearchPresenter.setView(this);
        mCardPresenter = new VideoCardPresenter().setShelfMode(true)
                .setShelfSize(R.dimen.ddtube_search_card_width, R.dimen.ddtube_search_card_height);
        mShortsPresenter = new ShortsCardPresenter().setShelfMode(true);
        mSearchGroupAdapters = new HashMap<>();
        mSearchData = SearchData.instance(getContext());

        setupEventListeners();
        setKeyboardAutoShowEnabled(mSearchData.isKeyboardAutoShowEnabled());
        setKeyboardFixEnabled(mSearchData.isKeyboardFixEnabled());
        setTypingCorrectionDisabled(mSearchData.isTypingCorrectionDisabled());
    }

    private void setupEventListeners() {
        ItemViewLongPressedListener listener = new ItemViewLongPressedListener();
        mCardPresenter.setOnItemViewLongPressedListener(listener);
        mShortsPresenter.setOnItemViewLongPressedListener(listener);
        setSearchTagsLongPressListener(listener);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        // Called when the activity is paused
        mCrashRestorer.persistVideo(outState, mSearchPresenter.getCurrentVideo());
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        mSearchPresenter.onViewInitialized();

        // Restore state after crash
        mCrashRestorer.restorePlayback();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mSearchPresenter.onViewDestroyed();
    }

    // ------------------------------------------------------------------ DDTube Search screen

    private static final long LIVE_RESULTS_DELAY_MS = 900;
    private View mTopPanel;
    private View mResultsFrame;
    private com.liskovsoft.smartyoutubetv2.tv.ui.search.keyboard.DDTubeKeyboardView mKeyboard;
    private android.widget.LinearLayout mSuggestions;
    private android.widget.TextView mSuggestionsLabel;
    private androidx.leanback.widget.SearchBar mBar;
    private android.widget.EditText mEditor;
    private final android.os.Handler mLiveHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable mLiveResults = () -> {
        String query = getSearchBarText().trim();
        if (!query.isEmpty()) {
            loadSearchResult(query);
        }
    };

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupDDTubeSearch(view);
    }

    /** DDTube: the same sidebar as the main screen: icons always, names too while it has focus. */
    private void addSidebar(ViewGroup root) {
        android.content.Context context = getContext();
        if (context == null) {
            return;
        }
        mSidebar = new android.widget.LinearLayout(context);
        mSidebar.setOrientation(android.widget.LinearLayout.VERTICAL);
        int inset = getResources().getDimensionPixelSize(R.dimen.ddtube_space_m);
        mSidebar.setPadding(inset, getResources().getDimensionPixelSize(R.dimen.ddtube_search_rail_top), inset, 0);
        addSidebarRow(R.drawable.ddtube_nav_search, R.string.ddtube_rail_search, 0);
        addSidebarGap(R.dimen.ddtube_space_s);
        addSidebarRow(R.drawable.ddtube_nav_home, R.string.header_home, MediaGroup.TYPE_HOME);
        addSidebarRow(R.drawable.ddtube_nav_shorts, R.string.header_shorts, MediaGroup.TYPE_SHORTS);
        addSidebarRow(R.drawable.ddtube_nav_subscriptions, R.string.header_subscriptions, MediaGroup.TYPE_SUBSCRIPTIONS);
        addSidebarRow(R.drawable.ddtube_nav_library, R.string.ddtube_header_library, DDTubeFlags.SECTION_LIBRARY);
        addSidebarSeparator();
        addSidebarRow(R.drawable.ddtube_nav_music, R.string.header_music, MediaGroup.TYPE_MUSIC);
        addSidebarRow(R.drawable.ddtube_nav_live, R.string.ddtube_header_live, MediaGroup.TYPE_LIVE);
        addSidebarRow(R.drawable.ddtube_nav_gallery, R.string.ddtube_header_gallery, DDTubeFlags.SECTION_GALLERY);
        addSidebarGap(R.dimen.ddtube_nav_settings_gap);
        addSidebarRow(R.drawable.ddtube_nav_settings, R.string.header_settings, MediaGroup.TYPE_SETTINGS);
        // The column keeps its full width; closed, the panel around it is as wide as the icons.
        mSidebarPanel = new android.widget.FrameLayout(context);
        mSidebarPanel.setBackgroundColor(ContextCompat.getColor(context, R.color.ddtube_background));
        mSidebarPanel.addView(mSidebar, new ViewGroup.LayoutParams(
                getResources().getDimensionPixelSize(R.dimen.ddtube_nav_rail_expanded_width), ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(mSidebarPanel, new ViewGroup.LayoutParams(
                getResources().getDimensionPixelSize(R.dimen.ddtube_nav_rail_collapsed_width), ViewGroup.LayoutParams.MATCH_PARENT));
        setSidebarOpen(false);
    }

    private void addSidebarSeparator() {
        View line = new View(getContext());
        line.setBackgroundColor(ContextCompat.getColor(getContext(), R.color.ddtube_divider));
        android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Math.round(getResources().getDisplayMetrics().density)));
        int margin = getResources().getDimensionPixelSize(R.dimen.ddtube_nav_divider_margin);
        lp.setMargins(getResources().getDimensionPixelSize(R.dimen.ddtube_space_m), margin, 0, margin);
        mSidebar.addView(line, lp);
        mSidebarLine = line;
    }

    private void addSidebarGap(int heightRes) {
        mSidebar.addView(new View(getContext()), new android.widget.LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, getResources().getDimensionPixelSize(heightRes)));
    }

    /** @param sectionId the destination, or 0 for Search itself */
    private void addSidebarRow(int iconRes, int titleRes, int sectionId) {
        android.content.Context context = getContext();
        boolean isSearch = iconRes == R.drawable.ddtube_nav_search;
        android.content.res.ColorStateList content = ContextCompat.getColorStateList(context, R.color.ddtube_content_on_surface);
        android.widget.TextView row = new android.widget.TextView(context);
        android.graphics.drawable.Drawable icon = ContextCompat.getDrawable(context, iconRes).mutate();
        int size = getResources().getDimensionPixelSize(R.dimen.ddtube_nav_icon);
        icon.setBounds(0, 0, size, size);
        row.setCompoundDrawablesRelative(icon, null, null, null);
        androidx.core.widget.TextViewCompat.setCompoundDrawableTintList(row, content);
        int padding = getResources().getDimensionPixelSize(R.dimen.ddtube_space_m);
        row.setCompoundDrawablePadding(padding);
        row.setPadding(padding, 0, padding, 0);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setTag(titleRes);
        row.setContentDescription(getString(titleRes));
        row.setTextColor(content);
        row.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, getResources().getDimension(R.dimen.ddtube_text_button));
        row.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        row.setBackgroundResource(R.drawable.ddtube_rail_item_bg);
        row.setFocusable(true);
        row.setOnClickListener(v -> {
            closeSidebar();
            if (!isSearch) {
                BrowsePresenter.instance(getContext()).selectSection(sectionId);
                if (getActivity() != null) {
                    getActivity().finish();
                }
            }
        });
        row.setOnKeyListener((v, keyCode, event) -> {
            if (keyCode != KeyEvent.KEYCODE_DPAD_RIGHT) {
                return false;
            }
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                closeSidebar();
            }
            return true;
        });
        mSidebar.addView(row, new android.widget.LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, getResources().getDimensionPixelSize(R.dimen.ddtube_search_rail_row)));
    }

    private android.widget.LinearLayout mSidebar;
    private android.widget.FrameLayout mSidebarPanel;
    private View mSidebarLine;
    private boolean mSidebarOpen;

    /** Closed, the sidebar is an icon column that only openSidebar() can give focus to. */
    private void setSidebarOpen(boolean open) {
        mSidebarOpen = open;
        ViewGroup.LayoutParams lp = mSidebarPanel.getLayoutParams();
        lp.width = getResources().getDimensionPixelSize(open
                ? R.dimen.ddtube_nav_rail_expanded_width : R.dimen.ddtube_nav_rail_collapsed_width);
        mSidebarPanel.setLayoutParams(lp);
        // The frame around the panel does not clip: the line is cut to the icon column here.
        int inset = getResources().getDimensionPixelSize(R.dimen.ddtube_space_m);
        mSidebarLine.getLayoutParams().width = open ? ViewGroup.LayoutParams.MATCH_PARENT : lp.width - 2 * inset;
        mSidebarLine.requestLayout();
        mSidebar.setDescendantFocusability(open ? ViewGroup.FOCUS_AFTER_DESCENDANTS : ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        for (int i = 0; i < mSidebar.getChildCount(); i++) {
            View row = mSidebar.getChildAt(i);
            if (row instanceof android.widget.TextView) {
                ((android.widget.TextView) row).setText(open ? getString((int) row.getTag()) : "");
            }
        }
    }

    /** What had focus when the sidebar opened. */
    private View mFocusBeforeSidebar;

    private boolean openSidebar() {
        if (mSidebar == null || getView() == null) {
            return false;
        }
        mFocusBeforeSidebar = getView().findFocus();
        setSidebarOpen(true);
        return mSidebar.getChildAt(0).requestFocus(); // Search: the current destination
    }

    private void closeSidebar() {
        View previous = mFocusBeforeSidebar;
        mFocusBeforeSidebar = null;
        if (previous == null || !previous.isShown() || !previous.requestFocus()) {
            showKeyboard();
        }
        setSidebarOpen(false);
    }

    /** Opens (or returns to) the keyboard. */
    private boolean showKeyboard() {
        if (mKeyboard == null) {
            return false;
        }
        mKeyboard.setVisibility(View.VISIBLE);
        mTopPanel.setVisibility(View.VISIBLE);
        updateResultsOffset();
        return mKeyboard.focusKeys();
    }

    /**
     * DDTube: BACK closes the sidebar if it is open, then the keyboard (moving on to the
     * results, if there are any), and only then leaves Search.
     */
    public boolean handleBack() {
        if (mSidebarOpen) {
            closeSidebar();
            return true;
        }
        if (mKeyboard == null || !mKeyboard.isShown()) {
            return false;
        }
        if (getRowsSupportFragment() != null && getRowsSupportFragment().getVerticalGridView() != null) {
            androidx.leanback.widget.VerticalGridView grid = getRowsSupportFragment().getVerticalGridView();
            if (grid.getChildCount() > 0 && grid.requestFocus()) {
                return true; // the panel with the keyboard folds away with the focus
            }
        }
        View mic = mBar.findViewById(R.id.lb_search_bar_speech_orb);
        mKeyboard.setVisibility(View.INVISIBLE);
        return mic != null && mic.requestFocus();
    }

    /**
     * DDTube: Search is one screen whichever entry point opened it. The field never
     * takes focus, so the Android keyboard never opens; DDTube's keyboard types into
     * it. Suggestions and recent searches sit under the field, results below.
     */
    private void setupDDTubeSearch(View root) {
        mTopPanel = root.findViewById(R.id.ddtube_search_top);
        View mic = root.findViewById(R.id.lb_search_bar_speech_orb);
        if (mic != null) {
            mic.setOnKeyListener((v, keyCode, event) -> {
                if (event.getAction() != KeyEvent.ACTION_DOWN) {
                    return false;
                }
                if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                    return openSidebar();
                }
                // The keyboard was closed with BACK: DOWN opens it again.
                return keyCode == KeyEvent.KEYCODE_DPAD_DOWN && !mKeyboard.isShown() && showKeyboard();
            });
        }
        addSidebar(root.findViewById(R.id.lb_search_frame));
        mResultsFrame = root.findViewById(R.id.lb_results_frame);
        mKeyboard = root.findViewById(R.id.ddtube_search_keyboard);
        mSuggestions = root.findViewById(R.id.ddtube_search_suggestions);
        mSuggestionsLabel = root.findViewById(R.id.ddtube_search_suggestions_label);
        mBar = root.findViewById(R.id.lb_search_bar);
        mEditor = root.findViewById(R.id.lb_search_text_editor);
        if (mTopPanel == null || mKeyboard == null || mBar == null || mEditor == null) {
            return;
        }

        mEditor.setFocusable(false);
        mEditor.setFocusableInTouchMode(false);
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            mEditor.setShowSoftInputOnFocus(false);
        }
        setKeyboardAutoShowEnabled(false);

        mKeyboard.setListener(new com.liskovsoft.smartyoutubetv2.tv.ui.search.keyboard.DDTubeKeyboardView.Listener() {
            @Override
            public void onText(String text) {
                typeQuery(getSearchBarText() + text);
            }

            @Override
            public void onBackspace() {
                String query = getSearchBarText();
                if (!query.isEmpty()) {
                    typeQuery(query.substring(0, query.length() - 1));
                }
            }

            @Override
            public void onClear() {
                typeQuery("");
            }

            @Override
            public void onSearch() {
                String query = getSearchBarText().trim();
                if (!query.isEmpty()) {
                    mLiveHandler.removeCallbacks(mLiveResults);
                    submitQuery(query);
                }
            }
        });

        // LEFT from the keyboard: the suggestion on that level, else the sidebar.
        mKeyboard.setLeftEdgeHandler(row -> {
            int count = mSuggestions.getChildCount();
            if (count > 0) {
                return mSuggestions.getChildAt(Math.max(0, Math.min(row - 1, count - 1))).requestFocus();
            }
            return openSidebar();
        });

        // The panel steps aside while focus is in the results, and comes back on UP.
        mTopPanel.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> updateResultsOffset());
        root.getViewTreeObserver().addOnGlobalFocusChangeListener((oldFocus, newFocus) -> {
            boolean inResults = isInside(newFocus, mResultsFrame);
            int visibility = inResults ? View.GONE : View.VISIBLE;
            if (mTopPanel.getVisibility() != visibility) {
                mTopPanel.setVisibility(visibility);
                updateResultsOffset();
            }
        });
    }

    private void updateResultsOffset() {
        if (mResultsFrame == null || mTopPanel == null) {
            return;
        }
        int top = mTopPanel.getVisibility() == View.VISIBLE ? mTopPanel.getHeight() : 0;
        if (mResultsFrame.getPaddingTop() != top) {
            mResultsFrame.setPadding(mResultsFrame.getPaddingLeft(), top,
                    mResultsFrame.getPaddingRight(), mResultsFrame.getPaddingBottom());
        }
    }

    private static boolean isInside(View view, View parent) {
        for (View v = view; v != null && parent != null; v = v.getParent() instanceof View ? (View) v.getParent() : null) {
            if (v == parent) {
                return true;
            }
        }
        return false;
    }

    /** Text typed on DDTube's keyboard: update the field, suggestions, and (after a pause) results. */
    private void typeQuery(String query) {
        clearQueryComplete(); // new results must not pull focus off the keyboard
        mBar.setSearchQuery(query);
        mEditor.setSelection(mEditor.getText().length());
        mLiveHandler.removeCallbacks(mLiveResults);
        if (!query.trim().isEmpty()) {
            mLiveHandler.postDelayed(mLiveResults, LIVE_RESULTS_DELAY_MS);
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        if (getRowsSupportFragment() != null && getRowsSupportFragment().getVerticalGridView() != null) {
            androidx.leanback.widget.VerticalGridView grid = getRowsSupportFragment().getVerticalGridView();
            // Results start right under the upper panel (or at the top while it is hidden).
            grid.setWindowAlignmentOffset(getResources().getDimensionPixelSize(R.dimen.ddtube_search_results_align));
            // DOWN from the keyboard's bottom row enters the results. The grid itself
            // is not focusable (leanback), so a nextFocusDown id is ignored; move focus
            // into its rows directly.
            if (mKeyboard != null) {
                mKeyboard.setBottomEdgeHandler(() -> grid.getChildCount() > 0 && grid.requestFocus());
            }
            // UP from the first row of results brings back the field and the keyboard.
            grid.setOnKeyInterceptListener(event -> {
                if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0
                        && event.getKeyCode() == KeyEvent.KEYCODE_DPAD_LEFT && isOnFirstCard(grid)) {
                    return openSidebar();
                }
                if (event.getAction() == android.view.KeyEvent.ACTION_DOWN
                        && event.getKeyCode() == android.view.KeyEvent.KEYCODE_DPAD_UP
                        && grid.getSelectedPosition() <= 0 && mKeyboard != null) {
                    return showKeyboard();
                }
                return false;
            });
        }
    }

    private static boolean isOnFirstCard(androidx.leanback.widget.VerticalGridView grid) {
        View focused = grid.findFocus();
        while (focused != null && !(focused.getParent() instanceof androidx.leanback.widget.HorizontalGridView)) {
            focused = focused.getParent() instanceof View ? (View) focused.getParent() : null;
        }
        return focused != null
                && ((androidx.leanback.widget.HorizontalGridView) focused.getParent()).getChildAdapterPosition(focused) == 0;
    }

    @Override
    public void focusOnSearchField() {
        if (showKeyboard()) {
            return;
        }
        super.focusOnSearchField();
    }

    @Override
    protected void onSearchTags(String query, List<Tag> tags) {
        if (mSuggestions == null || getContext() == null) {
            return;
        }
        mSuggestions.removeAllViews();
        int count = tags != null ? Math.min(tags.size(), 5) : 0;
        boolean recent = TextUtils.isEmpty(query);
        mSuggestionsLabel.setText(TextUtils.isEmpty(query) ? R.string.ddtube_recent_searches : R.string.ddtube_search_suggestions);
        mSuggestionsLabel.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
        for (int i = 0; i < count; i++) {
            Tag tag = tags.get(i);
            android.widget.TextView item = new android.widget.TextView(getContext());
            android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                    getResources().getDimensionPixelSize(R.dimen.ddtube_suggestion_height));
            item.setLayoutParams(lp);
            item.setGravity(android.view.Gravity.CENTER_VERTICAL);
            int padding = getResources().getDimensionPixelSize(R.dimen.ddtube_space_m);
            item.setPadding(padding, 0, padding, 0);
            item.setText(tag.tag);
            item.setSingleLine(true);
            item.setEllipsize(TextUtils.TruncateAt.END);
            item.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, getResources().getDimension(R.dimen.ddtube_suggestion_text));
            item.setTextColor(androidx.core.content.ContextCompat.getColorStateList(getContext(), R.color.ddtube_content_on_surface));
            item.setBackgroundResource(R.drawable.ddtube_suggestion_bg);
            // A clock for a recent search, a magnifier for a suggestion; tinted with the text.
            android.graphics.drawable.Drawable icon = androidx.core.content.ContextCompat.getDrawable(getContext(),
                    recent ? R.drawable.ddtube_nav_history : R.drawable.ddtube_nav_search).mutate();
            int iconSize = getResources().getDimensionPixelSize(R.dimen.ddtube_suggestion_icon);
            icon.setBounds(0, 0, iconSize, iconSize);
            item.setCompoundDrawablesRelative(icon, null, null, null);
            item.setCompoundDrawablePadding(getResources().getDimensionPixelSize(R.dimen.ddtube_space_s));
            androidx.core.widget.TextViewCompat.setCompoundDrawableTintList(item,
                    androidx.core.content.ContextCompat.getColorStateList(getContext(), R.color.ddtube_content_on_surface));
            item.setFocusable(true);
            item.setClickable(true);
            item.setOnClickListener(v -> {
                mLiveHandler.removeCallbacks(mLiveResults);
                mBar.setSearchQuery(tag.tag);
                submitQuery(tag.tag);
            });
            item.setOnKeyListener((v, keyCode, event) -> {
                if (event.getAction() == android.view.KeyEvent.ACTION_DOWN
                        && keyCode == android.view.KeyEvent.KEYCODE_DPAD_RIGHT && mKeyboard != null) {
                    return mKeyboard.focusKeys();
                }
                if (event.getAction() == android.view.KeyEvent.ACTION_DOWN
                        && keyCode == android.view.KeyEvent.KEYCODE_DPAD_LEFT) {
                    return openSidebar();
                }
                return false;
            });
            mSuggestions.addView(item);
        }
        // DOWN from the field's controls goes into the list.
        View first = mSuggestions.getChildCount() > 0 ? mSuggestions.getChildAt(0) : null;
        if (first != null) {
            first.setId(View.generateViewId());
            for (int id : new int[]{R.id.lb_search_bar_speech_orb, R.id.lb_search_bar_search_orb, R.id.search_settings_orb}) {
                View orb = mBar.findViewById(id);
                if (orb != null) {
                    orb.setNextFocusDownId(first.getId());
                }
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        if (!mIsFragmentCreated) {
            mSearchPresenter.onViewResumed();
        }

        // Search opens on the keyboard. Without recent searches nothing else moved focus
        // there, and Android picked the microphone.
        if (mIsFragmentCreated && mKeyboard != null) {
            mKeyboard.post(() -> {
                View focused = getView() != null ? getView().findFocus() : null;
                if (focused == null || focused.getId() == R.id.lb_search_bar_speech_orb) {
                    showKeyboard();
                }
            });
        }

        mIsFragmentCreated = false;
    }

    @Override
    public void updateSearch(VideoGroup group) {
        if (isComputingLayout(group)) {
            return;
        }

        freeze(true);

        update(group);

        freeze(false);
    }

    @Override
    public void clearSearch() {
        mSearchQuery = null;

        for (VideoGroupObjectAdapter adapter : mSearchGroupAdapters.values()) {
            adapter.clear();
        }

        mSearchGroupAdapters.clear();

        ObjectAdapter resultsAdapter = getResultsAdapter();

        if (resultsAdapter == null) {
            return;
        }

        int size = resultsAdapter.size();
        int index = 0;

        for (int i = 0; i < size; i++) {
            Object row = resultsAdapter.get(index);
            if (row instanceof ListRow &&
                    ((ListRow) row).getAdapter() instanceof VideoGroupObjectAdapter) {
                // Notify about changes (could help with search autofocus)
                detachAdapter(index);
            } else {
                index++;
            }
        }
    }

    @Override
    public void clearSearchTags() {
        clearTags();
    }

    @Override
    public void removeSearchTag(Tag tag) {
        removeTag(tag);
    }

    @Override
    public void setTagsProvider(MediaServiceSearchTagProvider provider) {
        setSearchTagsProvider(provider);
    }

    @Override
    public void startSearch(String searchText) {
        startSearch(searchText, false);
    }

    @Override
    public String getSearchText() {
        return getSearchBarText();
    }

    @Override
    public void startVoiceRecognition() {
        startSearch(null, true);
    }

    @Override
    public boolean onQueryTextChange(String newQuery) {
        loadSearchTags(newQuery);

        // DDTube: clearing the field brings back the recently watched row.
        if (TextUtils.isEmpty(newQuery) && mSearchQuery != null) {
            clearSearch();
        }

        // Commit on voice input.
        // Note, that voice detection is far from ideal and may results duplicate search loading.
        if (isVoiceQuery(newQuery)) {
            loadSearchResult(newQuery);
        }

        return true;
    }

    @Override
    public boolean onQueryTextSubmit(String query) {
        loadSearchResult(query);
        return true;
    }

    @Override
    protected void focusOnResults() {
        if (mSearchData.isFocusOnResultsEnabled() && !TextUtils.isEmpty(mNewQuery)) {
            super.focusOnResults();
            if (getRowsSupportFragment() != null) {
                // Move selection to the videos (second row)
                getRowsSupportFragment().setSelectedPosition(findResultsIndex());
            }
        }
    }

    /**
     * Usually, but not always: first row - tags, second row is video results
     */
    private int findResultsIndex() {
        ObjectAdapter rows = getResultsAdapter();

        int index = -1;

        for (int i = 0; i < rows.size(); i++) {
            Object row = rows.get(i);
            if (row instanceof ListRow &&
                ((ListRow) row).getAdapter() instanceof VideoGroupObjectAdapter) {
                index = i;
                break;
            }
        }

        return index;
    }

    @Override
    protected void onItemViewClicked(Object item) {
        if (item instanceof Video) {
            mSearchPresenter.onVideoItemClicked((Video) item);
        } else if (item instanceof Tag) {
            startSearch(((Tag) item).tag, false);
        }
    }

    @Override
    protected void onItemViewSelected(Object item) {
        if (item instanceof Video) {
            mSearchPresenter.onVideoItemSelected((Video) item);
            checkScrollEnd((Video) item);
        }
    }

    /**
     * Fix: voice search: autofocus on results (mNewQuery is null)
     */
    @Override
    protected void submitQuery(String query) {
        mNewQuery = query;
        super.submitQuery(query);
    }

    @Override
    public void onSearchSettingsClicked() {
        mSearchPresenter.onSearchSettingsClicked();
    }

    private void checkScrollEnd(Video item) {
        VideoGroupObjectAdapter resultsAdapter = getItemResultsAdapter(item);

        if (resultsAdapter == null) {
            return;
        }

        int size = resultsAdapter.size();
        int index = resultsAdapter.indexOf(item);

        if (index > (size - ViewUtil.ROW_SCROLL_CONTINUE_NUM)) {
            mSearchPresenter.onScrollEnd((Video) resultsAdapter.get(size - 1));
        }
    }

    private VideoGroupObjectAdapter getItemResultsAdapter(Video item) {
        for (VideoGroupObjectAdapter adapter : mSearchGroupAdapters.values()) {
            int index = adapter.indexOf(item);

            if (index != -1) {
                return adapter;
            }
        }
        
        return null;
    }

    private void startSearch(String searchText, boolean enableRecognition) {
        mNewQuery = null;

        if (searchText != null) {
            setSearchQuery(searchText, true);
        } else {
            selectAllText();
            loadSearchTags("");
            // Show suggested videos on empty search
            loadSearchResult("");

            if (enableRecognition && isRecognitionAvailable()) {
                startRecognition();
            } else {
                focusOnSearchField();
            }
        }

        if (getRowsSupportFragment() != null) {
            // Move selection to the top
            getRowsSupportFragment().setSelectedPosition(0);
        }
    }

    /**
     * DDTube: "Recently watched" on the empty Search screen - real videos from this
     * device's playback history (VideoStateService), newest first. Nothing is shown
     * when there is no history. Search results replace the row (ACTION_REPLACE).
     */
    private void showRecentVideos() {
        if (getContext() == null) {
            return;
        }

        VideoGroupObjectAdapter existing = mSearchGroupAdapters.get(RECENT_VIDEOS_GROUP_ID);
        if (existing != null && containsAdapter(existing)) {
            return;
        }
        mSearchGroupAdapters.remove(RECENT_VIDEOS_GROUP_ID);

        List<Video> videos = com.liskovsoft.smartyoutubetv2.common.app.models.data.DDTubeData.recentLocalVideos(
                VideoStateService.instance(getContext()).getStates(), RECENT_VIDEOS_MAX);

        if (videos.isEmpty()) {
            return;
        }

        VideoGroup group = VideoGroup.from(videos);
        group.setId(RECENT_VIDEOS_GROUP_ID);
        group.setTitle(getString(R.string.ddtube_search_recent_videos));
        update(group);
    }

    @Override
    protected void onSearchTagsLoaded(String query) {
        // DDTube: the empty screen reads recent searches, then recently watched.
        if (TextUtils.isEmpty(query) && TextUtils.isEmpty(getSearchBarText())) {
            showRecentVideos();
        }
    }

    private boolean isRecognitionAvailable() {
        try {
            return SpeechRecognizer.isRecognitionAvailable(getContext());
        } catch (NullPointerException e) {
            // Attempt to invoke virtual method 'android.content.pm.PackageManager android.content.Context.getPackageManager()' on a null object reference
            return false;
        }
    }

    private void update(VideoGroup group) {
        int action = group.getAction();

        if (action == VideoGroup.ACTION_REPLACE) {
            clearSearch();
        } else if (action == VideoGroup.ACTION_SYNC) {
            VideoGroupObjectAdapter adapter = mSearchGroupAdapters.get(group.getId());
            if (adapter != null) {
                adapter.sync(group);
            }
            return;
        }

        if (group.isEmpty()) {
            return;
        }

        // DDTube: Shorts in a mixed result row get their own row of tall cards. In a
        // wide card YouTube's Shorts thumbnail is a narrow picture between two colour
        // bands; as a 9:16 card it fills the frame.
        if (!group.isShorts() && group.getVideos() != null) {
            List<Video> shorts = new java.util.ArrayList<>();
            for (Video video : group.getVideos()) {
                if (video.isShorts || looksLikeShort(video)) {
                    video.isShorts = true;
                    shorts.add(video);
                }
            }
            for (Video video : shorts) {
                group.remove(video);
            }
            if (group.isEmpty()) {
                addSearchShorts(shorts);
                return;
            }
            mPendingSearchShorts = shorts;
        }

        HeaderItem rowHeader = new HeaderItem(group.getTitle());
        int mediaGroupId = group.getId(); // Create unique int from category.

        VideoGroupObjectAdapter existingAdapter = mSearchGroupAdapters.get(mediaGroupId);

        if (existingAdapter == null) {
            VideoGroupObjectAdapter mediaGroupAdapter = new VideoGroupObjectAdapter(group, group.isShorts() ? mShortsPresenter : mCardPresenter);

            mSearchGroupAdapters.put(mediaGroupId, mediaGroupAdapter);
            
            attachAdapter(getResultsAdapter().size(), rowHeader, mediaGroupAdapter);
        } else {
            Log.d(TAG, "Continue row %s %s", group.getTitle(), System.currentTimeMillis());

            existingAdapter.add(group); // continue row
        }

        if (mPendingSearchShorts != null) {
            addSearchShorts(mPendingSearchShorts);
            mPendingSearchShorts = null;
        }
    }

    private static final int SHORTS_ROW_ID = R.id.ddtube_shorts_panel; // any id no real group has
    private List<Video> mPendingSearchShorts;

    /**
     * Search results do not flag Shorts. A playable video with no length, that is not
     * live or upcoming, is a Short there (every regular result carries its duration).
     * This only picks the row; the player goes by the stream itself (ShortsPolicy).
     */
    private static boolean looksLikeShort(Video video) {
        return video.videoId != null && !video.isLive && !video.isUpcoming && video.playlistId == null
                && android.text.TextUtils.isEmpty(video.badge) && video.getDurationMs() <= 0;
    }

    /** The Shorts row sits second, after the first row of regular results. */
    private void addSearchShorts(List<Video> shorts) {
        if (shorts.isEmpty() || getResultsAdapter() == null) {
            return;
        }
        // One group for the whole row: UP/DOWN in the Shorts viewer walk it, and a new
        // query clears it like any other row.
        VideoGroupObjectAdapter adapter = mSearchGroupAdapters.get(SHORTS_ROW_ID);
        VideoGroup row = adapter != null ? adapter.getAllGroups().get(0) : VideoGroup.from(new java.util.ArrayList<>());
        row.setId(SHORTS_ROW_ID);
        row.setTitle(getString(R.string.header_shorts));
        for (Video video : shorts) {
            row.add(video);
            video.setGroup(row);
        }
        if (adapter != null) {
            adapter.add(row);
        } else {
            adapter = new VideoGroupObjectAdapter(row, mShortsPresenter);
            mSearchGroupAdapters.put(SHORTS_ROW_ID, adapter);
            attachAdapter(Math.min(1, getResultsAdapter().size()), new HeaderItem(row.getTitle()), adapter);
        }
    }

    private void loadSearchResult(String searchQuery) {
        // Don't show suggested videos (empty query).
        // They are inaccurate and usually have problems with layout.
        if (!TextUtils.isEmpty(searchQuery) && !searchQuery.equals(mSearchQuery)) {
            mSearchQuery = searchQuery;
            mSearchPresenter.onSearch(searchQuery);
        }
    }

    /**
     * Check that previous query is null
     */
    private boolean isVoiceQuery(String newQuery) {
        if (TextUtils.isEmpty(newQuery)) {
            mNewQuery = null;
            return false;
        }

        boolean isVoice = mNewQuery == null && newQuery.length() > 1;

        mNewQuery = newQuery;

        return isVoice;
    }

    private int findPositionById(int id) {
        if (getResultsAdapter() != null) {
            VideoGroupObjectAdapter needed = mSearchGroupAdapters.get(id);
            for (int i = 0; i < getResultsAdapter().size(); i++) {
                Object row = getResultsAdapter().get(i);

                if (row instanceof ListRow) {
                    // Could be one of those: TagAdapter, VideoGroupObjectAdapter
                    ObjectAdapter adapter = ((ListRow) row).getAdapter();
                    if (adapter == needed) {
                        return i;
                    }
                }
            }
        }

        return -1;
    }

    private boolean isComputingLayout(VideoGroup group) {
        int action = group.getAction();

        // Attempt to fix: IllegalStateException: Cannot call this method while RecyclerView is computing a layout or scrolling
        if (action == VideoGroup.ACTION_SYNC && getRowsSupportFragment() != null && getRowsSupportFragment().getVerticalGridView() != null) {
            int position = findPositionById(group.getId());
            if (position != -1) {
                RecyclerView.ViewHolder viewHolder = getRowsSupportFragment().getVerticalGridView().findViewHolderForAdapterPosition(position);
                if (viewHolder != null) {
                    Object nestedRecyclerView = Helpers.getField(viewHolder, "mNestedRecyclerView");
                    if (nestedRecyclerView instanceof WeakReference) {
                        Object recyclerView = ((WeakReference<?>) nestedRecyclerView).get();
                        return recyclerView instanceof RecyclerView && ((RecyclerView) recyclerView).isComputingLayout();
                    }
                }
            }
        }

        return false;
    }

    public void onFinish() {
        mSearchPresenter.onFinish();
    }

    @Override
    public void finishReally() {
        LeanbackActivity activity = (LeanbackActivity) getActivity();

        if (activity != null) {
            activity.finishReally();
        }
    }

    private final class ItemViewLongPressedListener implements OnItemLongPressedListener {
        @Override
        public void onItemLongPressed(Presenter.ViewHolder itemViewHolder, Object item) {
            if (item instanceof Video) {
                mSearchPresenter.onVideoItemLongClicked((Video) item);
            } else if (item instanceof Tag) {
                mSearchPresenter.onTagLongClicked((Tag) item);
                //startSearch(((Tag) item).tag, false);
            }
        }
    }
}
