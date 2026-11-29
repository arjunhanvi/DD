package com.liskovsoft.smartyoutubetv2.common.ddtube.update;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class UpdateVersionsTest {
    @Test
    public void stripsLeadingV() {
        assertEquals("2.4.2", UpdateVersions.normalize("v2.4.2"));
        assertEquals("2.4.2", UpdateVersions.normalize(" V2.4.2 "));
    }

    @Test
    public void equalVersionsAreUpToDate() {
        assertEquals(0, UpdateVersions.compare("v2.4.2", "2.4.2"));
        assertFalse(UpdateVersions.isNewer("v2.4.2", "2.4.2"));
    }

    @Test
    public void numericNotLexicalComparison() {
        assertTrue(UpdateVersions.isNewer("2.4.10", "2.4.9"));
        assertTrue(UpdateVersions.isNewer("2.10.0", "2.9.9"));
        assertTrue(UpdateVersions.isNewer("3.0", "2.99.99"));
    }

    @Test
    public void olderReleaseIsNotNewer() {
        assertFalse(UpdateVersions.isNewer("2.4.1", "2.4.2"));
        assertTrue(UpdateVersions.compare("2.4.1", "2.4.2") < 0);
    }

    @Test
    public void missingPartsCountAsZero() {
        assertEquals(0, UpdateVersions.compare("2.4", "2.4.0"));
        assertTrue(UpdateVersions.isNewer("2.4.1", "2.4"));
    }

    @Test
    public void preReleaseSortsBeforeRelease() {
        assertTrue(UpdateVersions.compare("2.5.0-beta1", "2.5.0") < 0);
        assertTrue(UpdateVersions.isNewer("2.5.0-beta1", "2.4.2"));
        assertTrue(UpdateVersions.compare("2.5.0-beta2", "2.5.0-beta1") > 0);
    }

    @Test
    public void validity() {
        assertTrue(UpdateVersions.isValid("v1"));
        assertFalse(UpdateVersions.isValid(null));
        assertFalse(UpdateVersions.isValid(""));
        assertFalse(UpdateVersions.isValid("latest"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNonVersions() {
        UpdateVersions.compare("latest", "2.4.2");
    }
}
