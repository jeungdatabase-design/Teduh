# Teduh release ProGuard / R8 rules

# Preserve line numbers for readable crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# Room database entities & generated implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class com.example.data.local.** { *; }
-keep class com.example.data.local.TeduhDao_Impl { *; }

# Keep BroadcastReceivers and AppWidgetProvider
-keep class com.example.reminder.ReminderReceiver { *; }
-keep class com.example.widget.TeduhAppWidgetProvider { *; }

# OkHttp / TLS warnings
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Firebase AI Logic & Kotlin serialization / reflection
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-keepclassmembers class * implements kotlinx.serialization.KSerializer { *; }

# AndroidX Biometric
-keep class androidx.biometric.** { *; }
-dontwarn androidx.biometric.**

# Data models
-keep class com.example.data.NoteLock { *; }
-keep class com.example.data.Note { *; }
-keep class com.example.data.UserPrefs { *; }

