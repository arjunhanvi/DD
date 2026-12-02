package com.liskovsoft.smartyoutubetv2.common.ddtube.gallery;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * DDTube Gallery: the one place the Gallery UI asks for content. It merges what the
 * registered, available providers return. With no provider registered (today) every
 * answer is empty and {@link #hasSources()} is false, so the UI shows its empty state;
 * nothing is invented. Plain Java; unit-tested.
 */
public final class GalleryRepository {
    private static final GalleryRepository sInstance = new GalleryRepository();
    private final Map<String, GalleryStorageProvider> mProviders = new LinkedHashMap<>();

    public static GalleryRepository instance() {
        return sInstance;
    }

    /** Visible for tests; the app uses {@link #instance()}. */
    GalleryRepository() {
    }

    public synchronized void register(GalleryStorageProvider provider) {
        if (provider != null && provider.getId() != null) {
            mProviders.put(provider.getId(), provider);
        }
    }

    public synchronized void unregister(String providerId) {
        mProviders.remove(providerId);
    }

    public synchronized List<GalleryStorageProvider> getProviders() {
        return new ArrayList<>(mProviders.values());
    }

    /** True when at least one provider is registered and reachable. */
    public synchronized boolean hasSources() {
        for (GalleryStorageProvider provider : mProviders.values()) {
            if (provider.isAvailable()) {
                return true;
            }
        }
        return false;
    }

    public List<GalleryItem> getRecentlyAdded(int limit) {
        List<GalleryItem> all = new ArrayList<>();
        for (GalleryStorageProvider provider : available()) {
            List<GalleryItem> items = provider.getRecentlyAdded(limit);
            if (items != null) {
                all.addAll(items);
            }
        }
        return newestFirst(all, limit);
    }

    public List<GalleryItem> getItems(GalleryItem.Kind kind, int limit) {
        List<GalleryItem> all = new ArrayList<>();
        for (GalleryStorageProvider provider : available()) {
            List<GalleryItem> items = provider.getItems(kind, limit);
            if (items != null) {
                all.addAll(items);
            }
        }
        return newestFirst(all, limit);
    }

    /** Album names across the given items, sorted. */
    public static List<String> albumsOf(List<GalleryItem> items) {
        TreeSet<String> names = new TreeSet<>();
        for (GalleryItem item : items) {
            if (item.album != null && !item.album.isEmpty()) {
                names.add(item.album);
            }
        }
        return new ArrayList<>(names);
    }

    /** Folder paths across the given items, sorted. */
    public static List<String> foldersOf(List<GalleryItem> items) {
        TreeSet<String> names = new TreeSet<>();
        for (GalleryItem item : items) {
            if (item.folder != null && !item.folder.isEmpty()) {
                names.add(item.folder);
            }
        }
        return new ArrayList<>(names);
    }

    private synchronized List<GalleryStorageProvider> available() {
        List<GalleryStorageProvider> result = new ArrayList<>();
        for (GalleryStorageProvider provider : mProviders.values()) {
            if (provider.isAvailable()) {
                result.add(provider);
            }
        }
        return result;
    }

    static List<GalleryItem> newestFirst(List<GalleryItem> items, int limit) {
        List<GalleryItem> sorted = new ArrayList<>(items);
        Collections.sort(sorted, new Comparator<GalleryItem>() {
            @Override
            public int compare(GalleryItem a, GalleryItem b) {
                return Long.compare(b.addedAtMs, a.addedAtMs);
            }
        });
        return limit > 0 && sorted.size() > limit ? new ArrayList<>(sorted.subList(0, limit)) : sorted;
    }
}
