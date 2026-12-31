# سياسة الخصوصية — تطبيق درجة (Daraja) | Privacy Policy

**آخر تحديث / Last Updated:** December 2026  
**إصدار السياسة / Policy Version:** `1`

---

<div dir="rtl" align="right">

## 🇩🇿 سياسة الخصوصية (العربية)

### 1. إخلاء المسؤولية وطبيعة التطبيق
تطبيق **درجة (Daraja)** هو **مبادرة طلابية مستقلة ومفتوحة المصدر وغير رسمية** تهدف إلى تسهيل وصول الطلبة الجامعيين في الجزائر إلى خدماتهم الرقمية في واجهة حديثة وسريعة. التطبيق **غير تابع ولا يمثّل** وزارة التعليم العالي والبحث العلمي (**MESRS**) أو الديوان الوطني للخدمات الجامعية (**ONOU**) أو منصة **PROGRES / WebEtu** أو **MyBus**، وتبقى المنصات الرسمية هي المرجع المعتمد لجميع القرارات الأكاديمية والحجوزات والطعون.

### 2. الاتصال المباشر والخدمات الخارجية
- يتصل التطبيق **مباشرةً عبر HTTPS المشفّر** من جهازك إلى الخوادم الرسمية للجامعة (**PROGRES / WebEtu / ONOU / MyBus**) لإنجاز مهامك الأكاديمية والخدماتية.
- **لا يوجد أي خادم وسيط (Backend Server)** خاص بالتطبيق يعترض أو يستقبل أو يخزن بياناتك الجامعية.
- **الخدمات الخارجية المحدودة (لا تتلقى أي بيانات جامعية أو اعتمادية):**
  - **CARTO (`basemaps.cartocdn.com`):** لتحميل خرائط النقل الجامعي (MyBus).
  - **OpenStreetMap (`tile.openstreetmap.org` و`nominatim.openstreetmap.org`):** خرائط بديلة والبحث عن الأماكن/العناوين عند استخدامك ميزة الخريطة.
  - **GitHub Releases (`api.github.com` و`github.com`):** للتحقق من توفر تحديثات التطبيق وعرض ملاحظات الإصدار وتحميل ملف APK الرسمي من مستودع المشروع فقط.
  - **لا تُرسل أبداً** كلمات المرور أو رموز الجلسة أو أرقام التسجيل أو أي بيانات أكاديمية إلى CARTO أو OpenStreetMap أو GitHub.
- **لا إعلانات، لا أدوات تتبّع (Trackers)، لا تحليلات طرف ثالث، ولا بيع أو مشاركة للبيانات.**

### 3. كلمات المرور والتخزين المحلي المشفّر
- **كلمات المرور ورموز PIN:** تُستخدم في الذاكرة المؤقتة فقط أثناء تسجيل الدخول (`remember`) ولا تُحفظ كنص صريح أو داخل حالة الحفظ التلقائي.
- **حماية رمز PIN المحلي:** تُحفظ مقارنة الرمز بطريقة ثابتة الزمن (`MessageDigest.isEqual`) مع قفل مؤقت متصاعد بعد **8 محاولات خاطئة** (30 ثانية، ثم 60 ثانية، ثم 5 دقائق).
- **التخزين الأكاديمي المحلي:** تُحفظ بيانات الجلسة والسجلات الأكاديمية المؤقتة محلياً على جهازك فقط داخل تخزين مشفّر مدعوم بـ **Android Keystore**.
- **القفل البيومتري:** يعتمد القفل الاختياري بالبصمة أو الوجه على واجهة أندرويد الرسمية **`BiometricPrompt`**، ولا يصل التطبيق أبداً إلى بياناتك البيومترية أو يخزنها.

### 4. أدوات الشاشة الرئيسية (Widgets)
تستخدم أدوات الشاشة الرئيسية ملف تخزين محلي منفصل (`daraja_widget_cache`) يحفظ **ملخصات عرض غير حساسة فقط** (مثل اسم المادة القادمة، موعد الامتحان، الحصة القادمة، حالة الوجبة لليوم، أو آخر نقطة منشورة، بالإضافة إلى تفضيلات مظهر الويدجت). **لا تُحفظ** كلمات المرور أو رموز الجلسة أو ملفات الارتباط أو أرقام التسجيل في الويدجت، وتُمسح ملخصات الحساب تلقائياً عند تسجيل الخروج.

### 5. البلاغات والاقتراحات عبر البريد الإلكتروني
عند اختيارك إرسال بلاغ أو اقتراح، يفتح التطبيق تطبيق البريد على جهازك (`mailto:`) موجّهاً إلى **`contact.daraja.app@gmail.com`** بشكل **طوعي بالكامل**. تحتوي المسودة فقط على:
- رسالتك كما كتبتها حرفياً،
- رقم التذكرة المحلي (`DRJ-YYYYMMDD-XXXX`)،
- التصنيف،
- إصدار التطبيق ونسخة أندرويد وطراز الجهاز،
- لغة التطبيق.

