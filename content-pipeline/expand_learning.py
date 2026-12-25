import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CONTENT = ROOT / 'android-app/app/src/main/assets/content'

def load(name):
    return json.loads((CONTENT / (name + '.json')).read_text(encoding='utf-8'))

def save(name, value):
    text = json.dumps(value, ensure_ascii=False, separators=(',', ':')) if name == 'episodes' else json.dumps(value, ensure_ascii=False, indent=2) + '\n'
    (CONTENT / (name + '.json')).write_text(text, encoding='utf-8')

def pairs(text):
    return [tuple(line.split('|')) for line in text.strip().splitlines()]

PODCAST_TOPICS = [
('عبارت‌های طبیعی روزمره', pairs('''I usually walk to work, but today I am taking the bus.|معمولاً پیاده سر کار می‌روم اما امروز با اتوبوس می‌روم.
Could you give me a hand with this bag?|می‌شود برای جابه‌جایی این کیف کمکم کنی؟
I will get back to you after lunch.|بعد از ناهار دوباره با تو تماس می‌گیرم.
That sounds good. Let's meet at half past two.|خوب است. ساعت دو و نیم همدیگر را ببینیم.''')),
('گفت‌وگو درباره عادت‌های دیجیتال', pairs('''How often do you check your phone during a meal?|هنگام غذا خوردن چند بار تلفنت را نگاه می‌کنی؟
I used to check it constantly, but now I put it away.|قبلاً مرتب نگاهش می‌کردم اما حالا کنار می‌گذارمش.
Turning off notifications helps me concentrate.|خاموش کردن اعلان‌ها کمکم می‌کند تمرکز کنم.
The point is to use technology without letting it control us.|هدف این است که از فناوری استفاده کنیم بدون اینکه ما را کنترل کند.''')),
('اصطلاح در بافت واقعی', pairs('''We need a fresh pair of eyes on this report.|برای این گزارش به نگاه یک نفر تازه نیاز داریم.
I have read it twice, but I may have missed something.|دو بار خوانده‌ام اما شاید چیزی را ندیده باشم.
Could you look it over before we send it?|پیش از فرستادن، می‌شود مرورش کنی؟
A second opinion can make a big difference.|نظر یک نفر دیگر می‌تواند خیلی مؤثر باشد.''')),
('خبر ساده و قابل فهم', pairs('''A new public library opened in the town yesterday.|دیروز کتابخانه عمومی جدیدی در شهر افتتاح شد.
Residents can borrow books and attend free classes.|ساکنان می‌توانند کتاب امانت بگیرند و در کلاس‌های رایگان شرکت کنند.
The library is open six days a week.|کتابخانه شش روز در هفته باز است.
Local teachers say it will help children enjoy reading.|معلمان محلی می‌گویند کمک می‌کند کودکان از خواندن لذت ببرند.''')),
('شروع ارتباط اجتماعی', pairs('''Have you been to this neighbourhood before?|قبلاً به این محله آمده‌ای؟
Not really. I have only just moved here.|راستش نه. تازه به اینجا نقل مکان کرده‌ام.
There is a lovely cafe around the corner.|سر کوچه یک کافه دوست‌داشتنی هست.
Would you like to grab a coffee sometime?|دوست داری یک روز با هم قهوه بخوریم؟''')),
('روایت یک تجربه شخصی', pairs('''I was waiting for the train when an old friend called.|منتظر قطار بودم که یک دوست قدیمی زنگ زد.
We had not spoken for nearly ten years.|تقریباً ده سال بود با هم صحبت نکرده بودیم.
At first, I could hardly believe it was him.|اول به‌سختی باور می‌کردم خودش است.
Looking back, that unexpected call changed my whole day.|حالا که فکر می‌کنم، آن تماس غیرمنتظره کل روزم را عوض کرد.''')),
('ارائه ایده و دلیل', pairs('''A good idea becomes useful when people can act on it.|یک ایده خوب وقتی مفید می‌شود که مردم بتوانند عملی‌اش کنند.
Imagine a city where every street is safe to cross.|شهری را تصور کن که عبور از تمام خیابان‌هایش ایمن باشد.
Small changes can have a measurable impact.|تغییرهای کوچک می‌توانند اثر قابل اندازه‌گیری داشته باشند.
What matters is not only the plan, but also who benefits from it.|نه فقط برنامه، بلکه اینکه چه کسی از آن بهره می‌برد مهم است.''')),
('توضیح تجربه با زبان محاوره', pairs('''I was going to cook, but I ended up ordering food.|می‌خواستم آشپزی کنم اما در نهایت غذا سفارش دادم.
It had been a long day, and I was completely worn out.|روز طولانی‌ای بود و کاملاً خسته شده بودم.
To be honest, I needed a quiet evening.|راستش به یک عصر آرام نیاز داشتم.
Sometimes taking a break is the most sensible choice.|گاهی استراحت کردن منطقی‌ترین انتخاب است.''')),
('روان صحبت کردن بدون ترجمه ذهنی', pairs('''Let me put it another way.|بگذار جور دیگری توضیح بدهم.
I am not saying we should stop trying.|نمی‌گویم باید دست از تلاش برداریم.
What I mean is that we need a different approach.|منظورم این است که به رویکرد دیگری نیاز داریم.
Does that make sense to you?|به نظرت منطقی است؟''')),
('توصیف روشن و دقیق', pairs('''The cottage is small, but it feels surprisingly spacious.|کلبه کوچک است اما به‌طرز شگفت‌آوری جادار به نظر می‌رسد.
There is a narrow path leading to the garden.|مسیر باریکی به باغ منتهی می‌شود.
The view is particularly beautiful in the early morning.|منظره به‌خصوص صبح زود بسیار زیباست.
I would describe the atmosphere as peaceful rather than dull.|فضا را آرام توصیف می‌کنم، نه کسل‌کننده.''')),
('تلفظ و مرز واژه‌ها', pairs('''Could you turn it off, please?|می‌شود لطفاً خاموشش کنی؟
I need a little more time to finish.|برای تمام کردن کمی وقت بیشتر لازم دارم.
Did you see the new shop on the corner?|مغازه جدید سر کوچه را دیدی؟
Say the whole phrase smoothly, not one word at a time.|کل عبارت را روان بگو، نه واژه‌واژه.''')),
('آشنایی با فرهنگ و روایت آمریکایی', pairs('''Our neighbours invited us to a community picnic.|همسایه‌ها ما را به یک پیک‌نیک محلی دعوت کردند.
Everyone brought a dish to share.|همه یک غذا آوردند تا با دیگران تقسیم کنند.
I had never tried homemade cornbread before.|قبلاً نان ذرت خانگی نخورده بودم.
It was a simple way to get to know people.|راه ساده‌ای برای آشنا شدن با مردم بود.''')),
('گفت‌وگوی آهسته در خدمات روزمره', pairs('''Excuse me, where can I find the customer service desk?|ببخشید، میز خدمات مشتریان کجاست؟
It is on the ground floor, next to the entrance.|در طبقه همکف کنار ورودی است.
I would like to exchange this shirt for a larger size.|می‌خواهم این پیراهن را با اندازه بزرگ‌تر عوض کنم.
Do you still have the receipt?|هنوز رسید را دارید؟''')),
('استدلال و تفکر انتقادی', pairs('''It is worth questioning the assumptions behind this claim.|ارزش دارد فرض‌های پشت این ادعا را بررسی کنیم.
The evidence suggests a connection, but not necessarily a cause.|شواهد ارتباطی را نشان می‌دهد اما لزوماً رابطه علّی را نه.
A different explanation might account for the same results.|توضیح دیگری هم ممکن است همین نتایج را توجیه کند.
We should distinguish between what we know and what we infer.|باید میان دانسته‌ها و استنباط‌ها فرق بگذاریم.''')),
('برنامه‌ریزی سفر و طبیعت', pairs('''We are heading out early to avoid the heat.|زود راه می‌افتیم تا از گرما دور بمانیم.
Make sure you bring enough water.|مطمئن شو آب کافی همراه داری.
The track gets steep near the top.|مسیر نزدیک قله شیب‌دار می‌شود.
If the weather changes, we will turn back.|اگر هوا عوض شود، برمی‌گردیم.''')),
('گفت‌وگو در گروه دوستان', pairs('''What do you usually do at the weekend?|آخر هفته معمولاً چه کار می‌کنی؟
I often meet friends, but this week I am visiting my sister.|اغلب دوستانم را می‌بینم اما این هفته به دیدن خواهرم می‌روم.
She has just started a new job.|او تازه کار جدیدی را شروع کرده است.
I am looking forward to hearing all about it.|مشتاقم همه چیز را درباره‌اش بشنوم.''')),
('توضیح خبر بدون پیچیدگی', pairs('''The company announced a new policy on remote work.|شرکت سیاست جدیدی درباره دورکاری اعلام کرد.
Employees will be able to work from home twice a week.|کارکنان می‌توانند دو روز در هفته از خانه کار کنند.
Managers hope the change will improve productivity.|مدیران امیدوارند این تغییر بهره‌وری را بهتر کند.
However, some teams still need to meet in person.|با این حال، بعضی گروه‌ها همچنان باید حضوری دیدار کنند.''')),
('تبدیل فکر به پاسخ کامل', pairs('''One thing I appreciate about my city is its public parks.|یک چیز که در شهرم دوست دارم پارک‌های عمومی آن است.
They give people a place to relax and exercise.|آن‌ها جایی برای استراحت و ورزش به مردم می‌دهند.
For example, I go for a walk there after work.|مثلاً بعد از کار آنجا قدم می‌زنم.
That is why I think green spaces are essential.|برای همین فکر می‌کنم فضای سبز ضروری است.''')),
('ترکیب‌های پرکاربرد و طبیعی', pairs('''I need to make a decision by Friday.|باید تا جمعه تصمیم بگیرم.
Could you give me some advice?|می‌شود کمی راهنمایی‌ام کنی؟
I do not want to miss this opportunity.|نمی‌خواهم این فرصت را از دست بدهم.
Take your time, but do not put it off for too long.|وقت بگذار اما خیلی به تعویقش نینداز.''')),
('شنیدن کلمات متصل', pairs('''What are you going to do after work?|بعد از کار چه کار خواهی کرد؟
I am going to pick up a friend from the station.|قرار است دوستی را از ایستگاه سوار کنم.
Could you let me know when you get there?|وقتی رسیدی می‌شود خبرم کنی؟
Sure, I will send you a message.|حتماً، برایت پیام می‌فرستم.''')),
('تاریخ و کنجکاوی علمی', pairs('''Maps reveal more than the shape of a coastline.|نقشه‌ها چیزی بیش از شکل یک ساحل را نشان می‌دهند.
They also reflect the knowledge and priorities of their makers.|دانش و اولویت‌های سازندگانشان را هم بازتاب می‌دهند.
An empty area on an old map does not mean nobody lived there.|جای خالی در نقشه قدیمی به این معنا نیست که کسی آنجا زندگی نمی‌کرد.
It may simply show what the mapmaker did not know.|شاید فقط نشان دهد نقشه‌کش چه چیزی را نمی‌دانسته است.''')),
('نمایش و درک نیت شخصیت', pairs('''I thought you had already told her the news.|فکر می‌کردم قبلاً خبر را به او گفته‌ای.
I was about to, but she left before I had the chance.|می‌خواستم بگویم اما پیش از اینکه فرصت کنم رفت.
Then we should speak to her together.|پس باید با هم با او صحبت کنیم.
Whatever happens, let us be honest about it.|هر اتفاقی افتاد، درباره‌اش صادق باشیم.''')),
('گفت‌وگوی طبیعی درباره سفر', pairs('''The journey took longer than we had expected.|سفر بیش از آنچه انتظار داشتیم طول کشید.
Still, the scenery made it worthwhile.|با این حال، منظره ارزشش را داشت.
If I went again, I would stay for at least a week.|اگر دوباره بروم، دست‌کم یک هفته می‌مانم.
There is far more to explore than you might think.|جاهای دیدنی خیلی بیشتر از چیزی است که فکر می‌کنی.''')),
('شوخی ملایم و روایت محاوره', pairs('''I managed to forget my umbrella on the only rainy day.|دقیقاً همان روز بارانی چترم را فراموش کردم.
By the time I got home, I was soaking wet.|وقتی به خانه رسیدم کاملاً خیس شده بودم.
My flatmate said I looked as if I had been swimming.|هم‌خانه‌ام گفت انگار شنا کرده بودم.
At least we had something to laugh about.|دست‌کم چیزی برای خندیدن داشتیم.''')),
('مقایسه واژگان دو لهجه', pairs('''I took the lift to the third floor.|با آسانسور به طبقه سوم رفتم.
My American friend calls it an elevator.|دوست آمریکایی‌ام به آن elevator می‌گوید.
We use different words, but we understand each other.|واژه‌های متفاوتی استفاده می‌کنیم اما همدیگر را می‌فهمیم.
Context often makes unfamiliar vocabulary clear.|بافت اغلب واژه‌های ناآشنا را روشن می‌کند.''')),
('نوشتن دقیق و روشن', pairs('''A clear sentence usually has a clear subject.|یک جمله روشن معمولاً فاعل مشخصی دارد.
Remove words that do not add useful information.|کلماتی را که اطلاعات مفیدی اضافه نمی‌کنند حذف کن.
Use a specific example instead of a vague statement.|به‌جای جمله مبهم از مثال مشخص استفاده کن.
Read your paragraph aloud to notice awkward phrasing.|پاراگراف را بلند بخوان تا عبارت‌های نامناسب را پیدا کنی.''')),
('جلسه و توافق حرفه‌ای', pairs('''Before we move on, could we clarify the deadline?|پیش از ادامه، می‌شود مهلت را مشخص کنیم؟
The first draft is due next Thursday.|پیش‌نویس اول باید پنجشنبه آینده آماده شود.
That seems reasonable, provided we receive the data in time.|اگر داده‌ها را به‌موقع بگیریم منطقی است.
Let us confirm the next steps in writing.|بیایید مراحل بعدی را کتبی تأیید کنیم.''')),
('بازتاب و خودارزیابی یادگیری', pairs('''I have become more confident since I started practising daily.|از وقتی هر روز تمرین می‌کنم اعتمادبه‌نفسم بیشتر شده است.
I still make mistakes, but I notice them sooner.|هنوز اشتباه می‌کنم اما زودتر متوجه‌شان می‌شوم.
My next goal is to explain an opinion without stopping.|هدف بعدی‌ام توضیح یک نظر بدون مکث است.
Progress is easier to see when you record small achievements.|وقتی پیشرفت‌های کوچک را ثبت کنی، رشد را بهتر می‌بینی.''')),
('تکرار هدفمند و روانی بیان', pairs('''The first time I heard the phrase, I did not understand it.|اولین بار که عبارت را شنیدم، نفهمیدمش.
After several examples, its meaning became clear.|پس از چند مثال معنایش روشن شد.
Now I can use it in a conversation without thinking too much.|حالا می‌توانم بدون فکر زیاد در گفت‌وگو استفاده‌اش کنم.
Useful repetition includes both listening and speaking.|تکرار مفید هم شنیدن دارد و هم صحبت کردن.''')),
]

