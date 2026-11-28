package com.liskovsoft.smartyoutubetv2.common.misc;

/**
 * DDTube build-time feature flags.
 *
 * <p>Every DDTube behaviour change that alters navigation, input handling or playback
 * sits behind a flag here and ships <b>off</b> until it has been verified on the real
 * target device (TCL Google TV). That keeps each development stage independently
 * buildable and instantly revertible without a git operation, and it guarantees the
 * APK behaves exactly like upstream SmartTube while a feature is still unproven.
 *
 * <p>These are compile-time constants rather than user preferences on purpose: the
 * compiler strips disabled branches, so a flag that is off costs nothing at runtime.
 * Flags graduate to real settings in {@code PlayerTweaksData} / {@code MainUIData}
 * only once the behaviour is confirmed good on device.
 *
 * <p>Verification status is recorded per flag. "Unverified on device" means exactly
 * that: compiled and unit-tested where possible, but never run on a TV.
 */
public final class DDTubeFlags {

    private DDTubeFlags() {
        // constants only
    }

    /**
     * Collapsible YouTube TV-style icon navigation rail.
     *
     * <p>When enabled, sidebar header labels fade in on focus instead of the sidebar
     * sliding fully off screen. Uses alpha + VISIBLE/INVISIBLE only -- never GONE --
     * so expanding the rail triggers no relayout and cannot drop frames.
     *
     * <p>Status: mechanism verified by source analysis and compiled; <b>visual result
     * unverified on device</b>. Set to {@code false} and rebuild to fall straight back
     * to upstream sidebar behaviour.
     */
    public static final boolean NAV_RAIL_ENABLED = true;

    /**
     * State-based remote input model for the player.
     *
     * <p>When enabled, player key events resolve through
     * {@link com.liskovsoft.smartyoutubetv2.common.misc.input.PlayerInputCoordinator}
     * -- one meaning per key per state -- instead of upstream's chain of competing
     * handlers. Anything the coordinator does not claim falls through to upstream
     * handling, so SponsorBlock skipping and chapter navigation are unaffected.
     *
     * <p>It runs as a <b>fallback</b>: {@code PlayerUIController.onKeyDown} consults it
     * only after the upstream handler chain has declined a key. Existing handlers,
     * tweaks and user shortcuts therefore keep priority and cannot be overridden, which
     * is what makes enabling this safe without device testing.
     *
     * <p>Status: logic verified by 24 JVM unit tests; <b>never run on a device</b>.
     * Shipped OFF. The brief for this release is explicit that an experimental input
     * coordinator must not be enabled until it has passed integration testing, and
     * unit tests over a pure state machine are not that: they prove the table of
     * state x key -> action is what was intended, not that the states it is handed
     * at runtime match what the player is really doing. Set to {@code true} and
     * rebuild to try it on hardware.
     */
    public static final boolean INPUT_STATE_MACHINE_ENABLED = false;
}
