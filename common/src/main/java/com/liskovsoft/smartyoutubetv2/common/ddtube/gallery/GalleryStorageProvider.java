package com.liskovsoft.smartyoutubetv2.common.ddtube.gallery;

import java.util.List;

/**
 * DDTube Gallery: a source of personal photos and videos. The Gallery UI talks only to
 * {@link GalleryRepository}; each storage technology is one implementation of this
 * interface, kept apart from the UI:
 *
 * <ul>
 *     <li>{@link Kind#LOCAL} - this TV and storage plugged into it, as Android indexes
 *         them ({@link LocalGalleryProvider});</li>
 *     <li>{@link Kind#SMB} - a share on the local network;</li>
 *     <li>{@link Kind#NAS} - a dedicated network-attached storage device;</li>
 *     <li>{@link Kind#REMOTE} - a personal storage server reached with authentication.</li>
 * </ul>
 * Providers read from where the files live; nothing is copied or uploaded. Only LOCAL is
 * implemented; the others are the place for a home server later.
 */
public interface GalleryStorageProvider {
    enum Kind { LOCAL, SMB, NAS, REMOTE }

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
