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
