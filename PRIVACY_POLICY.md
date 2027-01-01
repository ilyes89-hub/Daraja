# سياسة الخصوصية — تطبيق درجة (Daraja) | Privacy Policy

**آخر تحديث / Last Updated:** January 2027  
**إصدار السياسة / Policy Version:** `1`

---

<div dir="rtl" align="right">

## 🇩🇿 سياسة الخصوصية (العربية)

### 1. إخلاء المسؤولية وطبيعة التطبيق
تطبيق **درجة (Daraja)** هو **مبادرة طلابية مستقلة ومفتوحة المصدر وغير رسمية** تهدف إلى تسهيل وصول الطلبة الجامعيين في الجزائر إلى خدماتهم الرقمية في واجهة حديثة وسريعة. التطبيق **غير تابع ولا يمثّل** وزارة التعليم العالي والبحث العلمي (**MESRS**) أو الديوان الوطني للخدمات الجامعية (**ONOU**) أو منصة **PROGRES / WebEtu** أو **MyBus**، وتبقى المنصات الرسمية هي المرجع المعتمد لجميع القرارات الأكاديمية والحجوزات والطعون.

### 2. الاتصال المباشر والخدمات الخارجية
- يتصل التطبيق **مباشرةً عبر HTTPS المشفّر** من جهازك إلى الخوادم الرسمية للجامعة (**PROGRES / WebEtu / ONOU / MyBus**) لإنجاز مهامك الأكاديمية والخدماتية.
- **لا يوجد أي خادم وسيط (Backend Server)** خاص بالتطبيق يعترض أو يستقبل أو يخزن بياناتك الجامعية أو كلمات مرورك.
- **الخدمات الخارجية المحدودة (لا تتلقى أي بيانات اعتمادية أو نقاط):**
  - **CARTO (`basemaps.cartocdn.com`):** لتحميل خرائط النقل الجامعي (MyBus).
  - **OpenStreetMap (`tile.openstreetmap.org` و`nominatim.openstreetmap.org`):** خرائط بديلة والبحث عن الأماكن/العناوين عند استخدامك ميزة الخريطة.
  - **GitHub Releases (`api.github.com` و`github.com`):** للتحقق من توفر تحديثات التطبيق وعرض ملاحظات الإصدار وتحميل ملف APK الرسمي من مستودع المشروع فقط.
  - **وكيل مساعد درجة الذكي الاختياري (`daraja-ai-proxy.contact-daraja-app.workers.dev`):** يُستخدم **فقط** عند فتحك واستخدامك ميزة **Daraja AI** بالوضع الافتراضي (انظر القسم 5 أدناه).
  - **لا تُرسل أبداً** كلمات المرور أو رموز الجلسة أو أرقام التسجيل أو النقاط إلى أي من هذه الخدمات.
- **لا إعلانات، لا أدوات تتبّع (Trackers)، لا تحليلات طرف ثالث، ولا بيع أو مشاركة للبيانات.**

### 3. كلمات المرور والتخزين المحلي المشفّر
- **كلمات المرور ورموز PIN:** تُستخدم في الذاكرة المؤقتة فقط أثناء تسجيل الدخول (`remember`) ولا تُحفظ كنص صريح أو داخل حالة الحفظ التلقائي.
- **حماية رمز PIN المحلي:** تُحفظ مقارنة الرمز بطريقة ثابتة الزمن (`MessageDigest.isEqual`) مع قفل مؤقت متصاعد بعد **8 محاولات خاطئة** (30 ثانية، ثم 60 ثانية، ثم 5 دقائق).
- **التخزين الأكاديمي المحلي:** تُحفظ بيانات الجلسة والسجلات الأكاديمية المؤقتة محلياً على جهازك فقط داخل تخزين مشفّر مدعوم بـ **Android Keystore**.
- **القفل البيومتري:** يعتمد القفل الاختياري بالبصمة أو الوجه على واجهة أندرويد الرسمية **`BiometricPrompt`**، ولا يصل التطبيق أبداً إلى بياناتك البيومترية أو يخزنها.

