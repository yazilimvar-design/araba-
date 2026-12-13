# Boreal (read this first)

- Goal: a personal build of Mola 3.0 (Android Auto media app, Fermata fork, GPL-3.0) named
  **Boreal**, for the owner's Renault Boreal. Podcast add-on removed. Keep license and
  attribution texts and Java namespaces (`me.aap.*`, `me.app.fermatax.*`).
- Branches: work only on `boreal`. Never push or change `main`. Do not push `v*` tags (they
  start the original Mola publish workflow). The repo is public: never commit keys or secrets.
- Package: `me.app.fermataX.auto.boreal.debug` (`APP_ID_SFX=.boreal` in `gradle.properties`),
  installs next to Mola.
- Build: `.github/workflows/boreal-apk.yml`: pushes to `boreal` / `boreal-*` build, test and run
  an emulator smoke test (`scripts/boreal_smoke.py`); artifacts live 3 days. Release only on
  intent: tag `boreal-final-*` (full release, used by the updater) or manual run with "publish"
  (prerelease). Never give the user intermediate APKs. Gradle does not run in the cloud agent
  sandbox (Google/Maven blocked); CI is the compiler. `depends/utils` is committed; no submodules.
- Known flaky test: `DiagnosticRecorderTest.snapshotIsStableAndClearPreservesLaterEvents`
  (timing); the workflow retries the test step once.
- Signing: optional secret `BOREAL_DEBUG_KEYSTORE_BASE64`; without it every build gets a new
  throwaway key (uninstall before installing a newer build).
- Updater: reads `yazilimvar-design/araba-` releases tagged `boreal-final-*`
  (`Boreal-universal.apk` + `update-boreal.json`); CI sets versionCode = 1000 + run number.
  Updating over an installed build needs the stable signing secret.
- Names: user-visible strings are in `fermata/src/{main,auto}/res/values*`. Boreal additions go in
  `values*/boreal_strings.xml` (every locale needs each key; only en and tr are translated). Left as
  "Mola" on purpose: attribution lines and the dashboard tile for the original Mola website
  (`mola_mark`). Icons: `dem_mark*`, `dem_icon_bg`, `notification` draw the Boreal "B".
