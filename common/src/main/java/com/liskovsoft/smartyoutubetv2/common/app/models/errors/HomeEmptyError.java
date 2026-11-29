package com.liskovsoft.smartyoutubetv2.common.app.models.errors;

import android.content.Context;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter;

/**
 * DDTube: signed-out Home with nothing in it.
 *
 * <p>YouTube returns an empty Home to a signed-out viewer with no watch history (seen
 * on the emulator). That is a real state of the data, not an error and not a reason to
 * demand sign-in, so it says what is happening and offers the one thing that always
 * works signed out: Search. Signing in stays available from the account row in the
 * navigation rail.
 */
public class HomeEmptyError implements ErrorFragmentData {
    private final Context mContext;

    public HomeEmptyError(Context context) {
        mContext = context;
    }

    @Override
    public void onAction() {
        SearchPresenter.instance(mContext).startSearch(null);
    }

    @Override
    public String getMessage() {
        return mContext.getString(R.string.ddtube_home_empty_signed_out);
    }

    @Override
    public String getActionText() {
        return mContext.getString(R.string.ddtube_home_empty_action);
    }
}
