# Zenvora ProGuard / R8 Rules

# DEC-014: Strip all Android Logging in Release Builds (Zero-PII guarantee)
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
    public static int wtf(...);
}

# Room SQLite
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Dagger Hilt
-keep class * extends dagger.hilt.internal.GeneratedComponentManager
-keep,allowobfuscation,allowshrinking @dagger.hilt.android.AndroidEntryPoint class *

# Firebase Crashlytics: Retain line numbers and source file names for readable stack traces
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*

# PDFBox Android (Optional JPX/JPEG 2000 filter dependencies)
-dontwarn com.gemalto.jp2.**
-dontwarn com.tom_roush.pdfbox.filter.JPXFilter

# Google Play Services & Google Sign-In
-keep class com.google.android.gms.auth.api.signin.** { *; }
-keep class com.google.android.gms.auth.api.signin.internal.** { *; }
-keep class com.google.android.gms.common.api.** { *; }
-keep class com.google.android.gms.common.internal.safeparcel.SafeParcelable { *; }
-keepnames class * implements android.os.Parcelable
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}

# Firebase Authentication, Remote Config & Play Services Tasks
-keep class com.google.firebase.auth.** { *; }
-keep class com.google.firebase.remoteconfig.** { *; }
-keep class com.google.android.gms.tasks.** { *; }

# Zenvora Entities, DAOs, and AI Data Models
-keep class com.zenvora.app.data.local.db.entity.** { *; }
-keep class com.zenvora.app.data.local.db.dao.** { *; }
-keep class com.zenvora.app.core.ai.model.** { *; }
-keep class com.zenvora.app.core.ai.openrouter.** { *; }

# Google Mobile Ads (AdMob)
-keep public class com.google.android.gms.ads.** { public *; }
-keep public class com.google.ads.** { public *; }
-keep class com.google.android.gms.ads.AdActivity { public *; }
-dontwarn com.google.android.gms.ads.**
-keepclassmembers class * extends com.google.android.gms.ads.AdListener {
    public void *(...);
}
-keepclassmembers class * extends com.google.android.gms.ads.FullScreenContentCallback {
    public void *(...);
}
-keepclassmembers class * extends com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback {
    public void *(...);
}
-keepclassmembers class * extends com.google.android.gms.ads.appopen.AppOpenAd$AppOpenAdLoadCallback {
    public void *(...);
}
-keepclassmembers class * extends com.google.android.gms.ads.nativead.NativeAd$OnNativeAdLoadedListener {
    public void *(...);
}

# Anti-Reverse-Engineering Obfuscation Hardening (R8 + BLA Compliance)
-repackageclasses 'o'
-allowaccessmodification
-overloadaggressively
