# Changelog

All notable changes to this project are documented here.
Format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## 5.9.0 — versionCode 16 (2026-12-25)

- Smart fuzzy song matching (`TrackMatcher`): handles typos (`Yelow` -> Yellow), channel suffixes (`ColdplayVEVO`, `Topic`), video tags (`Official Video`), bitrate junk and Arabic/Persian ی/ک variants, while penalising remixes; shows «بهترین تطبیق» with match percentage and keeps live playback sync + Persian translation.
- Rebuilt 12-step tour (TOUR_VERSION 6): non-blocking scrim (taps and scrolls pass through to the real UI), anchor-aware auto-scroll clamped to the scrollable viewport, never auto-plays lessons during the tour (and no next-lesson autoplay race), off-route «برو به این صفحه» chip, Back-to-pause and persistent «ادامهٔ تور» resume from Settings, replay and welcome personalisation (accent, level, topics, daily goal).
- Design: glossy 3D glass brand emblem and logo motion (`BrandMotion`), new A1–C2 level cards in Explore, 24/24 3D icons and 11/11 art banners in both dark and light themes, fixed welcome screen overlapping bottom navigation.
- Offline TTS: Piper / sherpa-onnx 2.x with external `piperPhonemize` phonemes and clean fallback order (system natural voice -> bundled offline voice), fixed bundled espeak seeding and native crash.
- Content: 711 lessons, 490 short conversation drills (400 general + 90 pronunciation-lab sentences in 30 patterns with numbered steps), 18 stories, 29 podcasts, 28 roleplay scenarios; reviewed flags completed for all 83 AI-origin episodes (0 content-gate errors).
- Size & packaging: default ABI filter `arm64-v8a` (`-Px86Only` for emulators, `-Parm32` for armeabi-v7a), JSON assets re-compressed (~4.8 MB saved), 628 cover PNGs quantised without visible loss (~9.5 MB saved), non-English espeak dictionaries and duplicate AAR `espeak-ng-data` removed. Final arm64 release APK: **103,371,588 bytes (98.6 MiB / 103.37 MB)** — well under the 140 MB ceiling, down 37% from 5.7.0 ARM (164.3 MB). All 66 JVM unit tests pass.

## [5.7.0] — 2026-12-05

### Added — content
- **400 conversation drills** (new «تمرین مکالمه» screen, `content/conversations.json`, ids
  `cv-001…cv-400`): 40 everyday and professional topics × 10 exchanges, spread A1 → C2
  (A1 20, A2 60, B1 110, B2 100, C1 60, C2 50). Each drill plays the partner's line on-device,
  listens to the learner's reply, scores it word by word against the model answer and shows the
  Persian translation plus a phrasing tip. Level and topic filters; progress counter persisted.
- **426 new lessons** → 628 total, every CEFR bucket well populated (A1 58 · A2 146 · B1 209 ·
  B2 107 · C1 102 · C2 6):
  - 12 original short stories (`story-007…018`, A2 → C1): The Umbrella Man, The Last Train
    Home, A Letter from the Sea, The Little Bakery, The Chess Player, The Photograph, Snow in
    April, The Night Bus Driver, The Missing Key, The Old Cinema, The Mountain Call, The
    Bookshop at Midnight.
  - 8 beginner A1 lessons: greetings, numbers & time, food, family, clothes & colours, weather,
    body & health, daily routine.
  - 6 C2 mastery essays: ethics of thinking machines, climate justice, the art of translation,
  cognitive bias, how English went global, does language shape thought.
  - 400 graded micro-lessons (`bl-001…400`) generated from authored topic packs: 100 A1-A2
    daily-life, 100 B1-B2 intermediate, 100 B2-C1 upper-intermediate, 100 C1-C2 advanced essays
    on thinking, work, ethics, psychology and language. Each has Persian translation, vocab with
    IPA and phrases.
- **14 more podcasts** → 29 total, each with host, level, accent, official link and a Persian
  why/for-whom note: British Council LearnEnglish, Plain English, Speak English with Tiffani,
  Happy English, Zapp! English, English Learning for Curious Minds, BBC Learning English Drama,
  The British English Podcast, Rock 'n' Roll English, English Across the Pond, Grammar Girl,
  Business English Pod, The Level Up English Podcast, Effortless English.

