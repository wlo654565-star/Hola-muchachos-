# Shizuku AI Operator ProGuard Rules

# Keep Shizuku classes
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }

# Keep Kotlin coroutines
-keep class kotlinx.coroutines.** { *; }

# Keep Room entities
-keep class com.shizuku.aioperator.data.** { *; }

# Keep DataStore
-keep class androidx.datastore.** { *; }

# Keep Compose
-keep class androidx.compose.** { *; }

# Keep Navigation
-keep class androidx.navigation.** { *; }

# Keep WorkManager
-keep class androidx.work.** { *; }

# Keep our models and repositories
-keep class com.shizuku.aioperator.** { *; }

# Keep annotations
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes EnclosingMethod

# Keep Parcelable
-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

# Keep Enum values
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Don't warn about Shizuku internal classes
-dontwarn rikka.shizuku.**
-dontwarn moe.shizuku.**
