package com.liskovsoft.smartyoutubetv2.common.misc.input;

import android.view.KeyEvent;

/**
 * DDTube: state-based remote input model for the player.
 *
 * <p>Upstream SmartTube resolves player key events through a chain of independent
 * handlers short-circuiting on boolean return
 * ({@code handleBackKey() || handleMenuKey() || handleConfirmKey() || ...}). Each
 * handler re-derives the player state for itself, so a single key can mean different
 * things depending on which handler happens to claim it first. That is the source of
 * the unpredictable remote behaviour DDTube needs to fix.
 *
 * <p>This class replaces that with an explicit table: a key has exactly one meaning
 * per {@link State}. It is deliberately <b>pure</b> -- no Android context, no
 * singletons, no player references -- so it is fully unit-testable on the JVM and
 * carries no risk of side effects. Callers resolve the state, ask for an
 * {@link Action}, and perform it.
 *
 * <p>{@link Action#PASS_THROUGH} means "this class claims nothing, let the existing
 * Leanback/SmartTube handling run". Every state therefore degrades safely to upstream
 * behaviour rather than swallowing events, which is what protects features such as
 * SponsorBlock segment skipping and chapter navigation.
 */
public final class PlayerInputCoordinator {

    /** Mutually exclusive player UI states. Resolved by {@link #resolveState}. */
    public enum State {
        /** Video playing, no overlay visible. */
        NO_OVERLAY,
        /** Transport controls / action row visible. */
        CONTROLS,
        /** Recommended ("Up Next") shelf focused. */
        SUGGESTIONS,
        /** User is actively scrubbing via the seek bar. */
        SEEKING,
        /** A modal dialog owns input. */
        DIALOG
    }

    /** What the caller should do with the key. */
    public enum Action {
        /** Not claimed: run existing upstream handling. */
        PASS_THROUGH,
        TOGGLE_PLAY_PAUSE,
        /** Pause (or resume) and show the controls in one press, as on YouTube TV. */
        PLAY_PAUSE_AND_SHOW_CONTROLS,
        SHOW_CONTROLS,
        HIDE_OVERLAY,
        SHOW_SUGGESTIONS,
        SEEK_BACK,
        SEEK_FORWARD,
        /** Leave the player and return to the previous browsing screen. */
        EXIT_PLAYER
    }

    private PlayerInputCoordinator() {
        // static utility
    }

    /**
     * Collapses the player's observable booleans into exactly one {@link State}.
     * Order matters: a dialog outranks everything, scrubbing outranks the overlay.
     */
    public static State resolveState(boolean dialogShown, boolean inSeek,
                                     boolean suggestionsShown, boolean overlayShown) {
        if (dialogShown) {
            return State.DIALOG;
        }
        if (inSeek) {
            return State.SEEKING;
        }
        if (suggestionsShown) {
            return State.SUGGESTIONS;
        }
        if (overlayShown) {
            return State.CONTROLS;
        }
        return State.NO_OVERLAY;
    }

    /**
     * Maps a key to its single meaning in the given state.
     *
     * @param okTogglesPlayback preserves SmartTube's existing option where OK/CENTER
     *                          toggles playback instead of revealing the controls.
     *                          Official YouTube TV reveals the controls, so DDTube
     *                          defaults this to {@code false}.
     */
    public static Action map(State state, int keyCode, boolean okTogglesPlayback) {
        if (state == null) {
            return Action.PASS_THROUGH;
        }

        switch (state) {
            case DIALOG:
                // The dialog owns all input.
                return Action.PASS_THROUGH;

            case SEEKING:
                // Keep scrubbing responsive; BACK cancels via the existing SeekUi.
                if (isLeft(keyCode)) {
                    return Action.SEEK_BACK;
                }
                if (isRight(keyCode)) {
                    return Action.SEEK_FORWARD;
                }
                return Action.PASS_THROUGH;

            case SUGGESTIONS:
                // Let Leanback move focus within the shelf; BACK dismisses it.
                if (isBack(keyCode)) {
                    return Action.HIDE_OVERLAY;
                }
                return Action.PASS_THROUGH;

            case CONTROLS:
                if (isBack(keyCode)) {
                    return Action.HIDE_OVERLAY;
                }
                if (isDown(keyCode)) {
                    return Action.SHOW_SUGGESTIONS;
                }
                // LEFT/RIGHT/UP/CENTER navigate and activate the control row.
                return Action.PASS_THROUGH;

            case NO_OVERLAY:
                if (isBack(keyCode)) {
                    return Action.EXIT_PLAYER;
                }
                if (isLeft(keyCode)) {
                    return Action.SEEK_BACK;
                }
                if (isRight(keyCode)) {
                    return Action.SEEK_FORWARD;
                }
                if (isUp(keyCode)) {
                    return Action.SHOW_CONTROLS;
                }
                if (isDown(keyCode)) {
                    return Action.SHOW_SUGGESTIONS;
                }
                if (isCenter(keyCode)) {
                    return okTogglesPlayback ? Action.PLAY_PAUSE_AND_SHOW_CONTROLS : Action.SHOW_CONTROLS;
                }
                return Action.PASS_THROUGH;

            default:
                return Action.PASS_THROUGH;
        }
    }

    // ------------------------------------------------------------- key families
    // Grouped so alternative remotes and gamepads behave identically. TCL remotes
    // emit DPAD_*; some emit the media/navigation aliases below.

    public static boolean isCenter(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_DPAD_CENTER
                || keyCode == KeyEvent.KEYCODE_ENTER
                || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
                || keyCode == KeyEvent.KEYCODE_SPACE
                || keyCode == KeyEvent.KEYCODE_BUTTON_A;
    }

    public static boolean isBack(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_BACK
                || keyCode == KeyEvent.KEYCODE_ESCAPE
                || keyCode == KeyEvent.KEYCODE_BUTTON_B;
    }

    public static boolean isLeft(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_DPAD_LEFT;
    }

    public static boolean isRight(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_DPAD_RIGHT;
    }

    public static boolean isUp(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_DPAD_UP;
    }

    public static boolean isDown(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_DPAD_DOWN;
    }
}
