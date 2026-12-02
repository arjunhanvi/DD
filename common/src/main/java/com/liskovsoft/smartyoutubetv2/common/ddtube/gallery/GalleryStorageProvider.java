package com.liskovsoft.smartyoutubetv2.common.ddtube.gallery;

import java.util.List;

/**
 * DDTube Gallery: a source of personal photos and videos. The Gallery UI talks only to
 * {@link GalleryRepository}; each storage technology is one implementation of this
 * interface, kept apart from the UI:
 *
 * <ul>
 *     <li>{@link Kind#USB} - removable storage attached to the TV;</li>
 *     <li>{@link Kind#SMB} - a share on the local network;</li>
 *     <li>{@link Kind#NAS} - a dedicated network-attached storage device;</li>
 *     <li>{@link Kind#REMOTE} - a personal storage server reached with authentication.</li>
 * </ul>
 * The TV never holds the library itself; providers read from where the files live.
 * No provider is implemented yet, so the Gallery shows its empty state.
 */
public interface GalleryStorageProvider {
    enum Kind { USB, SMB, NAS, REMOTE }

    String getId();

    String getDisplayName();

    Kind getKind();

    /** True when the storage is reachable now (mounted, signed in, on the network). */
    boolean isAvailable();

    /** Newest first, at most {@code limit} items. Called off the main thread. */
    List<GalleryItem> getRecentlyAdded(int limit);

    /** Items of one kind, newest first. Called off the main thread. */
    List<GalleryItem> getItems(GalleryItem.Kind kind, int limit);
}
