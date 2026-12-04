# مجوزهای محتوا · Content Licenses

هر ردیف یک منبع است. **ستون‌های خالی را مدیر پروژه پر می‌کند** — ایجنت حدس نمی‌زند.
هر محتوای تازه فقط از منبعی اضافه می‌شود که در این جدول مجوز ثبت شده باشد.

| منبع | `sourceId` | دامنهٔ مجوز (متن / ترجمهٔ فارسی / ساخت صدا از متن / توزیع رایگان / توزیع تجاری) | شرایط (ذکر منبع، عبارت اجباری، …) | تاریخ | لینک یا نام فایل مجوز |
|---|---|---|---|---|---|
| Espresso English (Shayna Oliveira) | `espresso` | | | | |
| BBC · The English We Speak | `english-we-speak` | | | | |
| BBC · 6 Minute English | `6min` | | | | |
| Luke's English Podcast | `luke` | | | | |
| RealLife English | `reallife` | | | | |
| All Ears English | `all-ears` | | | | |
| Culips ESL Podcast | `culips` | | | | |
| TED / NYT · Still Processing | `ted` | _آخرین درس این منبع (`bulk-189`) در ۵.۴.۲ حذف شد؛ منبع دیگر در اپ نیست._ | | | |

## منابع تولیدی و آزاد (برای محتوای جدید)

| منبع | نوع | مجوز | شرایط |
|---|---|---|---|
| متن تولیدشده با هوش مصنوعی (ایجنت) | اورجینال | مالکیت پروژه | بازبینی دستی پیش از انتشار (چک‌لیست در `content-pipeline/REVIEW.md`) |
| Project Gutenberg | دامنهٔ عمومی | Public domain (هر اثر جداگانه بررسی شود — گوتنبرگ خودش در هر متن وضعیت را در هدر آمریکا اعلام می‌کند) | ذکر «Project Gutenberg» طبق قوانین استفادهٔ غیرتجاری/تجاری آن‌ها (trademark license اگر نام استفاده شود) |

## صدای TTS

| مؤلفه | مجوز | وضعیت |
|---|---|---|
| sherpa-onnx runtime 2.0.3 | Apache-2.0 | قابل توزیع |
| مدل `en_US-lessac-medium` | Blizzard Lessac 2013 — **Research Licence Agreement** (بند ۱.۱: توسعه/بازاریابی/فروش محصول سنتز صدا ممنوع؛ بند ۷: توزیع ممنوع) | **برای انتشار تجاری مجاز نیست** — باید با مدل دارای مجوز جایگزین شود (تصمیم D1) |
| `piper-phonemize` AAR (شامل espeak-ng) | **GPL-3.0** (espeak-ng در همان باینری لینک شده است) | **با مجوز MIT کد و انتشار استور ناسازگار** — تصمیم D1 |

## حذف سریع یک منبع

```bash
python android-app/tools/remove_source.py --source english-we-speak --apply
```

همهٔ درس‌های آن منبع (و کاورها) را حذف می‌کند و `review_content.py` را دوباره اجرا می‌کند.
