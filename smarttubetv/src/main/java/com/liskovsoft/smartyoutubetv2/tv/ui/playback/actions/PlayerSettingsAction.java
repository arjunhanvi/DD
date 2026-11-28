package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions;

import android.content.Context;
import androidx.core.content.ContextCompat;
import androidx.leanback.widget.Action;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * DDTube: the gear at the end of the player's right-hand control group.
 *
 * <p>Opens a menu of the player actions that do not have a button of their own on the
 * row: video quality first, then whichever of speed, repeat, queue, ContentBlock,
 * picture-in-picture and the rest the user has enabled. Each menu entry runs the same
 * {@link Action} its button used to, so behaviour, state and long-press handling are
 * unchanged; only where it is reached from moves. See VideoPlayerGlue.
 *
 * <p>Deliberately not registered in the glue's action map: that map's actions are
 * forwarded to the playback presenter by id, and this one is handled in the glue.
 */
public class PlayerSettingsAction extends Action {
    public PlayerSettingsAction(Context context) {
        super(R.id.action_ddtube_player_settings);
        setIcon(ContextCompat.getDrawable(context, R.drawable.icon_settings));
        setLabel1(context.getString(R.string.ddtube_player_settings));
    }
}
