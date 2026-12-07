# Releasing

TrueCalc has two distribution flavors:

| Flavor | Package | App name | Signed by | Updates |
|---|---|---|---|---|
| `play` | `com.brohit.truecalc` | True Calc | Your Play upload key (not in this repo) | Play in-app updates |
| `github` | `com.brohit.truecalc.github` | True Calc GH | Private keystore from repository secrets | "Check for updates" opens GitHub Releases |

The two packages differ, so both builds install side by side and the GitHub build can never
replace or update the Play app.

Gradle task names now include the flavor: `assemblePlayDebug`, `assembleGithubRelease`,
`testPlayDebugUnitTest`, `bundlePlayRelease`, and so on. In Android Studio, pick the variant
from **Build Variants**.

## GitHub release (automated)

```sh
git tag v1.1.0
git push origin v1.1.0
```
`.github/workflows/release.yml` then:
1. runs the unit tests
2. builds `assembleGithubRelease` with `versionName = 1.1.0` and `versionCode = 1000 + run number`
3. publishes a GitHub Release with `TrueCalc-1.1.0.apk`, `SHA256SUMS.txt` and auto-generated notes

`.github/workflows/ci.yml` runs the tests and a debug build on every push to `master` and on every
PR. It never builds or uploads a signed APK.

## Signing

The GitHub signing key is **not** in the repo. (An earlier public key was committed in
`keystore/`; it was never used for a release and has been retired. It is still in git history,
so never trust it.)

- **CI:** `release.yml` reads the key from repository secrets and fails if any is missing:
  `SIGNING_KEYSTORE_BASE64` (`base64 -w0 truecalc-github.jks`), `SIGNING_STORE_PASSWORD`,
  `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`. Set them under **Settings → Secrets and variables →
  Actions**, or with `gh secret set NAME < file`.
- **Locally:** keep the keystore outside the repo and point `keystore/github-keystore.properties`
  (git-ignored) or the `SIGNING_PROPERTIES` env var at a properties file with `storeFile`,
  `storePassword`, `keyAlias` and `keyPassword`.
- Back the keystore and passwords up somewhere safe (a password manager). Losing them means
  GitHub-build users must uninstall and reinstall to get updates.
- App Links: the key's SHA-256 is listed for `com.brohit.truecalc.github` in
  `web/truecalc.klabs.in/.well-known/assetlinks.json`; update it if the key ever changes.

Never use this keystore for the Play build. The Play upload key stays outside the repo, managed
by hand, with Play App Signing.

## Firebase for the GitHub flavor

`app/src/github/google-services.json` is currently a copy of the Play config with the package
renamed, so the build works. It reuses the Play app's Firebase app ID, so analytics and FCM from
the GitHub build are attributed to the Play app or may be rejected. To fix this, register an
Android app with package `com.brohit.truecalc.github` in the Firebase console, download its
`google-services.json`, and replace that file.
