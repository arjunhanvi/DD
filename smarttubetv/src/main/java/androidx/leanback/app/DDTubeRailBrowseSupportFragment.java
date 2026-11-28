package androidx.leanback.app;

/**
 * DDTube: lets the browse screen keep its navigation rail on screen.
 *
 * <p>Leanback models the sidebar as binary. When focus leaves the headers it calls
 * {@code startHeadersTransitionInternal(false)}, which slides the whole headers panel
 * left by {@code browseRowsMarginStart}. The icons sit at the <em>left</em> of each
 * header row, so that slide takes the icons off screen and leaves the blank right
 * edge of the panel showing. On the emulator this rendered as an empty 110 px strip
 * down the left of Home, with no navigation visible at all.
 *
 * <p>YouTube TV instead keeps a narrow icon rail visible while the content has focus
 * and widens it, revealing labels, when focus moves onto it. That needs the hide
 * suppressed - but the hide is triggered from leanback's own focus listener
 * ({@code mOnChildFocusListener.onRequestChildFocus}), which calls the
 * package-private {@code startHeadersTransitionInternal} directly. An earlier DDTube
 * attempt guarded the public {@code startHeadersTransition} instead, and that guard
 * was simply never reached on a focus-driven hide.
 *
 * <p>This class lives in {@code androidx.leanback.app} for the same reason
 * {@code DDTubeSearchFieldView} lives in {@code androidx.leanback.widget}: it is the
 * only way to override a package-private method without forking leanback. The
 * vendored {@code leanback-1.0.0} module is not touched.
 *
 * <p>The rail's width itself is owned by {@code BrowseFragment}; this class only
 * stops leanback from fighting it.
 */
public class DDTubeRailBrowseSupportFragment extends BrowseSupportFragment {

    /**
     * Whether the persistent navigation rail is in effect. Subclasses return true to
     * keep the headers panel on screen at all times.
     */
    protected boolean isNavRailEnabled() {
        return false;
    }

    @Override
    void startHeadersTransitionInternal(boolean withHeaders) {
        // Never slide the rail away. Showing it is still allowed, so the first
        // transition into the headers works exactly as leanback intends.
        if (isNavRailEnabled() && !withHeaders) {
            return;
        }

        super.startHeadersTransitionInternal(withHeaders);
    }
}
