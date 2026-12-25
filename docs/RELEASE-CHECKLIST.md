# Release checklist

Android and the Samsung web app are released separately. A Samsung change never needs a new APK.

## Android

- [ ] The publisher has approved this version number in writing
- [ ] `versionCode` is higher than the published one
- [ ] All unit tests pass; lint has no new errors
- [ ] Four APKs built; each has package `com.arjunhanvi.ddtube` and the certificate in [SIGNING.md](SIGNING.md)
- [ ] Installed over the published version on an emulator; sign-in, history and settings kept
- [ ] Home, Search, Shorts, Subscriptions, Library, playback, seeking and captions tried
- [ ] Speed measured against the last version ([PERFORMANCE.md](PERFORMANCE.md))
- [ ] No keystore, password or token in the diff
- [ ] A new tag; an existing release is never overwritten
- [ ] The universal file is named exactly `DDTube-universal.apk` (the in-app update and the download page use it)
- [ ] The public download has the same SHA-256 as the local file

## Download page (`docs/index.html`)

- [ ] Version, date and SHA-256 written in the page are those of the release (the page also asks GitHub for the newest)
- [ ] Every link opened

## Samsung web app (`docs/tv`)

- [ ] `node --test "tools/tv-tests/*.test.js"` passes
- [ ] No client secret in `config.js`; the key is restricted to this site
- [ ] Tried on a real Samsung TV; model and year written in [SAMSUNG.md](SAMSUNG.md)
- [ ] Only then: the download page says "available"
