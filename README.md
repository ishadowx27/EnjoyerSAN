<div align="center">

# EnjoyerSAN

**An unofficial Sankaku client for Android.**

[![Latest release](https://img.shields.io/github/v/release/ishadowx27/EnjoyerSAN?label=latest&color=ff7a45)](https://github.com/ishadowx27/EnjoyerSAN/releases/latest)
![Platform](https://img.shields.io/badge/platform-Android%2012%2B-3ddc84)
[![License](https://img.shields.io/github/license/ishadowx27/EnjoyerSAN?color=ff9ec4)](LICENSE)

[**Download the latest APK**](https://github.com/ishadowx27/EnjoyerSAN/releases/latest) · [What's new](CHANGELOG.md)

</div>

> **Unofficial, and at your own risk.** EnjoyerSAN isn't made by Sankaku or affiliated with it. Sankaku's
> [terms of service](https://legal.sankakucomplex.com/terms-of-service) prohibit unauthorized third-party software
> and excessive load on its servers. The app limits its own request rate, but the risk is yours.
>
> **18+ only.** Sankaku is an adult site. EnjoyerSAN asks you to confirm your age on first launch.

## Install

Android 12 or newer. Download `EnjoyerSAN-<version>.apk` from [Releases](https://github.com/ishadowx27/EnjoyerSAN/releases/latest)
on your phone and open it. Android asks you once to allow installing apps from your browser or file manager, and may
show an "Install anyway" prompt because the app isn't from Google Play. Updates install the same way and keep your data.

## Credits

EnjoyerSAN is based on [Tessera](https://github.com/dev-marzahn/tessera) by the Tessera authors, under the GNU General
Public License v3. See [NOTICE](NOTICE) and [LICENSE](LICENSE).

## Privacy

EnjoyerSAN contacts only two services:

- **Sankaku:** its API, sign-in and image servers, for everything you browse. Signing in is optional.
- **GitHub:** once a day at most, at launch, it asks GitHub's API for this repository's newest release, without any
  account or token. Settings → Updates → **Check for updates** turns this off.

There are no analytics, no telemetry and no ads, and no crash or bug report is ever sent automatically. Your password is sent only to
Sankaku when you sign in, and stored nowhere. Settings → Diagnostics shows a log of the app's requests (paths, statuses
and timings, never search terms, ids or tokens). It's kept in memory only. **Copy log** and **Report a bug** let you
paste it into a bug report yourself.

Everything EnjoyerSAN stores stays on your device:

| What | macOS | Android |
| --- | --- | --- |
| Sign-in tokens, with your account's id, name and avatar address | The login keychain, as `dev.marzahn.tessera` | App storage (`files/datastore/tokens.preferences_pb`), encrypted with AES-256-GCM; that key (`shared_prefs/tessera_token_keyset.xml`) is itself encrypted with a key in the Android Keystore |
| Saved tabs: their searches, places and recently closed tabs (`tabs.json`, and its copies `tabs.v1.bak` and `tabs.json.broken`) | App data | App storage |
| Tags learnt from Sankaku, for search chips and autocomplete (`tags.json`) | App data | App storage |
| Posts you've seen: id, md5 and when, at most 50,000 and for 90 days (`seen.json`) | App data | App storage |
| Favourites, votes and follows you made while Sankaku couldn't be reached, with your account's id, until they're sent; signing out deletes them (`outbox.json`) | App data | App storage |
| Where you got to in Following and For you: post ids, their upload times and the unread stretches between visits; signing out deletes them (`feed-marks.json`) | App data | App storage |
| Book places: where each book was left while signed out, and signed in, places not yet sent to Sankaku and the books you finished here, with your account's id; signing out deletes the account's (`readings.json`) | App data | App storage |
| That you accepted the first-launch screen (`first-launch.json`) | App data | App storage |
| Settings: Hide in Recents, G only and how it starts (`privacy.json`), the update check and the newest release it found (`updates.json`), the queue (`queue.json`), video volume (`player.json`), post size (`grid.json`), tips already shown (`tips.json`) | App data | App storage |
| Android-only settings: queue buttons (`accessibility.json`) | — | App storage |
| The last crash that closed the app: when, the version, and the exceptions' class names and stack frames, never their messages (`crash.txt`). It stays until the next launch shows it and you report or dismiss it; a crash after that waits for the launch after | App data | App storage |
| Image cache: previews, samples and full images, up to 1 GB | `~/Library/Caches/EnjoyerSAN/images/` | App cache (`cache/images/`) |
| Video cache, up to 128 MB | — (videos stream without one) | App cache (`cache/video/`), with its index in `databases/exoplayer_internal.db` |
| Posts you save | `~/Downloads/EnjoyerSAN/` | `Download/EnjoyerSAN/`, visible to other apps |

- **App data** on macOS is `~/Library/Application Support/EnjoyerSAN/`, which also holds `instance.lock`, so that only
  one EnjoyerSAN runs at a time.
- **App storage** on Android is the app's private storage. EnjoyerSAN opts out of Android's cloud backup, so none of it
  goes to Google. A device-to-device transfer to a new phone can still copy it; the tokens can't be decrypted there,
  so you sign in again. Uninstalling EnjoyerSAN deletes it all, except the posts you saved.
- **Clearing it:** Settings → Account → **Sign out** deletes the tokens. Settings → Storage → **Clear cache** empties
  both caches, and **Clear saved tabs** (on a phone, **Clear the queue**) the tabs. Settings → Privacy → **Clear
  everything** does both, and also forgets the posts you've seen, your recent searches and the tags learnt.

## Report a bug

Open an [issue](../../issues/new/choose) with the bug or feature form. In the app, Settings → Diagnostics → **Report a
bug** opens the bug form with your version, OS and device filled in. If EnjoyerSAN closes because of a crash, the next
launch shows "EnjoyerSAN closed unexpectedly" with the report. **Report** copies it and opens the bug form for you to
paste it into; **Dismiss** doesn't. Either one deletes the saved report. On macOS, an error that leaves the app running isn't saved.

To work on EnjoyerSAN itself, see [`CONTRIBUTING.md`](CONTRIBUTING.md).

## Build from source

You need a JDK (Gradle downloads JDK 25 for itself if needed) and the Android SDK, with its path in `local.properties`
(`sdk.dir=…`).

```sh
./gradlew :desktopApp:run              # run the desktop app
./gradlew :androidApp:assembleDebug    # a debug APK, in androidApp/build/outputs/apk/debug/
./gradlew build                        # every target and all tests
```

A debug APK is signed with another key than the releases, so Android installs it only after you uninstall a release,
which deletes the app's data.

## Licence

Copyright the EnjoyerSAN authors. EnjoyerSAN is free software under the GNU General Public License, version 3 only
(GPL-3.0-only); see [`LICENSE`](LICENSE). Settings → About lists the open-source libraries it uses and their licences.

The "Get it on Obtainium" badge is from [Obtainium](https://github.com/ImranR98/Obtainium) (GPL-3.0).