### Added — design
- **New 3D logo**: AI-rendered espresso cup with sound-wave steam over an open book; replaces
  the monogram in the adaptive launcher icon, all legacy mipmaps and the in-app brand mark.
- **3D section art for every area** (original AI renders): explore, conversations, library,
  podcasts, song, scan, roleplay, review, notebook, stats, speak — wired through a shared
  `SectionArtBanner`.
- **Two-theme art**: every banner and the home hero now has a dark render AND a daylight
  (warm cream) render; the app picks the matching one from the active theme, so light mode no
  longer shows dark artwork.
- **Redesigned banners**: the copy now sits on the card surface beside the art in its own
  glowing frame — text never overlaps the busy image, so it stays readable in both themes.

### Changed — tour
- **The tour is now a lock.** While a tour is running, tab switches, screen navigation and the
  system back button are all blocked except for the step the tour itself opens; nothing can get
  stranded on the wrong page anymore. «بعداً ادامه میدهم» still exits cleanly.
- **4 new tour steps** (tour version 4): the song section, the screen-scan button, the role-play
  chat bubble and the 400-drill conversations list.
- **Glass bottom navigation bar**: floating pill with a soft shadow, frosted gradient, hairline
  border, an amber radial glow behind the active tab and animated tint/label.

### Fixed
- Tour spotlight could be left behind when the user switched pages mid-tour (now impossible).
- Lesson pipeline accepts `A1-A2` and `C2` CEFR bands (previously only A2–C1).

## [5.6.0] — 2026-12-05

### Added — a real discovery structure, not a menu reskin
- **New «کاوش» tab** (replaces the old Podcasts tab; podcasts are still one tap away):
  - «منابع سطح‌بندی‌شده»: A1–C2 tiles with **real** lesson counts (`A1` and `C2` say «به‌زودی»,
    no fake numbers).
  - «دوره‌های تعاملی»: conversation role-play and the 6 original graded stories.
  - 15 popular categories with real counts (podcasts, vocabulary, phrases, grammar, stories,
    conversation, music, pronunciation, film, animation, documentary, kids, IELTS/TOEFL,
    business, free public-domain books); each opens an in-app contact sheet for link-only
    sources or the matching library filter.
  - Podcast shelves **split by accent** — American (ESL Pod, Espresso English, The American
    English Podcast, RealLife…), British (6 Minute English, Pronunciation with Emma, English
    with Lucy…), Australian/Canadian/varied — with level chips, «همینجا» for our own playable
    lessons, and a legal footer: everything else opens the owner's official site.
  - «راویان و مدرسان» with initial-letter avatars (no copied host photos or show posters) and
    «داستان‌های سطح‌بندی‌شده» (our own stories, playable in-app).
- **Home rebuilt around speaking**: AI-Speaking hero (original artwork, no borrowed image),
  «ادامه بده» that always has something to play, real stats (streak, minutes, saved words) and
  six popular-category tiles.
- **Podcasts screen**: pushed screen with back arrow, level filter, accent shelves and
  «سایت پادکست» buttons that open the official page in the browser.
- **Role-play feedback**: after speech scoring, the answer is shown word by word (correct =
  mint, missed = red) with a plain-language hint; 4 scenarios with topic/level/persona.
- **Library collection links**: `collection=stories` deep link from «قصه‌های کوتاه» / «داستان»
  with a single removable filter chip.

### Fixed — the tour no longer gets stuck
- Filter taps in the Library now report the expected action, so the «کتابخانه» step unlocks.
- The transcript has a tour anchor; «هر واژه بزن» unlocks on any word, and the word sheet is
  suppressed while the tour is waiting so it can no longer cover the tooltip.
- Anchors that are not on screen no longer lock the «بعدی» button (auto-unlock fallback).
- Tour progress is saved as an absolute index (resume no longer restarts/skips steps);
  final step is «پشتیبان‌گیری» with «تمام شد» and completes/persists.