### 4. أدوات الشاشة الرئيسية (Widgets)
تستخدم أدوات الشاشة الرئيسية ملف تخزين محلي منفصل (`daraja_widget_cache`) يحفظ **ملخصات عرض غير حساسة فقط** (مثل اسم المادة القادمة، موعد الامتحان، الحصة القادمة، حالة الوجبة لليوم، أو آخر نقطة منشورة، بالإضافة إلى تفضيلات مظهر الويدجت). **لا تُحفظ** كلمات المرور أو رموز الجلسة أو ملفات الارتباط أو أرقام التسجيل في الويدجت، وتُمسح ملخصات الحساب تلقائياً عند تسجيل الخروج.

### 5. مساعد درجة الذكي (Daraja AI — اختياري)
ميزة **Daraja AI** اختيارية تماماً وتعمل وفق ضوابط خصوصية صارمة:
- **سياق دراسي مجهول الهوية فقط (بدون نقاط أو هوية شخصية):** عند إرسال سؤال، يقتصر السياق المرافق على البيانات الدراسية العامة فقط (الجامعة، التخصص، الطور/المستوى، السنة الجامعية، المقاييس، الامتحانات القادمة، والجدول الأسبوعي).
- **يُمنع منعاً باتاً إرسال:** النقاط، المعدلات، كشوف النقاط، القرارات، الديون، الغيابات، الاسم الكامل، رقم التسجيل، البريد الإلكتروني، الهاتف، كلمة المرور، رموز الجلسة، المعرّف الفريد (`UUID`)، الصورة الشخصية، تاريخ أو مكان الميلاد، العنوان، الإقامة/الغرفة، أو أسماء الأساتذة.
- **الوضع الافتراضي (Proxy):** تُرسل الطلبات عبر **`https://daraja-ai-proxy.contact-daraja-app.workers.dev`** مع معرّف جهاز عشوائي مجهول (`deviceId`) يُستخدم **فقط** لتنظيم حدود الاستخدام اليومي.
- **وضع المفتاح الشخصي الاختياري (BYOK):** عند إدخال مفتاح API خاص بك (يُحفظ مشفّراً محلياً)، تُرسل الطلبات **مباشرةً من جهازك** دون المرور عبر وكيل التطبيق.
- **المستندات والصور المرفقة:** لا تتم معالجة أو إرسال أي ملف PDF أو نص أو صورة إلا عندما تُرفقه صراحةً داخل المحادثة.
- **التخزين المحلي والمسح:** تُحفظ المحادثات والمستندات الدراسية والصور والاختبارات وبطاقات المراجعة محلياً تحت **`filesDir/daraja_ai/`** (مستثناة من النسخ الاحتياطي السحابي)، وتُمسح تلقائياً عند تسجيل الخروج.

### 6. خزنة وثائق الطالب (Student Document Wallet)
- **محلية 100% وبدون إنترنت:** جميع ملفات PDF والصور المستوردة وفهرس البيانات الوصفية تُشفّر محلياً على جهازك باستخدام **`AES-256-GCM`** عبر **`AndroidKeyStore`** داخل **`filesDir/student_wallet/`** (مستثناة من النسخ الاحتياطي السحابي ونقل الأجهزة).
- **لا تُرفع أبداً إلى أي خادم، ولا تُشارك أبداً مع مساعد درجة الذكي (`Daraja AI`).**
- محمية بقفل اختياري بالبصمة أو رمز PIN وبخاصية منع لقطات الشاشة (**`FLAG_SECURE`**) أثناء فتح الخزنة.
- تُنشأ ملفات المشاركة/المعاينة المؤقتة ضمن نطاق محدود ويتم مسحها تلقائياً عند العودة أو الإغلاق.
- تُحذف الوثائق عند حذفها يدوياً أو عند تسجيل الخروج ومسح البيانات.