PHONETICS = [
('واکه کوتاه و کشیده', '/ɪ/ · /iː/', 'ship / sheep', 'زبان برای /ɪ/ کمی پایین‌تر است؛ /iː/ کشیده‌تر و بسته‌تر است.', pairs('''The ship leaves at six.|کشتی ساعت شش حرکت می‌کند.
I can see three sheep.|سه گوسفند می‌بینم.
Please sit in this seat.|لطفاً روی این صندلی بنشین.''')),
('واکه باز و نیمه‌باز', '/æ/ · /e/', 'bad / bed', 'برای /æ/ دهان بازتر است؛ تفاوت را فقط با بلندتر گفتن نساز.', pairs('''There is a bag on the bed.|کیفی روی تخت است.
That was a bad plan.|آن برنامه بدی بود.
Put the red pen in the bag.|خودکار قرمز را در کیف بگذار.''')),
('واکه گرد کوتاه و بلند', '/ʊ/ · /uː/', 'full / fool', 'در /ʊ/ لب‌ها گرد اما راحت هستند؛ در /uː/ گردی و کشیدگی بیشتر می‌شود.', pairs('''The room is full.|اتاق پر است.
Put the book near the blue cup.|کتاب را کنار فنجان آبی بگذار.
The pool looks cool.|استخر خنک به نظر می‌رسد.''')),
('صدای دندانی بی‌صدا', '/θ/', 'thin / tin', 'نوک زبان کمی بین دندان‌ها؛ هوا پیوسته و بدون لرزش گلو خارج شود.', pairs('''I think three tickets are enough.|فکر می‌کنم سه بلیت کافی است.
Thank you for everything.|برای همه چیز ممنون.
The path is thin and steep.|مسیر باریک و شیب‌دار است.''')),
('صدای دندانی صدادار', '/ð/', 'then / den', 'جای زبان مثل /θ/ است ولی گلو می‌لرزد؛ آن را به د تبدیل نکن.', pairs('''They live there with their mother.|آن‌ها با مادرشان آنجا زندگی می‌کنند.
This is better than that.|این بهتر از آن است.
The weather is warmer today.|امروز هوا گرم‌تر است.''')),
('تفاوت لب و دندان', '/v/ · /w/', 'vine / wine', 'در /v/ دندان بالایی لب پایین را لمس می‌کند؛ برای /w/ لب‌ها گرد می‌شوند.', pairs('''We waited for the van.|منتظر ون ماندیم.
The view was wonderful.|منظره فوق‌العاده بود.
I visited a village last week.|هفته گذشته از روستایی دیدن کردم.''')),
('لبی بی‌صدا و صدادار', '/p/ · /b/', 'pat / bat', 'برای /p/ در آغاز هجای تکیه‌دار خروج هوا بیشتر است؛ /b/ صدادار است.', pairs('''Please bring a blue pen.|لطفاً خودکار آبی بیاور.
Put the bag beside the plate.|کیف را کنار بشقاب بگذار.
The bus stops near the park.|اتوبوس نزدیک پارک می‌ایستد.''')),
('سایشی لبی', '/f/ · /v/', 'fan / van', 'محل تماس یکسان است؛ /f/ بدون لرزش گلو و /v/ با لرزش است.', pairs('''Five friends visited us.|پنج دوست به دیدن ما آمدند.
The fan is very fast.|پنکه خیلی تند است.
I found a favourite video.|ویدیوی محبوبی پیدا کردم.''')),
('سایشی و انفجاری', '/ʃ/ · /tʃ/', 'share / chair', 'برای /tʃ/ ابتدا راه هوا لحظه‌ای بسته می‌شود؛ /ʃ/ پیوسته است.', pairs('''Choose the cheaper chair.|صندلی ارزان‌تر را انتخاب کن.
She shared a short story.|او داستان کوتاهی تعریف کرد.
The shop sells chocolate.|مغازه شکلات می‌فروشد.''')),
('صدای ر و ل', '/r/ · /l/', 'right / light', 'در /l/ نوک زبان پشت دندان بالا قرار می‌گیرد؛ در /r/ تماس کامل نداشته باشد.', pairs('''Turn right at the light.|کنار چراغ به راست بپیچ.
The road is really long.|جاده واقعاً طولانی است.
Laura likes red roses.|لورا گل رز قرمز دوست دارد.''')),
('پایان جمع بی‌صدا', '/s/', 'books / book', 'بعد از صامت بی‌صدا، جمع معمولاً /s/ است؛ هجای اضافه نگذار.', pairs('''The books are on the desks.|کتاب‌ها روی میزها هستند.
She likes long walks.|او پیاده‌روی طولانی دوست دارد.
Two cups and three plates, please.|دو فنجان و سه بشقاب، لطفاً.''')),
('پایان جمع صدادار', '/z/', 'bags / bag', 'بعد از واکه یا بیشتر صامت‌های صدادار، جمع /z/ است.', pairs('''The bags are near the doors.|کیف‌ها نزدیک درها هستند.
My friends live in different towns.|دوستانم در شهرهای مختلف زندگی می‌کنند.
Those rooms have large windows.|آن اتاق‌ها پنجره‌های بزرگ دارند.''')),
('جمع با هجای اضافه', '/ɪz/', 'watches / watch', 'بعد از صداهای سوتی و شبیه ش، جمع یک هجا اضافه می‌کند.', pairs('''She watches the buses pass.|او عبور اتوبوس‌ها را تماشا می‌کند.
There are three boxes of oranges.|سه جعبه پرتقال هست.
He washes the dishes every evening.|او هر عصر ظرف‌ها را می‌شوید.''')),
('گذشته با پایان ت', '/t/', 'worked / work', 'بعد از صامت بی‌صدا به‌جز /t/، ed معمولاً /t/ است؛ هجا اضافه نکن.', pairs('''I worked late and walked home.|تا دیر وقت کار کردم و پیاده به خانه رفتم.
She helped me finish the task.|او کمکم کرد کار را تمام کنم.
We watched a film last night.|دیشب فیلمی تماشا کردیم.''')),
('گذشته با پایان د', '/d/', 'played / play', 'بعد از صدای صدادار به‌جز /d/، ed معمولاً /d/ است.', pairs('''We played outside and enjoyed the weather.|بیرون بازی کردیم و از هوا لذت بردیم.
He called while I was travelling.|وقتی در سفر بودم زنگ زد.
They cleaned the room and opened the windows.|اتاق را تمیز کردند و پنجره‌ها را باز کردند.''')),
('گذشته با هجای اضافه', '/ɪd/', 'wanted / want', 'فقط پس از /t/ و /d/، ed یک هجای اضافه دارد.', pairs('''I wanted to leave, but I waited.|می‌خواستم بروم اما منتظر ماندم.
She needed a printed ticket.|او به بلیت چاپی نیاز داشت.
We started when everyone had arrived.|وقتی همه رسیدند شروع کردیم.''')),
('واکه خنثی', '/ə/', 'about / əˈbaʊt', 'هجای بی‌تکیه سبک است؛ schwa را به واکه قوی فارسی تبدیل نکن.', pairs('''I would like a cup of tea.|یک فنجان چای می‌خواهم.
We talked about the problem.|درباره مشکل صحبت کردیم.
Can you send it to me?|می‌شود برایم بفرستی؟''')),
('واکه مرکب ای', '/eɪ/', 'late / let', 'از واکه میانی به سمت /ɪ/ حرکت کن؛ صدا یک هجا باقی می‌ماند.', pairs('''The train was late again.|قطار دوباره دیر رسید.
Please wait at the main gate.|لطفاً کنار در اصلی منتظر بمان.
They made a cake on Saturday.|شنبه کیک درست کردند.''')),
('واکه مرکب آی', '/aɪ/', 'ride / red', 'از دهان باز به سمت /ɪ/ حرکت کن، بدون افزودن یک هجای جدا.', pairs('''I might arrive at five.|ممکن است ساعت پنج برسم.
The bright light hurt my eyes.|نور شدید چشم‌هایم را اذیت کرد.
Try to find the right size.|سعی کن اندازه مناسب را پیدا کنی.''')),
('واکه مرکب آو', '/aʊ/', 'now / no', 'دهان از باز به گرد حرکت می‌کند؛ now و no را یکی نگو.', pairs('''Our house is outside the town.|خانه ما بیرون شهر است.
How about going out now?|نظرت چیست همین حالا بیرون برویم؟
The sound was surprisingly loud.|صدا به‌طرز عجیبی بلند بود.''')),
('تکیه اسم و فعل', '/ˈrekɔːd/ · /rɪˈkɔːd/', 'record: اسم / فعل', 'در اسم record تکیه اول و در فعل تکیه دوم است؛ جمله تعیین‌کننده است.', pairs('''I want to record my voice.|می‌خواهم صدایم را ضبط کنم.
Keep a record of your progress.|پیشرفتت را ثبت کن.
They will present the results tomorrow.|فردا نتایج را ارائه می‌کنند.''')),
('تکیه واژه چندهجایی', '/ˈkʌmftəbəl/', 'comfortable', 'هجای قوی را پیدا کن و هجاهای دیگر را سبک نگه دار؛ شکل رایج سه‌هجایی است.', pairs('''This chair is very comfortable.|این صندلی خیلی راحت است.
That is an interesting question.|آن سؤال جالبی است.
The temperature changed suddenly.|دما ناگهان تغییر کرد.''')),
('اتصال صامت به واکه', 'linking', 'turn it / turnit', 'صامت پایان را به واکه آغاز واژه بعد وصل کن؛ بین دو واژه مکث نگذار.', pairs('''Turn it off before you leave.|پیش از رفتن خاموشش کن.
Pick it up and put it away.|بردار و سر جایش بگذار.
I found out about it yesterday.|دیروز از آن باخبر شدم.''')),
('تکیه معنایی جمله', 'sentence stress', 'YOU / me', 'واژه مهم را برجسته کن؛ تغییر تکیه می‌تواند معنی ضمنی جمله را عوض کند.', pairs('''I asked you, not your brother.|از تو پرسیدم، نه برادرت.
We need two tickets, not three.|دو بلیت می‌خواهیم، نه سه تا.
She called yesterday, not today.|دیروز زنگ زد، نه امروز.''')),
('آهنگ پرسش بله یا خیر', 'rising intonation', 'Are you ready?', 'در پرسش خنثی بله یا خیر، پایان معمولاً بالا می‌رود؛ احساس و بافت هم اثر دارند.', pairs('''Are you ready to order?|آماده سفارش دادن هستید؟
Would you like some water?|کمی آب میل دارید؟
Can we meet on Monday?|می‌توانیم دوشنبه دیدار کنیم؟''')),
('آهنگ پرسش اطلاعاتی', 'falling intonation', 'Where is it?', 'در پرسش اطلاعاتی خنثی، پایان معمولاً افت دارد؛ همه پرسش‌ها را صعودی نگو.', pairs('''Where did you put the keys?|کلیدها را کجا گذاشتی؟
What time does the shop close?|مغازه چه ساعتی بسته می‌شود؟
How long have you lived here?|چه مدت است اینجا زندگی می‌کنی؟''')),
('گروه‌بندی معنایی', 'thought groups', 'pause / meaning', 'در مرز معنا مکث کوتاه بگذار؛ وسط گروه اسم یا عبارت فعلی جمله را نشکن.', pairs('''After the meeting, we went for a walk.|بعد از جلسه، برای قدم زدن رفتیم.
If it rains, we will stay inside.|اگر باران بیاید، داخل می‌مانیم.
To be honest, I had forgotten about it.|راستش فراموشش کرده بودم.''')),
('خوشه صامت آغازین', '/str/ · /spl/', 'street / sitreet', 'پیش از خوشه یا میان صامت‌ها واکه اضافی نگذار؛ آهسته به هم وصلشان کن.', pairs('''The street is straight and quiet.|خیابان مستقیم و آرام است.
Please split the bill between us.|لطفاً صورت‌حساب را بین ما تقسیم کن.
She speaks clearly and confidently.|او روشن و بااعتمادبه‌نفس صحبت می‌کند.''')),
('خوشه صامت پایانی', '/kst/ · /mpt/', 'next / neks', 'صامت‌های پایانی را حذف نکن؛ وضوح مهم‌تر از سریع گفتن است.', pairs('''The next train arrives at six.|قطار بعدی ساعت شش می‌رسد.
I sent the text last night.|دیشب پیام را فرستادم.
We helped our friends move.|به دوستانمان برای جابه‌جایی کمک کردیم.''')),
('تفاوت ت آمریکایی و بریتانیایی', '/t/ · /ɾ/', 'water / better', 'در بسیاری از لهجه‌های آمریکایی t میان واکه‌ها ضربه‌ای است؛ شکل بریتانیایی هم درست است.', pairs('''The water tastes better here.|آب اینجا مزه بهتری دارد.
I wrote a little letter.|نامه کوچکی نوشتم.
Let us meet at the city centre.|بیایید در مرکز شهر دیدار کنیم.''')),
]

