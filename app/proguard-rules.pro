# WebNest Release R8 / ProGuard Configuration

# Keep stack trace line numbers for crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*

# Preserve WebView JavascriptInterface bridge methods
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class com.example.engine.WebNestConsoleBridge {
    *;
}

# Room entities, DAOs, and TypeConverters
-keep class com.example.data.WebProjectEntity { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# JSch SSH reverse tunnel & reflection-loaded ciphers/key exchanges
-keep class com.jcraft.jsch.** { *; }
-dontwarn com.jcraft.jsch.**
-dontwarn org.ietf.jgss.**

# Sora Editor & TextMate
-keep class io.github.rosemoe.sora.** { *; }
-dontwarn io.github.rosemoe.sora.**

# OkHttp & Kotlin Coroutines
-dontwarn okhttp3.**
-dontwarn okio.**
-keepclassmembers class kotlinx.coroutines.internal.MainDispatcherFactory { *; }
-keepclassmembers class kotlinx.coroutines.CoroutineExceptionHandler { *; }
