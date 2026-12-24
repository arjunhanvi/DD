package com.liskovsoft.smartyoutubetv2.tv.ui.browse.ddtube;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.format.DateUtils;
import android.text.format.Formatter;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.leanback.widget.Presenter;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.DDTubeData;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.ddtube.gallery.GalleryItem;
import com.liskovsoft.smartyoutubetv2.common.ddtube.gallery.GalleryRepository;
import com.liskovsoft.smartyoutubetv2.common.ddtube.gallery.LocalGalleryProvider;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.ddtube.GalleryViewerActivity;
import io.reactivex.Observable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * DDTube: Gallery - the photos and videos on this TV and on storage plugged into it.
 * Content comes only through {@link GalleryRepository}, so a home server can be added
 * later as another provider without touching this page.
 */
public class GalleryFragment extends DDTubePageFragment {
    private static final int MAX_ITEMS = 500;
    private static final int REQUEST_ACCESS = 4711;
    private static final int PHOTOS = 0;
    private static final int VIDEOS = 1;
    private static final int ALBUMS = 2;
    private static final List<DDTubeSelectorPresenters.Category> CATEGORIES = Arrays.asList(
            new DDTubeSelectorPresenters.Category(R.string.ddtube_gallery_photos, R.drawable.ddtube_nav_gallery),
            new DDTubeSelectorPresenters.Category(R.string.ddtube_gallery_videos, R.drawable.ddtube_gallery_videos),
            new DDTubeSelectorPresenters.Category(R.string.ddtube_gallery_albums, R.drawable.ddtube_gallery_albums),
            new DDTubeSelectorPresenters.Category(R.string.ddtube_gallery_folders, R.drawable.ddtube_gallery_folders));
    /** The gallery item behind each card, and the row it belongs to. */
    private final Map<Video, GalleryItem> mItems = new IdentityHashMap<>();
    private final Map<Video, List<Video>> mRows = new IdentityHashMap<>();
    private CharSequence mFirstRowTitle;
    private boolean mHadAccess;

    @Override
    protected Presenter createSelectorPresenter() {
        return new DDTubeSelectorPresenters.CategoryTilePresenter();
    }

    @Override
    protected void load() {
        GalleryRepository repository = GalleryRepository.instance();
        repository.register(new LocalGalleryProvider(requireContext()));
        mHadAccess = repository.hasSources();
        setHeader(getString(R.string.ddtube_header_gallery));
        if (mHadAccess) {
            showSelector(CATEGORIES, PHOTOS);
        } else {
            showState(R.drawable.ddtube_nav_gallery, getString(R.string.ddtube_gallery_access),
                    getString(R.string.ddtube_gallery_allow),
                    v -> requestPermissions(LocalGalleryProvider.permissions(Build.VERSION.SDK_INT), REQUEST_ACCESS));
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // Also covers access given in Android's own settings.
        if (!mHadAccess && GalleryRepository.instance().hasSources()) {
            load();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode != REQUEST_ACCESS || mHadAccess) {
            return;
        }
        load();
        // Refused for good: Android no longer asks, so the button would do nothing.
        if (!mHadAccess && permissions.length > 0 && !shouldShowRequestPermissionRationale(permissions[0])) {
            showState(R.drawable.ddtube_nav_gallery, getString(R.string.ddtube_gallery_refused),
                    getString(R.string.ddtube_gallery_open_settings), v -> openAppSettings());
        }
    }

    private void openAppSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", requireContext().getPackageName(), null)));
        } catch (ActivityNotFoundException e) {
            MessageHelpers.showMessage(getContext(), R.string.ddtube_gallery_refused);
        }
    }

    @Nullable
    @Override
    protected Observable<List<Video>> shelfFor(int index, Object item) {
        Context context = requireContext().getApplicationContext();
        return RxHelper.fromCallable(() -> query(context, index)).map(shelves -> {
            // The first group fills the page's shelf, the others the rows under it.
            mFirstRowTitle = shelves.isEmpty() ? null : shelves.get(0).title;
            showMoreShelves(shelves.size() > 1 ? shelves.subList(1, shelves.size()) : new ArrayList<>());
            return shelves.isEmpty() ? new ArrayList<Video>() : shelves.get(0).videos;
        });
    }

    private List<DDTubeData.Shelf> query(Context context, int category) {
        GalleryRepository repository = GalleryRepository.instance();
        List<DDTubeData.Shelf> shelves = new ArrayList<>();
        mItems.clear();
        mRows.clear();
        if (category == PHOTOS || category == VIDEOS) {
            List<Video> cards = cards(context, repository.getItems(
                    category == PHOTOS ? GalleryItem.Kind.PHOTO : GalleryItem.Kind.VIDEO, MAX_ITEMS));
            if (!cards.isEmpty()) {
                shelves.add(new DDTubeData.Shelf(context.getString(R.string.ddtube_gallery_recent), cards));
            }
            return shelves;
        }
        Map<String, List<GalleryItem>> groups = new LinkedHashMap<>(); // newest group first
        for (GalleryItem item : repository.getRecentlyAdded(MAX_ITEMS)) {
            String name = category == ALBUMS ? item.album : folderTitle(item.folder);
            if (name == null) {
                continue;
            }
            List<GalleryItem> group = groups.get(name);
            if (group == null) {
                group = new ArrayList<>();
                groups.put(name, group);
            }
            group.add(item);
        }
        for (Map.Entry<String, List<GalleryItem>> group : groups.entrySet()) {
            shelves.add(new DDTubeData.Shelf(group.getKey() + " \u2022 " + group.getValue().size(),
                    cards(context, group.getValue())));
        }
        return shelves;
    }

    /** "/storage/emulated/0/Movies/Trip" is "Movies/Trip" to a person; a USB drive keeps its name. */
    private static String folderTitle(String folder) {
        return folder == null ? null
                : folder.replaceFirst("^/storage/emulated/\\d+/", "").replaceFirst("^/storage/", "");
    }

    private List<Video> cards(Context context, List<GalleryItem> items) {
        List<Video> cards = new ArrayList<>();
        for (GalleryItem item : items) {
            Video card = new Video();
            card.title = item.title;
            card.secondTitle = DateUtils.formatDateTime(context, item.addedAtMs,
                    DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_SHOW_YEAR | DateUtils.FORMAT_ABBREV_MONTH)
                    + " \u2022 " + Formatter.formatShortFileSize(context, item.sizeBytes);
            card.cardImageUrl = item.uri;
            card.badge = item.durationMs > 0 ? DateUtils.formatElapsedTime(item.durationMs / 1_000) : null;
            mItems.put(card, item);
            mRows.put(card, cards);
            cards.add(card);
        }
        return cards;
    }

    @Override
    protected void open(Video card) {
        List<GalleryItem> row = new ArrayList<>();
        int position = 0;
        for (Video other : mRows.get(card)) {
            if (other == card) {
                position = row.size();
            }
            row.add(mItems.get(other));
        }
        GalleryViewerActivity.show(row, position);
        startActivity(new Intent(getContext(), GalleryViewerActivity.class));
    }

    @Override
    protected boolean hasMenu() {
        return false; // the card menu is about YouTube videos
    }

    @Override
    protected CharSequence shelfTitleFor(int index, Object item) {
        return mFirstRowTitle;
    }

    @Override
    protected CharSequence emptyMessageFor(int index, Object item) {
        return getString(R.string.ddtube_gallery_nothing);
    }
}
