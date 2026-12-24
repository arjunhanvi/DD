package com.liskovsoft.smartyoutubetv2.common.app.models.errors;

import android.content.Context;

import androidx.annotation.Nullable;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.YTSignInPresenter;

public class CategoryEmptyError implements ErrorFragmentData {
    private final Context mContext;
    private final Throwable mError;

    public CategoryEmptyError(Context context, @Nullable Throwable error) {
        mContext = context;
        mError = error;
    }

    @Override
    public void onAction() {
        if (isAuthError()) {
            YTSignInPresenter.instance(mContext).start();
        } else {
            BrowsePresenter.instance(mContext).refresh();
        }
    }

    /** DDTube: the viewer reads what happened; the exception itself is in the log. */
    @Override
    public String getMessage() {
        return mContext.getString(isLoadError() ? R.string.ddtube_page_error : R.string.msg_cant_load_content);
    }

    @Override
    public String getActionText() {
        return isAuthError() ? mContext.getString(R.string.action_signin)
                : isLoadError() ? mContext.getString(R.string.ddtube_page_retry) : null;
    }

    private boolean isLoadError() {
        return mError != null && !Helpers.containsAny(mError.getMessage(), "fromNullable result is null");
    }

    private boolean isAuthError() {
        return mError != null && Helpers.startsWith(mError.getMessage(), "AuthError");
    }
}
