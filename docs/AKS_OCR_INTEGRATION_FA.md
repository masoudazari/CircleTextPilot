# اتصال موتور OCR آفلاین AKS-Labs

## چه چیزی اضافه شده است؟
- کد OCR از مخزن رسمی AKS-Labs/CircleToSearch به‌صورت Git submodule پین‌شده اضافه می‌شود.
- پردازش تصویر از طریق `TranslationCoordinator.ocrWordsOnly` انجام می‌شود؛ بدون ترجمه و بدون بازکردن Google Lens یا انتخاب دستی متن.
- مدل Arabic-script PP-OCRv5 برای آزمایش متن فارسی انتخاب شده است. واژه‌نامهٔ این مدل حروف فارسی پ، چ، ژ و گ را دارد؛ دقت روی عکس‌های واقعی باید جداگانه سنجیده شود.
- پردازش به‌صورت محلی است و متن/عکس به سرویس ابری فرستاده نمی‌شود.

## دریافت کد وابسته
پس از clone پروژه:
```bash
git submodule update --init --recursive
```

## پیش‌نیاز ساخت
ماژول AKS علاوه بر Android SDK به Android NDK نسخه 27.0.12077973، CMake، Ninja، Rust و cargo-ndk نیاز دارد. این ماژول bindingهای UniFFI را در زمان build تولید می‌کند. بنابراین صرفاً نصب Android SDK کافی نیست.

## وضعیت
این شاخه مرحلهٔ اتصال اولیه را آماده می‌کند. APK هنوز build یا روی Galaxy A55 آزمایش نشده است. ابتدا باید submodule دریافت شود و build محلی با NDK/Rust انجام شود؛ سپس خطاهای احتمالی نسخهٔ Gradle و ابزار native رفع می‌شوند.
