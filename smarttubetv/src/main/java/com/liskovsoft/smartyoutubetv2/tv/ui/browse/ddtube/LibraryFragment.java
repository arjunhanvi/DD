package com.liskovsoft.smartyoutubetv2.tv.ui.browse.ddtube;

import androidx.annotation.Nullable;
import androidx.leanback.widget.Presenter;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.DDTubeData;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;
import io.reactivex.Observable;

import java.util.Arrays;
import java.util.List;

/**
 * DDTube: Library - category tiles (History, Liked videos, Watch later, Playlists)
 * above the real contents of the selected category.
 */
public class LibraryFragment extends DDTubePageFragment {
    private static final int LOCAL_HISTORY_MAX = 40;
    private static final List<DDTubeSelectorPresenters.Category> CATEGORIES = Arrays.asList(
            new DDTubeSelectorPresenters.Category(R.string.ddtube_library_history, R.drawable.ddtube_nav_history),
            new DDTubeSelectorPresenters.Category(R.string.ddtube_library_liked, R.drawable.ddtube_nav_liked),
            new DDTubeSelectorPresenters.Category(R.string.ddtube_library_watch_later, R.drawable.ddtube_nav_watch_later),
            new DDTubeSelectorPresenters.Category(R.string.ddtube_library_playlists, R.drawable.ddtube_nav_playlists));

    @Override
    protected Presenter createSelectorPresenter() {
        return new DDTubeSelectorPresenters.CategoryTilePresenter();
    }

    @Override
    protected void load() {
        setHeader(null);
        showSelector(CATEGORIES, 0);
    }

    @Nullable
    @Override
    protected Observable<List<Video>> shelfFor(int index, Object item) {
        if (!DDTubeData.isSigned()) {
            if (index == 0) {
                // Signed out, History still has real data: what was played on this device.
                return DDTubeData.localHistory(getContext(), LOCAL_HISTORY_MAX);
            }
            showSignIn(getString(R.string.ddtube_library_signed_out));
            return null;
        }
        switch (index) {
            case 0:
                return DDTubeData.history();
            case 1:
                return DDTubeData.likedVideos();
            case 2:
                return DDTubeData.watchLater();
            default:
                return DDTubeData.playlists();
        }
    }

    @Override
    protected CharSequence shelfTitleFor(int index, Object item) {
        if (index == 0 && !DDTubeData.isSigned()) {
            return getString(R.string.ddtube_library_history_device);
        }
        return getString(((DDTubeSelectorPresenters.Category) item).titleRes);
    }

    @Override
    protected CharSequence emptyMessageFor(int index, Object item) {
        if (!DDTubeData.isSigned()) {
            return getString(R.string.ddtube_library_signed_out);
        }
        return getString(R.string.ddtube_library_empty, getString(((DDTubeSelectorPresenters.Category) item).titleRes));
    }
}
