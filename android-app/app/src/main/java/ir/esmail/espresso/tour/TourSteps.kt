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
 * The whole tour, in order. Every feature named in the product brief has a step; steps that need a
 * permission only explain and the permission is requested at first real use.
 *
 * Steps with `version = 2` are the ones added after the first release — existing users see only those.
 */
fun tourSteps(): List<TourStep> = listOf(
    // 1. Welcome + personalisation is a dedicated screen (TourWelcome), not an anchor step.
    TourStep("welcome", R_HOME, "به Espresso English خوش آمدی", "در چند قدم کوتاه همه‌چیز را نشانت می‌دهیم؛ کمتر از دو دقیقه.", version = 1),

    TourStep("home.resume", R_HOME, "ادامه از همان‌جا", "آخرین درسی که باز کردی همین‌جاست؛ با یک ضربه از همان ثانیه ادامه می‌دهی.", A.HOME_RESUME, TourAction.TAP_ANCHOR, "بعدی", 1),
    TourStep("home.stats", R_HOME, "زنجیرهٔ روزها و هدف روزانه", "هر روز که حداقل یک دقیقه گوش بدهی یک خانه روشن می‌شود. هدف روزانه را بعداً از «آمار» عوض کن.", A.HOME_STATS, TourAction.NONE, "بعدی", 1),
    TourStep("home.talk", R_HOME, "شروع مکالمه با هوش مصنوعی", "اینجا مستقیم می‌روی سراغ نقش‌آفرینی: خودت حرف می‌زنی، برنامه تلفظت را واژه‌به‌واژه نمره می‌دهد. کاملاً آفلاین.", A.HOME_TALK, TourAction.NONE, "بعدی", 3),
    TourStep("home.tools", R_HOME, "ابزارهای هوشمند", "تشخیص آهنگ، اسکن صفحه، جستجوی واژه، تمرین تلفظ و آمار. هیچ‌کدام مجوزی نمی‌خواهند تا وقتی خودت بازشان کنی.", A.HOME_TOOLS, TourAction.NONE, "بعدی", 1),

    TourStep("library.open", R_LIBRARY, "کتابخانه", "همهٔ درس‌ها این‌جا هستند. با فیلتر سطح و جست‌وجو، درس مناسب امروزت را پیدا کن.", A.LIB_LEVEL, TourAction.TAP_ANCHOR, "بعدی", 1),

    TourStep("lesson.play", R_LESSON_FIRST, "کنترل پخش", "پخش/توقف، ده ثانیه عقب و جلو، سرعت و زمان‌سنج خواب. پخش در پس‌زمینه و از صفحهٔ قفل هم ادامه پیدا می‌کند.", A.LESSON_PLAY, TourAction.NONE, "بعدی", 1),
    TourStep("lesson.words", R_LESSON_FIRST, "روی هر واژه بزن", "معنی فارسی، تلفظ و ذخیره در دفترچه. حالا روی یکی از واژه‌های متن ضربه بزن.", A.LESSON_TRANSCRIPT, TourAction.TAP_ANY_WORD, "بعدی", 1),
    TourStep("lesson.tabs", R_LESSON_FIRST, "واژه‌ها و آزمون", "تب «واژه‌ها» لغت‌های کلیدی درس را دارد و تب «آزمون» همان‌جا از تو سؤال می‌پرسد.", A.LESSON_TABS, TourAction.NONE, "بعدی", 1),

    TourStep("review.reveal", R_REVIEW, "مرور فاصله‌دار", "کارت را که دیدی معنی را حدس بزن، بعد «نمایش معنی» را بزن. با هر پاسخ، کارت در جعبه‌های لایتنر جابه‌جا می‌شود.", A.REVIEW_REVEAL, TourAction.NONE, "بعدی", 1),

    TourStep("notebook", R_NOTEBOOK, "دفترچهٔ واژه‌ها", "هر واژه‌ای که ذخیره کردی این‌جاست؛ معنی‌اش را می‌توانی ویرایش کنی و ببینی کی دوباره برمی‌گردد.", A.NOTEBOOK_ROW, TourAction.NONE, "بعدی", 1),

    TourStep("explore", R_EXPLORE, "کاوش: منابع سطح‌بندی‌شده", "از همین‌جا سطح A1 تا C2 را انتخاب کن، دسته‌بندی محبوبت را باز کن یا پادکست آمریکایی و بریتیش جدا را ببین. همه‌چیز بر اساس سطح دسته‌بندی شده.", A.EXPLORE_LEVELS, TourAction.NONE, "بعدی", 3),

    // --- added in a later release: shown to existing users only ---
    TourStep("v2.translate", R_HOME, "ترجمهٔ آنلاین (جدید)", "هر جمله‌ای را سریع انگلیسی↔فارسی ترجمه کن و به دفترچه اضافه کن.", A.HOME_TOOLS, TourAction.NONE, "بعدی", 2),

    TourStep("v4.song", R_SONG, "آهنگ برای یادگیری", "نام آهنگی که دوست داری را جست‌وجو کن؛ ترانه همگام با موسیقی جلو می‌آید و خط‌به‌خط ترجمه می‌شود.", A.SONG_CARD, TourAction.NONE, "بعدی", 4),
    TourStep("v4.scan", R_SCAN, "عکس و اسکن صفحه", "از هر صفحهٔ انگلیسی عکس بگیر یا اسکرین‌شات را اسکن کن تا متنش خوانده و ترجمه شود.", A.SCAN_BUTTON, TourAction.NONE, "بعدی", 4),
    TourStep("v4.bubble", R_ROLEPLAY, "حباب گفت‌وگو", "اینجا مکالمهٔ واقعی است: طرف مقابل حرف می‌زند، تو با صدا یا با ضربه جواب می‌دهی و تلفظت واژه‌به‌واژه نمره می‌گیرد.", A.ROLEPLAY_BUBBLE, TourAction.NONE, "بعدی", 4),
    TourStep("v4.convos", R_CONVERSATIONS, "۴۰۰ تمرین مکالمه", "صدها تمرین کوتاه مکالمه بر اساس موضوع و سطح؛ هر بار یک جمله می‌شنوی، جواب می‌دهی و بازخورد می‌گیری.", A.CONVOS_LIST, TourAction.NONE, "بعدی", 4),

    TourStep("settings.backup", R_SETTINGS, "پشتیبان و یادآوری", "از داده‌هایت پشتیبان بگیر، روی گوشی جدید وارد کن، و یادآوری روزانهٔ مرور را روشن کن.", A.SETTINGS_BACKUP, TourAction.NONE, "تمام شد", 3),

)

/** Steps that are full-screen explainers without an anchor (welcome + personalisation). */
val PERSONALISATION_STEP = "welcome"
