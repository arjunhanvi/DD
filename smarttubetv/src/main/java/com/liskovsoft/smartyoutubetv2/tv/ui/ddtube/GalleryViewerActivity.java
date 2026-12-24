package com.liskovsoft.smartyoutubetv2.tv.ui.ddtube;

import android.app.Activity;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.format.DateUtils;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.VideoView;
import com.bumptech.glide.Glide;
import com.liskovsoft.smartyoutubetv2.common.ddtube.gallery.GalleryItem;
import com.liskovsoft.smartyoutubetv2.common.misc.SeekStepper;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.List;

/**
 * DDTube Gallery: one photo or video, full screen.
 *
 * <p>Photos: LEFT/RIGHT go through the row. Videos: OK pauses, LEFT/RIGHT seek like the
 * main player; UP/DOWN go through the row for both. BACK returns to the Gallery.
 * Android's own media player is used, so personal files never touch the YouTube engine.
 */
public class GalleryViewerActivity extends Activity {
    private static final long INFO_MS = 3_500;
    /** Handed over in memory: a row can be longer than an Intent may carry. */
    private static List<GalleryItem> sRow = new ArrayList<>();
    private static int sPosition;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final SeekStepper mSeek = new SeekStepper();
    private ImageView mPhoto;
    private VideoView mVideo;
    private View mInfo;
    private TextView mTitle;
    private TextView mTime;
    private ProgressBar mProgress;
    private final Runnable mHideInfo = () -> mInfo.setVisibility(View.GONE);
    private final Runnable mTick = this::tick;

    public static void show(List<GalleryItem> row, int position) {
        sRow = row;
        sPosition = position;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.ddtube_gallery_viewer);
        mPhoto = findViewById(R.id.ddtube_viewer_photo);
        mVideo = findViewById(R.id.ddtube_viewer_video);
        mInfo = findViewById(R.id.ddtube_viewer_info);
        mTitle = findViewById(R.id.ddtube_viewer_title);
        mTime = findViewById(R.id.ddtube_viewer_time);
        mProgress = findViewById(R.id.ddtube_viewer_progress);
        mVideo.setFocusable(false);
        mVideo.setOnPreparedListener(player -> {
            mVideo.start();
            tick();
        });
        mVideo.setOnCompletionListener(player -> showInfo(false));
        mVideo.setOnErrorListener((player, what, extra) -> {
            mTime.setText(R.string.ddtube_gallery_cannot_play);
            showInfo(false);
            return true;
        });
        if (sRow.isEmpty()) {
            finish(); // the process was restarted; the Gallery itself has the list
            return;
        }
        open();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mVideo.pause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mHandler.removeCallbacksAndMessages(null);
        mVideo.stopPlayback();
    }

    private GalleryItem current() {
        return sRow.get(sPosition);
    }

    private boolean isVideo() {
        return current().kind == GalleryItem.Kind.VIDEO;
    }

    private void open() {
        GalleryItem item = current();
        mVideo.stopPlayback();
        mHandler.removeCallbacks(mTick);
        mTitle.setText(item.title);
        mTime.setText(getString(R.string.ddtube_gallery_position, sPosition + 1, sRow.size()));
        mProgress.setVisibility(isVideo() ? View.VISIBLE : View.GONE);
        mProgress.setProgress(0);
        mVideo.setVisibility(isVideo() ? View.VISIBLE : View.GONE);
        mPhoto.setVisibility(isVideo() ? View.GONE : View.VISIBLE);
        if (isVideo()) {
            mVideo.setVideoURI(Uri.parse(item.uri));
        } else {
            Glide.with(this).load(item.uri).into(mPhoto);
        }
        showInfo(true);
    }

    private void step(int by) {
        int next = sPosition + by;
        if (next >= 0 && next < sRow.size()) {
            sPosition = next;
            open();
        } else {
            showInfo(true);
        }
    }

    private void tick() {
        int duration = mVideo.getDuration();
        if (duration > 0) {
            showPosition(mVideo.getCurrentPosition(), duration);
        }
        mHandler.removeCallbacks(mTick);
        mHandler.postDelayed(mTick, 500);
    }

    private void showPosition(int position, int duration) {
        mProgress.setMax(duration);
        mProgress.setProgress(position);
        mTime.setText(DateUtils.formatElapsedTime(position / 1_000) + " / " + DateUtils.formatElapsedTime(duration / 1_000));
    }

    private void showInfo(boolean briefly) {
        mInfo.setVisibility(View.VISIBLE);
        mHandler.removeCallbacks(mHideInfo);
        if (briefly) {
            mHandler.postDelayed(mHideInfo, INFO_MS);
        }
    }

    private void seek(boolean forward, KeyEvent event) {
        int duration = mVideo.getDuration();
        if (duration <= 0) {
            return;
        }
        long step = mSeek.nextStep(SeekStepper.DEFAULT_BASE_MS, event.getEventTime(), duration, event.getRepeatCount() > 0);
        int target = (int) SeekStepper.clamp(mVideo.getCurrentPosition(), forward ? step : -step, duration);
        mVideo.seekTo(target);
        showPosition(target, duration);
        showInfo(mVideo.isPlaying());
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP:
                step(-1);
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                step(1);
                return true;
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                boolean right = keyCode == KeyEvent.KEYCODE_DPAD_RIGHT;
                if (isVideo()) {
                    seek(right, event);
                } else {
                    step(right ? 1 : -1);
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
                if (isVideo()) {
                    if (mVideo.isPlaying()) {
                        mVideo.pause();
                    } else {
                        mVideo.start();
                    }
                }
                showInfo(!isVideo() || mVideo.isPlaying()); // stays up while paused
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }
}
