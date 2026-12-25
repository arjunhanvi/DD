# Installing DDTube on Android TV or Google TV

The easiest way is the download page: <https://arjunhanvi.github.io/DD/>. Samsung TVs cannot install this app; see
[docs/SAMSUNG.md](docs/SAMSUNG.md).

## Option 1 — Downloader by AFTVnews (recommended, no PC needed)

1. Open **Downloader by AFTVnews** on the TV.
2. Go to the **Home** tab and select the URL field.
3. Enter exactly:

   ```
   https://github.com/arjunhanvi/DD/releases/latest/download/DDTube-universal.apk
   ```

   This URL always resolves to the newest release, so it stays correct for future updates.

4. Press **Go**. The APK downloads, then Downloader offers to install it.
5. If Android asks, allow Downloader to **install unknown apps**
   (Settings → Apps → Special app access → Install unknown apps → Downloader → allow),
   then press **Install** again.
6. After installing, choose **Delete** to remove the downloaded file, then **Delete**
   again to confirm.

DDTube then appears in the Android TV / Google TV launcher as **DDTube**.

> If Downloader reports a 404, the release has not been published yet, or the asset
> filename differs. The asset must be named exactly `DDTube-universal.apk`.

---

## Option 2 — Wireless ADB from a PC

Enable developer options on the TV first:

1. Settings → System → About → click **Build** seven times.
2. Settings → System → Developer options → enable **USB debugging** and
   **Network debugging** (sometimes "Wireless debugging").
3. Note the TV's IP: Settings → Network & Internet → your network.

Then, from the PC:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" connect 192.168.1.50:5555
```

Accept the authorisation prompt on the TV, then:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r DDTube-universal.apk
```

`-r` reinstalls while keeping app data. Use it for updates.

---

## Option 3 — USB

Copy `DDTube-universal.apk` to a USB stick, plug it into the TV, and open it with a file
manager that can install APKs (for example **X-plore** or **File Commander**). The TV's
built-in file browser often cannot install APKs.

---

## Which APK?

| Asset | Use |
|---|---|
| `DDTube-universal.apk` | **Use this.** Contains both ARM architectures; works on any TCL Google TV. |
| `DDTube-arm64-v8a.apk` | Smaller, 64-bit ARM only. Only if you know your TV is arm64. |

If unsure, use the universal build.

---

## Coexistence

DDTube uses the application ID `com.arjunhanvi.ddtube`, which is distinct from:

- official YouTube — `com.google.android.youtube.tv`
- SmartTube — `org.smarttube.stable` / `app.smarttube`

So DDTube installs **alongside** both and replaces neither. All three can be used
independently.

If you already use SmartTube, DDTube can restore your existing settings and history:
**Settings → Backup and restore**.

---

## Updating

Re-run the same Downloader URL, or `adb install -r`. Updates install over the existing
app and keep your data, because every release is signed with the same key.

---

## Uninstalling

Settings → Apps → DDTube → Uninstall, or:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" uninstall com.arjunhanvi.ddtube
```

---

## Troubleshooting

**"App not installed"** — usually a signature clash with an earlier DDTube signed by a
different key. Uninstall the old one first (this loses its data).

**"There was a problem parsing the package"** — the download was truncated. Delete it in
Downloader and retry.

**DDTube is not on the home screen** — some Google TV launchers hide sideloaded apps.
Look under *Apps → See all*, or use a launcher-replacement app.

**Playback fails on every video** — usually a YouTube extraction change rather than an
install problem. Check for a newer release.
