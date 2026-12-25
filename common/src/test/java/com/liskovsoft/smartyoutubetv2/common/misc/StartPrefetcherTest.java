package com.liskovsoft.smartyoutubetv2.common.misc;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class StartPrefetcherTest {
    @Test
    public void prefetchesANewVideoOnce() {
        assertTrue(StartPrefetcher.shouldPrefetch("abc", false, null));
        assertTrue(StartPrefetcher.shouldPrefetch("abc", false, "xyz"));
        assertFalse(StartPrefetcher.shouldPrefetch("abc", false, "abc"));
    }

    @Test
    public void theFirstLookupWaitsLonger() {
        assertTrue(StartPrefetcher.dwellMs(null) > StartPrefetcher.dwellMs("abc"));
    }

    @Test
    public void skipsLiveAndItemsWithoutVideo() {
        assertFalse(StartPrefetcher.shouldPrefetch("abc", true, null));
        assertFalse(StartPrefetcher.shouldPrefetch(null, false, null));
        assertFalse(StartPrefetcher.shouldPrefetch("", false, null));
    }
}
