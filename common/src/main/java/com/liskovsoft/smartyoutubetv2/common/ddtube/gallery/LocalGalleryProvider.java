package com.liskovsoft.smartyoutubetv2.common.ddtube.gallery;

import android.Manifest;
import android.content.ContentUris;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

/**
 * DDTube Gallery: photos and videos on this TV and on storage plugged into it, read from
 * Android's media index. Read-only: nothing is copied, changed or uploaded.
 */
public final class LocalGalleryProvider implements GalleryStorageProvider {
    public static final String ID = "local";
    private final Context mContext;

    public LocalGalleryProvider(Context context) {
        mContext = context.getApplicationContext();
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String getDisplayName() {
        return "This TV";
    }

    @Override
    public Kind getKind() {
        return Kind.LOCAL;
    }

    /**
     * What to ask the user for. Android 13 split storage access into photos and videos, and
     * refuses the old permission there without showing its question.
     */
    public static String[] permissions(int sdk) {
        return sdk >= 33
                ? new String[]{"android.permission.READ_MEDIA_IMAGES", "android.permission.READ_MEDIA_VIDEO"}
                : new String[]{Manifest.permission.READ_EXTERNAL_STORAGE};
    }

    /** Available once the user has allowed photos, videos or both; the index hides the rest. */
    @Override
    public boolean isAvailable() {
        for (String permission : permissions(Build.VERSION.SDK_INT)) {
            if (ContextCompat.checkSelfPermission(mContext, permission) == PackageManager.PERMISSION_GRANTED) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<GalleryItem> getRecentlyAdded(int limit) {
        List<GalleryItem> items = getItems(GalleryItem.Kind.PHOTO, limit);
        items.addAll(getItems(GalleryItem.Kind.VIDEO, limit));
        return GalleryRepository.newestFirst(items, limit);
    }

    @Override
    public List<GalleryItem> getItems(GalleryItem.Kind kind, int limit) {
        boolean video = kind == GalleryItem.Kind.VIDEO;
        Uri table = video ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI : MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        List<String> columns = new ArrayList<>();
        columns.add(MediaStore.MediaColumns._ID);
        columns.add(MediaStore.MediaColumns.DISPLAY_NAME);
        columns.add(MediaStore.MediaColumns.DATE_ADDED);
        columns.add(MediaStore.MediaColumns.SIZE);
        columns.add("bucket_display_name");
        columns.add(MediaStore.MediaColumns.DATA);
        if (video) {
            columns.add("duration");
        }
        List<GalleryItem> items = new ArrayList<>();
        // A null cursor means the index is not ready (storage just plugged in).
        try (Cursor cursor = mContext.getContentResolver().query(table, columns.toArray(new String[0]), null, null,
                MediaStore.MediaColumns.DATE_ADDED + " DESC")) {
            while (cursor != null && cursor.moveToNext() && (limit <= 0 || items.size() < limit)) {
                long id = cursor.getLong(0);
                String path = cursor.getString(5);
                int slash = path != null ? path.lastIndexOf('/') : -1;
                items.add(new GalleryItem(ID, kind + ":" + id, cursor.getString(1), kind, cursor.getString(4),
                        slash > 0 ? path.substring(0, slash) : null, cursor.getLong(2) * 1_000, cursor.getLong(3),
                        ContentUris.withAppendedId(table, id).toString(), video ? cursor.getLong(6) : 0));
            }
        }
        return items;
    }
}
