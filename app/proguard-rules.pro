# NexzyMoney Play Store Release R8 & ProGuard Hardening Rules

# 1. Strip verbose, debug, and info logging in release builds to prevent data leakage
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# 2. Preserve Kotlin metadata, generic signatures, and runtime annotations for reflection-based libraries
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, AnnotationDefault
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile

# 3. Preserve Room Database, Entities, DAOs, TypeConverters, and Migrations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keepclassmembers class * {
    @androidx.room.TypeConverter <methods>;
}
-keep class com.example.data.local.entity.** { *; }
-keep class com.example.data.local.converters.** { *; }
-dontwarn androidx.room.paging.**

# 4. Preserve App Models & BroadcastReceivers referenced in AndroidManifest / JSON / Firestore
-keep class com.example.model.** { *; }
-keep class com.example.receiver.** { *; }
-keep class org.json.** { *; }

# 5. Preserve Firebase Auth, Firestore, AI Logic, Remote Config, and App Check
-keep class com.google.firebase.ai.** { *; }
-keep class com.google.firebase.firestore.** { *; }
-keep class com.google.firebase.auth.** { *; }
-keep class com.google.firebase.remoteconfig.** { *; }
-keep class com.google.firebase.appcheck.** { *; }
-keep class com.google.android.play.core.integrity.** { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
}

# 6. Preserve Kotlinx Serialization (used internally by Firebase AI Logic / Ktor)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.google.firebase.ai.**$$serializer { *; }
-keepclassmembers class com.google.firebase.ai.** {
    *** Companion;
}
-keepclasseswithmembers class com.google.firebase.ai.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# 7. Preserve AndroidX Credential Manager, Google ID, and Biometric Auth
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class androidx.biometric.** { *; }

# 8. Preserve WorkManager Background Workers
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.example.worker.** { *; }