SCENARIOS = [
('airport', 'فرودگاه و تغییر گیت', 'A2-B1', pairs('''May I see your boarding pass?|می‌شود کارت پروازتان را ببینم؟|Here it is. Which gate should I go to?|بفرمایید. باید به کدام گیت بروم؟
Your flight now leaves from gate twelve.|پروازتان حالا از گیت دوازده انجام می‌شود.|Has the departure time changed as well?|زمان پرواز هم عوض شده است؟
It is delayed by thirty minutes.|سی دقیقه تأخیر دارد.|Thank you. Where can I wait?|ممنون. کجا می‌توانم منتظر بمانم؟
There are seats beside the gate.|کنار گیت صندلی هست.|Great, I will wait there.|عالی است، آنجا منتظر می‌مانم.''')),
('pharmacy', 'داروخانه و پرسیدن روش مصرف', 'A2-B1', pairs('''How can I help you today?|امروز چگونه کمکتان کنم؟|I would like to speak to the pharmacist.|می‌خواهم با داروساز صحبت کنم.
Is this about a prescription?|درباره نسخه است؟|Yes, could you explain the instructions?|بله، می‌شود دستور مصرف را توضیح بدهید؟
Please follow the instructions on the label.|لطفاً دستور روی برچسب را دنبال کنید.|Does it say whether to take it with food?|نوشته که همراه غذا مصرف شود یا نه؟
Let me check that with the pharmacist.|بگذارید با داروساز بررسی کنم.|Thank you. I will wait for their advice.|ممنون، منتظر راهنمایی ایشان می‌مانم.''')),
('refund', 'پیگیری کالای معیوب', 'B1-B2', pairs('''What seems to be the problem?|مشکل چیست؟|The headphones stopped working after two days.|هدفون بعد از دو روز از کار افتاد.
Do you have your receipt?|رسید دارید؟|Yes, I have the digital receipt on my phone.|بله، رسید دیجیتال در تلفنم هست.
Would you prefer a replacement or a refund?|تعویض می‌خواهید یا بازپرداخت؟|I would prefer a refund, if possible.|اگر ممکن باشد بازپرداخت را ترجیح می‌دهم.
We can return the money to your card.|می‌توانیم پول را به کارتتان برگردانیم.|Could you tell me how long that usually takes?|می‌شود بگویید معمولاً چقدر زمان می‌برد؟''')),
('directions', 'پرسیدن مسیر در شهر', 'A1-A2', pairs('''Are you looking for something?|دنبال چیزی می‌گردید؟|Yes, where is the nearest station?|بله، نزدیک‌ترین ایستگاه کجاست؟
Go straight and turn left at the bank.|مستقیم بروید و کنار بانک به چپ بپیچید.|Is it far from here?|از اینجا دور است؟
It is about a ten-minute walk.|حدود ده دقیقه پیاده‌روی است.|Can I walk there safely?|می‌توانم با خیال راحت پیاده بروم؟
Yes, there is a footpath all the way.|بله، در تمام مسیر پیاده‌رو هست.|Thank you for your help.|ممنون از کمکتان.''')),
('restaurant', 'سفارش غذا و حساسیت غذایی', 'A2-B1', pairs('''Are you ready to order?|آماده سفارش هستید؟|Could I ask about the ingredients first?|می‌شود اول درباره مواد تشکیل‌دهنده بپرسم؟
Of course. What would you like to know?|البته. چه چیزی می‌خواهید بدانید؟|Does this dish contain peanuts?|این غذا بادام‌زمینی دارد؟
I will check with the kitchen.|با آشپزخانه بررسی می‌کنم.|Thank you. I have a peanut allergy.|ممنون. به بادام‌زمینی حساسیت دارم.
The chef will come and speak to you.|آشپز می‌آید با شما صحبت کند.|I appreciate it. I will wait before ordering.|ممنونم. پیش از سفارش منتظر می‌مانم.''')),
('taxi', 'هماهنگی مقصد تاکسی', 'A1-A2', pairs('''Where would you like to go?|کجا می‌خواهید بروید؟|To the central station, please.|به ایستگاه مرکزی، لطفاً.
Would you like the main entrance?|ورودی اصلی را می‌خواهید؟|Yes, near the ticket office.|بله، نزدیک باجه بلیت.
The journey should take twenty minutes.|سفر باید بیست دقیقه طول بکشد.|How much will it cost approximately?|تقریباً چقدر هزینه دارد؟
About fifteen pounds, depending on traffic.|بسته به ترافیک حدود پانزده پوند.|That is fine. Thank you.|خوب است. ممنون.''')),
('interview', 'مصاحبه شغلی و مثال مشخص', 'B2-C1', pairs('''Tell me about a challenge you faced at work.|از چالشی که در کار داشتید بگویید.|Our team once had to deliver a project with limited time.|گروهمان یک بار باید پروژه‌ای را در زمان محدود تحویل می‌داد.
How did you respond?|چطور عمل کردید؟|I broke the work into smaller tasks and clarified priorities.|کار را به وظایف کوچک‌تر تقسیم کردم و اولویت‌ها را روشن کردم.
What was the outcome?|نتیجه چه بود؟|We delivered the essential features on time.|بخش‌های ضروری را به‌موقع تحویل دادیم.
What did you learn from that experience?|از آن تجربه چه یاد گرفتید؟|Clear communication matters as much as technical skill.|ارتباط روشن به اندازه مهارت فنی مهم است.''')),
('deadline', 'مذاکره برای مهلت واقعی', 'B2-C1', pairs('''Can the report be ready by tomorrow?|گزارش می‌تواند تا فردا آماده شود؟|I can finish the summary, but the full analysis needs longer.|خلاصه را تمام می‌کنم اما تحلیل کامل زمان بیشتری می‌خواهد.
What is holding it up?|چه چیزی عقبش انداخته است؟|We are still waiting for the final figures.|هنوز منتظر ارقام نهایی هستیم.
When could you deliver the complete version?|نسخه کامل را چه زمانی می‌توانید تحویل دهید؟|Friday would be realistic if the figures arrive today.|اگر ارقام امروز برسند، جمعه واقع‌بینانه است.
Let us agree on Friday, then.|پس روی جمعه توافق کنیم.|Thank you. I will send a progress update tomorrow.|ممنون. فردا گزارش پیشرفت می‌فرستم.''')),
('rental', 'بازدید خانه اجاره‌ای', 'B1-B2', pairs('''What would you like to know about the flat?|درباره آپارتمان چه می‌خواهید بدانید؟|Are any bills included in the rent?|آیا هزینه‌ای در اجاره حساب شده است؟
Water is included, but electricity is separate.|آب حساب شده اما برق جداست.|How long is the minimum contract?|حداقل مدت قرارداد چقدر است؟
The initial contract is for twelve months.|قرارداد اولیه دوازده‌ماهه است.|Could I read the terms before making a decision?|پیش از تصمیم می‌شود شرایط را بخوانم؟
Certainly. I can email them to you.|حتماً. می‌توانم ایمیل کنم.|That would be helpful. Thank you.|خیلی مفید است. ممنون.''')),
('bank', 'پرسیدن هزینه خدمات بانکی', 'B1-B2', pairs('''What kind of account are you interested in?|به چه نوع حسابی علاقه دارید؟|I am looking for an account with no monthly fee.|دنبال حسابی بدون هزینه ماهانه هستم.
Do you need international transfers?|به انتقال بین‌المللی نیاز دارید؟|Occasionally. What are the charges?|گاهی. هزینه‌ها چقدر است؟
The charge depends on the destination.|هزینه به مقصد بستگی دارد.|Could you show me the fee schedule?|می‌شود جدول هزینه‌ها را نشان بدهید؟
Of course. Here is a printed copy.|البته. این نسخه چاپی است.|I will review it before choosing an account.|پیش از انتخاب حساب بررسی‌اش می‌کنم.''')),
('appointment', 'تغییر وقت ملاقات', 'A2-B1', pairs('''You have an appointment at ten on Tuesday.|سه‌شنبه ساعت ده وقت دارید.|Could I move it to a later time?|می‌توانم به ساعت دیرتری تغییرش بدهم؟
We have a slot at three in the afternoon.|ساعت سه بعدازظهر وقت داریم.|That works for me. Is it on the same day?|برایم مناسب است. همان روز است؟
Yes, Tuesday at three.|بله، سه‌شنبه ساعت سه.|Could you send me a confirmation?|می‌شود تأییدیه برایم بفرستید؟
You will receive a message shortly.|به‌زودی پیامی دریافت می‌کنید.|Thank you for arranging that.|ممنون که هماهنگ کردید.''')),
('delivery', 'پیگیری بسته نرسیده', 'B1-B2', pairs('''How can I assist you with your order?|چگونه درباره سفارشتان کمک کنم؟|My parcel is marked as delivered, but I have not received it.|بسته تحویل‌شده ثبت شده اما دریافتش نکرده‌ام.
Have you checked with your neighbours?|از همسایه‌ها پرسیده‌اید؟|Yes, and none of them has it.|بله و دست هیچ‌کدام نیست.
Could you confirm the delivery address?|می‌شود نشانی تحویل را تأیید کنید؟|The address on the order is correct.|نشانی روی سفارش درست است.
I will open an investigation with the courier.|با شرکت حمل پیگیری می‌کنم.|Please send me the reference number.|لطفاً شماره پیگیری را برایم بفرستید.''')),
('networking', 'آشنایی حرفه‌ای در رویداد', 'B1-B2', pairs('''What brought you to this event?|چه چیزی شما را به این رویداد آورد؟|I am interested in meeting people who work in design.|علاقه دارم با فعالان طراحی آشنا شوم.
What sort of projects do you work on?|روی چه نوع پروژه‌هایی کار می‌کنید؟|Mostly educational apps and interactive websites.|بیشتر برنامه‌های آموزشی و وب‌سایت‌های تعاملی.
That sounds interesting. Are you working on anything new?|جالب است. روی چیز تازه‌ای کار می‌کنید؟|Yes, a language-learning tool focused on speaking.|بله، ابزار یادگیری زبان با تمرکز بر گفتار.
Shall we exchange contact details?|اطلاعات تماس را ردوبدل کنیم؟|Certainly. It was good to meet you.|حتماً. از آشنایی با شما خوشحال شدم.''')),
('study', 'برنامه مطالعه گروهی', 'A2-B1', pairs('''When shall we study together?|چه زمانی با هم درس بخوانیم؟|How about Wednesday afternoon?|چهارشنبه بعدازظهر چطور است؟
I have a class until four.|تا ساعت چهار کلاس دارم.|Then let us meet at half past four.|پس ساعت چهار و نیم دیدار کنیم.
What should we work on first?|اول روی چه چیزی کار کنیم؟|I would like to practise the speaking questions.|می‌خواهم سؤال‌های گفتاری را تمرین کنم.
Good idea. I will bring my notes.|فکر خوبی است. یادداشت‌هایم را می‌آورم.|Great, I will bring a few examples.|عالی است، چند مثال می‌آورم.''')),
('museum', 'بازدید موزه و راهنمای صوتی', 'A2-B1', pairs('''Would you like a ticket for the main exhibition?|بلیت نمایشگاه اصلی می‌خواهید؟|Yes, and is an audio guide available?|بله، راهنمای صوتی هم هست؟
It is available in several languages.|به چند زبان موجود است.|Does it include English?|انگلیسی هم دارد؟
Yes. You can collect it at the desk.|بله. می‌توانید از میز دریافتش کنید.|How long does the exhibition usually take?|بازدید معمولاً چقدر زمان می‌برد؟
Most visitors spend about an hour.|بیشتر بازدیدکنندگان حدود یک ساعت می‌مانند.|Thank you. I will start with the first gallery.|ممنون. از سالن اول شروع می‌کنم.''')),
('train', 'تغییر بلیت قطار', 'B1-B2', pairs('''What would you like to change?|چه چیزی را می‌خواهید تغییر دهید؟|I need to travel on Friday instead of Thursday.|باید به‌جای پنجشنبه جمعه سفر کنم.
Is your ticket flexible?|بلیتتان قابل تغییر است؟|I am not sure. Could you check the conditions?|مطمئن نیستم. می‌شود شرایط را بررسی کنید؟
There may be a difference in price.|ممکن است تفاوت قیمت داشته باشد.|Please tell me the total before making the change.|لطفاً پیش از تغییر، مبلغ کل را بگویید.
The additional cost is eight pounds.|هزینه اضافی هشت پوند است.|That is acceptable. Please go ahead.|قابل قبول است. لطفاً انجام دهید.''')),
('lost', 'گزارش کیف گمشده', 'A2-B1', pairs('''Can you describe the item you lost?|می‌توانید وسیله گمشده را توصیف کنید؟|It is a small black backpack with a red zip.|کوله‌پشتی سیاه کوچکی با زیپ قرمز است.
Where did you last see it?|آخرین بار کجا دیدیدش؟|On the bus, beside my seat.|در اتوبوس، کنار صندلی‌ام.
Was there anything distinctive inside?|چیز مشخصی داخلش بود؟|A blue notebook with my name on the cover.|دفتر آبی با نامم روی جلد.
Please leave a contact number.|لطفاً شماره تماس بگذارید.|Of course. Could I have a reference number too?|حتماً. می‌شود شماره پیگیری هم بگیرم؟''')),
('presentation', 'پاسخ به سؤال در ارائه', 'B2-C1', pairs('''Could you explain what this chart shows?|می‌شود توضیح دهید نمودار چه چیزی را نشان می‌دهد؟|It compares the results before and after the change.|نتایج پیش و پس از تغییر را مقایسه می‌کند.
Does that prove the change caused the improvement?|ثابت می‌کند تغییر باعث بهبود شده است؟|Not on its own. Other factors may have contributed.|به‌تنهایی نه. عوامل دیگری هم ممکن است نقش داشته باشند.
What further information would you need?|به چه اطلاعات دیگری نیاز دارید؟|A comparison group and a longer observation period.|گروه مقایسه و دوره مشاهده طولانی‌تر.
Thank you for clarifying that.|ممنون که روشن کردید.|Thank you for raising an important question.|ممنون که سؤال مهمی مطرح کردید.''')),
('neighbour', 'درخواست محترمانه کاهش سروصدا', 'B1-B2', pairs('''Is everything all right?|همه چیز خوب است؟|I wanted to ask about the noise late at night.|می‌خواستم درباره سروصدای آخر شب صحبت کنم.
I did not realise you could hear it.|نمی‌دانستم می‌توانید بشنویدش.|The walls are quite thin, so it carries through.|دیوارها نازک‌اند و صدا منتقل می‌شود.
What time would be better for you?|چه زمانی برایتان بهتر است؟|Could you keep it down after ten, please?|می‌شود بعد از ده صدا را کمتر کنید؟
Of course. Thanks for telling me.|البته. ممنون که گفتید.|I appreciate your understanding.|از درکتان ممنونم.''')),
('volunteer', 'ثبت‌نام کار داوطلبانه', 'A2-B1', pairs('''Have you volunteered with us before?|قبلاً با ما داوطلبانه کار کرده‌اید؟|No, but I would like to help.|نه اما دوست دارم کمک کنم.
What days are you available?|چه روزهایی وقت دارید؟|I am free on Saturday mornings.|صبح‌های شنبه آزادم.
Would you prefer sorting books or welcoming visitors?|مرتب کردن کتاب یا استقبال از بازدیدکننده را ترجیح می‌دهید؟|I would enjoy welcoming visitors.|از استقبال بازدیدکنندگان لذت می‌برم.
We provide a short introduction before you start.|پیش از شروع آموزش کوتاهی می‌دهیم.|That sounds helpful. When should I arrive?|خوب است. چه زمانی بیایم؟''')),
('opinion', 'بیان نظر با پذیرش دیدگاه دیگر', 'B2-C1', pairs('''Do you think everyone should work from home?|فکر می‌کنید همه باید از خانه کار کنند؟|I think flexibility is useful, but it depends on the role.|انعطاف مفید است اما به نوع کار بستگی دارد.
Some people say it weakens teamwork.|بعضی می‌گویند کار تیمی را ضعیف می‌کند.|That is a fair concern, especially for new employees.|نگرانی قابل قبولی است، مخصوصاً برای کارکنان تازه.
So what would you recommend?|پس چه توصیه می‌کنید؟|A mixed approach with clear expectations and regular meetings.|رویکرد ترکیبی با انتظارات روشن و جلسات منظم.
Could that work for a small team?|برای گروه کوچک هم جواب می‌دهد؟|Possibly, provided the team reviews what is working.|شاید، به شرطی که گروه روش‌های مؤثر را بررسی کند.''')),
('repair', 'گزارش مشکل به تعمیرکار', 'B1-B2', pairs('''When did the problem start?|مشکل از چه زمانی شروع شد؟|The washing machine began making a loud noise yesterday.|ماشین لباس‌شویی دیروز صدای بلندی پیدا کرد.
Does it happen throughout the cycle?|در تمام چرخه اتفاق می‌افتد؟|No, only when it starts spinning.|نه، فقط وقتی شروع به چرخیدن می‌کند.
Have you used it since then?|از آن زمان استفاده‌اش کرده‌اید؟|No, I stopped using it and switched it off.|نه، استفاده را متوقف و خاموشش کردم.
I can arrange a visit tomorrow.|می‌توانم برای فردا بازدید هماهنگ کنم.|Could you confirm the call-out fee first?|می‌شود اول هزینه بازدید را مشخص کنید؟''')),
('gym', 'پرسیدن شرایط عضویت باشگاه', 'A2-B1', pairs('''Are you interested in a membership?|به عضویت علاقه دارید؟|Yes, could you explain the different options?|بله، می‌شود گزینه‌ها را توضیح دهید؟
We offer monthly and annual plans.|برنامه ماهانه و سالانه داریم.|Can I try a session before joining?|پیش از عضویت می‌توانم یک جلسه امتحان کنم؟
You can book an introductory session.|می‌توانید جلسه آشنایی رزرو کنید.|Are the classes included in the monthly fee?|کلاس‌ها در هزینه ماهانه حساب شده‌اند؟
Most classes are included, but some cost extra.|بیشتر کلاس‌ها بله اما بعضی هزینه جدا دارند.|Please show me which ones have an extra charge.|لطفاً نشان بدهید کدام‌ها هزینه اضافه دارند.''')),
('remote', 'رفع ابهام در جلسه آنلاین', 'B1-B2', pairs('''Can everyone hear me clearly?|همه صدایم را واضح می‌شنوند؟|Your audio is breaking up a little.|صدایتان کمی قطع و وصل می‌شود.
Is it better now?|حالا بهتر است؟|Yes, but could you repeat the last point?|بله اما می‌شود نکته آخر را تکرار کنید؟
We need to review the proposal before Friday.|باید پیش از جمعه پیشنهاد را بررسی کنیم.|Does that include the budget section?|بخش بودجه را هم شامل می‌شود؟
Yes, please review that as well.|بله، آن را هم بررسی کنید.|Understood. I will add my comments by Thursday.|متوجه شدم. تا پنجشنبه نظرهایم را اضافه می‌کنم.''')),
]

