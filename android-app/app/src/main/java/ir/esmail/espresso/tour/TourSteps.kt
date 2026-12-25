package ir.esmail.espresso.tour

/** Anchor tags — one per highlighted UI element. Keep in sync with `Modifier.tourAnchor` call sites. */
object A {
    const val HOME_RESUME = "home.resume"
    const val HOME_STATS = "home.stats"
    const val HOME_TALK = "home.talk"
    const val HOME_TOOLS = "home.tools"
    const val HOME_SETTINGS = "home.settings"
    const val EXPLORE_LEVELS = "explore.levels"
    const val SETTINGS_BACKUP = "settings.backup"
    const val LIB_SEARCH = "lib.search"
    const val LIB_LEVEL = "lib.level"
    const val LESSON_TRANSCRIPT = "lesson.transcript"
    const val LESSON_PLAY = "lesson.play"
    const val LESSON_SPEED = "lesson.speed"
    const val LESSON_SLEEP = "lesson.sleep"
    const val LESSON_TABS = "lesson.tabs"
    const val REVIEW_CARD = "review.card"
    const val REVIEW_REVEAL = "review.reveal"
    const val NOTEBOOK_ROW = "notebook.row"
    const val NAV_REVIEW = "nav.review"
    const val NAV_NOTEBOOK = "nav.notebook"
    const val NAV_LIBRARY = "nav.library"
    const val NAV_PODCASTS = "nav.podcasts"
    const val SONG_CARD = "song.card"
    const val SCAN_BUTTON = "scan.button"
    const val ROLEPLAY_BUBBLE = "roleplay.bubble"
    const val CONVOS_LIST = "convos.list"
    const val PODCAST_PATH = "podcasts.path"
    const val CONVOS_LAB = "convos.lab"
}

const val R_HOME = "home"
const val R_EXPLORE = "explore"
const val R_LIBRARY = "library"
const val R_REVIEW = "review"
const val R_NOTEBOOK = "notebook"
const val R_PODCASTS = "podcasts"
const val R_SETTINGS = "settings"
const val R_LESSON_FIRST = "lesson:first"
const val R_SONG = "song"
const val R_SCAN = "scan"
const val R_ROLEPLAY = "roleplay"
const val R_CONVERSATIONS = "conversations"

/**
 * Ordered so consecutive steps stay on the same screen (no tab ping-pong):
 * Home (2) -> Library (1) -> Lesson (2) -> Explore (1) -> Review (1) ->
 * Song (1) -> Podcasts (1) -> Conversations (1) -> Role-play (1) -> Settings (1).
 */
