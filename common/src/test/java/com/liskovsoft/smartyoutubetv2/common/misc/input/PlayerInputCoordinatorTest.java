package com.liskovsoft.smartyoutubetv2.common.misc.input;

import android.view.KeyEvent;

import org.junit.Test;

import com.liskovsoft.smartyoutubetv2.common.misc.input.PlayerInputCoordinator.Action;
import com.liskovsoft.smartyoutubetv2.common.misc.input.PlayerInputCoordinator.State;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

/**
 * Verifies the DDTube remote-control contract.
 *
 * <p>Pure JVM test: {@link PlayerInputCoordinator} touches no Android runtime, and the
 * {@code KeyEvent} keycodes are compile-time constants, so this needs no device,
 * emulator or Robolectric environment.
 *
 * <p>The required behaviour under test:
 * <pre>
 *   LEFT/RIGHT  seek
 *   CENTER      show controls, or play/pause depending on state
 *   UP          reveal playback controls
 *   DOWN        open recommended videos
 *   BACK        dismiss the active overlay first
 *   BACK again  return to the previous browsing screen
 * </pre>
 */
public class PlayerInputCoordinatorTest {

    private static final boolean OK_SHOWS_CONTROLS = false;
    private static final boolean OK_TOGGLES_PLAYBACK = true;

    // ------------------------------------------------------------ state resolution

    @Test
    public void resolvesPlainPlaybackToNoOverlay() {
        assertEquals(State.NO_OVERLAY,
                PlayerInputCoordinator.resolveState(false, false, false, false));
    }

    @Test
    public void resolvesOverlayToControls() {
        assertEquals(State.CONTROLS,
                PlayerInputCoordinator.resolveState(false, false, false, true));
    }

    @Test
    public void suggestionsOutrankControls() {
        assertEquals(State.SUGGESTIONS,
                PlayerInputCoordinator.resolveState(false, false, true, true));
    }

    @Test
    public void seekingOutranksSuggestionsAndControls() {
        assertEquals(State.SEEKING,
                PlayerInputCoordinator.resolveState(false, true, true, true));
    }

    @Test
    public void dialogOutranksEverything() {
        assertEquals(State.DIALOG,
                PlayerInputCoordinator.resolveState(true, true, true, true));
    }

    // -------------------------------------------------------- NO_OVERLAY mappings

    @Test
    public void leftRightSeekDuringPlainPlayback() {
        assertEquals(Action.SEEK_BACK, PlayerInputCoordinator.map(
                State.NO_OVERLAY, KeyEvent.KEYCODE_DPAD_LEFT, OK_SHOWS_CONTROLS));
        assertEquals(Action.SEEK_FORWARD, PlayerInputCoordinator.map(
                State.NO_OVERLAY, KeyEvent.KEYCODE_DPAD_RIGHT, OK_SHOWS_CONTROLS));
    }

    @Test
    public void upRevealsControls() {
        assertEquals(Action.SHOW_CONTROLS, PlayerInputCoordinator.map(
                State.NO_OVERLAY, KeyEvent.KEYCODE_DPAD_UP, OK_SHOWS_CONTROLS));
    }

    @Test
    public void downOpensRecommendations() {
        assertEquals(Action.SHOW_SUGGESTIONS, PlayerInputCoordinator.map(
                State.NO_OVERLAY, KeyEvent.KEYCODE_DPAD_DOWN, OK_SHOWS_CONTROLS));
    }

    @Test
    public void centreRevealsControlsByDefault() {
        assertEquals(Action.SHOW_CONTROLS, PlayerInputCoordinator.map(
                State.NO_OVERLAY, KeyEvent.KEYCODE_DPAD_CENTER, OK_SHOWS_CONTROLS));
    }

    @Test
    public void centreTogglesPlaybackWhenUpstreamOptionEnabled() {
        // DDTube default: OK pauses and shows the controls in one press.
        assertEquals(Action.PLAY_PAUSE_AND_SHOW_CONTROLS, PlayerInputCoordinator.map(
                State.NO_OVERLAY, KeyEvent.KEYCODE_DPAD_CENTER, OK_TOGGLES_PLAYBACK));
    }

    @Test
    public void backLeavesPlayerWhenNothingIsShown() {
        assertEquals(Action.EXIT_PLAYER, PlayerInputCoordinator.map(
                State.NO_OVERLAY, KeyEvent.KEYCODE_BACK, OK_SHOWS_CONTROLS));
    }

    // ----------------------------------------------------------- CONTROLS mappings

    @Test
    public void backDismissesControlsFirst() {
        assertEquals(Action.HIDE_OVERLAY, PlayerInputCoordinator.map(
                State.CONTROLS, KeyEvent.KEYCODE_BACK, OK_SHOWS_CONTROLS));
    }

    @Test
    public void downFromControlsOpensRecommendations() {
        assertEquals(Action.SHOW_SUGGESTIONS, PlayerInputCoordinator.map(
                State.CONTROLS, KeyEvent.KEYCODE_DPAD_DOWN, OK_SHOWS_CONTROLS));
    }

