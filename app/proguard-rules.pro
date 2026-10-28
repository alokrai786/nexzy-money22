# NexzyMoney ProGuard & R8 Hardening Rules

# 1. Strip verbose and debug logging in release builds to prevent info leakage
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}

# 2. Preserve Room Database Entities, DAOs, and Database classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-dontwarn androidx.room.paging.**

# 3. Preserve iTextG PDF Generation classes (Required for PDF export)
-keep class com.itextpdf.** { *; }
-dontwarn com.itextpdf.**

# 4. Preserve Moshi JSON Serialization
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepclassmembers,allowobfuscation class * {
    @com.squareup.moshi.Json <fields>;
}

# 5. Preserve AndroidX Credential Manager & Google ID for authentication
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# 6. Preserve WorkManager Background Worker
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# 7. Preserve Firebase App Check & Play Integrity Provider
-keep class com.google.firebase.appcheck.** { *; }
-keep class com.google.android.play.core.integrity.** { *; }

