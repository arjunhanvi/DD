package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.os.Bundle;

import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.intro.IntroOverlay;

public class BrowseActivity extends LeanbackActivity {
    private static final String TAG = BrowseActivity.class.getSimpleName();
    private IntroOverlay mIntro;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.fragment_main);
        } catch (NoClassDefFoundError e) {
            // Failed resolution of: Landroidx/lifecycle/ViewTreeLifecycleOwner;
            MessageHelpers.showMessage(this, e.getMessage());
        }
        if (savedInstanceState == null) {
            mIntro = IntroOverlay.attachIfDue(this);
        }
    }

    /**
     * DDTube: BACK walks the navigation hierarchy (content -> rail -> Home) before the
     * usual exit behaviour; see BrowseFragment.handleBack().
     */
    @Override
    public void onBackPressed() {
        androidx.fragment.app.Fragment fragment = getSupportFragmentManager().findFragmentById(R.id.main_frame);
        if (fragment instanceof BrowseFragment && ((BrowseFragment) fragment).handleBack()) {
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Another screen (a dialog, an account choice) came up: nothing may cover it.
        if (mIntro != null) {
            mIntro.remove();
            mIntro = null;
        }
    }

    @Override
    public boolean dispatchKeyEvent(android.view.KeyEvent event) {
        if (mIntro != null && mIntro.dispatchKeyEvent(event)) {
            return true;
        }
        // DDTube: a key press cancels a pending "focus Home content" from BACK.
        if (event.getAction() == android.view.KeyEvent.ACTION_DOWN
                && event.getKeyCode() != android.view.KeyEvent.KEYCODE_BACK) {
            androidx.fragment.app.Fragment fragment = getSupportFragmentManager().findFragmentById(R.id.main_frame);
            if (fragment instanceof BrowseFragment) {
                ((BrowseFragment) fragment).onUserKeyDown();
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    protected void initTheme() {
        int browseThemeResId = MainUIData.instance(this).getColorScheme().browseThemeResId;
        if (browseThemeResId > 0) {
            setTheme(browseThemeResId);
        }
    }
}
