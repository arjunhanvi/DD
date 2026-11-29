package com.liskovsoft.smartyoutubetv2.common.ddtube.update;

import com.liskovsoft.smartyoutubetv2.common.ddtube.update.UpdateVerifier.Result;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;

public class UpdateVerifierTest {
    private static final String PKG = "com.arjunhanvi.ddtube";
    private static final String SHA = "1fa1af4293ebeb95f6e1dbe7558ff77bbfc5acb0ad2c2749b4b0b4eff8a070ca";
    private static final Set<String> CERTS = new HashSet<>(Collections.singletonList("e1937158a520adcb"));

    private static Result verify(String expectedSha, String actualSha, String apkPkg, int apkCode,
                                 String apkName, Set<String> apkCerts, String release) {
        return UpdateVerifier.verify(PKG, 9, CERTS, expectedSha, actualSha, apkPkg, apkCode, apkName, apkCerts, release);
    }

    @Test
    public void acceptsMatchingNewerBuild() {
        assertEquals(Result.OK, verify(SHA, SHA, PKG, 10, "2.4.3", CERTS, "2.4.3"));
    }

    @Test
    public void digestComparisonIgnoresCase() {
        assertEquals(Result.OK, verify(SHA.toUpperCase(), SHA, PKG, 10, "2.4.3", CERTS, "2.4.3"));
    }

    @Test
    public void rejectsChecksumMismatch() {
        String other = SHA.replace('1', '2');
        assertEquals(Result.DIGEST_MISMATCH, verify(SHA, other, PKG, 10, "2.4.3", CERTS, "2.4.3"));
        assertEquals(Result.DIGEST_MISMATCH, verify(SHA, null, PKG, 10, "2.4.3", CERTS, "2.4.3"));
    }

    @Test
    public void missingPublishedDigestFallsBackToOtherChecks() {
        assertEquals(Result.OK, verify(null, SHA, PKG, 10, "2.4.3", CERTS, "2.4.3"));
    }

    @Test
    public void rejectsFileThatIsNotAnApk() {
        assertEquals(Result.NOT_AN_APK, verify(SHA, SHA, null, -1, null, Collections.<String>emptySet(), "2.4.3"));
    }

    @Test
    public void rejectsOtherPackage() {
        assertEquals(Result.WRONG_PACKAGE, verify(SHA, SHA, "com.arjunhanvi.ddtube.beta", 10, "2.4.3", CERTS, "2.4.3"));
    }

    @Test
    public void rejectsDifferentSigningCertificate() {
        Set<String> other = new HashSet<>(Collections.singletonList("0000"));
        assertEquals(Result.SIGNATURE_MISMATCH, verify(SHA, SHA, PKG, 10, "2.4.3", other, "2.4.3"));
        assertEquals(Result.SIGNATURE_MISMATCH, verify(SHA, SHA, PKG, 10, "2.4.3", Collections.<String>emptySet(), "2.4.3"));
        Set<String> extra = new HashSet<>(Arrays.asList("e1937158a520adcb", "0000"));
        assertEquals(Result.SIGNATURE_MISMATCH, verify(SHA, SHA, PKG, 10, "2.4.3", extra, "2.4.3"));
    }

    @Test
    public void rejectsApkWhoseVersionIsNotTheRelease() {
        assertEquals(Result.VERSION_MISMATCH, verify(SHA, SHA, PKG, 10, "2.4.2", CERTS, "2.4.3"));
    }

    @Test
    public void rejectsBuildThatIsNotNewer() {
        // Same versionCode as installed: a release that forgot to bump versionCode.
        assertEquals(Result.NOT_NEWER, verify(SHA, SHA, PKG, 9, "2.4.3", CERTS, "2.4.3"));
        assertEquals(Result.NOT_NEWER, verify(SHA, SHA, PKG, 8, "2.4.3", CERTS, "2.4.3"));
    }
}