- Off-by-one in the saved step index fixed: after a restart the tour resumes on the exact step
  (verified: pause on step 2 → relaunch → «گام ۲ از ۱۳», no skip).
- «بعداً ادامه می‌دهم» on the welcome screen now really skips the tour (persisted) instead of
  showing the welcome on every launch; «دیدن دوبارهٔ تور آموزشی» in Settings replays it.
- Library bottom bar no longer disappears on `library?filter=…`.
- Tour is now 13 steps (v3) and verified end-to-end on the API 35 emulator; completion state
  `version=3, completed=true` confirmed in DataStore.

### Honest limits
- Intonation-level diagnosis is **not** implemented; scoring is word-level only (offline ASR).
- A1 and C2 lessons do not exist yet (shown as «به‌زودی», not hidden).
- Third-party podcasts/films/animation are **link-only**: no episodes, images or posters are
  bundled; Espresso English lessons remain the only fully offline native audio.
- Microphone/role-play path is untestable on the emulator; release APK untested on an ARM phone.
- No Room schema change in this release; existing words/stats are untouched.

### Tested
- Emulator API 35 x86_64: new Home hero, Explore (levels → categories → accent shelves →
  speakers → stories → legal footer), podcast site button → browser, stories deep link,
  bottom bar on Library, role-play screens, full 13-step tour with the word step and resume,
  0 crashes.

## [5.5.0] — 2026-12-05

### Changed — size & stability (phase 7)
- **R8 / minify enabled** on release with keep rules for the sherpa-onnx and piper-phonemize JNI
  surfaces, Room entities, kotlinx.serialization companions and Media3. x86_64 build: dex 50 MB →
  7.5 MB (APK 109 → 105 MB; the rest is native libraries). `mapping.txt` is produced for crash
  de-obfuscation. Verified on the emulator: content loads, Piper initialises and synthesises,
  playback reaches PLAYING, 0 crashes.
- **Auto-advance** (audio-only mode): when a lesson ends and «پخش خودکار درس بعدی» is on, the next
  lesson is built and played automatically; the «در حال ساخت صوت» indicator shows while it
  synthesises.
- **CI** (`.github/workflows/android.yml`): content gate + title review (must be clean), JVM unit
  tests, debug assemble on every push/PR.

### Not tested under R8
- ARM device; WorkManager reminder firing; backup import through the file picker; microphone.

### Added — conversation practice (phase 6)
- **Branching role-play, offline** (architecture 3 of `docs/AI-CONVERSATION-FEASIBILITY-FA.md`,
  approved by management): 4 authored scenarios (A2-B1 café order, A2-B1 hotel check-in, B1-B2 at
  the doctor, B2-C1 disagreeing in a meeting), 4 nodes each. The other person's line is shown and
  spoken; the learner answers by tapping a reply or by saying it (device speech recognition). A
  wrong reply gets a rule-based explanation and the node repeats; a right one advances. Speech is
  matched to the closest reply by token overlap and scored word-by-word.
- **Pronunciation scorer fixes**: `I'd / you'd / we'll / isn't …` contractions now expand in both
  directions; fillers (um, uh, thanks) are dropped; extra words cost a quarter instead of a full
  word; "like" is no longer treated as a filler. 46 unit tests green.
- Feasibility document: three architectures compared (on-device LLM, server proxy, offline
  branching), Iran sanctions/filtering facts, store rules, privacy impact, honest limits of
  ASR-based pronunciation scoring (no intonation claims).
- Tour overlay now hides while the learner is on a different screen than its step.

### Tested
- Emulator API 35 x86_64: Home → «تمرین مکالمه» → doctor scenario → wrong reply feedback →
  3 right replies → «مرور تمام شد · ۴ پاسخ درست از ۵ تلاش». English bubble is LTR. 0 crashes.
- **Not tested**: the microphone path (emulator has no recognizer); ARM.