### 7. البلاغات والاقتراحات عبر البريد الإلكتروني
عند اختيارك إرسال بلاغ أو اقتراح، يفتح التطبيق تطبيق البريد على جهازك (`mailto:`) موجّهاً إلى **`contact.daraja.app@gmail.com`** بشكل **طوعي بالكامل**. تحتوي المسودة فقط على:
- رسالتك كما كتبتها حرفياً،
- رقم التذكرة المحلي (`DRJ-YYYYMMDD-XXXX`)،
- التصنيف،
- إصدار التطبيق ونسخة أندرويد وطراز الجهاز،
- لغة التطبيق.

**لا يُدرج التطبيق تلقائياً** أي كلمات مرور أو رموز جلسة أو أرقام PIN أو أرقام تسجيل جامعية.

### 8. الأذونات
يطلب التطبيق فقط الأذونات اللازمة لمزاياه الأساسية (الإنترنت، حالة الشبكة، الإشعارات الاختيارية، المنبّهات الدقيقة للحجز التلقائي وتذكير الحصص، الموقع الاختياري لخريطة النقل الجامعي، القفل البيومتري الاختياري، وتثبيت التحديثات عند موافقتك).

### 9. حذف البيانات
يمكنك حذف جميع بياناتك المحلية في أي وقت عبر:
- الضغط على **تسجيل الخروج ومسح البيانات** داخل إعدادات التطبيق (يمسح الجلسة، التخزين المشفّر، بيانات `Daraja AI`، ملفات خزنة الوثائق، وملخصات الويدجت)، أو
- **إلغاء تثبيت التطبيق** أو مسح بياناته من إعدادات النظام.

