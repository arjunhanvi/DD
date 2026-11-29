package com.liskovsoft.smartyoutubetv2.common.ddtube.update;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;

/**
 * DDTube: opens Settings &gt; Check for updates. The screen lives in the TV module, so it
 * is started by class name; every "check for updates" entry point goes through here
 * (the Settings grid, About, menus) instead of the upstream updater.
 */
public final class DDTubeUpdateLauncher {
    public static final String ACTIVITY = "com.liskovsoft.smartyoutubetv2.tv.ui.ddtube.UpdateActivity";

    private DDTubeUpdateLauncher() {
    }

    public static void open(Context context) {
        if (context == null) {
            return;
        }
        Intent intent = new Intent();
        intent.setClassName(context.getPackageName(), ACTIVITY);
        if (!(context instanceof Activity)) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        try {
            context.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            // Not available in this build variant.
        }
    }
}