### Added — content pipeline + first new lessons (phase 5)
- **`content-pipeline/`**: `build_lesson.py` turns a reviewed source JSON (paragraphs EN+FA, vocab,
  phrases) into a complete episode with proportional word timings and a 150-wpm duration;
  `REVIEW.md` is the mandatory checklist; `tools/validate_content.py` gates every merge
  (structure, timing, labels, CEFR/accent, Persian coverage, and for generated content `origin` +
  `reviewed:true` / `licence`).
- **6 original short stories** (AI-generated, human-reviewed, `origin: ai`): A2-B1 "The Wrong Bus"
  (travel), B1-B2 "The First Day at Work", B1-B2 "The Recipe from Grandma", B2-C1 "A Quiet
  Negotiation", B2-C1 "The Lighthouse Keeper's Letter", C1 "The Archive of Small Hours". 196 → 202
  lessons; C1 now has real content; all 202 covers regenerated.
- Licence table skeleton `docs/CONTENT-LICENSES.md` (manager fills scope per source) and
  `tools/remove_source.py` for a one-command takedown of a whole source.

### Tested
- Validator: 202 lessons, 0 errors. Emulator: Categories shows real CEFR/accent counts, B2 filter
  lists the two B2 stories, "The Lighthouse Keeper's Letter" synthesises with Piper
  (55 s WAV, 17 parts) and plays.
- **Not tested**: human listening of the 6 stories' TTS for naturalness; ARM.

### Added — content structure (phase 4)
- **CEFR + accent on every lesson** (`tools/annotate_content.py`, honest mapping: beginner→A2-B1,
  intermediate→B1-B2, upper→B2-C1, advanced→C1; accent from the source podcast: BBC→British,
  Espresso/All Ears/Culips→American, RealLife→mixed).
- **Categories screen** (Home → «دسته‌بندی‌ها»): podcast, vocabulary, phrases, grammar,
  conversation, listening, pronunciation with live counts; stories/books, film, music, exam and kids
  are honest «به‌زودی» tiles — film/series are link-only, nothing is streamed or copied.
- **Library filters**: CEFR level (empty levels marked «به‌زودی»), accent (American / British /
  mixed), topic; deep-link filter from Categories.
- **Accent selection** in Settings: «هر درس با لهجهٔ خودش» (default), American, British. The system
  TTS voice is pinned to an exact `en-GB` / `en-US` voice; the WAV cache is keyed by accent so
  switching regenerates; Settings warns when the device has no British voice.
- **Explanatory quiz feedback**: every question now carries a rule-based `explanation` and a
  `whyWrong` («چرا غلط است») derived from the lesson material — offline, deterministic.
- «تلاش دوباره» draws a new question set/order (seed per attempt) instead of replaying the same one.
- Fixed: pronunciation (IPA) questions were never generated because earlier kinds filled the quota
  first; each kind now has a quota.

### Tested
- JVM: 40 unit tests green (5 new for QuizBuilder: explanations non-blank, unique options, new
  seed → new order, IPA-only pronunciation, tiny-material guard).
- **Not tested on device**: Categories navigation and Library filters (compiled only); accent
  switching on a device with Google TTS; ARM.

### Added — mandatory interactive tour (phase 3)
- **Replaces the 4-page onboarding** with a versioned, resumable spotlight tour over the real UI:
  welcome + personalisation (CEFR A1–C2, American/British accent, topics, daily goal), then 12
  steps covering Home/continue, streak & goal, smart tools, Library level filter, lesson playback
  controls, "tap a word", lesson tabs, spaced review, notebook, podcasts, settings/backup.
  Permission-only features are explained; nothing is requested mid-tour.
- Steps that need an action unlock «بعدی» only after the learner does it on the real screen (taps
  inside the spotlight hole reach the UI; the scrim around it is blocked by four tap-catchers —
  Compose cannot forward a consumed event to a sibling, so the hole is simply never covered).
- «بعداً ادامه می‌دهم» persists the step (Preferences DataStore); relaunch resumes at that step
  with absolute numbering («گام ۵ از ۱۲»). Steps carry a `version`; after an update only the new
  steps are shown to existing users. Replays from Settings.

