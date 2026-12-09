<div align="center">

# Notification Log — سجل الإشعارات

**Never lose an important Android notification again — saved privately on your device.**  
**لا تفقد أي إشعار مهم بعد اليوم — محفوظ بالكامل على هاتفك بخصوصية تامة.**

[![Download APK](https://img.shields.io/badge/Download-APK%20v1.0-4F46E5?style=for-the-badge&logo=android&logoColor=white)](https://github.com/KhaledAbuAl-Majd/Notification-Log/releases/latest)
![Android](https://img.shields.io/badge/Android-7.0%2B-16A34A?style=flat-square)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square)
![Privacy](https://img.shields.io/badge/100%25%20Offline-Local%20SQLite-0891B2?style=flat-square)

[العربية](#-العربية) • [English](#-english) • [Screenshots](#-screenshots)

</div>

---

## 📸 Screenshots

| Light Mode (الوضع الفاتح) | Dark Mode (الوضع الداكن) | Details & Media (التفاصيل) | Settings & Filters (الإعدادات) |
| :---: | :---: | :---: | :---: |
| <img src="docs/ui-ux/01_MainScreen_Light.png" width="210" alt="Main Screen Light"/> | <img src="docs/ui-ux/02_MainScreen_Dark.png" width="210" alt="Main Screen Dark"/> | <img src="docs/ui-ux/05_DetailScreen_Light.png" width="210" alt="Detail Screen"/> | <img src="docs/ui-ux/07_SettingsScreen_Light.png" width="210" alt="Settings Screen"/> |

---

## 🌐 English

**Notification Log** runs locally in the background using Android's `NotificationListenerService` to archive your notifications (text, sender avatar, app icon, and attached images) inside a private SQLite database on your device — so dismissed notifications or deleted chat messages stay easy to find.

### ✨ Key Features
- **Automatic Background Capture:** Saves every incoming notification along with its images and links, even after clearing the status bar or rebooting.
- **Smart Grouping & Instant Search:** Group by **Day & App**, **Day**, or **App**, merge repeated alerts (`×N`), and search instantly by title, message, or app name.
- **Dual Recording & Display Filters:** Independently filter what gets **saved** in the background and what gets **displayed** on screen (**All / Blacklist / Whitelist**).
- **Rich Details & Image Viewer:** Inspect full text and metadata, open links directly, copy/share, pinch-to-zoom images (`1x–6x`), and save photos to your Gallery.
- **Export & Full Backup:** Multi-select deletion, scheduled auto-retention, export to **CSV / JSON / TXT**, and full `.nlbackup` export/import including media.
- **Light / Dark / System Theme & 100% Offline Privacy:** Switch themes anytime; zero internet permission and zero cloud tracking.

### 📲 Install on Android (For Users)
1. Download **`Notification-Log-v1.0.apk`** from the [**Releases**](https://github.com/KhaledAbuAl-Majd/Notification-Log/releases/latest) page on your phone.
2. Tap the downloaded APK file and allow **Install from unknown apps** if prompted.
3. Open **Notification Log** and tap **Grant Permission (منح الإذن)** to enable Notification Access *(also recommended: allow unrestricted battery usage for reliable background logging)*.

### 🛠️ Build & Modify (For Developers)
1. Clone the repository:
   ```bash
   git clone https://github.com/KhaledAbuAl-Majd/Notification-Log.git
   ```
2. Open the project folder in **Android Studio** (AGP 8+ / Compile SDK 35 / JDK 11+).
3. Let Gradle sync, then click **Run ▶** on a physical device or Android Emulator (Android 7.0+ / API 24+).

<details>
<summary><b>📁 Project Structure (Click to expand)</b></summary>

```text
app/src/main/java/com/example/notificationlog/
├── MainActivity.kt            # Entry point, dynamic theme mode, live broadcast listener
├── model/Models.kt            # NotificationItem, GroupMode, ThemeMode, UI row models
├── data/
│   ├── AppSettings.kt         # SharedPreferences (retention, dual filters, theme mode)
│   ├── DatabaseHelper.kt      # Local SQLiteOpenHelper storage & search queries
│   ├── MediaHelper.kt         # Icons, avatars, attached images & Gallery saving
│   └── ExportBackupHelper.kt  # CSV / JSON / TXT export + .nlbackup zip backup/restore
├── service/
│   ├── NotifListenerService.kt# Background NotificationListenerService + duplicate merging
│   ├── BootReceiver.kt        # Rebinds listener after device reboot
│   └── ListenerAccess.kt      # System settings helpers (Notification Access & Battery)
├── viewmodel/MainViewModel.kt # State management, filtering, grouping, coroutines
└── ui/                        # Jetpack Compose screens (Main, Detail, Image, Settings, Theme)
```

</details>

---

## 🇸🇦 العربية

**سجل الإشعارات (Notification Log)** هو تطبيق أندرويد مجاني يعمل محليًا في الخلفية لحفظ جميع إشعاراتك ونصوصها وصورها المرفقة داخل قاعدة بيانات آمنة على هاتفك فقط — حتى لو مسحت الإشعار بالخطأ أو حُذفت الرسالة قبل أن تقرأها، بدون اتصال بالإنترنت وبخصوصية 100%.

### ✨ أبرز المميزات
- **حفظ تلقائي في الخلفية:** يلتقط كل الإشعارات الجديدة مع الصور المرفقة وأيقونة التطبيق وصورة المرسل، ويستمر في العمل تلقائيًا بعد إعادة تشغيل الهاتف.
- **تنظيم ذكي وبحث فوري:** تجميع حسب **اليوم والتطبيق** أو اليوم فقط أو التطبيق فقط، مع دمج الإشعارات المتكررة تلقائيًا (`×N`) وبحث لحظي سريع.
- **فلترة مزدوجة ومستقلة (للحفظ والعرض):** تحكّم بشكل منفصل فيما يُحفَظ في الخلفية وما يظهر في الشاشة الرئيسية (**الكل / قائمة سوداء / قائمة بيضاء**) داخل قائمة قابلة للتمرير.
- **شاشة تفاصيل متكاملة وعارض صور:** قراءة النص كاملًا، فتح الروابط، نسخ ومشاركة النص، وتكبير الصور المرفقة وحفظها في المعرض.
- **إدارة وتصدير ونسخ احتياطي:** تحديد متعدد للحذف، حذف تلقائي للأقدم بعد مدة تحددها، تصدير إلى **CSV (إكسل) / JSON / TXT**، ونسخ احتياطي كامل بالصور بملف واحد (`.nlbackup`).
- **مظهر مرن وخصوصية كاملة:** التبديل السريع بين **الوضع الفاتح / الداكن / وضع الهاتف**، ولا يطلب التطبيق أي صلاحية إنترنت نهائيًا.

### 📲 طريقة التثبيت على الموبايل (للمستخدمين)
1. افتح صفحة [**الإصدارات (Releases)**](https://github.com/KhaledAbuAl-Majd/Notification-Log/releases/latest) من موبايلك وحمّل ملف **`Notification-Log-v1.0.apk`**.
2. اضغط على الملف لتثبيته، واسمح بخيار **التثبيت من مصادر غير معروفة** إذا طلب النظام ذلك.
3. افتح التطبيق، واضغط **منح الإذن** لتفعيل إذن الوصول إلى الإشعارات *(ويُفضّل تفعيل "استثناء من توفير البطارية" لضمان عدم توقف التسجيل)*.

### 🛠️ طريقة التشغيل والتعديل (للمطورين)
1. حمّل الكود من GitHub:
   ```bash
   git clone https://github.com/KhaledAbuAl-Majd/Notification-Log.git
   ```
2. افتح مجلد المشروع من خلال برنامج **Android Studio**.
3. انتظر اكتمال Gradle Sync ثم اضغط **Run ▶** لتشغيل التطبيق على موبايلك أو المحاكي (يدعم Android 7.0 فأعلى).
