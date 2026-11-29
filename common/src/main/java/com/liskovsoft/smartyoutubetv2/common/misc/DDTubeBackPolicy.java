package com.liskovsoft.smartyoutubetv2.common.misc;

/**
 * DDTube: what BACK does on the browse screen with the temporary sidebar.
 *
 * <ul>
 *     <li>Focus in content: open the sidebar on the current destination.</li>
 *     <li>Focus in the sidebar on another destination: select Home, close the sidebar
 *         and focus Home's content.</li>
 *     <li>Focus in the sidebar on Home: close the sidebar onto Home's content.</li>
 * </ul>
 * A keyboard or dialog never reaches this: Android delivers BACK to the IME or the
 * dialog window first. Decisions use focus state only, never timers. Plain Java so the
 * rules are unit-tested.
 */
public final class DDTubeBackPolicy {
    public enum Action {
        /** Not ours: let the activity handle BACK. */
        NOT_HANDLED,
        /** Move focus into the sidebar, keeping the current destination selected. */
        OPEN_SIDEBAR,
        /** Select Home, then focus its content once its page is attached. */
        GO_HOME,
        /** Home is already selected: close the sidebar onto Home's content. */
        FOCUS_HOME_CONTENT
    }

    private DDTubeBackPolicy() {
    }

    /**
     * @param sidebarEnabled DDTube navigation rail in use
     * @param focusInSidebar focus is on a sidebar row (account, Search or a destination)
     * @param sidebarHasRows the destination list has been populated
     * @param homeExists Home is one of the destinations
     * @param homeSelected Home is the selected destination
     */
    public static Action onBack(boolean sidebarEnabled, boolean focusInSidebar, boolean sidebarHasRows,
                                boolean homeExists, boolean homeSelected) {
        if (!sidebarEnabled) {
            return Action.NOT_HANDLED;
        }
        if (!focusInSidebar) {
            return sidebarHasRows ? Action.OPEN_SIDEBAR : Action.NOT_HANDLED;
        }
        if (!homeExists) {
            return Action.NOT_HANDLED;
        }
        return homeSelected ? Action.FOCUS_HOME_CONTENT : Action.GO_HOME;
    }
}
