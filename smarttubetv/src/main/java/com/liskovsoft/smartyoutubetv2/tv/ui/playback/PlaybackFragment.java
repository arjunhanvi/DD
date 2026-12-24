package com.liskovsoft.smartyoutubetv2.tv.ui.playback;

import android.media.session.PlaybackState;
import android.os.Build.VERSION;
import android.os.Bundle;
import android.support.v4.media.MediaMetadataCompat;
import android.support.v4.media.session.MediaSessionCompat;
import android.support.v4.media.session.PlaybackStateCompat;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;
import android.view.ViewGroup;
import android.view.ViewStub;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.leanback.app.RowsSupportFragment;
import androidx.leanback.media.PlayerAdapter;
import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.leanback.widget.ClassPresenterSelector;
import androidx.leanback.widget.HeaderItem;
import androidx.leanback.widget.ListRow;
import androidx.leanback.widget.ListRowPresenter;
import androidx.leanback.widget.ObjectAdapter;
import androidx.leanback.widget.OnItemViewSelectedListener;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.Row;
import androidx.leanback.widget.RowPresenter;
import androidx.leanback.widget.RowPresenter.ViewHolder;

import com.github.vkay94.dtpv.DoubleTapPlayerAdapter;
import com.github.vkay94.dtpv.DoubleTapPlayerView;
import com.github.vkay94.dtpv.youtube.YouTubeOverlay;
import com.github.vkay94.dtpv.youtube.YouTubeOverlay.PerformListener;
import com.google.android.exoplayer2.ControlDispatcher;
import com.google.android.exoplayer2.DefaultControlDispatcher;
import com.google.android.exoplayer2.DefaultRenderersFactory;
import com.google.android.exoplayer2.Player;
import com.google.android.exoplayer2.SimpleExoPlayer;
import com.google.android.exoplayer2.ext.leanback.LeanbackPlayerAdapter;
import com.google.android.exoplayer2.ext.mediasession.MediaSessionConnector;
import com.google.android.exoplayer2.trackselection.AdaptiveTrackSelection;
import com.google.android.exoplayer2.trackselection.DefaultTrackSelector;
import com.google.android.exoplayer2.util.Util;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemFormatInfo;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.misc.DDTubeFlags;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerUI;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.ChatReceiver;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.SeekBarSegment;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.controller.ExoPlayerController;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.other.DebugInfoManager;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.other.ExoPlayerInitializer;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.other.SubtitleManager;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.versions.renderer.CustomOverridesRenderersFactory;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.versions.selector.RestoreTrackSelector;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter;
import com.liskovsoft.smartyoutubetv2.tv.presenter.CustomListRowPresenter;
import com.liskovsoft.smartyoutubetv2.tv.presenter.ShortsCardPresenter;
import com.liskovsoft.smartyoutubetv2.tv.presenter.VideoCardPresenter;
import com.liskovsoft.smartyoutubetv2.tv.presenter.base.OnItemLongPressedListener;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.UriBackgroundManager;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc.ProgressBarManager;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.PlaybackTransportRowPresenter;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.mod.SeekModePlaybackFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.mod.surface.SurfacePlaybackFragmentGlueHost;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.other.BackboneQueueNavigator;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.other.VideoPlayerGlue;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.other.VideoPlayerGlue.OnActionClickedListener;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.previewtimebar.StoryboardSeekDataProvider;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.chat.LiveChatView;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.time.DateTimeView;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.time.EndingTimeView;
import com.liskovsoft.googlecommon.common.helpers.YouTubeHelper;

import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Plays selected video, loads playlist and related videos, and delegates playback to
 * {@link VideoPlayerGlue}.
 */
public class PlaybackFragment extends SeekModePlaybackFragment implements PlaybackView {
    /**
     * DDTube: the video title block at the top of the screen.
     *
     * <p>YouTube TV shows the title and its metadata at the very top, over the
     * picture. Leanback's transport row shows them just above the timeline instead,
     * low down and inside the control stack. These three views are the top block;
     * the transport row's own controls_card is hidden in the layout so nothing is
     * drawn twice. They follow the controls overlay in and out.
     */
    private View mTitleGroup;
    private TextView mTitleView;
    private TextView mSubtitleView;
    /** DDTube: chapter name shown beside the elapsed time on the timeline. */
    private TextView mChapterTitleView;

    private static final String TAG = PlaybackFragment.class.getSimpleName();
    private static final String SELECTED_VIDEO_ID = "SelectedVideoId";
    private static final int UPDATE_DELAY_MS = 100;
    private static final int SUGGESTIONS_START_INDEX = 1;
    private VideoPlayerGlue mPlayerGlue;
    private SimpleExoPlayer mPlayer;
    private PlaybackPresenter mPlaybackPresenter;
    private ArrayObjectAdapter mRowsAdapter;
    private ListRowPresenter mRowPresenter;
    private VideoCardPresenter mCardPresenter;
    private ShortsCardPresenter mShortsPresenter;
    private Map<Integer, VideoGroupObjectAdapter> mVideoGroupAdapters;
    private ExoPlayerController mExoPlayerController;
    private ExoPlayerInitializer mPlayerInitializer;
    private SubtitleManager mSubtitleManager;
    private DebugInfoManager mDebugInfoManager;
    private UriBackgroundManager mBackgroundManager;
    private RowsSupportFragment mRowsSupportFragment;
    private boolean mIsUIAnimationsEnabled = false;
    private boolean mIsEngineBlocked;
    private MediaSessionCompat mMediaSession;
    private MediaSessionConnector mMediaSessionConnector;
    private DoubleTapPlayerAdapter mDoubleTapPlayerAdapter;
    private YouTubeOverlay mYouTubeOverlay;
    private Boolean mIsControlsShownPreviously;
    private Video mPendingFocus;
    private String mSelectedVideoId;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(null); // trying to fix bug with presets

        if (getContext() == null) {
            throw new IllegalStateException("Can't create PlaybackFragment: the context is null");
        }

        mSelectedVideoId = savedInstanceState != null ? savedInstanceState.getString(SELECTED_VIDEO_ID, null) : null;
        mVideoGroupAdapters = new HashMap<>();
        mBackgroundManager = getLeanbackActivity().getBackgroundManager();
        mBackgroundManager.setBackgroundColor(ContextCompat.getColor(getContext(), R.color.player_background));
        mPlayerInitializer = new ExoPlayerInitializer(getContext());

        mPlaybackPresenter = PlaybackPresenter.instance(getContext());
        mPlaybackPresenter.setView(this);
        mExoPlayerController = new ExoPlayerController(getContext(), mPlaybackPresenter);

        // Fix open previous video
        if (mPlaybackPresenter.getVideo() != null) {
            mSelectedVideoId = null;
        }

        initPresenters();
        setupEventListeners();
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        mPlaybackPresenter.onViewInitialized();

        if (mSelectedVideoId != null) {
            mPlaybackPresenter.openVideo(mSelectedVideoId);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View root = super.onCreateView(inflater, container, savedInstanceState);

        // We should use internal progress manager because it's used in many places like Exo engine etc.
        // ProgressBar.setRootView already called at this moment.
        ProgressBarManager.setup(getProgressBarManager(), (ViewGroup) root);

        if (root != null) {
            mTitleGroup = root.findViewById(R.id.ddtube_player_title_group);
            mTitleView = root.findViewById(R.id.ddtube_player_title);
            mSubtitleView = root.findViewById(R.id.ddtube_player_subtitle);
            mChapterTitleView = root.findViewById(R.id.ddtube_chapter_title);
            setupShortsPanel(root);
        }

        return root;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        // Store position in case activity is crashed
        outState.putString(SELECTED_VIDEO_ID, getVideo() != null ? getVideo().videoId : null);
    }

    /**
     * Update background depending what's shown: controls or suggestions
     */
    private void updatePlayerBackground() {
        if (isOverlayShown()) {
            setBackgroundResource(isSuggestionsShown() ? R.drawable.player_background_suggestions : R.drawable.player_background_controls);
        }
        // DDTube: the title and metadata belong to the controls; with the suggestion
        // shelves scrolled up they would sit underneath the shelf headings.
        if (mTitleGroup != null) {
            mTitleGroup.setAlpha(isSuggestionsShown() ? 0f : 1f);
        }
    }

    // NOTE: depending of SDK version Start/Stop may be called with delay (SDK_INT > 23) or not called at all (PIP/Dialogs)!

    /**
     * Not called when using PIP or Dialogs on API >= 24
     */
    @Override
    public void onStart() {
        super.onStart();

        // Fix controls pop-up on Activity start/resume.
        // Should be called on earlier stage.
        hideControlsOverlay(true);

        if (Util.SDK_INT > 23) {
            initializePlayer();
        }
    }