- Look: cedar green (#1F5C45) themes in `values/theme_{dark,light}.xml`, default follows the
  system day/night setting; home screen = grid of big gradient tiles (2 columns phone, 4 car/tablet from 600 dp; `BorealTiles`, palette in `TilePalette`, each stop checked for 4.5:1 text contrast), icon chip, name, subtitle, chevron; header chips: gold lock chip with the real limit (`drive/DriveLimit`, hidden if the lock is off) and, on the phone, the Android Auto guide (`boreal_setup`) plus voice, in the car a status chip. Order (`DashboardModelBuilder`): TV, YouTube, then fixed tiles `HomeLaunchers` (Netflix, Prime Video, YouTube Music, Spotify, Yol tarifi = scrolls to the places group), Games, Child mode, then the user's other items, settings last; the groups below keep what has no big tile (beIN, TV+, places, quiz, trip cost, Spotify-in-Android-Auto note). Official app icons (Netflix, Prime, YouTube, YouTube Music, Spotify) are read from the installed app at run time (`AppIcons`, `PackageIconCache`, `<queries>` only); none shipped, generic icon if missing. The "Harita + TV" tile is described below; phone-only setup guide in
  `setup/SetupGuideActivity` (`setup_status` is reserved for self-repair). No Mola artwork.
- Features: steering keys + double press (`action/VoiceTriggerKeys`), ExoPlayer-first live
  streams (`FastStartPolicy`), TV hide/delete/restore (`media/lib/HiddenItems`), favourite
  categories (`ui/fragment/FavoriteCategory*`), speed lock and warning (`drive/`).
- Android Auto repair and touch control (`privileged/`, `setup/RepairActivity`, first step of the
  setup guide): shell rights lent by the user through wireless debugging (libadb-android from
  JitPack, Android 11+) or Shizuku; self reinstall with installer `com.android.vending`. Only
  `privileged/ShellCommand` (fixed allowlist) may produce commands. Touch control on the mirrored
  picture is off until the phone consent, and `drive/PhoneInputPolicy` blocks it unless a car
  screen is watched, uncovered and parked; never loosen this. This deliberately replaces the
  "no installer spoofing / no touch injection" rule in `MASTER_CONTEXT.md` for Boreal.
- Android Auto listing: `AutoFermataMediaService` carries the MediaBrowserService filter like the published
  Mola (3.0 had removed it; on the owner's phone Android Auto knew Boreal but did not list it).
  Unverified on the car whether this is enough.
- Games (`games/`, `values*/games_strings.xml`): native offline games. In a car they and video are
  blocked while `drive/MotionTracker` is confident the car moves (video above 20 km/h, games above
  3; weak or no GPS keeps the last confident state, initially standing; reopens after 15 s
  standstill; missing location permission locks).
- YouTube screen (`modules/web/.../yt/BorealYt*`): button rail (home, search with voice/recent/
  topics, Videos list with thumbnails, play-next queue with thumbnails, playback: autoplay, speed,
  quality, captions) around the mobile site; same entries in the full screen video menu. Autoplay
  off and the queue work by pausing just before the end. Media and steering "next"/"previous" go
  through `YoutubeWebView.prevNext` -> `BorealYtController.advance`: next plays the Boreal queue,
  previous the `BorealYtHistory` (videos of this session); with nothing of ours the page's own
  button is used. Quality (`BorealYtQuality`): remembered choice auto / best / a level, applied
  to every video from the levels the player itself reports (page event `JS_BOREAL_QUALITY`, Java
  picks, falls back to the highest lower level); speed is remembered too. Thumbnails are read by
  the page (canvas, `JS_BOREAL_THUMB`; DOM address or the standard ytimg one), Java makes no
  network call; pictures the page may not read just stay blank. Self check (`BorealYtHealth`,
  `SELF_CHECK`, 5 s after a page, at most every 5 min per kind) logs `web_page/yt_selfcheck`
  (state, reason, count, type) and, when the player API is gone, hides quality and subtitle
  controls with one message. Page CSS is cosmetic only; no extraction library, no ad blocking.
  Third renderer crash in 2 minutes reopens YouTube home (`BorealCrashLoopGuard`). Strings:
  `modules/web/src/main/res/values*/boreal_youtube_strings.xml`. Unverified against live YouTube
  (quality picking, thumbnails, self check, keys in the car).
- Movies and series (`ui/fragment/StreamingServices`): official services
  only, by name, no logos; phone opens the installed official app, car screen and fallback use the
  browser (speed lock covers the whole browser). No DRM or user agent tricks, no unlicensed sites.
  Browser: `WebSchemePolicy` ignores "open in app" links. Playback in WebView/car is unverified.
- Music group (`ui/fragment/HomeGroups`, `StreamingServices.MUSIC`): YouTube Music always opens
  music.youtube.com in the Boreal browser (user signs in on the site; no resume of single songs,
  the tile reopens the last page); Spotify opens the installed official app on the phone, else
  open.spotify.com in the browser with a plain note (Premium/Widevine are Spotify's). A tile
  explains that Android Auto lists Spotify itself. Browser pages are under the speed lock like
  all web pages; the Spotify phone app is outside Boreal. Screen-off audio, sign-in and playback
  are unverified.
- Continue watching: local files use Fermata's own saved positions (written on pause/stop);
  web and YouTube videos use `WebResumeTracker`/`WebResumePolicy` (not live, not under 2 min);
  movie tiles reopen the last page; YouTube no longer returns to Home from a video page.
- Home groups (`ui/fragment/HomeGroups`): movies, places (`assistant/CarPlaces`, handed to the
  maps app), family and trip (child mode with offline tales / own media / radio search, voice
  quiz `assistant/Quiz`, `assistant/TripCost` from user entered values only).
- "Harita + TV" tile (`ui/fragment/SplitMapTv`, `HomeLaunchers.split`, `drive/SplitScreenPolicy`,
  auto `SplitMapPane` + `InlineMirrorView` split mode): first tile of the grid, two columns wide, only
  on a car screen in landscape from 600 dp (a phone or tablet cannot mirror itself, so no tile there).
  It plays the last live TV channel in the normal TV screen (list side + video side, `BodyLayout` BOTH)
  and puts the phone screen mirror (ordinary capture consent, view only, no touch control) on the list
  side; the maps app (`CarIntents.navigate("")`) is opened on the PHONE once the picture flows. It is a
  mirror of the phone with maps open, not an app inside a virtual display: a capture display cannot host
  another app, and `privileged/` is not used for it. No last live channel: the TV screen opens with a
  note. The speed lock is unchanged: the map pane registers with `DriveGuard.splitMapShown` (not as a
  phone image) and the cover is narrowed to the video side only (`SplitScreenPolicy.coverScope`: only
  with the split pane and BOTH mode; full phone mirror or anything else keeps the full cover). The TV
  cover has the same transport buttons as before, so audio follows the old TV screen. The pane closes when
  the body leaves BOTH. Unverified: everything on a real phone and car.
- Optional audio resume on car connection: `auto/CarAutoResume` (off by default).
- Assistant (`assistant/`, `ui/activity/AssistantController`): offline wake word "Kankam" (Vosk;
  model fetched on first use, checksums in `assets/assistant/`, checked by CI), spoken replies,
  typed input, car phrases (`CarCommand`), optional Gemini text/live chat with the user's own key.
  The grammar ignores a leading "Kankam", "Boreal" or "Mola". Strings are Turkish only
  (`values/assistant.xml`). It shows no picture of its own; what it opens is under the speed lock.
- Error log: "Hata kayıtlarını paylaş" (settings, and once after a crash) shares the existing
  diagnostics ZIP. Never record free text, positions or URLs; new categories/events must be listed
  in `diagnostics/DiagnosticSchema`, attribute keys in `DiagnosticSanitizer`.
- Unverified on real hardware: installation on the owner's phone, Android Auto visibility
  (sideloaded builds may need KingInstaller, see `MASTER_CONTEXT.md`), everything in the car
  (steering keys, GPS speed, speed cover, games gate), microphone, wake word, AI chat, TV menus,
  self-update, pairing, Shizuku, self reinstall, whether Android Auto then lists Boreal, touch control
  and its mapping, YouTube controls against the live site. The emulator smoke test covers only install,
  home, setup guide, repair screen, games, the Netflix tile, the YouTube rail with its search and
  playback pages and the error-log offer with share sheet after a forced crash, on a phone.
- The other documents in the repo describe Mola / FermataX history; their release rules
  (`distribution/`, docs page) are for Mola releases, not Boreal test builds.
- Speed rules (boreal-akici review): no disk or network work on the main thread; periodic main
  thread work (tiles, shelves, `WebResumeTracker`, games gate) must skip unchanged state;
  `VoskWakeListener.stop()` must not wait while the model is still loading. Unmeasured on hardware.
