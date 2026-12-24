package com.liskovsoft.smartyoutubetv2.common.ddtube.gallery;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class GalleryRepositoryTest {
    private static final class FakeProvider implements GalleryStorageProvider {
        final String id;
        final boolean available;
        final List<GalleryItem> items;

        FakeProvider(String id, boolean available, GalleryItem... items) {
            this.id = id;
            this.available = available;
            this.items = Arrays.asList(items);
        }

        @Override public String getId() { return id; }
        @Override public String getDisplayName() { return id; }
        @Override public Kind getKind() { return Kind.LOCAL; }
        @Override public boolean isAvailable() { return available; }
        @Override public List<GalleryItem> getRecentlyAdded(int limit) { return items; }

        @Override
        public List<GalleryItem> getItems(GalleryItem.Kind kind, int limit) {
            List<GalleryItem> result = new ArrayList<>();
            for (GalleryItem item : items) {
                if (item.kind == kind) {
                    result.add(item);
                }
            }
            return result;
        }
    }

    private static GalleryItem item(String provider, String id, GalleryItem.Kind kind, long added, String album, String folder) {
        return new GalleryItem(provider, id, id, kind, album, folder, added, 1, "content://" + id, 0);
    }

    @Test
    public void emptyWithoutProviders() {
        GalleryRepository repository = new GalleryRepository();
        assertFalse(repository.hasSources());
        assertTrue(repository.getRecentlyAdded(10).isEmpty());
        assertTrue(repository.getItems(GalleryItem.Kind.PHOTO, 10).isEmpty());
    }

    @Test
    public void unavailableProvidersAreIgnored() {
        GalleryRepository repository = new GalleryRepository();
        repository.register(new FakeProvider("usb", false, item("usb", "a", GalleryItem.Kind.PHOTO, 1, null, null)));
        assertFalse(repository.hasSources());
        assertTrue(repository.getRecentlyAdded(10).isEmpty());
    }

    @Test
    public void mergesProvidersNewestFirstWithLimit() {
        GalleryRepository repository = new GalleryRepository();
        repository.register(new FakeProvider("usb", true,
                item("usb", "old", GalleryItem.Kind.PHOTO, 10, null, null),
                item("usb", "new", GalleryItem.Kind.VIDEO, 30, null, null)));
        repository.register(new FakeProvider("nas", true,
                item("nas", "mid", GalleryItem.Kind.PHOTO, 20, null, null)));
        assertTrue(repository.hasSources());
        List<GalleryItem> recent = repository.getRecentlyAdded(2);
        assertEquals(2, recent.size());
        assertEquals("new", recent.get(0).id);
        assertEquals("mid", recent.get(1).id);
        assertEquals(2, repository.getItems(GalleryItem.Kind.PHOTO, 10).size());
    }

    @Test
    public void unregisterRemovesProvider() {
        GalleryRepository repository = new GalleryRepository();
        repository.register(new FakeProvider("usb", true, item("usb", "a", GalleryItem.Kind.PHOTO, 1, null, null)));
        repository.unregister("usb");
        assertFalse(repository.hasSources());
    }

    @Test
    public void albumsAndFoldersAreDistinctAndSorted() {
        List<GalleryItem> items = Arrays.asList(
                item("usb", "1", GalleryItem.Kind.PHOTO, 1, "Trip", "/DCIM/2025"),
                item("usb", "2", GalleryItem.Kind.PHOTO, 2, "Family", "/DCIM/2025"),
                item("usb", "3", GalleryItem.Kind.VIDEO, 3, "Trip", "/Movies"));
        assertEquals(Arrays.asList("Family", "Trip"), GalleryRepository.albumsOf(items));
        assertEquals(Arrays.asList("/DCIM/2025", "/Movies"), GalleryRepository.foldersOf(items));
    }
}
