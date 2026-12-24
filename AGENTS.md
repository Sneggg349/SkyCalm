# Тихе небо (SkyCalm): guide for AI agents

Read this file first. It holds the rules and the workflow that the project has followed since version 1.0.
Current version: **6.6.1 (versionCode 62)**. The change history is in `docs/changelog/CHANGELOG-*.md` (in Ukrainian).
GitHub Releases: `https://github.com/Sneggg349/SkyCalm` (public; never commit `keys/`, `outputs/`, `toolchain/`).

## What the app is
A personal Android app for Ukraine about air-raid alerts and everyday life during the war. One place for:
- the official alert status for the chosen place (GPS or picked by hand, the whole territory under Ukrainian control; Kyiv comes first);
- a feed of monitoring Telegram channels, filtered to the user's own city;
- power outage schedules (the chosen group), weather, curfew, official exchange rates (NBU);
- shelters (KMDA open data plus OSM), offline maps, the alert map of Ukraine, other maps;
- notifications, voice announcements (TextToSpeech), a Quick Settings tile, six home-screen widgets, a mini-game.

## The rules that matter most
1. **Package `ua.skycalm.app` and the signing key never change.** The key is `keys/skycalm.keystore` (alias `androiddebugkey`, password `android`), certificate SHA-256
   `df89369bce79156af65689b3d927a1f2bd22c23c0f79417d48ff0dfc6a7373cd`. With any other key the phone refuses to update and the user loses their settings.
   Never create a new key. Never commit the key, never put it in an archive or send it anywhere. `scripts/release.ps1` checks the certificate itself.
2. **Honest data.** Unknown, stale or failed data is always said in words ("Немає даних", "Застаріло", "Остання відома: тривога…") and never looks like calm.
   Every status has its age. An error never means all-clear.
3. **Official vs unofficial.** Only official sources (kyiv.digital, the public alerts map) set the status. Telegram channels are shown as monitoring only and never change the official status.
4. **Languages:** Ukrainian is the default (`values` = `values-uk`), plus Russian and English. Any new text goes into all four `res/values*/translations.xml` **and** into `translations.json`.
   `tests/Localization.ps1` checks parity and placeholders.
5. **No Cyrillic literals in Java code** in `MainActivity`, `SkyWidget`, `MapActivity`, `MonitorService`, `StatusNotifications` (and preferably anywhere else): strings come from resources (`L.s(context, R.string.x)`).
6. Do not break user settings (SharedPreferences `Repo.prefs`): keep old keys or migrate them (see `Place`, `PowerInfo.migrate`).
7. The user's own words: features they have not approved are not added. **Not approved without asking:** in-app update or publishing the APK, a separate night mode, an "I'm OK" button, an alert calendar, the residential-complex channel card, an iPhone or web version. The "Близкі" (family) feature was cancelled.

## Talking to the owner
- They write in Russian, often briefly ("ну шо", "давай"). Answer in Russian, in plain words, briefly: what was done, what was checked, the limits.
- What they want at the end of each step: **an installable signed APK** `outputs/SkyCalm-X.Y.apk` plus a short report. For design work, add images (renders from `tests/ui`).
- No long plans without a reason. Ask only when you really have to choose.

## Structure
```
app/src/main/java/ua/skycalm/app/   all code (plain Java 8, views built in code, no XML screens, no AndroidX)
  MainActivity    main screen: tabs (overview, feed, home, safety, game, sources, maps), built in code
  Glass           palette and themes (applyKey/apply), cards, PowerBar/PowerGrid, Rail
  SkyScene, Skyline   the live sky over the city (state, weather, time of day, city silhouette); still(state) for widgets
  Repo            networking, cache, Snapshot (status), sources, overview of Ukraine, weather and rates; faster polling/timeouts during active alerts
  Vectors         deterministic unofficial flight-vector parser from monitoring posts (with quote evidence)
  MapVectors      resolves vectors to (lat, lon) trajectories across all of Ukraine (cities + regions.bin stems)
  GeminiVectors   optional user-key Gemini analysis (vectors + `near` flag, utility digest, smart duplicate grouping, auto model discovery, quote verification)
  Updater, ApkProvider  optional manual GitHub Releases in-app updater (no AndroidX; default `Sneggg349/SkyCalm`)
  Engine, AlertData, MapAlerts, NoticePolicy, MonitorPolicy   parsing and freshness rules (covered by tests/Checks.java)
  Place, GeoIndex, GeoPicker, Regions, City   place, oblasts/hromadas, curfew, rates
  Power, PowerInfo, PowerReminder             outage schedules
  SkyWidget (+SkyMiniWidget), Widgets          6 widgets: main, mini, power, combo, home, map (RemoteViews + bitmaps)
  MonitorService, RefreshJob, Alarms, Notify, StatusNotifications, StatusTile, Voice, Digest   background work and notifications
  Spots, ShelterPage, MapActivity, Pointer, Bearing, Finder   shelters and the map
  Ppo, Sfx, Motion   game, sounds, animations
app/src/main/res/    layouts only for widgets; strings in values*/translations.xml; Lucide icons (ic_l_*.xml)
app/src/main/assets/ regions.bin (boundaries, see tools/BuildGeo.java), towns.txt, Leaflet, licences
build.ps1            low-level build without Gradle: aapt2 -> javac -> d8 -> zipalign -> apksigner
scripts/             convenient wrappers (below)
tests/               Checks.java, RegionalChecks.java (logic), Localization.ps1, run.ps1
tests/ui/            Robolectric tests with renders of screens and widgets
docs/changelog/      CHANGELOG for every version (Ukrainian), SOURCES-1.6.md (sources)
research/            raw source data (boundaries, oblast list), for reference
toolchain/, keys/, outputs/   NOT in git: JDK 17, Android SDK 35, key, built APKs
```
`app/build.gradle` is kept only for IDEs; the real build is `build.ps1` (Gradle is not installed).

