package com.liskovsoft.smartyoutubetv2.common.ddtube.home;

import com.liskovsoft.smartyoutubetv2.common.ddtube.home.HomePersonalizer.Channel;
import com.liskovsoft.smartyoutubetv2.common.ddtube.home.HomePersonalizer.Play;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class HomePersonalizerTest {
    private static final Set<String> NONE = Collections.emptySet();

    private static Play play(String id, String channel, int percent) {
        return new Play(id, channel, "Name " + channel, percent * 1_000L, 100_000, false, false, null);
    }

    private static List<String> ids(List<Play> plays) {
        List<String> result = new ArrayList<>();
        for (Play play : plays) {
            result.add(play.videoId);
        }
        return result;
    }

    @Test
    public void continueWatchingKeepsOnlyUnfinishedRegularVideos() {
        List<Play> plays = Arrays.asList(play("half", "c", 50), play("opened", "c", 1), play("done", "c", 95),
                new Play("short", "c", "n", 50, 100, true, false, null),
                new Play("live", "c", "n", 50, 100, false, true, null),
                new Play("noLength", "c", "n", 50, -1, false, false, null),
                play("hidden", "c", 40), play("half", "c", 20), play("older", "c", 10));
        assertEquals(Arrays.asList("half", "older"),
                ids(HomePersonalizer.continueWatching(plays, new HashSet<>(Collections.singletonList("hidden")), 10)));
    }

    @Test
    public void recentlyWatchedDoesNotRepeatContinueWatching() {
        List<Play> plays = Arrays.asList(play("a", "c", 50), play("b", "c", 100), play("b", "c", 100), play("d", "c", 100));
        assertEquals(Arrays.asList("b", "d"),
                ids(HomePersonalizer.recentlyWatched(plays, new HashSet<>(Collections.singletonList("a")), 10)));
    }

    @Test
    public void topChannelsCountDifferentVideosAndRespectHidden() {
        List<Play> plays = Arrays.asList(play("1", "recent", 50), play("2", "recent", 50),
                play("3", "most", 50), play("4", "most", 50), play("5", "most", 50),
                play("6", "once", 50), play("6", "once", 50), play("7", "gone", 50), play("8", "gone", 50));
        List<Channel> top = HomePersonalizer.topChannels(plays, new HashSet<>(Collections.singletonList("gone")), 5);
        assertEquals(2, top.size());
        assertEquals("most", top.get(0).id);
        assertEquals("Name recent", top.get(1).name);
    }

    @Test
    public void becauseYouWatchedNeedsARealWatch() {
        assertNull(HomePersonalizer.becauseYouWatched(Collections.singletonList(play("a", "c", 10)), NONE));
        assertEquals("b", HomePersonalizer.becauseYouWatched(Arrays.asList(play("a", "c", 10), play("b", "c", 60)), NONE).videoId);
    }

    @Test
    public void aVideoAppearsOnOneShelfOnlyAndWatchedOrHiddenOnesOnNone() {
        HomePersonalizer.Shelves shelves = new HomePersonalizer.Shelves(
                new HashSet<>(Collections.singletonList("watched")),
                new HashSet<>(Collections.singletonList("hidden")),
                new HashSet<>(Collections.singletonList("badChannel")));
        shelves.claim("continue", 1);
        assertFalse(shelves.accepts("continue", "c", 0, 2));
        assertTrue(shelves.accepts("x", "c", 0, 2));
        assertTrue(shelves.accepts("x", "c", 0, 2)); // same shelf, next page
        assertFalse(shelves.accepts("x", "c", 0, 3));
        assertFalse(shelves.accepts("watched", "c", 0, 2));
        assertFalse(shelves.accepts("onAccount", "c", 100, 2));
        assertFalse(shelves.accepts("hidden", "c", 0, 2));
        assertFalse(shelves.accepts("y", "badChannel", 0, 2));
        assertTrue(shelves.accepts(null, "c", 0, 2)); // playlist card
    }
}