    /**
     * Not called when using PIP or Dialogs on API >= 24
     */
    @Override
    public void onStop() {
        super.onStop();

        if (Util.SDK_INT > 23) {
            maybeReleasePlayer();
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        if ((Util.SDK_INT <= 23 || mPlayer == null)) {
            initializePlayer();
        }

        // NOTE: don't move this into another place! Multiple components rely on it.
        mPlaybackPresenter.onViewResumed();

        showHideWidgets(true); // PIP mode fix
        blockEngine(false); // reset bg mode
        restoreShortsActionFocus(); // DDTube: back from Comments/Save/More
        //ExoPlayerInitializer.enableAudioFocus(mPlayer, true); // Restore focus after PIP
    }

    @Override
    public void onPause() {
        super.onPause();

        // NOTE: don't move this into another place! Multiple components rely on it.
        mPlaybackPresenter.onViewPaused();

        if (Util.SDK_INT <= 23) {
            maybeReleasePlayer();
        }

        showHideWidgets(false); // PIP mode fix
        //ExoPlayerInitializer.enableAudioFocus(mPlayer, false); // Disable focus in PIP
    }

    public void onDispatchKeyEvent(KeyEvent event) {
        // NOP
    }

    public void onDispatchTouchEvent(MotionEvent event) {
        if (mDoubleTapPlayerAdapter != null && !isOverlayShown()) {
            boolean handled = mDoubleTapPlayerAdapter.onTouchEvent(event);

            if (handled)
                return;
        }

        applyTickle(event);
    }

    public void onDispatchGenericMotionEvent(MotionEvent event) {
        applyTickle(event);
    }

    private void applyTickle(MotionEvent event) {
        if (getView() != null && !isOverlayShown()) {
            getView().requestFocus(); // fix mouse DPAD emulation on API 28+
        }

        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            tickle(); // show Player UI
        }

        mPlaybackPresenter.onKeyDown(-1); // reset ui timer
    }

    public void onFinish() {
        if (Util.SDK_INT > 23) {
            maybeReleasePlayer();
        }

        mPlaybackPresenter.onFinish();
    }

    public void onPIPChanged(boolean isInPIP) {
        if (!isInPIP) {
            // Fix partially disappeared buttons after exit from PIP???
            notifyPlaybackRowChanged();
        }
    }

    @Override
    protected void onSeekPositionChanged(long positionMs) {
        mPlaybackPresenter.onSeekPositionChanged(positionMs);
    }

    public void skipToNext() {
        if (mPlayerGlue != null) {
            mPlayerGlue.next();
        }
    }

    public void skipToPrevious() {
        if (mPlayerGlue != null) {
            mPlayerGlue.previous();
        }
    }

    public void rewind() {
        if (mPlayerGlue != null) {
            mPlayerGlue.rewind();
        }
    }

    public void fastForward() {
        if (mPlayerGlue != null) {
            mPlayerGlue.fastForward();
        }
    }

    private int getPlayerRowIndex() {
        int selectedPosition = 0;

        if (mRowsSupportFragment != null && mRowsSupportFragment.getVerticalGridView() != null) {
            selectedPosition = mRowsSupportFragment.getVerticalGridView().getSelectedPosition();
        }

        return selectedPosition;
    }

    private void setPlayerRowIndex(int index) {
        if (mRowsSupportFragment != null && mRowsSupportFragment.getVerticalGridView() != null) {
            mRowsSupportFragment.getVerticalGridView().setSelectedPosition(index);
        }
    }

    @Override
    public void restartEngine() {
        if (isDetached() || getContext() == null) {
            Log.e(TAG, "Can't restart engine. Seems that player activity is being destroyed.");
            return;
        }

        releasePlayer();
        // Improve memory usage??? Player may hangs on a second after close
        //Runtime.getRuntime().gc();
        initializePlayer();
    }

    @Override
    public void reloadPlayback() {
        if (mPlayer != null) {
            mPlaybackPresenter.onEngineReleased();
            mPlaybackPresenter.onEngineInitialized();
        }
    }

    /**
     * Internal method. Intended for enclosed Activity.
     */
    public void maybeReleasePlayer() {
        if (isEngineBlocked()) {
            Log.d(TAG, "releasePlayer: Playback activity is blocked. Exiting...");
            return;
        }

        releasePlayer();
    }

    private void releasePlayer() {
        if (mPlayer != null) {
            Log.d(TAG, "releasePlayer: Start releasing player engine...");
            mPlaybackPresenter.onEngineReleased();
            destroyPlayerObjects();
        }
    }

    private void initializePlayer() {
        if (mPlayer != null) {
            Log.d(TAG, "Skip player initialization.");
            return;
        }

        createPlayerObjects();

        mPlaybackPresenter.setView(this); // replaced by the embed player?
        mPlaybackPresenter.onEngineInitialized();
    }

    private void destroyPlayerObjects() {
        setAdapter(null); // PlayerGlue->LeanbackPlayerAdapter->Context memory leak fix
        if (mRowsAdapter != null) {
            mRowsAdapter.clear();
            mRowsAdapter = null;
        }
        // pollution exo SegmentBase.SegmentTimelineElement 3 million allocation and grown after the player reinstantiation
        setPlaybackRow(null);
        setOnPlaybackItemViewClickedListener(null);
        setHostCallback(null);
        setPlaybackSeekUiClient(null);
        setPlaybackRowPresenter(null);
        setOnKeyInterceptListener(null);
        if (mRowsSupportFragment != null && mRowsSupportFragment.getVerticalGridView() != null) {
            mRowsSupportFragment.getVerticalGridView().setAdapter(null);
            mRowsSupportFragment.getBridgeAdapter().clear();
            mRowsSupportFragment.getBridgeAdapter().getPresenterMapper().clear();
            mRowsSupportFragment = null;
        }
        if (mMediaSessionConnector != null) {
            mMediaSessionConnector.setPlayer(null);
            mMediaSessionConnector.setControlDispatcher(null);
            mMediaSessionConnector.setMediaMetadataProvider(null);
            mMediaSessionConnector.setQueueNavigator(null);
            mMediaSessionConnector = null;
        }
        if (mMediaSession != null) {
            mMediaSession.setActive(false);
            mMediaSession.release();
            mMediaSession = null;
        }
        if (mPlayerGlue != null) {
            ((PlaybackTransportRowPresenter) mPlayerGlue.getPlaybackRowPresenter()).setOnActionLongClickedListener(null);
            ((PlaybackTransportRowPresenter) mPlayerGlue.getPlaybackRowPresenter()).setOnActionClickedListener(null);
            mPlayerGlue.getPlayerAdapter().onDetachedFromHost();
            mPlayerGlue.setHost(null);
            mPlayerGlue = null;
        }
        if (mDebugInfoManager != null) {
            mDebugInfoManager.show(false);
            mDebugInfoManager = null;
        }
        mPlayerInitializer.release();
        // Fix access calls when player isn't initialized
        mExoPlayerController.release();
        mPlayer = null;
        mSubtitleManager = null;
        if (mYouTubeOverlay != null) {
            mYouTubeOverlay
                    .player(null)
                    .playerView(null)
                    .performListener(null);
        }
        mDoubleTapPlayerAdapter = null;
    }

    private void createPlayerObjects() {
        // NOTE: position matters!

        createPlayer();

        createPlayerGlue();

        //createSubtitleManager();

        //createDebugManager();

        createMediaSession();

        initializePlayerRows();

        initializeGlobalClock();

        initializeGlobalEndingTime();

        initializePixelRatio();

        initializeDoubleTapHandler();
    }

    private void createPlayer() {
        // Use default or pass your bandwidthMeter here: bandwidthMeter = new DefaultBandwidthMeter.Builder(getContext()).build()
        DefaultTrackSelector trackSelector = new RestoreTrackSelector(new AdaptiveTrackSelection.Factory());
        mExoPlayerController.setTrackSelector(trackSelector);

        DefaultRenderersFactory renderersFactory = new CustomOverridesRenderersFactory(getContext());
        mPlayer = mPlayerInitializer.createPlayer(getContext(), renderersFactory, trackSelector);

        mExoPlayerController.setPlayer(mPlayer);
    }

    private void createPlayerGlue() {
        PlayerAdapter playerAdapter = new LeanbackPlayerAdapter(getContext(), mPlayer, UPDATE_DELAY_MS); // NOTE: possible context memory leak

        OnActionClickedListener playerActionListener = new PlayerActionListener();
        mPlayerGlue = new VideoPlayerGlue(getContext(), playerAdapter, playerActionListener); // NOTE: possible context memory leak
        mPlayerGlue.setHost(new SurfacePlaybackFragmentGlueHost(this));
        mPlayerGlue.setSeekEnabled(true);
        // Static sabr timeline doesn't know the live stream state. Ask the controller when needed (like dash does)
        mPlayerGlue.setLiveStateProvider(mExoPlayerController);
        mPlayerGlue.setControlsOverlayAutoHideEnabled(false); // don't show controls on some player events like play/pause/end
        StoryboardSeekDataProvider.setSeekProvider(mPlayerGlue);
        hideControlsOverlay(true); // fix player ui not synced correctly

        mIsUIAnimationsEnabled = getPlayerTweaksData().isUIAnimationsEnabled();

        mExoPlayerController.setPlayerView(mPlayerGlue);
    }

    private void createSubtitleManager() {
        if (getView() == null || mPlayer == null) {
            return;
        }

        if (mSubtitleManager == null) {
            mSubtitleManager = new SubtitleManager(getView().findViewById(R.id.leanback_subtitles));

            // subs renderer
            if (mPlayer.getTextComponent() != null) {
                mPlayer.getTextComponent().addTextOutput(mSubtitleManager);
            }
        }
    }

    private void createDebugManager() {
        if (getView() == null) {
            return;
        }

        if (mDebugInfoManager == null) {
            mDebugInfoManager = new DebugInfoManager(getView().findViewById(R.id.debug_view_group), mPlayer, mPlayerInitializer);
        }
    }

    private void initializeGlobalClock() {
        if (getView() == null) {
            return;
        }

        DateTimeView clock = getView().findViewById(R.id.global_time);
        clock.showDate(false);
        clock.setVisibility(getPlayerData().isGlobalClockEnabled() ? View.VISIBLE : View.GONE);
    }