    @Test
    public void leftRightNavigateControlRowRatherThanSeeking() {
        // Critical: once the control row is up, LEFT/RIGHT must move between buttons,
        // not scrub. This is the conflict that makes upstream feel unpredictable.
        assertEquals(Action.PASS_THROUGH, PlayerInputCoordinator.map(
                State.CONTROLS, KeyEvent.KEYCODE_DPAD_LEFT, OK_SHOWS_CONTROLS));
        assertEquals(Action.PASS_THROUGH, PlayerInputCoordinator.map(
                State.CONTROLS, KeyEvent.KEYCODE_DPAD_RIGHT, OK_SHOWS_CONTROLS));
    }

    @Test
    public void centreActivatesFocusedControl() {
        assertEquals(Action.PASS_THROUGH, PlayerInputCoordinator.map(
                State.CONTROLS, KeyEvent.KEYCODE_DPAD_CENTER, OK_SHOWS_CONTROLS));
    }

    // -------------------------------------------------------- SUGGESTIONS mappings

    @Test
    public void backDismissesSuggestionsBeforeLeavingPlayer() {
        assertEquals(Action.HIDE_OVERLAY, PlayerInputCoordinator.map(
                State.SUGGESTIONS, KeyEvent.KEYCODE_BACK, OK_SHOWS_CONTROLS));
    }

    @Test
    public void navigationInsideSuggestionsIsNotClaimed() {
        int[] navKeys = {
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_CENTER
        };
        for (int key : navKeys) {
            assertEquals("key " + key + " must not be claimed in SUGGESTIONS",
                    Action.PASS_THROUGH,
                    PlayerInputCoordinator.map(State.SUGGESTIONS, key, OK_SHOWS_CONTROLS));
        }
    }

    // ------------------------------------------------------------ SEEKING mappings

    @Test
    public void seekKeysStayLiveWhileScrubbing() {
        assertEquals(Action.SEEK_BACK, PlayerInputCoordinator.map(
                State.SEEKING, KeyEvent.KEYCODE_DPAD_LEFT, OK_SHOWS_CONTROLS));
        assertEquals(Action.SEEK_FORWARD, PlayerInputCoordinator.map(
                State.SEEKING, KeyEvent.KEYCODE_DPAD_RIGHT, OK_SHOWS_CONTROLS));
    }

    @Test
    public void backDuringSeekIsLeftToSeekUi() {
        // Upstream SeekUi cancels the scrub on BACK; claiming it here would break that.
        assertEquals(Action.PASS_THROUGH, PlayerInputCoordinator.map(
                State.SEEKING, KeyEvent.KEYCODE_BACK, OK_SHOWS_CONTROLS));
    }

    // ------------------------------------------------------------- DIALOG mappings

    @Test
    public void dialogClaimsNothing() {
        int[] allKeys = {
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_BACK
        };
        for (int key : allKeys) {
            assertEquals("key " + key + " must not be claimed in DIALOG",
                    Action.PASS_THROUGH,
                    PlayerInputCoordinator.map(State.DIALOG, key, OK_SHOWS_CONTROLS));
        }
    }

    // --------------------------------------------------------------- robustness

    @Test
    public void nullStateDegradesToUpstreamHandling() {
        assertEquals(Action.PASS_THROUGH, PlayerInputCoordinator.map(
                null, KeyEvent.KEYCODE_DPAD_LEFT, OK_SHOWS_CONTROLS));
    }

    @Test
    public void unknownKeysAreNeverClaimed() {
        for (State state : State.values()) {
            assertEquals("state " + state + " must ignore unrelated keys",
                    Action.PASS_THROUGH,
                    PlayerInputCoordinator.map(state, KeyEvent.KEYCODE_VOLUME_UP, OK_SHOWS_CONTROLS));
        }
    }

    @Test
    public void gamepadAndKeyboardAliasesMatchDpad() {
        assertEquals(Action.SHOW_CONTROLS, PlayerInputCoordinator.map(
                State.NO_OVERLAY, KeyEvent.KEYCODE_BUTTON_A, OK_SHOWS_CONTROLS));
        assertEquals(Action.HIDE_OVERLAY, PlayerInputCoordinator.map(
                State.CONTROLS, KeyEvent.KEYCODE_BUTTON_B, OK_SHOWS_CONTROLS));
        assertEquals(Action.HIDE_OVERLAY, PlayerInputCoordinator.map(
                State.CONTROLS, KeyEvent.KEYCODE_ESCAPE, OK_SHOWS_CONTROLS));
    }

    @Test
    public void everyStateHasADefinedMappingForEveryNavKey() {
        // Guards the core invariant: one key, one meaning per state, never null.
        int[] navKeys = {
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_BACK
        };
        for (State state : State.values()) {
            for (int key : navKeys) {
                assertNotNull("state " + state + " key " + key,
                        PlayerInputCoordinator.map(state, key, OK_SHOWS_CONTROLS));
            }
        }
    }
}
