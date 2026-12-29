# Circle Text Pilot | نسخه آزمایشی اندروید

این پروژه یک نمونه اولیه برای آزمایش استفاده از Circle to Search گوشی سامسونگ به‌عنوان OCR آفلاین است. این برنامه موتور OCR جداگانه ندارد و عکس‌ها و متن‌ها را به اینترنت یا سرور نمی‌فرستد.

## وضعیت فعلی
- انتخاب چند عکس از Photo Picker اندروید
- نمایش عکس انتخاب‌شده داخل برنامه
- سرویس Accessibility با قابلیت ارسال لمس طولانی به ناحیه پایین صفحه
- تلاش برای لمس متن عکس و پیدا کردن گزینه‌های Select all / Copy در درخت دسترس‌پذیری
- بازگشت به برنامه و خواندن Clipboard پس از Copy
- نگهداری متن‌ها به تفکیک عکس و خروجی TXT

**نمونه آزمایشی است، نه APK تأییدشده.** فعال‌شدن Circle to Search با لمس شبیه‌سازی‌شده و قابل‌مشاهده‌بودن دکمه‌های آن برای Accessibility باید روی Galaxy A55 آزمایش شود.

## ساخت
Android Studio، JDK 17 و Android SDK Platform 35 لازم است. پوشه پروژه را باز کن، Gradle Sync انجام بده و روی گوشی اجرا کن.

## ساختار
- `app/src/main/java/ir/postbot/circletextpilot/MainActivity.kt`
- `app/src/main/java/ir/postbot/circletextpilot/CircleAccessibilityService.kt`
- `app/src/main/res/xml/accessibility_service_config.xml`
