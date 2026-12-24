package com.liskovsoft.smartyoutubetv2.common.ddtube.gallery;

/**
 * DDTube Gallery: one photo or video held by a storage provider. Immutable; created
 * only by providers from what they actually find on their storage.
 */
public final class GalleryItem {
    public enum Kind { PHOTO, VIDEO }

    public final String providerId;
    /** Stable within its provider (a path, share path or server id). */
    public final String id;
    public final String title;
    public final Kind kind;
    /** Album or folder path the item belongs to, or null. */
    public final String album;
    public final String folder;
    public final long addedAtMs;
    public final long sizeBytes;
    /** What the viewer and thumbnails open. */
    public final String uri;
    /** Videos only; 0 if unknown. */
    public final long durationMs;

    public GalleryItem(String providerId, String id, String title, Kind kind,
                       String album, String folder, long addedAtMs, long sizeBytes, String uri, long durationMs) {
        this.providerId = providerId;
        this.id = id;
        this.title = title;
        this.kind = kind;
        this.album = album;
        this.folder = folder;
        this.addedAtMs = addedAtMs;
        this.sizeBytes = sizeBytes;
        this.uri = uri;
        this.durationMs = durationMs;
    }
}
