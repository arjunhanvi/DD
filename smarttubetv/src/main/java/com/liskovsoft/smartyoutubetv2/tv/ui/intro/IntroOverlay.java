package com.liskovsoft.smartyoutubetv2.tv.ui.intro;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/**
 * DDTube: the opening animation, laid over the main screen while Home loads underneath.
 * It plays when the app is opened from the TV's launcher, never for a video link, a search
 * or a return to the running app. Any key skips it.
 */
public final class IntroOverlay {
    /** A launch that has not reached the main screen by then (a password, say) goes without. */
    private static final long REQUEST_VALID_MS = 60_000;
    /** Whatever happens to the drawing thread, Home is uncovered by then. */
    private static final long WATCHDOG_MS = 5_000;
    private static long sRequestedAtMs = -REQUEST_VALID_MS;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mRemove = this::remove;
    private final FrameLayout mRoot;
    private final IntroView mView;
    private int mSkipKey = KeyEvent.KEYCODE_UNKNOWN;
    private boolean mShowing = true;

    /** Called for every start of the app; remembers those that come from the launcher. */
    public static void onAppStart(Intent intent) {
        boolean fromLauncher = intent != null && Intent.ACTION_MAIN.equals(intent.getAction()) && intent.getData() == null
                && (intent.hasCategory(Intent.CATEGORY_LAUNCHER) || intent.hasCategory(Intent.CATEGORY_LEANBACK_LAUNCHER));
        sRequestedAtMs = fromLauncher ? SystemClock.elapsedRealtime() : -REQUEST_VALID_MS;
    }

    /** @return the running intro, or null if none is due */
    public static IntroOverlay attachIfDue(Activity activity) {
        boolean due = SystemClock.elapsedRealtime() - sRequestedAtMs < REQUEST_VALID_MS;
        sRequestedAtMs = -REQUEST_VALID_MS;
        ViewGroup content = activity.findViewById(android.R.id.content);
        if (!due || content == null || areAnimationsOff(activity)) {
            return null;
        }
        return new IntroOverlay(activity, content);
    }

    private IntroOverlay(Activity activity, ViewGroup content) {
        mRoot = new FrameLayout(activity);
        mRoot.setBackgroundColor(Color.BLACK);
        mRoot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        mView = new IntroView(activity, new IntroView.Listener() {
            @Override
            public void onLeaving() {
                mHandler.post(() -> mRoot.setBackgroundColor(Color.TRANSPARENT));
            }

            @Override
            public void onDone() {
                mHandler.post(mRemove);
            }
        });
        mRoot.addView(mView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        content.addView(mRoot, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        mHandler.postDelayed(mRemove, WATCHDOG_MS);
    }

    /** A key pressed during the intro skips it and does nothing else. */
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (mShowing && mSkipKey == KeyEvent.KEYCODE_UNKNOWN && event.getAction() == KeyEvent.ACTION_DOWN
                && !isVolumeKey(event.getKeyCode())) {
            mSkipKey = event.getKeyCode();
            mView.skip();
            return true;
        }
        if (event.getKeyCode() == mSkipKey && mSkipKey != KeyEvent.KEYCODE_UNKNOWN) {
            if (event.getAction() == KeyEvent.ACTION_UP) {
                mSkipKey = KeyEvent.KEYCODE_UNKNOWN;
                mShowing = false; // the fade is under way: the next key belongs to Home
            }
            return true;
        }
        return false;
    }

    /** Uncovers the main screen at once. */
    public void remove() {
        mShowing = false;
        mHandler.removeCallbacks(mRemove);
        if (mRoot.getParent() instanceof ViewGroup) {
            ((ViewGroup) mRoot.getParent()).removeView(mRoot);
        }
    }

    private static boolean isVolumeKey(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
                || keyCode == KeyEvent.KEYCODE_VOLUME_MUTE;
    }

    private static boolean areAnimationsOff(Activity activity) {
        return Settings.Global.getFloat(activity.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f;
    }
}
