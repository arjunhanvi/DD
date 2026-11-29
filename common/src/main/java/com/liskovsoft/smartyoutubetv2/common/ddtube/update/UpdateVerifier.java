package com.liskovsoft.smartyoutubetv2.common.ddtube.update;

import java.util.Set;

/**
 * DDTube updater: decides whether a downloaded APK may be handed to the Android
 * installer. Plain Java (inputs are already extracted) so every rule is unit-tested.
 *
 * <p>Rules, in order:
 * <ol>
 *     <li>the file's SHA-256 matches the digest GitHub published for the asset;</li>
 *     <li>the file parses as an APK;</li>
 *     <li>its package name is the installed app's;</li>
 *     <li>its signing certificates are exactly the installed app's;</li>
 *     <li>its versionName is the release's version;</li>
 *     <li>its versionCode is higher than the installed one.</li>
 * </ol>
 */
public final class UpdateVerifier {
    public enum Result {
        OK,
        DIGEST_MISMATCH,
        NOT_AN_APK,
        WRONG_PACKAGE,
        SIGNATURE_MISMATCH,
        VERSION_MISMATCH,
        NOT_NEWER
    }

    private UpdateVerifier() {
    }

    /**
     * @param expectedSha256 digest published for the asset, or null if GitHub gave none
     * @param actualSha256 digest of the downloaded file
     * @param apkPackage package parsed from the file, or null if it is not an APK
     */
    public static Result verify(String installedPackage, int installedVersionCode, Set<String> installedCerts,
                                String expectedSha256, String actualSha256,
                                String apkPackage, int apkVersionCode, String apkVersionName, Set<String> apkCerts,
                                String releaseVersionName) {
        if (expectedSha256 != null && (actualSha256 == null || !expectedSha256.equalsIgnoreCase(actualSha256))) {
            return Result.DIGEST_MISMATCH;
        }
        if (apkPackage == null) {
            return Result.NOT_AN_APK;
        }
        if (installedPackage == null || !installedPackage.equals(apkPackage)) {
            return Result.WRONG_PACKAGE;
        }
        if (installedCerts == null || installedCerts.isEmpty() || apkCerts == null || apkCerts.isEmpty()
                || !installedCerts.equals(apkCerts)) {
            return Result.SIGNATURE_MISMATCH;
        }
        if (releaseVersionName != null && UpdateVersions.isValid(releaseVersionName)) {
            if (!UpdateVersions.isValid(apkVersionName) || UpdateVersions.compare(apkVersionName, releaseVersionName) != 0) {
                return Result.VERSION_MISMATCH;
            }
        }
        if (apkVersionCode <= installedVersionCode) {
            return Result.NOT_NEWER;
        }
        return Result.OK;
    }
}
