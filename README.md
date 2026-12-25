<div align="center">

<img src="https://abdulrhmanpromax.github.io/icons/quran-karim.png" width="88" alt="Quran Karim Icon" />

# Quran Karim — القرآن الكريم

**Continuous, offline-first Android Quran reader with authentic King Fahd Complex Uthmani Hafs script**

[![License: MIT](https://img.shields.io/badge/LICENSE-MIT-D4A017?style=for-the-badge&logo=opensourceinitiative&logoColor=0C1B3D)](LICENSE)
![Kotlin](https://img.shields.io/badge/KOTLIN-JETPACK_COMPOSE-0C1B3D?style=for-the-badge&logo=kotlin&logoColor=D4A017)
![Android](https://img.shields.io/badge/APK-3.7_MB_OFFLINE-111318?style=for-the-badge&logo=android&logoColor=D4A017)

[App Page](https://abdulrhmanpromax.github.io/#quran-karim) · [Download APK v3.5](https://github.com/abdulrhmanpromax/abdulrhmanpromax.github.io/releases/download/quran-karim-v3.5/quran-karim-v3.5.apk) · [Report an Issue](https://github.com/abdulrhmanpromax/quran-karim-android/issues) · [العربية](#العربية)

<br/>

<img src="https://abdulrhmanpromax.github.io/images/quran-karim.jpg" alt="Quran Karim Showcase" width="100%" />

</div>

---

## Key Features

- **Chunked Continuous Scroll (60fps):** Smooth vertical continuous reading using chunked `LazyColumn` rendering without page interruptions — even on long Surahs.
- **Pure OLED Dark (`#000000`) & Day Modes:** Instant theme toggle for comfortable reading day and night.
- **Smart Auto-Hide Top Bar:** Adjustable Hijri date (±2 days), digital/analog clock, Gregorian date, quick navigation (`Back`, `Surahs`, `Settings`, `More`), and Surah info cards.
- **Auto-Scroll Engine:** Floating controller with adjustable reading speed from **1 to 10**.
- **Rich Ayah Interaction Sheet:** Single or double tap any verse to highlight, bookmark for Khatmah, multi-bookmark, copy, listen via **Media3 ExoPlayer**, and inspect **6 Tafsir & linguistic tabs**: Al-Jalalayn, Al-Muyassar, Al-Bayan, Al-Mukhtasar, Word Meanings, and I'rab.
- **Surah Index & Bookmarks:** All Surahs + Selected Surahs tabs, alphabetical filtering, Makki/Madani badges, and timestamped Khatmah saving.
- **Full Customization (DataStore):** Font sizes, colors, script style, scroll mode, clock style, tap behavior, reciter selection, and one-tap reset.

## Tech Stack

- **Language & UI:** Kotlin · Jetpack Compose · Material 3
- **Storage & Media:** Room Database · Jetpack DataStore · AndroidX Media3 (ExoPlayer)

## Download & Build

- **Direct APK (v3.5 · 3.7 MB):** [Download quran-karim-v3.5.apk](https://github.com/abdulrhmanpromax/abdulrhmanpromax.github.io/releases/download/quran-karim-v3.5/quran-karim-v3.5.apk)

```bash
git clone https://github.com/abdulrhmanpromax/quran-karim-android.git
cd quran-karim-android
./gradlew assembleDebug
```

> **Extending custom assets:** Place `uthmanic_hafs.ttf` under `app/src/main/res/font/` and expand `app/src/main/assets/quran_sample.json` with full 114-Surah data & Tafsir entries following the existing schema.

## License

Licensed under the **MIT License** — see [LICENSE](LICENSE) and [CONTRIBUTING.md](CONTRIBUTING.md).

---

<div dir="rtl" id="العربية">

## العربية — المصحف المتصل

تطبيق أندرويد أصلي مفتوح المصدر لقراءة القرآن الكريم بشكل متواصل بدون إنترنت وبدون إعلانات، مبني بـ **Kotlin وJetpack Compose وMaterial 3 وRoom وDataStore وMedia3**.

### المميزات الرئيسية
- **قراءة متصلة سلسة (60fps):** تقسيم السور إلى مقاطع متتالية داخل `LazyColumn` بدون تقطيع صفحات.
- **وضع ليلي OLED أسود كامل (`#000000`) + وضع نهاري** بتبديل فوري.
- **شريط علوي ذكي قابل للإخفاء:** التاريخ الهجري القابل للتعديل (±2 يوم)، الساعة (رقمية/تناظرية)، التاريخ الميلادي، وبطاقات السورة.
- **التمرير التلقائي (Auto-Scroll):** سرعة قابلة للتعديل من **1 إلى 10**.
- **التفاعل مع الآية:** حفظ للختم، حفظ متعدد، نسخ، استماع عبر Media3، و**6 تبويبات:** الجلالين، الميسر، البيان، المختصر، معاني الكلمات، وإعراب الآية.
- **التحميل المباشر (3.7 MB):** [تحميل APK v3.5](https://github.com/abdulrhmanpromax/abdulrhmanpromax.github.io/releases/download/quran-karim-v3.5/quran-karim-v3.5.apk).

</div>

---

<div align="center">

<a href="https://github.com/abdulrhmanpromax">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/abdulrhmanpromax/abdulrhmanpromax/main/assets/emblem-dark.png" />
    <source media="(prefers-color-scheme: light)" srcset="https://abdulrhmanpromax.github.io/brand/emblem.png" />
    <img src="https://raw.githubusercontent.com/abdulrhmanpromax/abdulrhmanpromax/main/assets/emblem-dark.png" height="30" align="absmiddle" alt="Emblem" />
  </picture>
  &nbsp;&nbsp;
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/abdulrhmanpromax/abdulrhmanpromax/main/assets/wordmark-dark.png" />
    <source media="(prefers-color-scheme: light)" srcset="https://abdulrhmanpromax.github.io/brand/wordmark.png" />
    <img src="https://raw.githubusercontent.com/abdulrhmanpromax/abdulrhmanpromax/main/assets/wordmark-dark.png" height="28" align="absmiddle" alt="ABDULRAHMAN AL-DHARHANI" />
  </picture>
</a>

<sub>Part of the <a href="https://abdulrhmanpromax.github.io">Abdulrahman Al-Dharhani</a> Open-Source Suite</sub>

</div>
