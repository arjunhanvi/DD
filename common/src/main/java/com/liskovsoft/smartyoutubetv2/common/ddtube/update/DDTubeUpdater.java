package com.liskovsoft.smartyoutubetv2.common.ddtube.update;

import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.UnknownHostException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * DDTube in-app updater.
 *
 * <p>Checks the official GitHub Releases of arjunhanvi/DD for the latest release,
 * compares its version with the installed one, downloads the universal APK, verifies
 * it (published SHA-256, package name, signing certificate, version) and hands it to
 * the Android package installer, which asks the user to confirm. Nothing is installed
 * silently and no version is hardcoded.
 */
public class DDTubeUpdater {
    public static final String LATEST_RELEASE_API = "https://api.github.com/repos/arjunhanvi/DD/releases/latest";
    public static final String RELEASES_PAGE = "https://github.com/arjunhanvi/DD/releases";
    private static final String APK_MIME = "application/vnd.android.package-archive";
    private static final String UPDATE_DIR = "ddtube_update";
    private static final int TIMEOUT_MS = 20_000;

    public enum State {
        IDLE, CHECKING, UP_TO_DATE, UPDATE_AVAILABLE, DOWNLOADING, VERIFYING, READY, INSTALLER_OPENED, ERROR
    }

    public enum Error {
        NO_INTERNET, GITHUB_UNAVAILABLE, NO_RELEASE, NO_APK, DOWNLOAD_INTERRUPTED, INVALID_APK,
        DIGEST_MISMATCH, SIGNATURE_MISMATCH, WRONG_PACKAGE, VERSION_MISMATCH, NOT_NEWER,
        STORAGE, CANCELLED, INSTALL_PERMISSION, INSTALL_FAILED
    }

    public interface Listener {
        void onStateChanged(DDTubeUpdater updater);

        void onProgress(long downloaded, long total);
    }

    private final Context mContext;
    private final Handler mMain = new Handler(Looper.getMainLooper());
    private final ExecutorService mExecutor = Executors.newSingleThreadExecutor();
    private Listener mListener;
    private volatile boolean mCancelled;
    private State mState = State.IDLE;
    private Error mError;
    private String mErrorDetail;
    private UpdateRelease mRelease;
    private File mApk;

    public DDTubeUpdater(Context context) {
        mContext = context.getApplicationContext();
    }

    public void setListener(@Nullable Listener listener) {
        mListener = listener;
    }

    public State getState() {
        return mState;
    }

    public Error getError() {
        return mError;
    }

    public String getErrorDetail() {
        return mErrorDetail;
    }

    @Nullable
    public UpdateRelease getRelease() {
        return mRelease;
    }

    public String getInstalledVersionName() {
        PackageInfo info = installedInfo(0);
        return info != null ? info.versionName : "?";
    }

    public int getInstalledVersionCode() {
        PackageInfo info = installedInfo(0);
        return info != null ? info.versionCode : -1;
    }

    public void release() {
        mCancelled = true;
        mListener = null;
        mExecutor.shutdownNow();
    }

    // ---- Check ------------------------------------------------------------------------

    public void check() {
        if (mState == State.CHECKING || mState == State.DOWNLOADING || mState == State.VERIFYING) {
            return;
        }
        mCancelled = false;
        mRelease = null;
        setState(State.CHECKING, null, null);
        mExecutor.execute(() -> {
            if (!isOnline()) {
                post(State.ERROR, Error.NO_INTERNET, null);
                return;
            }
            try {
                HttpURLConnection connection = open(LATEST_RELEASE_API);
                connection.setRequestProperty("Accept", "application/vnd.github+json");
                int code = connection.getResponseCode();
                if (code == 404) {
                    post(State.ERROR, Error.NO_RELEASE, null);
                    return;
                }
                if (code != 200) {
                    post(State.ERROR, Error.GITHUB_UNAVAILABLE, "HTTP " + code);
                    return;
                }
                UpdateRelease release = parse(readAll(connection.getInputStream()));
                connection.disconnect();
                if (release.draft || release.prerelease || !UpdateVersions.isValid(release.versionName)) {
                    post(State.ERROR, Error.NO_RELEASE, null);
                    return;
                }
                mRelease = release;
                String installed = getInstalledVersionName();
                boolean newer = !UpdateVersions.isValid(installed) || UpdateVersions.isNewer(release.versionName, installed);
                if (!newer) {
                    post(State.UP_TO_DATE, null, null);
                } else if (release.universalApk() == null) {
                    post(State.ERROR, Error.NO_APK, null);
                } else {
                    post(State.UPDATE_AVAILABLE, null, null);
                }
            } catch (UnknownHostException e) {
                post(State.ERROR, Error.NO_INTERNET, null);
            } catch (IOException e) {
                post(State.ERROR, Error.GITHUB_UNAVAILABLE, e.getMessage());
            } catch (Exception e) {
                post(State.ERROR, Error.GITHUB_UNAVAILABLE, String.valueOf(e.getMessage()));
            }
        });
    }