    private void initializeGlobalEndingTime() {
        if (getView() == null) {
            return;
        }

        EndingTimeView endingTime = getView().findViewById(R.id.global_ending_time);
        endingTime.setVisibility(getPlayerData().isGlobalEndingTimeEnabled() ? View.VISIBLE : View.GONE);
    }

    private void initializePixelRatio() {
        setPixelRatio(getPlayerTweaksData().getPixelRatio());
    }

    private void initializeDoubleTapHandler() {
        if (getContext() == null || getView() == null || !Helpers.isTouchSupported(getContext())) {
            return;
        }

        if (mYouTubeOverlay == null) {
            ViewStub youTubeOverlayStub = getView().findViewById(R.id.youtube_overlay_stub);
            if (youTubeOverlayStub != null) {
                mYouTubeOverlay = (YouTubeOverlay) youTubeOverlayStub.inflate();
            } else {
                mYouTubeOverlay = getView().findViewById(R.id.youtube_overlay);
            }
        }

        mDoubleTapPlayerAdapter = new DoubleTapPlayerAdapter(getView());
        mDoubleTapPlayerAdapter.onSingleTap(this::applyTickle);
        mDoubleTapPlayerAdapter.controller(mYouTubeOverlay);
        mYouTubeOverlay
                .player(mPlayer)
                .playerView(mDoubleTapPlayerAdapter)
                .seekSeconds(getPlayerData().getSeekIncrementMs() / 1_000)
                .performListener(new PerformListener() {
            @Override
            public void onAnimationStart() {
                mYouTubeOverlay.setVisibility(View.VISIBLE);
            }

            @Override
            public void onAnimationEnd() {
                mYouTubeOverlay.setVisibility(View.GONE);
            }

            @Override
            public Boolean shouldForward(@NonNull Player player, @NonNull DoubleTapPlayerView playerView, float posX) {
                if (player.getPlaybackState() == PlaybackState.STATE_ERROR ||
                        player.getPlaybackState() == PlaybackState.STATE_NONE ||
                        player.getPlaybackState() == PlaybackState.STATE_STOPPED) {

                    playerView.cancelInDoubleTapMode();
                    return false;
                }

                if (player.getCurrentPosition() > 500 && posX < playerView.getPlayerWidth() * 0.35)
                    return false;

                if (player.getCurrentPosition() < player.getDuration() && posX > playerView.getPlayerWidth() * 0.65)
                    return true;

                return false;
            }
        });
    }

