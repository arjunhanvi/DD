package com.liskovsoft.smartyoutubetv2.common.ddtube.gallery;

import static org.junit.Assert.assertArrayEquals;

import org.junit.Test;

public class LocalGalleryPermissionTest {
    private static final String[] OLD = {"android.permission.READ_EXTERNAL_STORAGE"};
    private static final String[] MEDIA = {"android.permission.READ_MEDIA_IMAGES", "android.permission.READ_MEDIA_VIDEO"};

    @Test
    public void storagePermissionUpToAndroid12() {
        assertArrayEquals(OLD, LocalGalleryProvider.permissions(23));
        assertArrayEquals(OLD, LocalGalleryProvider.permissions(32));
    }

    @Test
    public void photoAndVideoPermissionsFromAndroid13() {
        assertArrayEquals(MEDIA, LocalGalleryProvider.permissions(33));
        assertArrayEquals(MEDIA, LocalGalleryProvider.permissions(34));
    }
}