## Commands (PowerShell, from D:\SkyCalm)
```powershell
scripts\build.ps1                      # clean build -> build\SkyCalm.apk
scripts\check.ps1                      # logic tests + translations (needs internet: fresh Telegram pages)
tests\ui\run.ps1 -Test New39           # UI tests and renders -> tests\ui\out\*.png
tests\ui\run.ps1 -Test Oblasts -Props "-Dplaces=$PWD\tests\ui\places.txt"
scripts\release.ps1 -Version 4.0       # checks + build + key check + SHA -> outputs\
```
UI test classes: `Shots` (screens; `-Dtag= -Dtheme=night|light|amoled -Dlang=uk|ru|en -Donly=0,1,2,3,6 -Dstate=`), `Skies`, `Taps`, `Oblasts`, `Migr` (settings migration),
`New36`..`New39` (checks for each version; New39 = widgets in every state). The first run downloads libraries (`tests/ui/fetch_libs.py`) and android-all (~150 MB, into `tests/ui/.home`).
A test needs a fresh `build\` (classes + unsigned.apk), so run `scripts\build.ps1` first. Look at the renders yourself: that is how layout is checked.

## How to make a release
1. Back up before large edits (git commit / branch).
2. Do the change. Strings: four values folders + translations.json.
3. Raise `android:versionCode` (+1) and `versionName` in `AndroidManifest.xml` and in `app/build.gradle`.
4. Add a test class `tests/ui/src/NewNN.java` for the new behaviour and run it, plus the previous New*, Taps, Migr.
5. Write `docs/changelog/CHANGELOG-X.Y.md` (Ukrainian, short: what is new, what was fixed, limits).
6. `scripts\release.ps1 -Version X.Y`. It must show `Certificate OK` and the right version.
7. Commit (`git add -A; git commit`), give the APK to the owner and report briefly in Russian.

## Design (state after 4.0–5.3)
- Theme: night by default (SURFACE `#141823`, RAISED `#1f2431`), also light and amoled; cards with radius 20 and no outline in dark themes; unified 12dp controls; one accent; Onest font.
- The memorable element is the live sky with the city silhouette (`SkyScene`): synced to display refresh during alert/rain/snow/transitions, resting on a calm clear day, soft moon/sun glow, cropped widget sky panels keep moon in open sky.
- `Glass.Orb` alert ring pulses via `postInvalidateOnAnimation()` with `Motion.ease`.
- `AlertMap`: live unofficial dashed threat trajectories with contrasting backing and pill badges (`БпЛА`, `Р`, `Б`, `КАБ`) adapted for `night`/`light`/`amoled`, plus interactive tap sheet with source quote.
- Icons: Lucide, 16–18dp, stroke 1.5, the colour of the text. No emoji in the interface.
- Widgets: the sky picture plus a short status, text shadows over sky, a day line for power, the "Укриття поруч" button during an alert, clean "Немає даних" header when power schedule is unavailable. Bitmaps are kept small (≤1000 px) and cached (`Widgets.sky`).

## Known limits and ideas
- Nothing is tested on a real phone automatically; the owner checks by hand.
- Ideas offered but not chosen: an alert-readiness check screen, own shelters, several places, monthly statistics, own push server, GPS auto-switch prompt when travelling.

## Direction rules (6.4)
- `Vectors.heading`: "з півночі" is an origin (heading reversed), "на північ" / "курсом на" / "у бік" is a course (heading as is), "на півночі" and "на північ від X" are places (no heading). Never mix them up.
- `MapVectors`: a line between two places needs an explicit origin word in the same sentence. A list of cities is not a route.
- Gemini output is a hint: heading, destination and `near` must be backed by the quoted post.
- `tests/ui/src/New64.java` holds these cases; extend it when changing the parser.

## Status rules added in 6.6

- `Snapshot.state` is the siren only. `threats` (shelling, street fighting...) and `parts` (alerted territories inside a selected oblast or district) make `caution()`: amber, never green.
- `MapAlerts.look` reads the yellow/red level; levels created before 04.09.2026 are ignored.
- The monitor is a `specialUse` foreground service. `Repo.skew` is non-zero when two servers agree that the phone clock is wrong.
- Slow downloads run on `Repo.EXTRA`; tests must wait for `!Repo.loading()`, not only `!Repo.busy`.
- Alert notifications are on for new installs only; `Notify.prefs` keeps the choice of existing ones.
- Renamed cities live in `Finder.NEW`.
