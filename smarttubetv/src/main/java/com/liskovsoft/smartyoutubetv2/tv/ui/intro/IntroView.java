package com.liskovsoft.smartyoutubetv2.tv.ui.intro;

import android.content.Context;
import android.graphics.PixelFormat;
import android.opengl.EGL14;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLSurface;
import android.os.SystemClock;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import com.liskovsoft.sharedutils.mylogger.Log;

/**
 * DDTube: draws {@link IntroScene} on its own thread, so the animation stays smooth while
 * the main thread builds Home underneath. Any GL problem simply ends the intro: it can
 * never take the app down with it.
 */
final class IntroView extends SurfaceView implements SurfaceHolder.Callback {
    interface Listener {
        /** The picture has started to give way to what is behind it. Drawing thread. */
        void onLeaving();
        /** Nothing more will be drawn. Drawing thread. */
        void onDone();
    }

    private static final String TAG = IntroView.class.getSimpleName();
    private final Listener mListener;
    private volatile boolean mStopped;
    private volatile boolean mSkip;
    private Thread mThread;

    IntroView(Context context, Listener listener) {
        super(context);
        mListener = listener;
        setZOrderOnTop(true);
        getHolder().setFormat(PixelFormat.TRANSLUCENT);
        getHolder().addCallback(this);
    }

    /** Goes straight to the closing fade. */
    void skip() {
        mSkip = true;
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        // Started in surfaceChanged, when the size is known.
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        if (mThread == null && !mStopped) {
            mThread = new Thread(() -> run(holder, width, height), "DDTubeIntro");
            mThread.start();
        }
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        mStopped = true;
        if (mThread != null) {
            try {
                mThread.join(1_000); // the surface must not be drawn to after this returns
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void run(SurfaceHolder holder, int width, int height) {
        EGLDisplay display = EGL14.EGL_NO_DISPLAY;
        EGLContext context = EGL14.EGL_NO_CONTEXT;
        EGLSurface surface = EGL14.EGL_NO_SURFACE;
        try {
            display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
            int[] version = new int[2];
            check(EGL14.eglInitialize(display, version, 0, version, 1), "initialize");
            EGLConfig config = chooseConfig(display, 4);
            if (config == null) {
                config = chooseConfig(display, 0);
            }
            check(config != null, "config");
            context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT,
                    new int[]{EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE}, 0);
            check(context != EGL14.EGL_NO_CONTEXT, "context");
            surface = EGL14.eglCreateWindowSurface(display, config, holder, new int[]{EGL14.EGL_NONE}, 0);
            check(surface != null && surface != EGL14.EGL_NO_SURFACE, "surface");
            check(EGL14.eglMakeCurrent(display, surface, surface, context), "make current");
            play(display, surface, width, height);
        } catch (Throwable e) {
            Log.e(TAG, "Intro ended early: %s", e);
        } finally {
            if (display != null && display != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT);
                if (surface != null && surface != EGL14.EGL_NO_SURFACE) {
                    EGL14.eglDestroySurface(display, surface);
                }
                if (context != null && context != EGL14.EGL_NO_CONTEXT) {
                    EGL14.eglDestroyContext(display, context);
                }
                // The display is shared with the app's own renderer: it is not terminated.
                EGL14.eglReleaseThread();
            }
            mListener.onDone();
        }
    }

    private void play(EGLDisplay display, EGLSurface surface, int width, int height) throws java.io.IOException {
        IntroScene scene = new IntroScene(getContext());
        scene.prepare(width, height);
        long start = SystemClock.elapsedRealtime();
        boolean leaving = false;
        while (!mStopped) {
            long now = SystemClock.elapsedRealtime();
            float t = (now - start) / 1_000f;
            if (mSkip && t < IntroScene.FADE_AT) {
                start = now - (long) (IntroScene.FADE_AT * 1_000);
                t = IntroScene.FADE_AT;
            }
            if (t >= IntroScene.FADE_AT + IntroScene.FADE_TIME) {
                return;
            }
            if (t >= IntroScene.FADE_AT && !leaving) {
                leaving = true;
                mListener.onLeaving();
            }
            scene.draw(t);
            check(EGL14.eglSwapBuffers(display, surface), "swap"); // waits for the screen refresh
        }
    }

    private static EGLConfig chooseConfig(EGLDisplay display, int samples) {
        int[] attributes = {
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
                EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_DEPTH_SIZE, 16,
                EGL14.EGL_SAMPLE_BUFFERS, samples > 0 ? 1 : 0, EGL14.EGL_SAMPLES, samples,
                EGL14.EGL_NONE
        };
        EGLConfig[] configs = new EGLConfig[1];
        int[] count = new int[1];
        boolean found = EGL14.eglChooseConfig(display, attributes, 0, configs, 0, 1, count, 0) && count[0] > 0;
        return found ? configs[0] : null;
    }

    private static void check(boolean ok, String step) {
        if (!ok) {
            throw new IllegalStateException("EGL " + step + ", error " + EGL14.eglGetError());
        }
    }
}
