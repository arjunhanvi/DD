package com.liskovsoft.smartyoutubetv2.tv.ui.ddtube;

import android.os.Bundle;
import android.text.format.Formatter;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.liskovsoft.smartyoutubetv2.common.ddtube.update.DDTubeUpdater;
import com.liskovsoft.smartyoutubetv2.common.ddtube.update.UpdateRelease;
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * DDTube: Settings > Check for updates. Shows the installed version and build, the
 * latest GitHub release and its notes, the status, download progress and one primary
 * action (Check / Download / Cancel / Install / Try again). The install step opens the
 * Android installer, which asks the user to confirm.
 */
public class UpdateActivity extends MotherActivity implements DDTubeUpdater.Listener {
    private DDTubeUpdater mUpdater;
    private TextView mInstalled;
    private TextView mLatest;
    private TextView mStatus;
    private View mProgressGroup;
    private ProgressBar mProgress;
    private TextView mProgressText;
    private Button mAction;
    private Button mSecondary;
    private TextView mNotesTitle;
    private View mNotesScroll;
    private TextView mNotes;
    private boolean mAwaitingPermission;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.ddtube_update);

        mInstalled = findViewById(R.id.ddtube_update_installed);
        mLatest = findViewById(R.id.ddtube_update_latest);
        mStatus = findViewById(R.id.ddtube_update_status);
        mProgressGroup = findViewById(R.id.ddtube_update_progress_group);
        mProgress = findViewById(R.id.ddtube_update_progress);
        mProgressText = findViewById(R.id.ddtube_update_progress_text);
        mAction = findViewById(R.id.ddtube_update_action);
        mSecondary = findViewById(R.id.ddtube_update_secondary);
        mNotesTitle = findViewById(R.id.ddtube_update_notes_title);
        mNotesScroll = findViewById(R.id.ddtube_update_notes_scroll);
        mNotes = findViewById(R.id.ddtube_update_notes);

        mUpdater = new DDTubeUpdater(this);
        mUpdater.setListener(this);

        mAction.setOnClickListener(v -> onAction());
        mSecondary.setOnClickListener(v -> {
            mAwaitingPermission = true;
            mUpdater.openInstallPermissionSettings();
        });

        render();
        mAction.requestFocus();
        // Opening the screen is the request to check.
        mUpdater.check();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Back from the "install unknown apps" screen: continue if it was granted.
        if (mAwaitingPermission) {
            mAwaitingPermission = false;
            if (mUpdater.canRequestInstalls() && mUpdater.getError() == DDTubeUpdater.Error.INSTALL_PERMISSION) {
                // Permission granted: continue to the Android installer, which asks to confirm.
                mUpdater.resumeInstall();
            }
        }
    }

    @Override
    protected void onDestroy() {
        mUpdater.release();
        super.onDestroy();
    }

    private void onAction() {
        switch (mUpdater.getState()) {
            case UPDATE_AVAILABLE:
                mUpdater.download();
                break;
            case DOWNLOADING:
                mUpdater.cancel();
                break;
            case READY:
            case INSTALLER_OPENED:
                mUpdater.install();
                break;
            case ERROR:
                if (mUpdater.getError() == DDTubeUpdater.Error.INSTALL_PERMISSION) {
                    if (mUpdater.canRequestInstalls()) {
                        retryInstall();
                    } else {
                        mAwaitingPermission = true;
                        mUpdater.openInstallPermissionSettings();
                    }
                } else if (isDownloadError(mUpdater.getError()) && mUpdater.getRelease() != null
                        && mUpdater.getRelease().universalApk() != null) {
                    mUpdater.download();
                } else {
                    mUpdater.check();
                }
                break;
            case CHECKING:
            case VERIFYING:
                break;
            default:
                mUpdater.check();
                break;
        }
    }

    private void retryInstall() {
        // The verified APK is still on disk; the updater re-checks permission itself.
        mUpdater.resumeInstall();
    }

    private static boolean isDownloadError(DDTubeUpdater.Error error) {
        return error == DDTubeUpdater.Error.DOWNLOAD_INTERRUPTED || error == DDTubeUpdater.Error.CANCELLED
                || error == DDTubeUpdater.Error.STORAGE;
    }

    @Override
    public void onStateChanged(DDTubeUpdater updater) {
        render();
    }

    @Override
    public void onProgress(long downloaded, long total) {
        mProgressGroup.setVisibility(View.VISIBLE);
        if (total > 0) {
            mProgress.setIndeterminate(false);
            mProgress.setProgress((int) (downloaded * 1000 / total));
            mProgressText.setText(getString(R.string.ddtube_update_progress,
                    Formatter.formatShortFileSize(this, downloaded), Formatter.formatShortFileSize(this, total)));
        } else {
            mProgress.setIndeterminate(true);
            mProgressText.setText(Formatter.formatShortFileSize(this, downloaded));
        }
    }

    private void render() {
        UpdateRelease release = mUpdater.getRelease();
        mInstalled.setText(getString(R.string.ddtube_update_version,
                mUpdater.getInstalledVersionName(), mUpdater.getInstalledVersionCode()));
        mLatest.setText(release != null ? release.versionName : getString(R.string.ddtube_update_unknown));

        if (release != null && release.notes != null && !release.notes.trim().isEmpty()) {
            mNotesTitle.setText(getString(R.string.ddtube_update_notes_title, release.versionName));
            mNotes.setText(UpdateRelease.plainNotes(release.notes));
            mNotesTitle.setVisibility(View.VISIBLE);
            mNotesScroll.setVisibility(View.VISIBLE);
        } else {
            mNotesTitle.setVisibility(View.GONE);
            mNotesScroll.setVisibility(View.GONE);
        }

        DDTubeUpdater.State state = mUpdater.getState();
        boolean accent = false;
        boolean showProgress = state == DDTubeUpdater.State.DOWNLOADING || state == DDTubeUpdater.State.VERIFYING;
        mSecondary.setVisibility(View.GONE);

        switch (state) {
            case CHECKING:
                mStatus.setText(R.string.ddtube_update_status_checking);
                mAction.setText(R.string.ddtube_update_action_check);
                break;
            case UP_TO_DATE:
                mStatus.setText(R.string.ddtube_update_status_up_to_date);
                mAction.setText(R.string.ddtube_update_action_check);
                break;
            case UPDATE_AVAILABLE:
                mStatus.setText(getString(R.string.ddtube_update_status_available, release.versionName));
                mAction.setText(R.string.ddtube_update_action_download);
                accent = true;
                break;
            case DOWNLOADING:
                mStatus.setText(getString(R.string.ddtube_update_status_downloading, release.versionName));
                mAction.setText(R.string.ddtube_update_action_cancel);
                break;
            case VERIFYING:
                mStatus.setText(R.string.ddtube_update_status_verifying);
                mAction.setText(R.string.ddtube_update_action_cancel);
                mProgress.setIndeterminate(true);
                break;
            case READY:
                mStatus.setText(R.string.ddtube_update_status_ready);
                mAction.setText(R.string.ddtube_update_action_install);
                accent = true;
                break;
            case INSTALLER_OPENED:
                mStatus.setText(R.string.ddtube_update_status_installer);
                mAction.setText(R.string.ddtube_update_action_install);
                break;
            case ERROR:
                mStatus.setText(errorText(mUpdater.getError()));
                if (mUpdater.getError() == DDTubeUpdater.Error.INSTALL_PERMISSION) {
                    mAction.setText(mUpdater.canRequestInstalls()
                            ? R.string.ddtube_update_action_install : R.string.ddtube_update_action_allow);
                } else {
                    mAction.setText(R.string.ddtube_update_action_retry);
                }
                break;
            case IDLE:
            default:
                mStatus.setText(R.string.ddtube_update_status_idle);
                mAction.setText(R.string.ddtube_update_action_check);
                break;
        }

        mStatus.setTextColor(ContextCompat.getColor(this, accent ? R.color.ddtube_accent : R.color.ddtube_on_surface));
        mProgressGroup.setVisibility(showProgress ? View.VISIBLE : View.GONE);
        if (state == DDTubeUpdater.State.DOWNLOADING && mProgress.getProgress() == 0) {
            mProgressText.setText("");
        }

        if (!mAction.hasFocus() && !mNotesScroll.hasFocus() && !mSecondary.hasFocus()) {
            mAction.requestFocus();
        }
    }

    private int errorText(DDTubeUpdater.Error error) {
        if (error == null) {
            return R.string.ddtube_update_error_github;
        }
        switch (error) {
            case NO_INTERNET:
                return R.string.ddtube_update_error_no_internet;
            case NO_RELEASE:
                return R.string.ddtube_update_error_no_release;
            case NO_APK:
                return R.string.ddtube_update_error_no_apk;
            case DOWNLOAD_INTERRUPTED:
                return R.string.ddtube_update_error_interrupted;
            case INVALID_APK:
                return R.string.ddtube_update_error_invalid;
            case DIGEST_MISMATCH:
                return R.string.ddtube_update_error_digest;
            case SIGNATURE_MISMATCH:
                return R.string.ddtube_update_error_signature;
            case WRONG_PACKAGE:
                return R.string.ddtube_update_error_package;
            case VERSION_MISMATCH:
                return R.string.ddtube_update_error_version;
            case NOT_NEWER:
                return R.string.ddtube_update_error_not_newer;
            case STORAGE:
                return R.string.ddtube_update_error_storage;
            case CANCELLED:
                return R.string.ddtube_update_error_cancelled;
            case INSTALL_PERMISSION:
                return R.string.ddtube_update_error_permission;
            case INSTALL_FAILED:
                return R.string.ddtube_update_error_install;
            case GITHUB_UNAVAILABLE:
            default:
                return R.string.ddtube_update_error_github;
        }
    }
}
