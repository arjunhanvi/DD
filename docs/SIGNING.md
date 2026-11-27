# DDTube release signing

## Why this matters more than it looks

Android identifies an app by **package name + signing key**. Once DDTube is installed
on the TV, every future update must be signed with the *same* key or Android refuses the
update with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`. The only remedy at that point is to
uninstall DDTube, which **destroys its settings, history and signed-in account**.

**If you lose this keystore, you can never update an installed DDTube again.** Back it up
before you do anything else.

---

## What was generated

| Property | Value |
|---|---|
| Keystore | `C:\DD-keys\ddtube-release.jks` |
| Format | PKCS12 |
| Alias | `ddtube` |
| Algorithm | RSA 4096 |
| Validity | 10 950 days (~30 years, from 27 Nov 2026) |
| SHA-256 fingerprint | `E1:93:71:58:A5:20:AD:CB:E7:15:21:40:B3:5C:E4:A4:A5:05:AB:DA:F9:53:85:AE:04:D4:8A:3D:05:EF:6C:4E` |

The password is a 32-character random string. **It is not written in this file, in the
repository, or in any chat transcript.** It exists only in:

```
C:\DD\keystore.properties
```

That file is gitignored (`.gitignore` entries: `keystore.properties`, `*.jks`, `*.p12`,
`/keys/`), and the keystore itself lives **outside** the repository entirely, so neither
can be committed by accident.

Verify at any time with:

```powershell
git check-ignore -v keystore.properties
```

---

## Back it up now

You must back up **both** files — the keystore is useless without its password.

1. `C:\DD-keys\ddtube-release.jks`
2. `C:\DD\keystore.properties`

### Recommended

- **Password manager** (Bitwarden, 1Password, KeePass): store `keystore.properties`
  contents as a secure note and attach the `.jks` file. This is the best option: encrypted,
  synced, and survives disk failure.
- **Encrypted archive on separate media**: a USB stick or external drive kept somewhere
  other than this machine.

Create an encrypted archive with 7-Zip:

```powershell
& "C:\Program Files\7-Zip\7z.exe" a -tzip -p -mem=AES256 "$env:USERPROFILE\Desktop\ddtube-signing-backup.zip" "C:\DD-keys\ddtube-release.jks" "C:\DD\keystore.properties"
```

`-p` prompts for an archive password interactively, so it never lands in your shell
history. Use a password you already have saved in your password manager.

### Do not

- Do not commit either file to Git, including a private repository.
- Do not upload them to a GitHub Release.
- Do not paste the password into a chat, an issue or a commit message.
- Do not keep the only copy on this machine.

---

## How the build uses it

`smarttubetv/build.gradle` reads `keystore.properties` from the repository root:

```groovy
def keystorePropertiesFile = rootProject.file("keystore.properties")
...
signingConfigs { release { storeFile = file(keystoreProperties['storeFile']) ... } }
```

If the file is absent the release build is produced **unsigned** and must not be
published. Note that upstream also applies this signing config to debug builds when the
file is present, which is why debug APKs carry a `-debug` suffix in their filename — so a
debug build can never be mistaken for a release asset.

---

## Verifying a built APK

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\build-tools\34.0.0\apksigner.bat" verify --print-certs --verbose "C:\DD\smarttubetv\build\outputs\apk\ststable\release\DDTube-universal.apk"
```

The reported SHA-256 certificate digest must match the fingerprint in the table above.

---

## Rotating or recovering

There is no recovery path for a lost keystore. If it is lost, the only option is a new
key, which means a new install: users must uninstall the old DDTube and lose its data.

If you ever need to check what key an installed APK used:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\build-tools\34.0.0\apksigner.bat" verify --print-certs DDTube-universal.apk
```
