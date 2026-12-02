package com.liskovsoft.smartyoutubetv2.tv.ui.browse.ddtube;

import androidx.annotation.Nullable;
import androidx.leanback.widget.Presenter;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.ddtube.gallery.GalleryRepository;
import com.liskovsoft.smartyoutubetv2.tv.R;
import io.reactivex.Observable;

import java.util.Arrays;
import java.util.List;

/**
 * DDTube: Gallery - the foundation for a personal photo and video library. Category
 * tiles (Photos, Videos, Albums, Folders) above a Recently added area. Content comes
 * only from {@link GalleryRepository}, which merges registered storage providers (USB,
 * SMB, NAS, a personal server). None is connected in this version, so the page says so
 * plainly; nothing is stored on, or invented by, the TV.
 */
public class GalleryFragment extends DDTubePageFragment {
    private static final List<DDTubeSelectorPresenters.Category> CATEGORIES = Arrays.asList(
            new DDTubeSelectorPresenters.Category(R.string.ddtube_gallery_photos, R.drawable.ddtube_nav_gallery),
            new DDTubeSelectorPresenters.Category(R.string.ddtube_gallery_videos, R.drawable.ddtube_gallery_videos),
            new DDTubeSelectorPresenters.Category(R.string.ddtube_gallery_albums, R.drawable.ddtube_gallery_albums),
            new DDTubeSelectorPresenters.Category(R.string.ddtube_gallery_folders, R.drawable.ddtube_gallery_folders));

    @Override
    protected Presenter createSelectorPresenter() {
        return new DDTubeSelectorPresenters.CategoryTilePresenter();
    }

    @Override
    protected void load() {
        setHeader(getString(R.string.ddtube_header_gallery));
        showSelector(CATEGORIES, 0);
    }

    @Nullable
    @Override
    protected Observable<List<Video>> shelfFor(int index, Object item) {
        if (!GalleryRepository.instance().hasSources()) {
            showEmpty(R.drawable.ddtube_nav_gallery, getString(R.string.ddtube_gallery_no_source));
            return null;
        }
        // A connected source would supply items through GalleryRepository; browsing
        // them needs a provider implementation, which this version does not ship.
        showEmpty(R.drawable.ddtube_nav_gallery, emptyMessageFor(index, item));
        return null;
    }

    @Override
    protected CharSequence shelfTitleFor(int index, Object item) {
        return getString(R.string.ddtube_gallery_recent);
    }

    @Override
    protected CharSequence emptyMessageFor(int index, Object item) {
        String name = getString(((DDTubeSelectorPresenters.Category) item).titleRes).toLowerCase();
        return getString(R.string.ddtube_gallery_category_empty, name, name);
    }
}
