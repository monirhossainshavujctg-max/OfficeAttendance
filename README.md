# অফিস অ্যাটেন্ডেন্স (Office Attendance Android App)

Kotlin ও Firebase Email/Password Authentication দিয়ে তৈরি অফিস অ্যাটেন্ডেন্স অ্যাপ—যাতে GitHub Actions দিয়ে সরাসরি APK বিল্ড করার ওয়ার্কফ্লো (`.github/workflows/build-apk.yml`) যুক্ত করা আছে।

## ১. Firebase Email/Password লগইন সেটআপ:
1. [Firebase Console](https://console.firebase.google.com/)-এ গিয়ে একটি নতুন প্রজেক্ট তৈরি করুন।
2. **Android** অ্যাপ যুক্ত করুন এবং Package Name দিন: `com.office.attendance`
3. ডাউনলোড করা **`google-services.json`** ফাইলটি `app/` ফোল্ডারের ভেতরে রাখুন (`app/google-services.json`)।
4. Firebase Console-এর **Authentication > Sign-in method** থেকে **Email/Password** অপশনটি **Enable** করুন।

## ২. GitHub দিয়ে সরাসরি APK বানানোর নিয়ম:
1. GitHub-এ একটি নতুন Repository তৈরি করুন।
2. এই ZIP ফাইলটি Extract করে `OfficeAttendance` ফোল্ডারের ভেতরের সব ফাইল (`.github` ফোল্ডারসহ) আপনার Repository-তে আপলোড/পুশ করুন।
3. পুশ করার সাথে সাথেই **Actions** ট্যাবে **Build Android APK** ওয়ার্কফ্লোটি স্বয়ংক্রিয়ভাবে চলবে।
4. বিল্ড শেষ হলে ওয়ার্কফ্লো রান পেজের নিচে **Artifacts** সেকশন থেকে **`OfficeAttendance-debug-apk`** ডাউনলোড করে Unzip করলেই `app-debug.apk` ফাইলটি পেয়ে যাবেন।