def episode(eid, title, cefr, accent, spoken, vocab, phrases, description, tags):
    time = 0.0
    segments = []
    for i, (en, fa) in enumerate(spoken):
        start = round(time + 0.2, 2)
        tokens = en.split()
        cursor = start
        words = []
        for token in tokens:
            end = round(cursor + max(0.22, len(token) * 0.045), 2)
            words.append({'w': token, 's': round(cursor, 2), 'e': end})
            cursor = end
        segments.append({'id': f'{eid}-{i+1}', 'start': start, 'end': cursor, 'text': en, 'fa': fa, 'words': words})
        time = cursor + 0.35
    return {'id': eid, 'title': title, 'titleFa': title, 'subtitle': 'درس اختصاصی · متن، ترجمه و تمرین', 'category': 'conversation', 'level': 'beginner' if cefr in ('A1-A2', 'A2-B1') else 'advanced' if cefr in ('C1', 'C2', 'B2-C1') else 'intermediate', 'cefr': cefr, 'accent': accent, 'duration': round(time, 2), 'audio': '', 'ttsOnly': True, 'source': 'espresso-original', 'sourceUrl': '', 'origin': 'ai', 'reviewed': False, 'reviewStatus': 'awaiting-human-review', 'descriptionFa': description, 'tags': tags, 'peaks': [], 'segments': segments, 'vocab': vocab, 'phrases': phrases}