### Tested
- Emulator API 35 x86_64: fresh install → welcome → personalise → start → step 1 action (lesson
  opened through the hole) → «انجام شد ✓» → steps 2–4 (auto-navigates to Library, level pills
  spotlighted) → «بعداً» → relaunch → resumed at step 5. 0 crashes.
- **Not tested**: ARM; steps 5–12 end-to-end on device; tour on a tablet/large font.

### Added — memory (phase 2)
- **Full activity memory** (Room v3): `quiz_answers` (every question, pick, correctness),
  `review_logs` (every Leitner rating with box before/after), `listen_sessions`. Export includes
  all of them.
- **Explicit Room migrations** `1→2→3` (`Migrations.kt`); `fallbackToDestructiveMigration` is gone.
  A learner updating from any 5.x build keeps words, progress, streaks and settings.
- **Backup import**: a JSON backup can be merged into this device (`BackupMerge`, unit-tested):
  progress keeps completions and the furthest position, words take the later review and the better
  box (review counts are a max, never a sum), daily listening is a max per day, quizzes/answers/
  attempts/reviews are appended with timestamp de-duplication, settings only fill absent keys.
  `schemaVersion` on every backup; newer backups are refused with a readable message.
- **Daily review reminder** (WorkManager, self-rescheduling `OneTimeWorkRequest`, re-armed on boot /
  app update / time-zone / clock change). Quiet when there is nothing due and no streak at risk.
  Settings: on/off + time chips. In-app guide for MIUI/HyperOS and Samsung battery limits.
- **Leitner hardening**: due dates are local *days* (device zone, DST-safe), derived from the
  scheduling instant — never from the wall clock; AGAIN re-shows a card the same day (10–60 min);
  the daily queue is capped at 40 and prioritises the weakest / most overdue cards, never repeating
  a card inside one pass; Review screen offers «بررسی دوباره» after a finished pass.
- **Edit meaning** in the notebook (word sheet), reported as missing in the 5.4.1 review.
- Personalisation settings fields (`cefr`, `accent`, `topics`) and `reminderTime` in `AppSettings`.
- Maven Central mirror (Aliyun) in `settings.gradle.kts`: `repo.maven.apache.org` is unreachable
  from Iranian networks and the build hung on it.

### Changed
- Listening time is wall-clock (`elapsedRealtime`, ≤5 s per tick) instead of position deltas clamped
  to 500 ms — background playback no longer under-counts the daily goal. Progress is also flushed
  on `onStop` so a kill loses at most a tick.
- `AppViewModel.rateWord/ratePhrase` return the updated entity; `recordQuiz` stores the answers.

### Tested
- JVM: 35 unit tests green (12 lyrics, 3 seed, 10 Leitner/streak/reminder, 10 backup merge).
  The zone test caught a real bug (`nextDue` used `Instant.now()`); fixed.
- Emulator API 35 x86_64: `MigrationTest` (androidTest) **OK (3 tests)** — v1→v3 and v2→v3 with
  learner rows, validated against the exported schema.
- **Not tested**: import on a device through the file picker UI; reminder firing at the chosen
  time on a real MIUI/Samsung device; ARM.

## [5.4.2] — 2026-12-04

### Fixed
- **The offline voice never produced audio.** `BundledTts.seedEspeakData()` opened every entry of
  `assets/tts/voice/espeak-ng-data` as a file; `assets.list()` also returns the `lang/` and
  `voices/` sub-directories, so it threw on the first one and copied nothing. `piperPhonemizeInitialize`
  then returned `-1`, `piperPhonemizeText` yielded no phonemes and the plain `generate` fallback had no
  frontend either — on every device that lacks a system English TTS engine, lessons were silent. The
  walk is now recursive (`AssetTreeCopier`, unit-tested), a stale half-seeded tree is wiped first, and
  the espeak voice is read from `voice.json` instead of being hardcoded.
- The player never rendered `PlayerUiState.error`, so a failed lesson said nothing. It now shows a
  strip with a readable message and either «تلاش دوباره» or «تنظیمات صدا» (opens the system TTS
  settings) when no engine is available.

