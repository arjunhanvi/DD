package com.liskovsoft.smartyoutubetv2.common.app.presenters.settings;

import android.content.Context;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.base.BasePresenter;
import com.liskovsoft.smartyoutubetv2.common.ddtube.home.HomeSignals;

/** DDTube: Settings > Home. Refresh, switch off or reset the shelves made on this TV. */
public class HomeSettingsPresenter extends BasePresenter<Void> {
    private HomeSettingsPresenter(Context context) {
        super(context);
    }

    public static HomeSettingsPresenter instance(Context context) {
        return new HomeSettingsPresenter(context);
    }

    public void show() {
        AppDialogPresenter dialog = AppDialogPresenter.instance(getContext());
        HomeSignals signals = HomeSignals.of(getContext());

        dialog.appendSingleButton(UiOptionItem.from(getContext().getString(R.string.ddtube_home_refresh), option -> {
            dialog.closeDialog();
            BrowsePresenter.instance(getContext()).reloadHome();
        }));
        dialog.appendSingleSwitch(UiOptionItem.from(getContext().getString(R.string.ddtube_home_personal), option -> {
            signals.setPersonalShelvesEnabled(option.isSelected());
            BrowsePresenter.instance(getContext()).reloadHomeWhenShown();
        }, signals.isPersonalShelvesEnabled()));
        dialog.appendSingleButton(UiOptionItem.from(getContext().getString(R.string.ddtube_home_reset), option -> {
            signals.reset();
            dialog.closeDialog();
            MessageHelpers.showLongMessage(getContext(), R.string.ddtube_home_reset_done);
            BrowsePresenter.instance(getContext()).reloadHomeWhenShown();
        }));
        dialog.appendLongTextCategory(getContext().getString(R.string.ddtube_home_about_title),
                UiOptionItem.from(getContext().getString(R.string.ddtube_home_about)));

        dialog.showDialog(getContext().getString(R.string.ddtube_settings_home));
    }
}