### 10. التواصل
- البريد الإلكتروني: [`contact.daraja.app@gmail.com`](mailto:contact.daraja.app@gmail.com)
- قناة التحديثات على تلغرام: [`https://t.me/daraja_app`](https://t.me/daraja_app)
- مستودع المشروع (GitHub): [`https://github.com/ilyes89-hub/Daraja`](https://github.com/ilyes89-hub/Daraja)

</div>

---

<div dir="ltr" align="left">

## Privacy Policy (English)

### 1. Unofficial Student Initiative Disclaimer
**Daraja** is an **unofficial, independent, open-source student initiative** designed to make digital university services faster and easier to access for Algerian university students. Daraja is **not affiliated with, endorsed by, or representing** the Ministry of Higher Education and Scientific Research (**MESRS**), the National Office of University Services (**ONOU**), **PROGRES / WebEtu**, or **MyBus**. Official university platforms remain the sole authoritative reference for all academic records, bookings, and appeals.

### 2. Direct HTTPS & Limited External Services
- Daraja connects **directly over encrypted HTTPS** from your device to official university servers (**PROGRES / WebEtu / ONOU / MyBus**) for academic and student services.
- There is **no Daraja backend server** intercepting, collecting, or storing your academic credentials, passwords, or grades.
- **Limited external services (never receive university credentials or grades):**
  - **CARTO (`basemaps.cartocdn.com`):** loads map tiles for the MyBus transport map.
  - **OpenStreetMap (`tile.openstreetmap.org` & `nominatim.openstreetmap.org`):** fallback map tiles and place/geocoding lookups when you use map features.
  - **GitHub Releases (`api.github.com` / `github.com`):** checks for app updates, fetches release notes, and downloads official release APKs strictly from the project repository.
  - **Optional Daraja AI Proxy (`daraja-ai-proxy.contact-daraja-app.workers.dev`):** used **only** when you actively open and use **Daraja AI** in default proxy mode (see Section 5 below).
  - Student passwords, session tokens, registration numbers, and grades are **never** sent to any of these services.
- Daraja contains **zero ads, zero analytics SDKs, zero trackers, and never sells or shares personal data.**

### 3. Passwords & Encrypted On-Device Cache
- **Passwords & PINs:** Held strictly in volatile memory during entry (`remember`) — never persisted in plain text or saved-instance state.
- **PIN lockout protection:** Local PIN checks use constant-time comparison (`MessageDigest.isEqual`) with a persistent escalating cooldown after **8 wrong attempts** (30 seconds, then 60 seconds, then 5 minutes).
- **Encrypted local cache:** Session tokens and cached academic records are stored locally on your device inside encrypted storage protected by **Android Keystore**.
- **Biometric lock:** Optional fingerprint or face unlock uses Android's official **`BiometricPrompt`** API. Daraja never accesses, copies, or stores biometric data.

### 4. Home-Screen Widgets (`daraja_widget_cache`)
Home-screen widgets read from a lightweight local preference file (`daraja_widget_cache`) containing **strictly non-sensitive display summaries only** (upcoming exam title/time/room, next class schedule, today's meal booking status, latest published score, and widget theme/shape preferences). **No passwords, PINs, cookies, auth tokens, or student registration numbers** are stored there, and account summaries are cleared automatically upon logout.

### 5. Daraja AI (Optional Study Assistant)
**Daraja AI** is strictly optional and built with strict privacy boundaries:
- **Study-only anonymized context (no grades or PII):** requests include only non-sensitive study context (university, specialty, cycle/level, academic year, modules, upcoming exams, and weekly timetable).
- **NEVER sent:** grades, averages, transcripts, decisions, debts, absences, full name, registration number (`matricule`), email, phone, password, session tokens, `UUID`, profile photo, birth date/place, address, residence/room number, or teacher names.
- **Default Proxy mode:** requests route through **`https://daraja-ai-proxy.contact-daraja-app.workers.dev`** using a random anonymous `deviceId` strictly for rate limiting.
- **Optional BYOK mode:** when you provide your own personal API key (stored encrypted locally), requests go **directly from your device** and never pass through our proxy.
- **Attached files:** PDFs, text files, and images are processed/sent only when you explicitly attach them inside a chat.
- **Local storage & wipe:** chat threads, imported study docs, images, quizzes, and SM-2 flashcards are stored locally under **`filesDir/daraja_ai/`** (excluded from cloud backup & device transfer) and wiped on logout.

### 6. Student Document Wallet (`خزنة وثائق الطالب`)
- **100% offline & local:** all imported PDFs/images and their metadata index are encrypted at rest using **`AES-256-GCM`** backed by **`AndroidKeyStore`** under **`filesDir/student_wallet/`** (excluded from cloud backup & device transfer).
- **Never uploaded to any server and never shared with `Daraja AI`.**
- Protected by optional Biometric/PIN lock and **`FLAG_SECURE`** screenshot blocking while the Wallet is open; temporary viewer/share files are tightly scoped under `cacheDir/exports/` and cleaned automatically.
- Permanently wiped on explicit delete or full logout.

### 7. Voluntary Feedback Drafts (`mailto:`)
If you voluntarily choose to send a bug report or suggestion, Daraja opens your device's email client via `mailto:` addressed to **`contact.daraja.app@gmail.com`**. The pre-filled draft contains only:
- your exact verbatim message,
- a local ticket ID (`DRJ-YYYYMMDD-XXXX`),
- the selected category,
- app version, Android release, and device model,
- active app language.

Daraja **never** attaches passwords, session tokens, PINs, or student registration numbers automatically.

### 8. Permissions
Daraja requests only permissions required for features you use (internet/network state, optional notifications, exact alarms for meal auto-booking and class reminders, optional location for the MyBus map, optional biometric unlock, and APK install prompt when you choose to update).

### 9. Data Deletion
You can delete all locally stored data at any time by:
- tapping **Logout & Wipe Data** in Settings (clears session tokens, encrypted academic cache, `Daraja AI` local data, encrypted Student Document Wallet files, and widget account summaries), or
- **uninstalling Daraja** / clearing app storage in Android settings.

### 10. Contact
- Email: [`contact.daraja.app@gmail.com`](mailto:contact.daraja.app@gmail.com)
- Telegram Updates Channel: [`https://t.me/daraja_app`](https://t.me/daraja_app)
- GitHub Repository: [`https://github.com/ilyes89-hub/Daraja`](https://github.com/ilyes89-hub/Daraja)

</div>
