# Boreal (read this first)

- Goal: a personal build of Mola 3.0 (Android Auto media app, Fermata fork, GPL-3.0) named
  **Boreal**, for the owner's Renault Boreal. Podcast add-on removed. Keep license and
  attribution texts and Java namespaces (`me.aap.*`, `me.app.fermatax.*`).
- Branches: work only on `boreal`. Never push or change `main`. Do not push `v*` tags (they
  start the original Mola publish workflow). The repo is public: never commit keys or secrets.
- Package: `me.app.fermataX.auto.boreal.debug` (`APP_ID_SFX=.boreal` in `gradle.properties`),
  installs next to Mola.
- Build: `.github/workflows/boreal-apk.yml`: pushes to `boreal` / `boreal-*` build and test only
  (3-day artifact). Release only on intent: tag `boreal-final-*` (full release, used by the
  updater) or manual run with "publish" (prerelease). Never give the user intermediate APKs.
  Gradle does not run in the cloud agent sandbox (Google/Maven blocked); CI is the compiler.
  `depends/utils` is committed; there are no submodules.
- Known flaky test: `DiagnosticRecorderTest.snapshotIsStableAndClearPreservesLaterEvents`
  (timing); the workflow retries the test step once.
- Signing: optional secret `BOREAL_DEBUG_KEYSTORE_BASE64`; without it every build gets a new
  throwaway key (uninstall before installing a newer build).
- Names: user-visible strings are in `fermata/src/{main,auto}/res/values*`. Boreal additions go in
  `values*/boreal_strings.xml` (every locale needs each key; only en and tr are translated). Left as
  "Mola" on purpose: attribution lines and the dashboard tile for the original Mola website
  (`mola_mark`). Icons: `dem_mark*`, `dem_icon_bg`, `notification` draw the Boreal "B".
- Look: cedar green (#1F5C45) themes in `values/theme_{dark,light}.xml`, default follows the
  system day/night setting; home tiles in `ui/fragment/BorealTiles`; phone-only setup guide in
  `setup/SetupGuideActivity` (`setup_status` is reserved for self-repair). No Mola artwork.
- Boreal features: steering keys + double press (`action/VoiceTriggerKeys`), ExoPlayer-first live
  streams (`FastStartPolicy`), TV hide/delete/restore (`media/lib/HiddenItems`), favourite
  categories (`ui/fragment/FavoriteCategory*`), speed lock and warning (`drive/`).
- Games (`games/`, `values*/games_strings.xml`): native offline games; in a car they open only
  unless `drive/MotionTracker` is confident the car moves (video above 20 km/h, games above 3;
  weak or no GPS keeps the last confident state, initially standing; reopens after 15 s standstill;
  missing permission locks). Untested on devices.
- Updater: reads `yazilimvar-design/araba-` releases tagged `boreal-final-*`
  (`Boreal-universal.apk` + `update-boreal.json`); CI sets versionCode = 1000 + run number.
  Updating over an installed build needs the stable signing secret.
- Names: user-visible strings are in `fermata/src/{main,auto}/res/values*`. Left as "Mola" on
  purpose: attribution lines and the dashboard tile that opens the original Mola website.
  The command grammar ignores a leading "Kankam", "Boreal" or "Mola". Launcher icon is still Mola's "M".
- Assistant (`me/aap/fermata/assistant`, `ui/activity/AssistantController`): offline wake word
  "Kankam" (Vosk; model fetched on first use, checksums in `assets/assistant/`), spoken
  replies, typed input, car phrases (`CarCommand`: maps/dialer/clock hand-off, weather by city,
  parking, notes, briefing), optional Gemini text/live chat with the user's own key. Its strings are
  Turkish only (`values/assistant.xml`). Unverified on a device.
- In-app updater still reads `moris545454/araba-`; it rejects those releases (package id
  differs), so Boreal has no self-update.
- Unverified: installation, Android Auto visibility (sideloaded builds may need KingInstaller,
  see `MASTER_CONTEXT.md`), everything in the car: steering-key delivery by the head unit, GPS speed
  while only the car screen is active, the speed cover, new TV menus, self-update. Update this line
  after real tests.
- The other documents in the repo describe Mola / FermataX history; their release rules
  (`distribution/`, docs page) are for Mola releases, not Boreal test builds.