### Changed
- Removed 12 episodes with no teaching value or unsafe for store review (`bulk-189` NYT bonus with a
  racial slur in the title and a wrong `ted` source label; 11 promotional / housekeeping episodes
  such as BLACK FRIDAY SALE, "Welcome to…", "Community Update"). 208 → 196 lessons. The count shown
  in Home and the onboarding tour is now derived from the data instead of hardcoded.
- `tools/review_content.py` flags profanity, promo/meta titles and source/host mismatches; a content
  batch must pass with 0 findings before it is merged.
- Backup export writes the real `BuildConfig.VERSION_NAME` instead of a hardcoded `4.0.0`.
- UI typos: «استریگ» → «زنجیرهٔ روزها», «فعالیgut», missing ZWNJ in several strings.

### Tested
- Upgrade 5.4.1 (code 10) → 5.4.2 (code 11) on an API 35 x86_64 emulator: notebook entry kept, tour not
  re-shown, no crash. Piper built `bulk-000.wav` (39.6 s) and playback reached `PLAYING`.
- **Not tested**: ARM device, devices with Google TTS present (system-voice path unchanged), screen
  scan / bubble / microphone.

## [5.4.1] — 2026-11-24

### Fixed
- The floating bubble was invisible on Android 11+ because overlay windows were added through the
  service's own `WindowManager` (not a visual context). It now derives a display context and a
  `TYPE_APPLICATION_OVERLAY` window context, which is the documented path.

### Added
- **Drag to delete**: while dragging the bubble a red ✕ target fades in at the bottom of the
  screen; dropping the bubble on it removes the bubble and stops the service. The ✕ target grows
  and turns solid red when the bubble hovers over it.
- The lyrics sheet is wrapped in a **rotating rainbow frame with spectrum bars** on all four
  edges that pulse with the track.

## [5.4.0] — 2026-11-24

### Added
- **Floating translate bubble** — a draggable bubble that sits over any app; tap to OCR the
  screen and translate it in an overlay panel. Drag it onto the red ✕ target at the bottom to
  remove it.
- **RGB equaliser frame** around the lyrics sheet: a rotating rainbow border with spectrum bars
  that dance with the track.
- **Onboarding tour** — a four-page Persian walkthrough with an animated aurora backdrop, shown
  once on first launch and replayable from Settings.
- Store-ready marketing site (`site/`), launch content (`marketing/`) and a publishing playbook
  (`docs/PUBLISHING-FA.md`).

### Changed
- **New visual identity**: "midnight espresso" palette (violet-charcoal canvas, amber primary,
  teal/violet/coral/sky secondaries) with gradient helpers; light theme rebuilt as warm cream.
- **App name is now English** — *Espresso English* in the launcher, splash, header and media
  metadata.
- Lyrics are **left-aligned for English and right-aligned for Persian** instead of inheriting the
  RTL container direction.
- Lyric highlight now leads the audio by 350 ms, with «زودتر / دیرتر» drift controls (±250 ms).
- Translation engine rewritten around Google's `gtx` endpoint: a whole song in one or two
  requests instead of one per line, and **no more 24-line cap**.

### Fixed
- `ForegroundServiceDidNotStartInTimeException` crash on screen scan: `Activity.RESULT_OK` is
  `-1`, which collided with the "missing extra" default, so `startForeground()` was never called.
  The service now promotes itself to foreground before any validation.
- Song search reported "no song found" when the catalogue was merely unreachable; errors are now
  surfaced honestly and three catalogues are queried in parallel.
- OCR noise (clock digits, battery percentages, single letters) is filtered out.

## [5.3.0] — 2026-11-24
### Added
- Karaoke-style lyric following driven by the live media-session position.
### Fixed
- Screen capture crash; LRCLIB search parameter (`q`, not `query_string`).

## [5.2.0] — 2026-11-24
### Added
- Multi-catalogue lyrics search (LRCLIB · iTunes · Deezer) with `lyrics.ovh` fallback and a
  connectivity diagnostic in Settings.
- Screenshot-import and paste-text fallbacks for the screen translator.

## [5.0.0] — 2026-11-23
### Added
- 208 lessons, bundled neural TTS, offline playback, spaced repetition, pronunciation scoring.