fun tourSteps(): List<TourStep> = listOf(
    TourStep(PERSONALISATION_STEP, R_HOME, "به Espresso English خوش آمدی", "تور کوتاه و اختیاری", version = TOUR_VERSION),

    TourStep(
        "home.tools", R_HOME, "ابزارهای هوشمند اینجاست",
        "تشخیص آهنگ و اسکن صفحه از اینجا باز می‌شوند؛ پایین‌تر هم جست‌وجوی واژه، تمرین تلفظ، مکالمه و آمار هست. هیچ‌کدام خودکار اجرا نمی‌شوند.",
        A.HOME_TOOLS, TourAction.NONE, "بعدی", TOUR_VERSION,
    ),
    TourStep(
        "home.resume", R_HOME, "ادامه از آخرین درس",
        "درسی که نیمه‌کاره رها کردی اینجا ذخیره می‌شود و از همان ثانیه ادامه پیدا می‌کند.",
        A.HOME_RESUME, TourAction.NONE, "بعدی", TOUR_VERSION,
    ),
    TourStep(
        "library.levels", R_LIBRARY, "کتابخانهٔ ۷۱۱ درسی",
        "با فیلتر سطح و جست‌وجو، درس مناسب امروزت را بین ۷۱۱ درس سطح‌بندی‌شده پیدا کن.",
        A.LIB_LEVEL, TourAction.NONE, "بعدی", TOUR_VERSION,
    ),
    TourStep(
        "lesson.play", R_LESSON_FIRST, "پخش فقط با دست تو",
        "در طول این تور هیچ درسی خودکار پخش نمی‌شود. با این دکمه هر وقت خودت خواستی شنیدن را شروع کن.",
        A.LESSON_PLAY, TourAction.NONE, "بعدی", TOUR_VERSION,
    ),
    TourStep(
        "lesson.words", R_LESSON_FIRST, "روی هر واژه بزن",
        "حالا یکی از واژه‌های متن را بزن تا معنی، تلفظ و دکمهٔ ذخیره در دفترچه را ببینی.",
        A.LESSON_TRANSCRIPT, TourAction.TAP_ANY_WORD, "بعدی", TOUR_VERSION,
    ),
    TourStep(
        "explore.levels", R_EXPLORE, "نقشهٔ سطوح CEFR",
        "شش کارت سه‌بعدی از A1 تا C2 با تعداد درس واقعی؛ روی هر سطح بزن تا درس‌های همان سطح را ببینی.",
        A.EXPLORE_LEVELS, TourAction.NONE, "بعدی", TOUR_VERSION,
    ),
    TourStep(
        "review.srs", R_REVIEW, "مرور هوشمند واژه‌ها",
        "معنی کارت را حدس بزن و کارت را لمس کن تا برگردد؛ زمان مرور بعدی بر اساس پاسخ تو تنظیم می‌شود.",
        A.REVIEW_REVEAL, TourAction.REVEAL_MEANING, "بعدی", TOUR_VERSION,
    ),
    TourStep(
        "song.smart", R_SONG, "تشخیص آهنگ با تحمل خطا",
        "نام آهنگ را تقریبی هم بنویسی یا بگذار گوشی بشناسدش؛ نزدیک‌ترین تطبیق را پیدا می‌کند و ترجمه خط‌به‌خط نشان می‌دهد.",
        A.SONG_CARD, TourAction.NONE, "بعدی", TOUR_VERSION,
    ),
    TourStep(
        "podcasts.path", R_PODCASTS, "۲۹ مسیر پادکست ۶ مرحله‌ای",
        "روی «شروع مسیر آموزشی» بزن: پیش‌خوانی و حدس واژه‌ها، ایده اصلی، واژه‌برداری، سایه‌خوانی، تمرین داخلی با آزمون و خلاصه‌گویی.",
        A.PODCAST_PATH, TourAction.NONE, "بعدی", TOUR_VERSION,
    ),
    TourStep(
        "convos.lab", R_CONVERSATIONS, "۴۰۰ مکالمه و آزمایشگاه تلفظ",
        "۴۰۰ مکالمهٔ کوتاه با بازخورد واژه‌به‌واژه، و در «آزمایشگاه تلفظ» ۹۰ تمرین در ۳۰ الگوی صوتی.",
        A.CONVOS_LAB, TourAction.NONE, "بعدی", TOUR_VERSION,
    ),
    TourStep(
        "roleplay.stages", R_ROLEPLAY, "نقش‌آفرینی چهارمرحله‌ای",
        "۲۸ سناریوی واقعی در ۴ مرحلهٔ گفت‌وگو: طرف مقابل حرف می‌زند، تو با راهنما از بین گزینه‌ها یا با صدایت جواب می‌دهی و بازخورد و نمرهٔ تلفظ می‌گیری.",
        null, TourAction.NONE, "بعدی", TOUR_VERSION,
    ),
    TourStep(
        "settings.backup", R_SETTINGS, "تنظیمات، پشتیبان و تکرار تور",
        "تم تیره یا روشن، اندازهٔ متن، لهجه و صدای خوانش، یادآوری روزانه، پشتیبان‌گیری و دیدن دوبارهٔ همین تور از بخش تنظیمات در دسترس توست.",
        A.SETTINGS_BACKUP, TourAction.NONE, "تمام شد ✓", TOUR_VERSION,
    ),
)

val PERSONALISATION_STEP = "welcome"
