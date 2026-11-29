package com.liskovsoft.smartyoutubetv2.common.misc;

import com.liskovsoft.smartyoutubetv2.common.misc.DDTubeBackPolicy.Action;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class DDTubeBackPolicyTest {
    @Test
    public void backFromContentOpensSidebarOnCurrentDestination() {
        assertEquals(Action.OPEN_SIDEBAR, DDTubeBackPolicy.onBack(true, false, true, true, false));
        assertEquals(Action.OPEN_SIDEBAR, DDTubeBackPolicy.onBack(true, false, true, true, true));
    }

    @Test
    public void backInSidebarOnAnotherDestinationGoesHome() {
        assertEquals(Action.GO_HOME, DDTubeBackPolicy.onBack(true, true, true, true, false));
    }

    @Test
    public void backInSidebarOnHomeFocusesHomeContent() {
        assertEquals(Action.FOCUS_HOME_CONTENT, DDTubeBackPolicy.onBack(true, true, true, true, true));
    }

    @Test
    public void twoBacksFromAnyDestinationEndOnHomeContent() {
        // Content of Library -> sidebar on Library -> Home content.
        Action first = DDTubeBackPolicy.onBack(true, false, true, true, false);
        Action second = DDTubeBackPolicy.onBack(true, true, true, true, false);
        assertEquals(Action.OPEN_SIDEBAR, first);
        assertEquals(Action.GO_HOME, second);
    }

    @Test
    public void notHandledWithoutSidebarOrRows() {
        assertEquals(Action.NOT_HANDLED, DDTubeBackPolicy.onBack(false, false, true, true, false));
        assertEquals(Action.NOT_HANDLED, DDTubeBackPolicy.onBack(true, false, false, true, false));
    }

    @Test
    public void notHandledWhenThereIsNoHome() {
        assertEquals(Action.NOT_HANDLED, DDTubeBackPolicy.onBack(true, true, true, false, false));
    }
}
