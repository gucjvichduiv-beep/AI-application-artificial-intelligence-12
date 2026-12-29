# ProGuard & R8 Security, Obfuscation and Optimization Rules

# 1. Aggressive Optimization & Code Shrinking
-optimizations !code/simplification/arithmetic,!code/simplification/cast,!field/*,!class/merging/*
-optimizationpasses 5
-allowaccessmodification

# 2. Keep Firebase, Room, Moshi, Retrofit & Serialization Models intact
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

-keep class com.example.domain.model.** { *; }
-keep class com.example.data.local.** { *; }
-keep class com.example.providers.** { *; }

-keepclassmembers class * {
    @com.squareup.moshi.Json *;
    @kotlinx.serialization.Serializable *;
}

# 3. Room Database Keep Rules
-keep class androidx.room.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-dontwarn androidx.room.paging.**

# 4. Moshi & OkHttp Keep Rules
-keep class com.squareup.moshi.** { *; }
-dontwarn com.squareup.moshi.**
-keep class okhttp3.** { *; }
-dontwarn okhttp3.**

# 5. Firebase & Google Play Services Keep Rules
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.android.gms.**

# 6. Anti-Reverse Engineering & Security Obfuscation
# Obfuscate class names, method names, and attributes for maximum security
-repackageclasses 'com.example.security.protected'
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute AetherSecureRuntime