    private void createMediaSession() {
        if (VERSION.SDK_INT <= 19 || getContext() == null) {
            // Fix Android 4.4 bug: java.lang.IllegalArgumentException: MediaButtonReceiver component may not be null
            return;
        }

        // NOTE: No way to disable only a notifications. We need to disable the media session instead.
        boolean disableNotifications = getPlayerTweaksData().isPlaybackNotificationsDisabled();
        mMediaSession = new MediaSessionCompat(getContext().getApplicationContext(), getContext().getPackageName()); // NOTE: mem leak fix (SegmentTimelineElement)
        mMediaSession.setActive(!disableNotifications);
        mMediaSessionConnector = new MediaSessionConnector(mMediaSession);

        try {
            mMediaSessionConnector.setPlayer(mPlayer);
        } catch (NoSuchMethodError e) {
            // Android 9, Sony
            // No virtual method setState(IJFJ)Landroid/media/session/PlaybackState$Builder;
            // in class Landroid/media/session/PlaybackState$Builder;
            return;
        }

        // NOTE: Don't set to null. This won't disable a notifications but makes them empty.
        mMediaSessionConnector.setMediaMetadataProvider(player -> {
            if (getVideo() == null) {
                return null;
            }

            MediaMetadataCompat.Builder metadataBuilder = new MediaMetadataCompat.Builder();

            metadataBuilder.putString(MediaMetadataCompat.METADATA_KEY_MEDIA_ID, getVideo().videoId);
            metadataBuilder.putString(MediaMetadataCompat.METADATA_KEY_TITLE, getVideo().getTitleFull());
            metadataBuilder.putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_TITLE, getVideo().getTitleFull());
            metadataBuilder.putString(MediaMetadataCompat.METADATA_KEY_ARTIST, getVideo().getAuthor());
            metadataBuilder.putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_SUBTITLE, Helpers.toString(getVideo().getSecondTitleFull()));
            metadataBuilder.putString(MediaMetadataCompat.METADATA_KEY_ALBUM_ART_URI, getVideo().getCardImageUrl());
            metadataBuilder.putLong(MediaMetadataCompat.METADATA_KEY_DURATION, getDurationMs());

            return metadataBuilder.build();
        });

        mMediaSessionConnector.setQueueNavigator(new BackboneQueueNavigator() {
            @Override
            public long getSupportedQueueNavigatorActions(Player player) {
                return PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS | PlaybackStateCompat.ACTION_SKIP_TO_NEXT;
            }

            @Override
            public void onSkipToPrevious(Player player, ControlDispatcher controlDispatcher) {
                mPlaybackPresenter.onPreviousClicked();
            }

            @Override
            public void onSkipToNext(Player player, ControlDispatcher controlDispatcher) {
                mPlaybackPresenter.onNextClicked();
            }
        });

        // Fix exoplayer pause when switching AFR. The code seems buggy.
        mMediaSessionConnector.setControlDispatcher(new DefaultControlDispatcher() {
            @Override
            public boolean dispatchSetPlayWhenReady(Player player, boolean playWhenReady) {
                // Fix exoplayer pause after activity is resumed (AFR switching).
                // It's tied to activity state transitioning because window has different mode.
                // NOTE: may be a problems with background playback or bluetooth button events
                if (System.currentTimeMillis() - getPlayerData().getAfrSwitchTimeMs() < 5_000) {
                    return false;
                }

                return super.dispatchSetPlayWhenReady(player, playWhenReady);
            }
        });
    }

    private void initializePlayerRows() {
        mRowsSupportFragment = (RowsSupportFragment) getChildFragmentManager().findFragmentById(
                R.id.playback_controls_dock);

        /*
         * To add a new row to the mPlayerAdapter and not lose the controls row that is provided by the
         * glue, we need to compose a new row with the controls row and our related videos row.
         *
         * We start by creating a new {@link ClassPresenterSelector}. Then add the controls row from
         * the media player glue, then add the related videos row.
         */
        ClassPresenterSelector presenterSelector = new ClassPresenterSelector();
        presenterSelector.addClassPresenter(
                mPlayerGlue.getControlsRow().getClass(), mPlayerGlue.getPlaybackRowPresenter());
        presenterSelector.addClassPresenter(ListRow.class, mRowPresenter);

        mRowsAdapter = new ArrayObjectAdapter(presenterSelector);

        // player controls row
        mRowsAdapter.add(mPlayerGlue.getControlsRow());

        setAdapter(mRowsAdapter);
    }

    private void initPresenters() {
        mRowPresenter = new CustomListRowPresenter() {
            @Override
            protected void onBindRowViewHolder(RowPresenter.ViewHolder holder, Object item) {
                super.onBindRowViewHolder(holder, item);

                focusPendingSuggestedItem(holder);
            }

            @Override
            protected void onRowViewSelected(RowPresenter.ViewHolder holder, boolean selected) {
                super.onRowViewSelected(holder, selected);

                updatePlayerBackground();

                // Don't select the pending item here because multiple items will be focused.
                //if (selected) {
                //    focusPendingSuggestedItem();
                //}
            }
        };
        mRowPresenter.enableChildRoundedCorners(getMainUIData().isUiTweakEnabled(MainUIData.UI_TWEAK_ROUNDED_CORNERS));

        mCardPresenter = new VideoCardPresenter();
        mShortsPresenter = new ShortsCardPresenter();
    }

    private void setupEventListeners() {
        setOnItemViewClickedListener(new ItemViewClickedListener());
        setOnItemViewSelectedListener(new ItemViewSelectedListener());
        mCardPresenter.setOnItemViewLongPressedListener(new ItemViewLongPressedListener());
        mShortsPresenter.setOnItemViewLongPressedListener(new ItemViewLongPressedListener());
    }

    private final class ItemViewLongPressedListener implements OnItemLongPressedListener {
        @Override
        public void onItemLongPressed(
                Presenter.ViewHolder itemViewHolder,
                Object item) {

            if (item instanceof Video) {
                mPlaybackPresenter.onSuggestionItemLongClicked((Video) item);
            }
        }
    }

    private final class ItemViewClickedListener implements androidx.leanback.widget.OnItemViewClickedListener {
        @Override
        public void onItemClicked(
                Presenter.ViewHolder itemViewHolder,
                Object item,
                RowPresenter.ViewHolder rowViewHolder,
                Row row) {

            if (item instanceof Video) {
                mPlaybackPresenter.onSuggestionItemClicked((Video) item);
            }
        }
    }

    private final class ItemViewSelectedListener implements OnItemViewSelectedListener {
        @Override
        public void onItemSelected(Presenter.ViewHolder itemViewHolder, Object item,
                                   RowPresenter.ViewHolder rowViewHolder, Row row) {
            if (item instanceof Video) {
                mBackgroundManager.setBackgroundFrom((Video) item);

                checkScrollEnd((Video)item);
            }
        }

        private void checkScrollEnd(Video item) {
            for (VideoGroupObjectAdapter adapter : mVideoGroupAdapters.values()) {
                int index = adapter.indexOf(item);

                if (index != -1) {
                    int size = adapter.size();
                    if (index > (size - 4)) {
                        mPlaybackPresenter.onScrollEnd(item);
                    }
                    break;
                }
            }
        }
    }

    private class PlayerActionListener implements VideoPlayerGlue.OnActionClickedListener {
        @Override
        public void onPrevious() {
            mPlaybackPresenter.onPreviousClicked();
        }

        @Override
        public void onNext() {
            mPlaybackPresenter.onNextClicked();
        }

        @Override
        public void onPlay() {
            mPlaybackPresenter.onPlayClicked();
        }

        @Override
        public void onPause() {
            mPlaybackPresenter.onPauseClicked();
        }

        @Override
        public void onAction(int actionId, int actionIndex) {
            mPlaybackPresenter.onButtonClicked(actionId, actionIndex);
        }

        @Override
        public void onLongAction(int actionId, int actionIndex) {
            mPlaybackPresenter.onButtonLongClicked(actionId, actionIndex);
        }

        @Override
        public void onTopEdgeFocused() {
            showOverlay(false);
        }

        @Override
        public boolean onKeyDown(int keyCode) {
            return mPlaybackPresenter.onKeyDown(keyCode);
        }
    }

    // Begin Ui events

    @Override
    public void setVideo(Video video) {
        mExoPlayerController.setVideo(video);

        if (mPlayerGlue != null && video != null) {
            // Preserve player formatting
            CharSequence title = video.getTitleFull() != null ? video.getTitleFull() : "...";
            CharSequence subtitle = video.getSecondTitleFull() != null ? createSubtitle(video) : "...";

            mPlayerGlue.setTitle(title);
            mPlayerGlue.setSubtitle(subtitle);
            mPlayerGlue.setVideo(video);

            // DDTube: the on-screen line is the compact one the cards use ("Channel -
            // views - age"). The full subtitle (likes and dislikes as emoji, subscriber
            // count, publish date) made a long cluttered line over the video; it is
            // still handed to the glue above for anything that reads it.
            CharSequence compact = video.getSecondTitle() != null ? video.getSecondTitle() : subtitle;
            updateTitleOverlay(title, compact);
            applyShortsBackdrop(video);
            updateShortsPanel(video);
        }
    }

    @Override
    public void showBackground(String url) {
        mBackgroundManager.showBackground(url);
    }

    /**
     * DDTube: gives Shorts a backdrop instead of black bars.
     *
     * <p>A 9:16 video letterboxed on a flat black screen is the clearest visual tell
     * that this is not YouTube's Shorts player; YouTube fills the surround with a
     * colour taken from the video. The engine already carries a backdrop image per
     * video, so this uses that rather than running a palette extraction on the
     * playback path. Falls through to the normal player background for anything that
     * is not a Short, and for a Short with no backdrop image.
     */
    private void applyShortsBackdrop(Video video) {
        if (!DDTubeFlags.SHORTS_BACKDROP_ENABLED) {
            return;
        }

        if (video != null && video.isShorts && video.bgImageUrl != null) {
            showBackground(video.bgImageUrl);
        }
    }

    @Override
    public void showBackgroundColor(int colorResId) {
        mBackgroundManager.showBackgroundColor(colorResId);
    }

    private CharSequence createSubtitle(Video video) {
        CharSequence result = video.getSecondTitleFull();

        if (getContext() != null && video.isLive) {
            result = TextUtils.concat( result, " ", Video.TERTIARY_TEXT_DELIM, " ", Utils.color(getContext().getString(R.string.badge_live), ContextCompat.getColor(getContext(), R.color.red)));
        }

        if (getContext() != null && video.likeCount != null) {
            result = TextUtils.concat(result, " ", Video.TERTIARY_TEXT_DELIM, " ", video.likeCount, Helpers.NON_BREAKING_SPACE, Helpers.THUMB_UP); // color of thumb cannot be changed
        }

        if (getContext() != null && video.dislikeCount != null) {
            result = TextUtils.concat(result, " ", Video.TERTIARY_TEXT_DELIM, " ", video.dislikeCount, Helpers.NON_BREAKING_SPACE, Helpers.THUMB_DOWN); // color of thumb cannot be changed
        }

        if (getContext() != null && video.subscriberCount != null) {
            result = TextUtils.concat(result, " ", Video.TERTIARY_TEXT_DELIM, " ", video.subscriberCount.replace(" ", Helpers.NON_BREAKING_SPACE));
        }

        return result;
    }

    private CharSequence createNextTitle(Video video) {
        CharSequence result = null;

        if (video != null) {
            result = YouTubeHelper.createInfo(video.getTitle(), video.getAuthor());
        }

        return result;
    }

    @Override
    public void loadStoryboard() {
        if (mPlayerGlue.getSeekProvider() instanceof StoryboardSeekDataProvider) {
            ((StoryboardSeekDataProvider) mPlayerGlue.getSeekProvider()).init(getVideo(), mExoPlayerController.getDurationMs());
        }
    }

    @Override
    public void setTitle(String title) {
        mPlayerGlue.setTitle(title);

        if (mTitleView != null) {
            mTitleView.setText(title);
        }
    }

    @Override
    public void showProgressBar(boolean show) {
        if (getProgressBarManager() == null) {
            return;
        }

        // Fix interrupted progress (by suggestions, etc). The video player can handle these states correctly.
        if (mExoPlayerController.isLoading() || mExoPlayerController.isBuffering()) {
            return;
        }

        if (show) {
            getProgressBarManager().show();
        } else {
            getProgressBarManager().hide();
        }
    }

    @Override
    public void setSeekBarSegments(List<SeekBarSegment> segments) {
        if (mPlayerGlue != null) {
            mPlayerGlue.setSeekBarSegments(segments);
        }
    }

    @Override
    public void updateEndingTime() {
        if (getView() != null) {
            EndingTimeView endingTime = getView().findViewById(R.id.global_ending_time);
            endingTime.update();
        }
    }

    @Override
    public void setChatReceiver(ChatReceiver chatReceiver) {
        if (getView() != null) {
            LiveChatView liveChat = getView().findViewById(R.id.live_chat);
            liveChat.setChatReceiver(chatReceiver);
        }
    }

    // End Ui events

    // Begin Engine Events

    @Override
    public void openSabr(MediaItemFormatInfo formatInfo) {
        mExoPlayerController.openSabr(formatInfo);
    }

    @Override
    public void openDash(MediaItemFormatInfo formatInfo) {
        mExoPlayerController.openDash(formatInfo);
    }

    @Override
    public void openDash(InputStream dashManifest) {
        mExoPlayerController.openDash(dashManifest);
    }

    @Override
    public void openDashUrl(String dashManifestUrl) {
        mExoPlayerController.openDashUrl(dashManifestUrl);
    }

    @Override
    public void openHlsUrl(String hlsPlaylistUrl) {
        mExoPlayerController.openHlsUrl(hlsPlaylistUrl);
    }

    @Override
    public void openUrlList(List<String> urlList) {
        mExoPlayerController.openUrlList(urlList);
    }

    @Override
    public void openMerged(MediaItemFormatInfo formatInfo, String hlsPlaylistUrl) {
        mExoPlayerController.openMerged(formatInfo, hlsPlaylistUrl);
    }

    @Override
    public void openMerged(InputStream dashManifest, String hlsPlaylistUrl) {
        mExoPlayerController.openMerged(dashManifest, hlsPlaylistUrl);
    }

    @Override
    public long getPositionMs() {
        return mExoPlayerController.getPositionMs();
    }

    @Override
    public void setPositionMs(long positionMs) {
        mExoPlayerController.setPositionMs(positionMs);
    }

    @Override
    public long getDurationMs() {
        return mExoPlayerController.getDurationMs();
    }

    @Override
    public void setPlayWhenReady(boolean play) {
        mExoPlayerController.setPlayWhenReady(play);
    }

    @Override
    public boolean getPlayWhenReady() {
        return mExoPlayerController.getPlayWhenReady();
    }

    @Override
    public boolean isPlaying() {
        return mExoPlayerController.isPlaying();
    }

    @Override
    public boolean isLoading() {
        return mExoPlayerController.isLoading();
    }

    @Override
    public List<FormatItem> getVideoFormats() {
        return mExoPlayerController.getVideoFormats();
    }

    @Override
    public List<FormatItem> getAudioFormats() {
        return mExoPlayerController.getAudioFormats();
    }

    @Override
    public List<FormatItem> getSubtitleFormats() {
        return mExoPlayerController.getSubtitleFormats();
    }

    @Override
    public void setFormat(FormatItem formatItem) {
        // Android 4.4 fix for format selection dialog (player destroyed when dialog is focused)
        mExoPlayerController.selectFormat(formatItem);
    }

    @Override
    public FormatItem getVideoFormat() {
        return mExoPlayerController.getVideoFormat();
    }

    @Override
    public FormatItem getAudioFormat() {
        return mExoPlayerController.getAudioFormat();
    }

    @Override
    public FormatItem getSubtitleFormat() {
        return mExoPlayerController.getSubtitleFormat();
    }

    @Override
    public boolean isEngineInitialized() {
        return mPlayer != null;
    }

    @Override
    public void blockEngine(boolean block) {
        mIsEngineBlocked = block;
    }

    @Override
    public boolean isEngineBlocked() {
        return mIsEngineBlocked;
    }

    @Override
    public boolean isInPIPMode() {
        PlaybackActivity playbackActivity = (PlaybackActivity) getActivity();

        if (playbackActivity == null) {
            return false;
        }

        // Old api fix
        return playbackActivity.isInPipMode();
    }

    @Override
    public boolean containsMedia() {
        return mExoPlayerController.containsMedia();
    }

    @Override
    public float getSpeed() {
        return mExoPlayerController.getSpeed();
    }

    @Override
    public void setSpeed(float speed) {
        mExoPlayerController.setSpeed(speed);
        // NOTE: Real speed isn't changed immediately, so use supplied speed data
        setButtonState(R.id.action_video_speed, speed != 1.0f ? PlayerUI.BUTTON_ON : PlayerUI.BUTTON_OFF);
    }

    @Override
    public float getPitch() {
        return mExoPlayerController.getPitch();
    }

    @Override
    public void setPitch(float pitch) {
        mExoPlayerController.setPitch(pitch);
    }

    @Override
    public float getVolume() {
        return mExoPlayerController.getVolume();
    }

    @Override
    public void setVolume(float volume) {
        mExoPlayerController.setVolume(volume);
    }

    @Override
    public int getResizeMode() {
        return getResize();
    }

    @Override
    public void setResizeMode(int mode) {
        setResize(mode);
    }

    @Override
    public void setZoomPercents(int percents) {
        setZoom(percents);
    }

    @Override
    public void setAspectRatio(float ratio) {
        setAspect(ratio);
    }

    @Override
    public void setRotationAngle(int angle) {
        setRotation(angle);
    }

    @Override
    public void setVideoFlipEnabled(boolean enabled) {
        setFlipEnabled(enabled);
    }

    @Override
    public void setVideoGravity(int gravity) {
        setGravity(gravity);
    }

    @Override
    public Throwable getUnthrownError() {
        return mExoPlayerController.getUnthrownError();
    }

    // End Engine Events

    @Override
    public void onDestroy() {
        super.onDestroy();

        Log.d(TAG, "Destroying PlaybackFragment...");

        // Fix situations when engine didn't properly destroyed.
        // E.g. after closing dialogs.
        releasePlayer();

        if (mPlaybackPresenter.getView() == this) {
            mPlaybackPresenter.onViewDestroyed();
        }
    }

    @Override
    public Video getVideo() {
        if (mExoPlayerController == null) {
            return null;
        }

        return mExoPlayerController.getVideo();
    }

    @Override
    public void finish() {
        LeanbackActivity activity = getLeanbackActivity();

        if (activity != null) {
            activity.finish();
        }
    }

    /**
     * Force finish (PIP etc)
     */
    @Override
    public void finishReally() {
        LeanbackActivity activity = getLeanbackActivity();

        if (activity != null) {
            activity.finishReally();
        }
    }

    @Override
    public boolean isOverlayShown() {
        return isControlsOverlayVisible();
    }

    @Override
    public boolean isSuggestionsShown() {
        return isControlsOverlayVisible() && getPlayerRowIndex() != 0;
    }

    @Override
    public boolean isControlsShown() {
        return isControlsOverlayVisible() && getPlayerRowIndex() == 0;
    }

    @Override
    public void showControlsOverlay(boolean runAnimation) {
        super.showControlsOverlay(mIsUIAnimationsEnabled);

        // DDTube: the title block at the top of the screen sits outside leanback's
        // controls dock, so it is toggled here -- before the throttle below, which
        // returns early when the controls were already shown.
        setTitleOverlayVisible(true);

        // Do throttle. Called so many times. Rely on boxing because initial state is unknown.
        if (mIsControlsShownPreviously != null && mIsControlsShownPreviously) {
            return;
        }

        updatePlayerBackground();

        if (mPlayerGlue != null) {
            mPlayerGlue.setControlsVisibility(true);
        }

        if (mPlaybackPresenter != null) {
            mPlaybackPresenter.onControlsShown(true);
        }

        mIsControlsShownPreviously = true;
    }

    @Override
    public void hideControlsOverlay(boolean runAnimation) {
        super.hideControlsOverlay(mIsUIAnimationsEnabled);

        // DDTube: hide the top title block with the rest of the overlay.
        setTitleOverlayVisible(false);

        // Do throttle. Called so many times. Rely on boxing because initial state is unknown.
        if (mIsControlsShownPreviously != null && !mIsControlsShownPreviously) {
            return;
        }

        if (mPlayerGlue != null) {
            mPlayerGlue.setControlsVisibility(false);
        }

        if (mPlaybackPresenter != null) {
            mPlaybackPresenter.onControlsShown(false);
        }

        mIsControlsShownPreviously = false;
    }

    /**
     * Show controls or suggestions: depending what has been shown last.
     */
    @Override
    public void showOverlay(boolean show) {
        if (forbidShowOverlay(show)) {
            return;
        }

        // DDTube: Shorts never show leanback's control overlay (no timeline). "Show the
        // controls" means: move focus onto the Shorts panel's actions.
        if (mShortsMode) {
            if (show) {
                focusShortsActions();
            } else if (isControlsOverlayVisible()) {
                hideControlsOverlay(true);
            }
            return;
        }

        if (show) {
            showControlsOverlay(true);
        } else {
            hideControlsOverlay(true);
        }
    }

    @Override
    public void showSuggestions(boolean show) {
        if (forbidShowOverlay(show)) {
            return;
        }

        showOverlay(show);

        if (show && !isSuggestionsShown() && !isSuggestionsEmpty()) {
            setPlayerRowIndex(1);
        }
    }

    /**
     * The same as {@link #showOverlay(boolean)} but scrolls from suggestions to controls if needed.
     */
    @Override
    public void showControls(boolean show) {
        if (forbidShowOverlay(show)) {
            return;
        }

        showOverlay(show);

        setPlayerRowIndex(0);
    }

    @Override
    public int getButtonState(int buttonId) {
        if (mPlayerGlue == null) {
            return -1;
        }

        return mPlayerGlue.getButtonState(buttonId);
    }

    @Override
    public void setButtonState(int buttonId, int buttonState) {
        if (mPlayerGlue != null) {
            mPlayerGlue.setButtonState(buttonId, buttonState);
        }

        updateShortsButtonState(buttonId, buttonState);
    }

    @Override
    public void setChannelIcon(String iconUrl) {
        if (mPlayerGlue != null) {
            mPlayerGlue.setChannelIcon(iconUrl);
        }

        if (mShortsAvatar != null && getContext() != null) {
            if (iconUrl != null) {
                mShortsAvatar.setImageTintList(null); // a real picture is never tinted
                com.bumptech.glide.Glide.with(getContext())
                        .load(iconUrl)
                        .apply(com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil.glideOptions())
                        .circleCrop()
                        .into(mShortsAvatar);
            } else {
                mShortsAvatar.setImageResource(R.drawable.ddtube_nav_avatar);
                // The placeholder glyph inverts with the row's focus fill.
                mShortsAvatar.setImageTintList(androidx.core.content.ContextCompat.getColorStateList(getContext(), R.color.ddtube_content_on_surface));
            }
        }
    }

    @Override
    public void setSeekPreviewTitle(String title) {
        // DDTube: the same chapter name also sits beside the elapsed time, which is
        // where the reference shows it. SuggestionsController pushes it here on every
        // chapter boundary and while scrubbing, so the two readouts cannot disagree.
        if (mChapterTitleView != null) {
            mChapterTitleView.setText(title);
            mChapterTitleView.setVisibility(TextUtils.isEmpty(title) ? View.GONE : View.VISIBLE);
        }

        if (mPlayerGlue != null) {
            mPlayerGlue.setSeekPreviewTitle(title); // seeking ui
            // NOTE: setBody re-renders ui on change
            //mPlayerGlue.setBody(title); // full ui
        }
    }

    @Override
    public void setNextTitle(Video nextVideo) {
        if (mPlayerGlue != null) {
            mPlayerGlue.setNextTitle(createNextTitle(nextVideo));
        }
    }

    @Override
    public void showDebugInfo(boolean show) {
        createDebugManager();
        if (mDebugInfoManager != null) {
            mDebugInfoManager.show(show);
        }
    }

    @Override
    public void showSubtitles(boolean show) {
        createSubtitleManager();
        if (mSubtitleManager != null) {
            mSubtitleManager.show(show);
        }
    }

    public boolean isDebugInfoShown() {
        createDebugManager();
        return mDebugInfoManager != null && mDebugInfoManager.isShown();
    }

    @Override
    public void updateSuggestions(VideoGroup group) {
        if (mRowsAdapter == null) {
            Log.e(TAG, "Related videos row not initialized yet.");
            return;
        }

        if (group == null || group.isEmpty()) {
            Log.e(TAG, "Suggestions row is empty!");
            return;
        }

        if (group.getAction() == VideoGroup.ACTION_SYNC) {
            VideoGroupObjectAdapter adapter = mVideoGroupAdapters.get(group.getId());
            if (adapter != null) {
                adapter.sync(group);
            }
            return;
        } else if (group.getAction() == VideoGroup.ACTION_REPLACE) {
            VideoGroupObjectAdapter adapter = mVideoGroupAdapters.get(group.getId());
            if (adapter != null) {
                adapter.clear();
                adapter.add(group);
                return;
            }
        }

        VideoGroupObjectAdapter existingAdapter = GridFragmentHelper.findRelatedAdapter(mVideoGroupAdapters, group, this::freeze);

        if (existingAdapter == null) {
            HeaderItem rowHeader = new HeaderItem(group.getTitle());
            int videoGroupId = group.getId(); // Create unique int from category.

            VideoGroupObjectAdapter videoGroupAdapter = new VideoGroupObjectAdapter(group, group.isShorts() ? mShortsPresenter : mCardPresenter);

            mVideoGroupAdapters.put(videoGroupId, videoGroupAdapter);

            ListRow row = new ListRow(rowHeader, videoGroupAdapter);

            int newPosition = group.getPosition() + SUGGESTIONS_START_INDEX;
            if (group.getPosition() == -1 || newPosition > mRowsAdapter.size()) {
                mRowsAdapter.add(row);
            } else {
                mRowsAdapter.add(newPosition, row);
            }
        } else {
            Log.d(TAG, "Continue row %s %s", group.getTitle(), System.currentTimeMillis());

            freeze(true);

            existingAdapter.add(group); // continue

            freeze(false);
        }
    }

    @Override
    public void removeSuggestions(VideoGroup group) {
        if (group == null) {
            return;
        }

        VideoGroupObjectAdapter adapter = mVideoGroupAdapters.get(group.getId());

        if (adapter != null) {
            adapter.remove(group);

            if (adapter.isEmpty()) {
                int position = getSuggestionsIndex(group);
                if (position != -1) {
                    mVideoGroupAdapters.remove(group.getId());
                    mRowsAdapter.removeItems(position + SUGGESTIONS_START_INDEX, 1);
                }
            }
        }
    }

    @Override
    public int getSuggestionsIndex(VideoGroup group) {
        if (mRowsAdapter == null) {
            Log.e(TAG, "Related videos row not initialized yet.");
            return -1;
        }

        VideoGroupObjectAdapter existingAdapter = mVideoGroupAdapters.get(group.getId());

        int index = getRowAdapterIndex(existingAdapter);

        return index != -1 ? index - SUGGESTIONS_START_INDEX : -1;
    }

    private int getRowAdapterIndex(VideoGroupObjectAdapter adapter) {
        int index = -1;

        for (int i = 0; i < mRowsAdapter.size(); i++) {
            Object row = mRowsAdapter.get(i);

            if (row instanceof ListRow) {
                ObjectAdapter current = ((ListRow) row).getAdapter();

                if (current == adapter) {
                    index = mRowsAdapter.indexOf(row);
                    break;
                }
            }
        }

        return index;
    }

    @Override
    public VideoGroup getSuggestionsByIndex(int rowIndex) {
        if (getVideo() == null || !getVideo().hasVideo()) {
            return null;
        }

        // NOTE: skip first row. It's PlaybackControlsRow
        int realIndex = rowIndex + SUGGESTIONS_START_INDEX;
        Object row = mRowsAdapter != null && mRowsAdapter.size() > realIndex ? mRowsAdapter.get(realIndex) : null;

        VideoGroup result = null;

        if (row instanceof ListRow) {
            VideoGroupObjectAdapter adapter = (VideoGroupObjectAdapter) ((ListRow) row).getAdapter();
            result = VideoGroup.from(adapter.getAll());
        }

        return result;
    }

    @Override
    public void focusSuggestedItem(int index) {
        if (mRowsSupportFragment != null) {
            ViewHolder vh = mRowsSupportFragment.getRowViewHolder(SUGGESTIONS_START_INDEX);
            // Skip PlaybackRowPresenter.ViewHolder
            if (vh instanceof ListRowPresenter.ViewHolder) {
                ((ListRowPresenter.ViewHolder) vh).getGridView().setSelectedPosition(index);
            }
        }
    }

    @Override
    public void focusSuggestedItem(Video video) {
        if (mPendingFocus != null || video == null || video.getGroup() == null) {
            return;
        }

        mPendingFocus = video;

        focusPendingSuggestedItem(null);
    }

    private void focusPendingSuggestedItem(ViewHolder holder) {
        if (mPendingFocus == null || mPendingFocus.getGroup() == null || mRowsSupportFragment == null) {
            return;
        }

        VideoGroupObjectAdapter existingAdapter = mVideoGroupAdapters.get(mPendingFocus.getGroup().getId());

        if (existingAdapter == null) {
            mPendingFocus = null; // probably a leftover from the previous player instance
            return;
        }

        ViewHolder rowViewHolder;

        if (holder != null && holder.getRow() instanceof ListRow && ((ListRow) holder.getRow()).getAdapter() == existingAdapter) {
            rowViewHolder = holder;
        } else {
            int rowIndex = getRowAdapterIndex(existingAdapter);
            rowViewHolder = mRowsSupportFragment.getRowViewHolder(rowIndex);
        }

        // Skip PlaybackRowPresenter.ViewHolder
        if (rowViewHolder instanceof ListRowPresenter.ViewHolder) {
            int index = existingAdapter.indexOf(mPendingFocus);
            ((ListRowPresenter.ViewHolder) rowViewHolder).getGridView().setSelectedPosition(index);
            mPendingFocus = null;
        }
    }

    @Override
    public void resetSuggestedPosition() {
        setPlayerRowIndex(0);
    }

    @Override
    public void clearSuggestions() {
        if (mRowsAdapter != null && mRowsAdapter.size() > 1) {
            mRowsAdapter.removeItems(SUGGESTIONS_START_INDEX, mRowsAdapter.size() - 1);
        }

        mVideoGroupAdapters.clear();
        mPendingFocus = null;
    }

    @Override
    public boolean isSuggestionsEmpty() {
        // Ignore first row. It's player controls row.
        return mRowsAdapter == null || mRowsAdapter.size() <= SUGGESTIONS_START_INDEX;
    }

    /**
     * Disable scrolling on partially updated rows. This prevent controls from misbehaving.
     */
    private void freeze(boolean freeze) {
        // Disable scrolling on partially updated rows. This prevent controls from misbehaving.
        if (mRowPresenter != null && mRowsSupportFragment != null) {
            ViewHolder vh = mRowsSupportFragment.getRowViewHolder(mRowsSupportFragment.getSelectedPosition());
            // Skip PlaybackRowPresenter.ViewHolder
            if (vh instanceof ListRowPresenter.ViewHolder) {
                mRowPresenter.freeze(vh, freeze);
            }
        }
    }

    /* End PlayerController */

    private LeanbackActivity getLeanbackActivity() {
        return (LeanbackActivity) getActivity();
    }

    /**
     * Simply recreates exoplayer objects (silently) if prev track (current from this perspective) isn't empty<br/>
     * Fixes video artifacts when switching to the next video.<br/>
     * Also could help with memory leaks(??)<br/>
     * Without this also you'll have problems with track quality switching(??).
     */
    @Override
    public void resetPlayerState() {
        mExoPlayerController.resetPlayerState();
        // Hide last frame of the previous video
        showBackgroundColor(R.color.player_background);
        setChatReceiver(null);
        setSeekBarSegments(null);
        setSeekPreviewTitle(null);
    }

    @Override
    public boolean isEmbed() {
        return false;
    }

    /**
     * PIP mode fix
     */
    private void showHideWidgets(boolean show) {
        View root = getView();

        if (root != null) {
            View overlay = root.findViewById(R.id.player_overlay_wrapper);

            if (overlay != null) {
                overlay.setVisibility(show ? View.VISIBLE : View.GONE);
            }

            View liveChat = root.findViewById(R.id.live_chat_wrapper);

            if (liveChat != null) {
                liveChat.setVisibility(show ? View.VISIBLE : View.GONE);
            }
        }
    }

    /**
     * UI couldn't be properly displayed in PIP mode<br/>
     * Also UI may auto hide if user holds seek (< or > buttons).
     */
    private boolean forbidShowOverlay(boolean show) {
        boolean showUiInPip = show && isInPIPMode();
        boolean hideUiSeeking = !show && mPlayerGlue != null && mPlayerGlue.isSeeking();
        return showUiInPip || hideUiSeeking;
    }

    private MainUIData getMainUIData() {
        return MainUIData.instance(getContext());
    }

    private PlayerData getPlayerData() {
        return PlayerData.instance(getContext());
    }

    private PlayerTweaksData getPlayerTweaksData() {
        return PlayerTweaksData.instance(getContext());
    }

    private void setTitleOverlayVisible(boolean visible) {
        if (mTitleGroup == null) {
            return;
        }

        // Nothing worth showing before the first video is bound.
        boolean hasTitle = mTitleView != null && !TextUtils.isEmpty(mTitleView.getText());

        mTitleGroup.setVisibility(visible && hasTitle ? View.VISIBLE : View.GONE);
    }

    // ------------------------------------------------------------------ DDTube Shorts

    private boolean mShortsMode;
    /**
     * True once the user has brought focus to the panel with OK or LEFT/RIGHT. Until
     * then OK only moves focus there and never clicks: Android gives the first
     * focusable view (Subscribe) focus on its own, and an unasked-for OK would have
     * toggled the subscription (it did, on the emulator).
     */
    private boolean mShortsPanelEngaged;
    private View mShortsPanel;
    private android.widget.TextView mShortsTitle;
    private View mShortsAudioRow;
    private android.widget.TextView mShortsAudio;
    private android.widget.ImageView mShortsAvatar;
    private android.widget.TextView mShortsChannel;
    private android.widget.TextView mShortsSubscribe;
    private View mShortsChannelRow;
    private View mShortsDescription;
    private View mShortsFrame;
    private final java.util.List<View> mShortsActionButtons = new java.util.ArrayList<>();
    private int mVideoWidth;
    private int mVideoHeight;
    private boolean mShortsBackConsumed;
    private android.widget.ImageView mShortsLike;
    private android.widget.ImageView mShortsDislike;
    private android.widget.TextView mShortsActionLabel;

    /**
     * DDTube: the Shorts viewer. One vertical video, centred, with a compact panel to
     * its right: title, audio line, channel, Subscribe and a row of round actions.
     * Each control runs the player's own Action through the glue, so likes, the
     * subscription, comments, saving and the Settings menu behave exactly as their
     * buttons in the long-form player do.
     */
    private void setupShortsPanel(View root) {
        mShortsPanel = root.findViewById(R.id.ddtube_shorts_panel);
        if (mShortsPanel == null) {
            return;
        }
        mShortsTitle = root.findViewById(R.id.ddtube_shorts_title);
        mShortsAudioRow = root.findViewById(R.id.ddtube_shorts_audio_row);
        mShortsAudio = root.findViewById(R.id.ddtube_shorts_audio);
        mShortsAvatar = root.findViewById(R.id.ddtube_shorts_avatar);
        mShortsChannel = root.findViewById(R.id.ddtube_shorts_channel);
        mShortsSubscribe = root.findViewById(R.id.ddtube_shorts_subscribe);
        mShortsLike = root.findViewById(R.id.ddtube_shorts_like);
        mShortsDislike = root.findViewById(R.id.ddtube_shorts_dislike);
        mShortsActionLabel = root.findViewById(R.id.ddtube_shorts_action_label);

        mShortsDescription = root.findViewById(R.id.ddtube_shorts_description);
        bindShortsAction(mShortsDescription, R.id.action_info);
        labelShortsActions(root.findViewById(R.id.ddtube_shorts_actions));
        addShortsFrame();
        mShortsChannelRow = root.findViewById(R.id.ddtube_shorts_channel_row);
        bindShortsAction(mShortsChannelRow, R.id.action_channel);
        bindShortsAction(mShortsSubscribe, R.id.action_subscribe);
        bindShortsAction(mShortsLike, R.id.action_thumbs_up);
        bindShortsAction(mShortsDislike, R.id.action_thumbs_down);
        bindShortsAction(root.findViewById(R.id.ddtube_shorts_comments), R.id.action_chat);
        bindShortsAction(root.findViewById(R.id.ddtube_shorts_save), R.id.action_playlist_add);

        View more = root.findViewById(R.id.ddtube_shorts_more);
        if (more != null) {
            more.setOnClickListener(v -> {
                mLastShortsAction = new java.lang.ref.WeakReference<>(v);
                if (mPlayerGlue != null) {
                    mPlayerGlue.openSettingsMenu();
                }
            });
            more.setOnFocusChangeListener(this::onShortsActionFocus);
        }
    }

    private void bindShortsAction(View view, int actionId) {
        if (view == null) {
            return;
        }
        view.setOnClickListener(v -> {
            mLastShortsAction = new java.lang.ref.WeakReference<>(v);
            if (mPlayerGlue != null) {
                mPlayerGlue.clickAction(actionId);
            }
        });
        view.setOnFocusChangeListener(this::onShortsActionFocus);
    }

    /** DDTube: the Shorts action that opened a menu (Comments, Save, More); refocused on return. */
    private java.lang.ref.WeakReference<View> mLastShortsAction;

    /**
     * DDTube: some entry points (Search results, history, playlists) do not mark a
     * Short as one. The stream itself does: a vertical video of at most three minutes
     * is a Short, so it switches to the same Shorts viewer the Shorts page uses -
     * one shared mode, whichever screen opened it.
     */
    @Override
    protected void onVideoSizeChanged(int width, int height) {
        super.onVideoSizeChanged(width, height);
        mVideoWidth = width;
        mVideoHeight = height;
        updateShortsFrame();
        Video video = getVideo();
        if (video == null || mShortsMode || width <= 0 || height <= width) {
            return;
        }
        long durationMs = mExoPlayerController != null ? mExoPlayerController.getDurationMs() : -1;
        if (durationMs <= 0) {
            durationMs = video.getDurationMs();
        }
        if (durationMs > 0 && durationMs <= SHORTS_MAX_DURATION_MS) {
            video.isShorts = true;
            updateShortsPanel(video);
            if (mPlayerGlue != null) {
                mPlayerGlue.setVideo(video);
            }
        }
    }

    private static final long SHORTS_MAX_DURATION_MS = 3 * 60 * 1000 + 1000;

    private void restoreShortsActionFocus() {
        View last = mLastShortsAction != null ? mLastShortsAction.get() : null;
        if (mShortsMode && mShortsPanelEngaged && last != null && last.isShown()) {
            last.post(last::requestFocus);
        }
    }

    /** The focused round action is named underneath the row; nothing is labelled otherwise. */
    private void onShortsActionFocus(View view, boolean hasFocus) {
        // DDTube: every action has its own label underneath now; the shared line stays hidden.
        if (mShortsActionLabel == null || true) {
            return;
        }
        CharSequence label = hasFocus && view instanceof android.widget.ImageView ? view.getContentDescription() : null;
        mShortsActionLabel.setText(label);
        mShortsActionLabel.setVisibility(label != null ? View.VISIBLE : View.INVISIBLE);
    }

    private void updateShortsPanel(Video video) {
        boolean shorts = video != null && (video.isShorts || video.belongsToShortsGroup());
        mShortsMode = shorts;

        if (mShortsPanel == null) {
            return;
        }

        mShortsPanel.setVisibility(shorts ? View.VISIBLE : View.GONE);
        updateShortsFrame();

        if (!shorts) {
            return;
        }

        if (isControlsOverlayVisible()) {
            hideControlsOverlay(true);
        }

        mShortsPanelEngaged = false;
        if (mShortsPanel.hasFocus()) {
            View focused = mShortsPanel.findFocus();
            if (focused != null) {
                focused.clearFocus();
            }
        }
        // Until OK engages the panel nothing in it can take focus, so no control shows
        // a focus state (or reacts to OK) while the Short just plays.
        setShortsPanelFocusable(mShortsPanel, false);
        updateShortsFrame();

        mShortsTitle.setText(video.getTitle());
        mShortsChannel.setText(video.getAuthor());
        updateShortsSubscribe(video.isSubscribed);
        // No audio/track name in the data the app receives for a Short; the line stays
        // hidden rather than showing something invented.
        mShortsAudioRow.setVisibility(View.GONE);
    }

    private void updateShortsSubscribe(boolean subscribed) {
        if (mShortsSubscribe != null) {
            mShortsSubscribe.setText(subscribed ? R.string.ddtube_shorts_subscribed : R.string.ddtube_shorts_subscribe);
        }
    }

    private void updateShortsButtonState(int buttonId, int buttonState) {
        if (mShortsPanel == null || getContext() == null) {
            return;
        }
        int yellow = androidx.core.content.ContextCompat.getColor(getContext(), R.color.ddtube_brand_yellow);
        if (buttonId == R.id.action_subscribe) {
            updateShortsSubscribe(buttonState == com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerUI.BUTTON_ON);
        } else if (buttonId == R.id.action_thumbs_up && mShortsLike != null) {
            applyShortsToggle(mShortsLike, buttonState, yellow);
        } else if (buttonId == R.id.action_thumbs_down && mShortsDislike != null) {
            applyShortsToggle(mShortsDislike, buttonState, yellow);
        }
    }

    /** An active like or dislike is drawn in DDTube yellow (unfocused). */
    private static void applyShortsToggle(android.widget.ImageView view, int state, int activeColor) {
        if (state == com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerUI.BUTTON_ON) {
            view.setImageTintList(new android.content.res.ColorStateList(
                    new int[][]{{android.R.attr.state_focused}, {}},
                    new int[]{0xFF000000, activeColor}));
        } else {
            view.setImageTintList(androidx.core.content.ContextCompat.getColorStateList(
                    view.getContext(), R.color.ddtube_content_on_surface));
        }
    }

    private static void setShortsPanelFocusable(View view, boolean focusable) {
        if (view instanceof ViewGroup && view.isClickable()) {
            view.setFocusable(focusable); // a clickable row (Channel) is one control
        } else if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                setShortsPanelFocusable(group.getChildAt(i), focusable);
            }
        } else if (view.isClickable()) {
            view.setFocusable(focusable);
        }
    }

    /**
     * DDTube: the Shorts panel as two rows of controls: [Channel, Subscribe] and the
     * round actions. Hidden or unfocusable controls are skipped. A fixed order is used
     * because Android's focus search was diverted by the hidden leanback controls.
     */
    private java.util.List<java.util.List<View>> shortsRows() {
        java.util.List<java.util.List<View>> rows = new java.util.ArrayList<>();
        for (View single : new View[]{mShortsDescription, mShortsChannelRow, mShortsSubscribe}) {
            java.util.List<View> row = new java.util.ArrayList<>();
            addIfFocusable(row, single);
            if (!row.isEmpty()) {
                rows.add(row);
            }
        }
        java.util.List<View> actionsRow = new java.util.ArrayList<>();
        for (View button : mShortsActionButtons) {
            if (((View) button.getParent()).getVisibility() == View.VISIBLE) {
                addIfFocusable(actionsRow, button);
            }
        }
        if (!actionsRow.isEmpty()) {
            rows.add(actionsRow);
        }
        return rows;
    }

    /**
     * DDTube: each round action gets its name underneath it, always visible, instead of
     * one shared label line that changed with focus.
     */
    private void labelShortsActions(ViewGroup actions) {
        if (actions == null || getContext() == null) {
            return;
        }
        java.util.List<View> buttons = new java.util.ArrayList<>();
        for (int i = 0; i < actions.getChildCount(); i++) {
            buttons.add(actions.getChildAt(i));
        }
        actions.removeAllViews();
        for (View button : buttons) {
            android.widget.LinearLayout cell = new android.widget.LinearLayout(getContext());
            cell.setOrientation(android.widget.LinearLayout.VERTICAL);
            cell.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
            cell.setVisibility(button.getVisibility());
            ViewGroup.MarginLayoutParams blp = (ViewGroup.MarginLayoutParams) button.getLayoutParams();
            int gap = blp.getMarginEnd();
            blp.setMarginEnd(0);
            blp.rightMargin = 0;
            button.setVisibility(View.VISIBLE);
            cell.addView(button, new android.widget.LinearLayout.LayoutParams(blp.width, blp.height));
            android.widget.TextView label = new android.widget.TextView(getContext());
            label.setText(button.getContentDescription());
            label.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, getResources().getDimension(R.dimen.ddtube_shorts_action_label_text));
            label.setTextColor(androidx.core.content.ContextCompat.getColor(getContext(), R.color.ddtube_on_surface));
            label.setShadowLayer(4, 0, 1, 0xCC000000);
            label.setSingleLine(true);
            android.widget.LinearLayout.LayoutParams llp = new android.widget.LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            llp.topMargin = getResources().getDimensionPixelSize(R.dimen.ddtube_space_xs);
            cell.addView(label, llp);
            android.widget.LinearLayout.LayoutParams clp = new android.widget.LinearLayout.LayoutParams(
                    getResources().getDimensionPixelSize(R.dimen.ddtube_shorts_action_cell), ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.setMarginEnd(Math.max(0, gap - (getResources().getDimensionPixelSize(R.dimen.ddtube_shorts_action_cell) - blp.width)));
            actions.addView(cell, clp);
            mShortsActionButtons.add(button);
        }
    }

    /** DDTube: the white outline around the selected Short, sized to the picture. */
    private void addShortsFrame() {
        if (mShortsPanel == null || !(mShortsPanel.getParent() instanceof android.widget.FrameLayout) || getContext() == null) {
            return;
        }
        android.widget.FrameLayout parent = (android.widget.FrameLayout) mShortsPanel.getParent();
        mShortsFrame = new View(getContext());
        mShortsFrame.setBackgroundResource(R.drawable.ddtube_shorts_frame);
        mShortsFrame.setVisibility(View.GONE);
        mShortsFrame.setFocusable(false);
        parent.addView(mShortsFrame, parent.indexOfChild(mShortsPanel),
                new android.widget.FrameLayout.LayoutParams(0, 0, android.view.Gravity.CENTER));
        parent.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol || b - t != ob - ot) {
                v.post(this::updateShortsFrame);
            }
        });
    }

    private void updateShortsFrame() {
        if (mShortsFrame == null) {
            return;
        }
        boolean show = mShortsMode && !mShortsPanelEngaged && mVideoWidth > 0 && mVideoHeight > 0;
        View parent = (View) mShortsFrame.getParent();
        if (show && parent != null && parent.getWidth() > 0) {
            float scale = Math.min(parent.getWidth() / (float) mVideoWidth, parent.getHeight() / (float) mVideoHeight);
            int inset = getResources().getDimensionPixelSize(R.dimen.ddtube_shorts_frame_inset);
            int w = Math.round(mVideoWidth * scale) - inset * 2;
            int h = Math.round(mVideoHeight * scale) - inset * 2;
            ViewGroup.LayoutParams lp = mShortsFrame.getLayoutParams();
            if (lp.width != w || lp.height != h) {
                lp.width = w;
                lp.height = h;
                mShortsFrame.setLayoutParams(lp);
            }
        }
        mShortsFrame.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private static void addIfFocusable(java.util.List<View> list, View view) {
        if (view != null && view.getVisibility() == View.VISIBLE && view.isFocusable()) {
            list.add(view);
        }
    }

    /**
     * Moves focus inside the panel. dx: -1/+1 along the row, dy: -1/+1 between rows.
     * Returns false when LEFT is pressed on the first control: focus goes back to the video.
     */
    private boolean moveShortsFocus(View focused, int dx, int dy) {
        java.util.List<java.util.List<View>> rows = shortsRows();
        int row = -1;
        int col = -1;
        for (int r = 0; r < rows.size(); r++) {
            int c = rows.get(r).indexOf(focused);
            if (c >= 0) {
                row = r;
                col = c;
                break;
            }
        }
        if (row < 0) {
            focusShortsActions();
            return true;
        }
        if (dx != 0) {
            int next = col + dx;
            if (next < 0) {
                return false;
            }
            java.util.List<View> items = rows.get(row);
            items.get(Math.min(items.size() - 1, next)).requestFocus();
            return true;
        }
        int nextRow = Math.max(0, Math.min(rows.size() - 1, row + dy));
        java.util.List<View> items = rows.get(nextRow);
        items.get(Math.min(items.size() - 1, col)).requestFocus();
        return true;
    }

    private void focusShortsActions() {
        mShortsPanelEngaged = true;
        updateShortsFrame();
        setShortsPanelFocusable(mShortsPanel, true);
        if (mShortsLike != null) {
            mShortsLike.requestFocus();
        }
    }

    /** DDTube: focus leaves the panel and goes back to the video (UP/DOWN scroll again). */
    private void selectShortsVideo() {
        mShortsPanelEngaged = false;
        updateShortsFrame();
        // Make every control unfocusable first: clearing focus while they are still
        // focusable only hands focus to the first of them (the channel row).
        setShortsPanelFocusable(mShortsPanel, false);
        View focused = mShortsPanel.findFocus();
        if (focused != null) {
            focused.clearFocus();
        }
        if (getView() != null) {
            getView().requestFocus();
        }
        if (mShortsActionLabel != null) {
            mShortsActionLabel.setVisibility(View.INVISIBLE);
        }
    }

    /**
     * DDTube: Shorts keys. Two places can be selected.
     *
     * <p>The video (default): UP/DOWN = previous/next Short, OK = pause/play,
     * RIGHT = into the panel.
     *
     * <p>The panel: arrows move between Channel, Subscribe and the round actions;
     * OK clicks; LEFT on the first control or BACK returns to the video.
     */
    @Override
    protected boolean onDDTubeKey(KeyEvent event) {
        if (!mShortsMode || mShortsPanel == null || mPlaybackPresenter == null) {
            return false;
        }

        int key = event.getKeyCode();
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        boolean first = down && event.getRepeatCount() == 0;
        boolean panelFocused = mShortsPanelEngaged && mShortsPanel.hasFocus();

        // The BACK that returned focus to the video also swallows its key-up, so the
        // activity does not see a lone release and leave the player.
        if ((key == KeyEvent.KEYCODE_BACK || key == KeyEvent.KEYCODE_ESCAPE)
                && event.getAction() == KeyEvent.ACTION_UP && mShortsBackConsumed) {
            mShortsBackConsumed = false;
            return true;
        }

        if (panelFocused) {
            View focused = mShortsPanel.findFocus();
            switch (key) {
                case KeyEvent.KEYCODE_DPAD_UP:
                case KeyEvent.KEYCODE_DPAD_DOWN:
                    if (down) {
                        moveShortsFocus(focused, 0, key == KeyEvent.KEYCODE_DPAD_UP ? -1 : 1);
                    }
                    return true;
                case KeyEvent.KEYCODE_DPAD_LEFT:
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                    if (down && !moveShortsFocus(focused, key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1, 0)) {
                        selectShortsVideo();
                    }
                    return true;
                case KeyEvent.KEYCODE_BACK:
                case KeyEvent.KEYCODE_ESCAPE:
                    if (first) {
                        selectShortsVideo();
                        mShortsBackConsumed = true;
                    }
                    return true;
                case KeyEvent.KEYCODE_DPAD_CENTER:
                case KeyEvent.KEYCODE_ENTER:
                case KeyEvent.KEYCODE_NUMPAD_ENTER:
                    if (first && focused != null) {
                        focused.performClick();
                    }
                    return true;
                default:
                    return false;
            }
        }

        switch (key) {
            case KeyEvent.KEYCODE_DPAD_UP:
                if (first) {
                    mPlaybackPresenter.onPreviousClicked();
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (first) {
                    mPlaybackPresenter.onNextClicked();
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (down) {
                    focusShortsActions();
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_LEFT:
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                if (first && mPlayerGlue != null) {
                    if (mPlayerGlue.isPlaying()) {
                        mPlayerGlue.pause();
                    } else {
                        mPlayerGlue.play();
                    }
                }
                return true;
            default:
                return false;
        }
    }

    /** DDTube: entry point for PlaybackActivity.dispatchKeyEvent; see onDDTubeKey. */
    public boolean handleShortsKey(KeyEvent event) {
        return onDDTubeKey(event);
    }

    private void updateTitleOverlay(CharSequence title, CharSequence subtitle) {
        if (mTitleView != null) {
            mTitleView.setText(title);
        }

        if (mSubtitleView != null) {
            // DDTube: the same "Channel • 67M views • 1 year ago" style as the cards.
            if (subtitle != null && (!(subtitle instanceof android.text.Spanned)
                    || ((android.text.Spanned) subtitle).getSpans(0, subtitle.length(), Object.class).length == 0)) {
                subtitle = com.liskovsoft.smartyoutubetv2.common.misc.MetadataFormatter.normalize(subtitle.toString(), System.currentTimeMillis());
            }
            mSubtitleView.setText(subtitle);
            mSubtitleView.setVisibility(TextUtils.isEmpty(subtitle) ? View.GONE : View.VISIBLE);
        }

        setTitleOverlayVisible(isControlsOverlayVisible());
    }
}
