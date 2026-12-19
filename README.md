# MINI WARRIORS – المحاربون الصغار

لعبة مغامرات وقتال كرتونية ثنائية الأبعاد لنظام Android مع طيران **Jetpack** و7 عوالم و8 شخصيات و8 أسلحة ولعب جماعي محلي (2–8 لاعبين).

**المطور:** عبدالمجيد الصبياني | **Developer:** Abdulmajeed Al-Sabyani  
**Developed by Abdulmajeed Al-Sabyani**  
**Facebook:** https://www.facebook.com/share/1FqGoWqQXH/

---

## بناء ملف APK عبر GitHub بضغطة زر واحدة (من الهاتف فقط)

1. اضغط على تبويب **Actions** داخل مستودع GitHub من متصفح هاتفك.
2. اختر **Build Mini Warriors APK** من القائمة.
3. اضغط زر **Run workflow** واختر نوع البناء (`debug` أو `release` أو `both`).
4. يمكنك تفعيل خيار **Publish APK to GitHub Releases** لتحميل ملف الـ APK مباشرة من صفحة **Releases**.
5. بعد انتهاء البناء بالعلامة الخضراء ✅، نزّل ملف **`MiniWarriors-debug.apk`** من قسم **Artifacts** (أو **Releases**) وثبّته على هاتفك مباشرة.

## كيف يحلّ هذا المشروع مشاكل Android SDK (API 37 / 36) تلقائياً؟

- يثبّت آخر نسخة من **Android Command-Line Tools** تلقائياً ويقبل جميع التراخيص (`sdkmanager --licenses`).
- يبحث عن **`platforms;android-37.0`** و**`build-tools;37.0.0`** (المطابقة لإعدادات AGP 9.1.1)، ويثبّت **`android-36`** كنسخة احتياطية متوافقة.
- إذا لم تتوفر حزمة API 37 على خادم GitHub في لحظة التشغيل، يتحوّل تلقائياً إلى API 36 داخل بيئة البناء السحابية دون تعديل ملفات مشروعك الأصلية.
- يستعيد `debug.keystore` تلقائياً من `debug.keystore.base64` (أو ينشئ مفتاح debug جديد عند الحاجة) حتى لا يفشل توقيع الـ Debug APK.
- يُنشئ ملف `.env` من `.env.example` ويستخدم `JDK 21` (المطلوب لتوافق Robolectric 4.16 مع SDK 36 وAGP 9.1.1) مع ذاكرة تخزين مؤقت لـ Gradle لتسريع البناءات التالية.

## (اختياري) بناء Release APK موقّع

لبناء نسخة **Release** موقّعة بمفتاحك الخاص، أضف هذه الأسرار داخل **GitHub → Settings → Secrets and variables → Actions**:

| Secret | الوصف |
|---|---|
| `KEYSTORE_BASE64` | محتوى ملف `my-upload-key.jks` محوّلاً إلى Base64 |
| `STORE_PASSWORD` | كلمة مرور الـ Keystore |
| `KEY_PASSWORD` | كلمة مرور المفتاح (`keyAlias = upload`) |

> إذا لم تُضف هذه الأسرار بعد، سيبني GitHub نسخة `MiniWarriors-debug.apk` تلقائياً دون فشل.