    static UpdateRelease parse(String json) throws Exception {
        JSONObject root = new JSONObject(json);
        List<UpdateRelease.Asset> assets = new ArrayList<>();
        JSONArray array = root.optJSONArray("assets");
        if (array != null) {
            for (int i = 0; i < array.length(); i++) {
                JSONObject a = array.getJSONObject(i);
                assets.add(new UpdateRelease.Asset(a.optString("name", null), a.optLong("size", -1),
                        a.optString("browser_download_url", null), a.isNull("digest") ? null : a.optString("digest", null)));
            }
        }
        return new UpdateRelease(root.optString("tag_name", null), root.optString("name", null),
                root.isNull("body") ? "" : root.optString("body", ""), root.optString("html_url", RELEASES_PAGE),
                root.optBoolean("draft", false), root.optBoolean("prerelease", false), assets);
    }

    // ---- Download and verify ----------------------------------------------------------

    public void download() {
        final UpdateRelease release = mRelease;
        final UpdateRelease.Asset asset = release != null ? release.universalApk() : null;
        if (asset == null || mState == State.DOWNLOADING || mState == State.VERIFYING) {
            return;
        }
        mCancelled = false;
        setState(State.DOWNLOADING, null, null);
        mExecutor.execute(() -> {
            File dir = new File(mContext.getCacheDir(), UPDATE_DIR);
            deleteDir(dir);
            if (!dir.mkdirs() && !dir.isDirectory()) {
                post(State.ERROR, Error.STORAGE, null);
                return;
            }
            if (asset.size > 0 && dir.getUsableSpace() < asset.size + 20L * 1024 * 1024) {
                post(State.ERROR, Error.STORAGE, null);
                return;
            }
            File part = new File(dir, "update.apk.part");
            File apk = new File(dir, "DDTube-update.apk");
            String sha256;
            try {
                if (!isOnline()) {
                    post(State.ERROR, Error.NO_INTERNET, null);
                    return;
                }
                HttpURLConnection connection = open(asset.downloadUrl);
                int code = connection.getResponseCode();
                if (code != 200) {
                    post(State.ERROR, Error.GITHUB_UNAVAILABLE, "HTTP " + code);
                    return;
                }
                long total = connection.getContentLength() > 0 ? connection.getContentLength() : asset.size;
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                long done = 0;
                long lastReport = 0;
                try (InputStream in = connection.getInputStream(); OutputStream out = new FileOutputStream(part)) {
                    byte[] buffer = new byte[64 * 1024];
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        if (mCancelled) {
                            break;
                        }
                        out.write(buffer, 0, read);
                        digest.update(buffer, 0, read);
                        done += read;
                        if (done - lastReport > 256 * 1024 || done == total) {
                            lastReport = done;
                            postProgress(done, total);
                        }
                    }
                }
                connection.disconnect();
                if (mCancelled) {
                    part.delete();
                    post(State.ERROR, Error.CANCELLED, null);
                    return;
                }
                if (total > 0 && done != total) {
                    part.delete();
                    post(State.ERROR, Error.DOWNLOAD_INTERRUPTED, done + " / " + total);
                    return;
                }
                if (!part.renameTo(apk)) {
                    post(State.ERROR, Error.STORAGE, null);
                    return;
                }
                sha256 = hex(digest.digest());
            } catch (UnknownHostException e) {
                part.delete();
                post(State.ERROR, Error.NO_INTERNET, null);
                return;
            } catch (SocketTimeoutException e) {
                part.delete();
                post(State.ERROR, Error.DOWNLOAD_INTERRUPTED, e.getMessage());
                return;
            } catch (IOException e) {
                part.delete();
                boolean noSpace = e.getMessage() != null && e.getMessage().contains("ENOSPC");
                post(State.ERROR, noSpace ? Error.STORAGE : Error.DOWNLOAD_INTERRUPTED, e.getMessage());
                return;
            } catch (Exception e) {
                part.delete();
                post(State.ERROR, Error.DOWNLOAD_INTERRUPTED, String.valueOf(e.getMessage()));
                return;
            }

            postState(State.VERIFYING);
            UpdateVerifier.Result result = verifyApk(apk, asset.sha256, sha256, release.versionName);
            if (result == UpdateVerifier.Result.OK) {
                mApk = apk;
                post(State.READY, null, null);
            } else {
                apk.delete();
                post(State.ERROR, toError(result), null);
            }
        });
    }

    public void cancel() {
        mCancelled = true;
    }

    private UpdateVerifier.Result verifyApk(File apk, String expectedSha256, String actualSha256, String releaseVersion) {
        PackageInfo installed = installedInfo(certFlags());
        PackageInfo archive = mContext.getPackageManager().getPackageArchiveInfo(apk.getAbsolutePath(), certFlags());
        return UpdateVerifier.verify(
                mContext.getPackageName(),
                installed != null ? installed.versionCode : Integer.MAX_VALUE,
                certs(installed),
                expectedSha256, actualSha256,
                archive != null ? archive.packageName : null,
                archive != null ? archive.versionCode : -1,
                archive != null ? archive.versionName : null,
                certs(archive),
                releaseVersion);
    }

    private static Error toError(UpdateVerifier.Result result) {
        switch (result) {
            case DIGEST_MISMATCH:
                return Error.DIGEST_MISMATCH;
            case NOT_AN_APK:
                return Error.INVALID_APK;
            case WRONG_PACKAGE:
                return Error.WRONG_PACKAGE;
            case SIGNATURE_MISMATCH:
                return Error.SIGNATURE_MISMATCH;
            case VERSION_MISMATCH:
                return Error.VERSION_MISMATCH;
            case NOT_NEWER:
            default:
                return Error.NOT_NEWER;
        }
    }

    // ---- Install ----------------------------------------------------------------------

    /** True when Android lets DDTube open the installer; otherwise call {@link #openInstallPermissionSettings}. */
    public boolean canRequestInstalls() {
        return Build.VERSION.SDK_INT < 26 || mContext.getPackageManager().canRequestPackageInstalls();
    }

    public void openInstallPermissionSettings() {
        if (Build.VERSION.SDK_INT < 26) {
            return;
        }
        Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:" + mContext.getPackageName()));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            mContext.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            setState(State.ERROR, Error.INSTALL_PERMISSION, null);
        }
    }

    /**
     * Opens the Android installer for the verified APK. The installer asks the user to
     * confirm; this never installs anything by itself.
     */
    public void install() {
        if (mState != State.READY && mState != State.INSTALLER_OPENED) {
            return;
        }
        if (mApk == null || !mApk.isFile()) {
            setState(State.ERROR, Error.INSTALL_FAILED, null);
            return;
        }
        if (!canRequestInstalls()) {
            setState(State.ERROR, Error.INSTALL_PERMISSION, null);
            return;
        }
        try {
            Uri uri = FileProvider.getUriForFile(mContext, mContext.getPackageName() + ".update_provider", mApk);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, APK_MIME);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            mContext.startActivity(intent);
            setState(State.INSTALLER_OPENED, null, null);
        } catch (ActivityNotFoundException | IllegalArgumentException e) {
            setState(State.ERROR, Error.INSTALL_FAILED, e.getMessage());
        }
    }

    /** After the install permission was granted: opens the installer for the APK already verified. */
    public void resumeInstall() {
        if (mApk != null && mApk.isFile() && mState == State.ERROR && mError == Error.INSTALL_PERMISSION) {
            mState = State.READY;
            install();
        }
    }

    // ---- Helpers ----------------------------------------------------------------------

    @SuppressLint("PackageManagerGetSignatures")
    private static int certFlags() {
        return Build.VERSION.SDK_INT >= 28 ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES;
    }

    @Nullable
    private PackageInfo installedInfo(int flags) {
        try {
            return mContext.getPackageManager().getPackageInfo(mContext.getPackageName(), flags);
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    /** SHA-256 of each signing certificate, lower-case hex. */
    static Set<String> certs(@Nullable PackageInfo info) {
        Set<String> result = new HashSet<>();
        if (info == null) {
            return result;
        }
        Signature[] signatures = null;
        if (Build.VERSION.SDK_INT >= 28 && info.signingInfo != null) {
            signatures = info.signingInfo.hasMultipleSigners()
                    ? info.signingInfo.getApkContentsSigners() : info.signingInfo.getSigningCertificateHistory();
        }
        if (signatures == null) {
            signatures = info.signatures;
        }
        if (signatures == null) {
            return result;
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            for (Signature signature : signatures) {
                result.add(hex(md.digest(signature.toByteArray())));
            }
        } catch (Exception e) {
            result.clear();
        }
        return result;
    }

    private boolean isOnline() {
        ConnectivityManager cm = (ConnectivityManager) mContext.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) {
            return true;
        }
        NetworkInfo info = cm.getActiveNetworkInfo();
        return info != null && info.isConnected();
    }

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(TIMEOUT_MS);
        connection.setReadTimeout(TIMEOUT_MS);
        connection.setInstanceFollowRedirects(true);
        connection.setRequestProperty("User-Agent", "DDTube-Updater");
        return connection;
    }

    private static String readAll(InputStream in) throws IOException {
        try (InputStream input = in; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[16 * 1024];
            int read;
            while ((read = input.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return out.toString("UTF-8");
        }
    }

    static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format(Locale.ROOT, "%02x", b));
        }
        return sb.toString();
    }

    private static void deleteDir(File dir) {
        File[] files = dir.listFiles();
        if (files != null) {
            for (File f : files) {
                f.delete();
            }
        }
    }

    private void setState(State state, Error error, String detail) {
        mState = state;
        mError = error;
        mErrorDetail = detail;
        Listener listener = mListener;
        if (listener != null) {
            listener.onStateChanged(this);
        }
    }

    private void post(State state, Error error, String detail) {
        mMain.post(() -> setState(state, error, detail));
    }

    private void postState(State state) {
        post(state, null, null);
    }

    private void postProgress(long done, long total) {
        mMain.post(() -> {
            Listener listener = mListener;
            if (listener != null) {
                listener.onProgress(done, total);
            }
        });
    }
}
