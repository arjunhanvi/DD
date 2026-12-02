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

    // Re-enabled 28 Nov 2026 after the cause of the 2.4.1 failure was found on the
    // Android TV emulator rather than guessed at. Two separate defects:
    //
    //  1. Leanback hides the sidebar from its own focus listener by calling the
    //     package-private startHeadersTransitionInternal(false). The earlier guard
    //     sat on the public startHeadersTransition, which a focus-driven hide never
    //     reaches - so the panel slid left anyway, taking the icons off screen.
    //     DDTubeRailBrowseSupportFragment now overrides the package-private method.
    //
    //  2. The panel stayed at its full 270dp width with the labels faded out, while
    //     content began at the 80dp collapsed indent, so an invisible panel sat on
    //     top of the leftmost cards. BrowseFragment now resizes the panel itself.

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

    /**
     * Left-hand control group on the player: channel avatar, Description, Subscribe.
     *
     * <p>Leanback's transport row carries two action groups and draws them centre and
     * right. YouTube TV has a third at the left end, so the row presenter grows a
     * third dock bound from an adapter it is handed directly -- {@code
     * PlaybackControlsRow} has no third adapter to offer. The Subscribe and
     * Description actions move out of the right-hand group into it, so no action is
     * duplicated and none is lost.
     *
     * <p>Status: compiled; <b>unverified on device</b>. This is the change most
     * likely to disturb D-pad traversal, because focus now has to move between three
     * sibling docks instead of two. Set to {@code false} and rebuild to drop straight
     * back to the two-group row with Subscribe and Description back on the right.
     */
    public static final boolean PLAYER_LEFT_CONTROLS_ENABLED = true;

    /**
     * Shorts get their own backdrop instead of the flat player background.
     *
     * <p>A vertical video letterboxed on a black screen is the clearest visual tell
     * that this is not the YouTube Shorts player. YouTube fills the surround with a
     * colour drawn from the video itself; DDTube uses the video's own backdrop image,
     * which the engine already supplies and which needs no palette extraction pass on
     * the playback path.
     *
     * <p>Status: compiled; <b>unverified on device</b>. This is a backdrop change
     * only -- it is not the dedicated Shorts viewer with the right-hand chip rail.
     */
    public static final boolean SHORTS_BACKDROP_ENABLED = false;

    // Shipped OFF after the 2.4.1 television test reported Shorts hanging. Loading an
    // extra backdrop image on every Short is not an obvious cause, but it is one of
    // three DDTube changes on the Shorts path and the only way to tell which of them
    // matters is to put Shorts back to upstream behaviour first.

    /**
     * DDTube: account identity and the Search pill live at the top of the navigation
     * rail, so the top bar carries only the DDTube lockup. Off puts the mic, search
     * field and account button back in the top bar.
     */
    public static final boolean RAIL_IDENTITY_ENABLED = true;

    /**
     * DDTube: section id of Library (History plus the account's playlist rows). Below
     * SidebarService's reserved range and clear of every MediaGroup.TYPE_* value.
     */
    public static final int SECTION_LIBRARY = 90;

    /** DDTube Gallery (personal photos and videos from connected storage). */
    public static final int SECTION_GALLERY = 91;
}