def main():
    episodes = [e for e in load('episodes') if not e['id'].startswith(('study-podcast-', 'practice-scene-', 'pronunciation-lab-'))]
    podcasts = load('podcasts')
    drills = [d for d in load('conversations') if not d['id'].startswith('phonetics-')]
    scenarios = [s for s in load('scenarios') if not s['id'].startswith('practice-')]
    assert len(podcasts) == len(PODCAST_TOPICS) == 29
    for i, (podcast, (title, samples)) in enumerate(zip(podcasts, PODCAST_TOPICS)):
        eid = f'study-podcast-{i+1:02d}'
        cefr = {'beginner':'A2-B1', 'intermediate':'B1-B2', 'advanced':'B2-C1'}[podcast['level']]
        accent = 'gb' if podcast['accent'] == 'British' else 'us' if podcast['accent'] == 'American' else 'mixed'
        steps = [f'پیش از شنیدن {podcast["name"]}، عنوان قسمت را بخوان و سه واژه‌ای را که احتمال می‌دهی بشنوی بنویس.', f'یک بار بدون متن گوش بده؛ موضوع «{title}» را با محتوای واقعی قسمت مقایسه کن و فقط ایده اصلی را یادداشت کن.', 'بار دوم یک بخش ۲۰ تا ۴۰ ثانیه‌ای را انتخاب کن. واژه‌های شنیده‌شده را بنویس و در صورت وجود، با متن رسمی مقایسه کن.', 'یک عبارت کاربردی را با مکث تکرار کن؛ سپس همراه گوینده سایه‌خوانی کن. ریتم مهم‌تر از سرعت است.', 'نمونه اختصاصی این برنامه را باز کن، ترجمه و عبارت‌ها را بخوان و آزمون را انجام بده. این متن، متن قسمت رسمی پادکست نیست.', 'بدون نگاه به متن، در سه جمله انگلیسی موضوع قسمت واقعی را خلاصه کن؛ فردا همان عبارت‌ها را دوباره مرور کن.']
        podcast['lessonIds'] = [eid]
        podcast['studyStepsFa'] = steps
        coaching = pairs('''Listen once for the main idea before focusing on individual words.|پیش از توجه به تک‌تک کلمه‌ها یک بار برای فهم ایده اصلی گوش بده.
Notice which words carry the main information in each sentence.|توجه کن کدام واژه‌ها اطلاعات اصلی هر جمله را منتقل می‌کنند.
Repeat one short phrase, then say the whole sentence smoothly.|یک عبارت کوتاه را تکرار کن، بعد کل جمله را روان بگو.
Give your own example using one expression from the dialogue.|با یکی از عبارت‌های گفت‌وگو مثال شخصی خودت را بساز.''')
        spoken = samples + coaching
        vocab = [{'term': 'main idea', 'fa': 'ایده اصلی', 'example': coaching[0][0]}, {'term': 'expression', 'fa': 'عبارت', 'example': coaching[3][0]}, {'term': 'smoothly', 'fa': 'روان', 'example': coaching[2][0]}]
        phrases = [{'en': en, 'fa': fa, 'note': 'ابتدا جمله را در بافت بفهم؛ سپس با تغییر یک جزئیات مثال شخصی بساز.'} for en, fa in samples]
        episodes.append(episode(eid, title, cefr, accent, spoken, vocab, phrases, f'مسیر آموزشی همراه {podcast["name"]}. متن و تمرین‌ها اختصاصی برنامه هستند و به پادکست یا گوینده اصلی منتسب نیستند. فایل رسمی از وب‌سایت صاحب اثر باز می‌شود. هدف: شنیدن ایده اصلی، عبارت‌برداری و خلاصه‌گویی. زمان‌بندی صدای مصنوعی تقریبی است.', ['podcast-study', podcast['name'], 'شنیدن فعال']))
    for i, (focus, ipa, contrast, tip, samples) in enumerate(PHONETICS):
        for j, (en, fa) in enumerate(samples):
            drills.append({'id': f'phonetics-{i+1:02d}-{j+1}', 'topic': 'pronunciation-lab', 'topicFa': 'آزمایشگاه تلفظ', 'titleFa': f'{focus} · تمرین {j+1}', 'cefr': 'A2' if i < 20 else 'B1', 'accent': 'us' if i == 29 else 'gb', 'settingFa': f'تکرار هدفمند: {focus}. ابتدا آهسته، سپس با ریتم جمله.', 'line': 'Listen carefully, then repeat the sentence.', 'lineFa': 'با دقت گوش بده، سپس جمله را تکرار کن.', 'reply': en, 'replyFa': fa, 'tipFa': tip, 'focus': focus, 'ipa': ipa, 'contrast': contrast, 'practiceStepsFa': ['جمله نمونه را بشنو و معنایش را بخوان.', f'صدای هدف یا الگوی «{ipa}» را جدا تمرین کن؛ به تفاوت «{contrast}» توجه کن.', 'جمله را با سرعت کم تکرار کن؛ سپس همراه صدای نمونه سایه‌خوانی کن.', 'میکروفون را بزن و بگو. امتیاز فقط تطبیق واژه‌های تشخیص‌داده‌شده است، نه اندازه‌گیری تخصصی واج‌ها.']})
        eid = f'pronunciation-lab-{i+1:02d}'
        spoken = [(en, fa) for en, fa in samples] + [('Listen to the sentence, pause, and repeat it.', 'جمله را بشنو، مکث کن و تکرار کن.'), ('Compare the rhythm of your sentence with the model.', 'ریتم جمله‌ات را با نمونه مقایسه کن.'), ('Practise again without looking at the text.', 'دوباره بدون نگاه به متن تمرین کن.')]
        voc = [{'term': 'repeat', 'fa': 'تکرار کردن', 'example': spoken[3][0]}, {'term': 'rhythm', 'fa': 'ریتم', 'example': spoken[4][0]}, {'term': 'compare', 'fa': 'مقایسه کردن', 'example': spoken[4][0]}]
        episodes.append(episode(eid, focus, 'A2-B1', 'us' if i == 29 else 'gb', spoken, voc, [{'en': en, 'fa': fa, 'note': tip} for en, fa in samples], f'هدف تلفظ: {ipa}. مقایسه: {contrast}. {tip} برای تمرین صوتی جمله‌ها، بخش آزمایشگاه تلفظ را باز کن. امتیاز بازشناسی گفتار معادل سنجش آکوستیکی تلفظ نیست.', ['pronunciation', 'آزمایشگاه تلفظ']))
    for i, (slug, title, cefr, turns) in enumerate(SCENARIOS):
        nodes = []
        spoken = []
        for j, (line, linefa, reply, replyfa) in enumerate(turns):
            nid = f'n{j+1}'
            spoken.extend([(line, linefa), (reply, replyfa)])
            nodes.append({'id': nid, 'line': line, 'lineFa': linefa, 'hintFa': 'ابتدا هدف سؤال را تشخیص بده؛ پاسخ باید مرتبط، مشخص و مؤدبانه باشد.', 'options': [{'id':'a', 'say':reply, 'sayFa':replyfa, 'correct':True, 'feedbackFa': f'پاسخ مرتبط و روشن: {replyfa} برای تلفظ طبیعی، واژه‌های اطلاعاتی جمله را برجسته کن.', 'next':'end' if j==3 else f'n{j+2}'}, {'id':'b', 'say': 'That is not what I wanted to discuss.', 'sayFa':'این چیزی نیست که می‌خواستم درباره‌اش صحبت کنم.', 'correct':False, 'feedbackFa': f'این پاسخ به سؤال فعلی جواب نمی‌دهد. هدف این مرحله: {replyfa} پاسخ نمونه را بشنو و دوباره تلاش کن.', 'next':nid}], 'endFa': f'مسیر «{title}» کامل شد. حالا بدون متن، چهار پاسخ را دوباره بگو و جزئیات را با شرایط خودت عوض کن.' if j==3 else ''})
        scenarios.append({'id':f'practice-{slug}', 'title':slug.replace('-', ' ').title(), 'titleFa':title, 'settingFa':f'موقعیت واقعی: {title}. گفت‌وگو را با سؤال روشن و پاسخ مرتبط پیش ببر.', 'goalFa':'چهار مرحله گفت‌وگو را کامل کن؛ سؤال را بفهم، جزئیات بده، ابهام را رفع کن و مؤدبانه تمام کن.', 'cefr':cefr, 'accent':'gb' if i%2 else 'us', 'topics':['daily', 'travel' if i<6 else 'business' if i in (6,7,12,17,23) else 'life'], 'nodes':nodes})
        eid = f'practice-scene-{slug}'
        voc = [{'term':'clarify', 'fa':'روشن کردن', 'example':'Could you clarify that, please?'}, {'term':'confirm', 'fa':'تأیید کردن', 'example':'Could you confirm the details?'}, {'term':'request', 'fa':'درخواست', 'example':'I have a request.'}]
        episodes.append(episode(eid, title, cefr, 'gb' if i%2 else 'us', spoken, voc, [{'en':r, 'fa':rf, 'note':'پاسخ را با جزئیات شخصی خودت بازسازی کن.'} for _,_,r,rf in turns], f'گفت‌وگوی اختصاصی چهارمرحله‌ای با ترجمه، عبارت و آزمون؛ در بخش نقش‌آفرینی، مسیر «{title}» را تعاملی انجام بده. زمان‌بندی صدای مصنوعی تقریبی است.', ['scenario', title]))
    for values in (episodes, drills, scenarios):
        ids = [x['id'] for x in values]
        assert len(ids) == len(set(ids))
    for p in podcasts:
        assert all(any(e['id']==eid for e in episodes) for eid in p['lessonIds'])
    for s in scenarios:
        ids = {n['id'] for n in s['nodes']} | {'end'}
        assert 'n1' in ids
        assert all(o['next'] in ids for n in s['nodes'] for o in n['options'])
    save('episodes', episodes)
    save('podcasts', podcasts)
    save('conversations', drills)
    save('scenarios', scenarios)
    print(json.dumps({'episodes':len(episodes), 'podcastPaths':len(podcasts), 'drills':len(drills), 'scenarios':len(scenarios), 'newLessons':83, 'newDrills':90, 'newScenarios':24, 'humanReviewPending':83}, ensure_ascii=False))

if __name__ == '__main__':
    main()