**لا يُدرج التطبيق تلقائياً** أي كلمات مرور أو رموز جلسة أو أرقام PIN أو أرقام تسجيل جامعية.

### 6. الأذونات
يطلب التطبيق فقط الأذونات اللازمة لمزاياه الأساسية (الإنترنت، حالة الشبكة، الإشعارات الاختيارية، المنبّهات الدقيقة للحجز التلقائي وتذكير الحصص، الموقع الاختياري لخريطة النقل الجامعي، القفل البيومتري الاختياري، وتثبيت التحديثات عند موافقتك).

### 7. حذف البيانات
يمكنك حذف جميع بياناتك المحلية في أي وقت عبر:
- الضغط على **تسجيل الخروج ومسح البيانات** داخل إعدادات التطبيق (يمسح الجلسة والتخزين المشفّر وملخصات الويدجت)، أو
- **إلغاء تثبيت التطبيق** أو مسح بياناته من إعدادات النظام.

### 8. التواصل
- البريد الإلكتروني: [`contact.daraja.app@gmail.com`](mailto:contact.daraja.app@gmail.com)
- قناة التحديثات على تلغرام: [`https://t.me/daraja_app`](https://t.me/daraja_app)

</div>

---

<div dir="ltr" align="left">

## Privacy Policy (English)

### 1. Unofficial Student Initiative Disclaimer
**Daraja** is an **unofficial, independent, open-source student initiative** designed to make digital university services faster and easier to access for Algerian university students. Daraja is **not affiliated with, endorsed by, or representing** the Ministry of Higher Education and Scientific Research (**MESRS**), the National Office of University Services (**ONOU**), **PROGRES / WebEtu**, or **MyBus**. Official university platforms remain the sole authoritative reference for all academic records, bookings, and appeals.

### 2. Direct HTTPS & Limited External Services
- Daraja connects **directly over encrypted HTTPS** from your device to official university servers (**PROGRES / WebEtu / ONOU / MyBus**) for academic and student services.
- There is **no Daraja backend/proxy server** intercepting, collecting, or storing your academic credentials or data.
- **Limited external services (never receive university credentials or tokens):**
  - **CARTO (`basemaps.cartocdn.com`):** loads map tiles for the MyBus transport map.
  - **OpenStreetMap (`tile.openstreetmap.org` & `nominatim.openstreetmap.org`):** fallback map tiles and place/geocoding lookups when you use map features.
  - **GitHub Releases (`api.github.com` / `github.com`):** checks for app updates, fetches release notes, and downloads official release APKs strictly from the project repository.
  - Student passwords, session tokens, registration numbers, and academic records are **never** sent to CARTO, OpenStreetMap, or GitHub.
- Daraja contains **zero ads, zero analytics SDKs, zero trackers, and never sells or shares personal data.**

### 3. Passwords & Encrypted On-Device Cache
- **Passwords & PINs:** Held strictly in volatile memory during entry (`remember`) — never persisted in plain text or saved-instance state.
- **PIN lockout protection:** Local PIN checks use constant-time comparison (`MessageDigest.isEqual`) with a persistent escalating cooldown after **8 wrong attempts** (30 seconds, then 60 seconds, then 5 minutes).
- **Encrypted local cache:** Session tokens and cached academic records are stored locally on your device inside encrypted storage protected by **Android Keystore**.
- **Biometric lock:** Optional fingerprint or face unlock uses Android's official **`BiometricPrompt`** API. Daraja never accesses, copies, or stores biometric data.

### 4. Home-Screen Widgets (`daraja_widget_cache`)
Home-screen widgets read from a lightweight local preference file (`daraja_widget_cache`) containing **strictly non-sensitive display summaries only** (upcoming exam title/time/room, next class schedule, today's meal booking status, latest published score, and widget theme/shape preferences). **No passwords, PINs, cookies, auth tokens, or student registration numbers** are stored there, and account summaries are cleared automatically upon logout.

### 5. Voluntary Feedback Drafts (`mailto:`)
If you voluntarily choose to send a bug report or suggestion, Daraja opens your device's email client via `mailto:` addressed to **`contact.daraja.app@gmail.com`**. The pre-filled draft contains only:
- your exact verbatim message,
- a local ticket ID (`DRJ-YYYYMMDD-XXXX`),
- the selected category,
- app version, Android release, and device model,
- active app language.

Daraja **never** attaches passwords, session tokens, PINs, or student registration numbers automatically.

### 6. Permissions
Daraja requests only permissions required for features you use (internet/network state, optional notifications, exact alarms for meal auto-booking and class reminders, optional location for the MyBus map, optional biometric unlock, and APK install prompt when you choose to update).

### 7. Data Deletion
You can delete all locally stored data at any time by:
- tapping **Logout & Wipe Data** in Settings (clears session tokens, encrypted cache, and widget account summaries), or
- **uninstalling Daraja** / clearing app storage in Android settings.

### 8. Contact
- Email: [`contact.daraja.app@gmail.com`](mailto:contact.daraja.app@gmail.com)
- Telegram Updates Channel: [`https://t.me/daraja_app`](https://t.me/daraja_app)

</div>
