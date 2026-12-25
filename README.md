# DDTube

## [Get DDTube → arjunhanvi.github.io/DD](https://arjunhanvi.github.io/DD/)

One address for every TV. It shows what works on yours.

| Your TV | State |
|---|---|
| **Android TV, Google TV** | [Download](https://arjunhanvi.github.io/DD/#android) |
| **Samsung** | [In development](https://arjunhanvi.github.io/DD/#samsung), not ready to use |
| LG, Roku, Apple TV | Not supported |

DDTube is an ad-free YouTube app for Android TV and Google TV, controlled with the remote. It is based on
[SmartTube](https://github.com/yuliskov/SmartTube) (MIT), with its own design and its own app ID
(`com.arjunhanvi.ddtube`), so it installs beside the official YouTube app and SmartTube and replaces neither.

**DDTube is unofficial and is not affiliated with, endorsed by, or produced by Google LLC, YouTube or Samsung.**
See [NOTICE.md](NOTICE.md).

## Install on Android TV or Google TV

1. Open **Downloader by AFTVnews** on the TV.
2. Enter `arjunhanvi.github.io/DD` and choose **Download DDTube for Android TV**.
3. Allow Downloader to install unknown apps if Android asks, then install.

Updates: the app finds new versions itself (Settings), or install the new file over the old one. Sign-in, history
and settings stay. Other ways to install: [INSTALL.md](INSTALL.md).

## More

- [Which TVs work](docs/COMPATIBILITY.md)
- [Samsung: what works, what is missing and why](docs/SAMSUNG.md)
- [Speed measurements](docs/PERFORMANCE.md)
- [Known issues](docs/KNOWN-ISSUES.md)
- [Release checklist](docs/RELEASE-CHECKLIST.md)
- [How the app is built up](docs/ARCHITECTURE.md)

Crash reporting to the upstream author was removed; DDTube sends no telemetry of its own.

---

## Building

Requires **JDK 17** (Gradle 7.5 rejects newer) and Android SDK platform 34.

```powershell
$env:JAVA_HOME = "<path-to-jdk-17>"
.\gradlew.bat assembleStstableRelease
```

Outputs land in `smarttubetv/build/outputs/apk/ststable/release/` as `DDTube-<abi>.apk`.

Release signing reads `keystore.properties` from the repository root. That file and the
keystore are gitignored and must never be committed — see [docs/SIGNING.md](docs/SIGNING.md).

---

## Licence

MIT, as upstream. The original copyright and permission notice are preserved verbatim in
[LICENSE](LICENSE) and [.reuse/dep5](.reuse/dep5).
