# =============================================================================
# Beta Secretary (เบต้า) — R8 / ProGuard Rules
# =============================================================================

# Preserve annotations, generics, inner classes, and readable stack traces
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# -----------------------------------------------------------------------------
# Kotlinx Serialization (1.7.3)
# -----------------------------------------------------------------------------
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class **$$serializer { *; }
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keepclassmembers class * {
    static ** serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclassmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}

# -----------------------------------------------------------------------------
# Room Database (2.6.1) — Journal, Page, Receipt, Pages
# -----------------------------------------------------------------------------
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class app.beta.Journal { *; }
-keep class app.beta.Journal_Impl { *; }
-keep class app.beta.Page { *; }
-keep class app.beta.Receipt { *; }
-keep interface app.beta.Pages { *; }
-keep class app.beta.Pages_Impl { *; }
-dontwarn androidx.room.paging.**

# -----------------------------------------------------------------------------
# Tess-Two OCR (com.rmtheis:tess-two:9.1.0) — JNI / Native Callbacks
# CRITICAL: Native C++ code accesses Java fields/methods by name via JNI.
# -----------------------------------------------------------------------------
-keep class com.googlecode.tesseract.** { *; }
-keep class com.googlecode.leptonica.** { *; }
-dontwarn com.googlecode.tesseract.**
-dontwarn com.googlecode.leptonica.**

# -----------------------------------------------------------------------------
# Google ML Kit Text Recognition (16.0.1) & Removed Transport Providers
# -----------------------------------------------------------------------------
-keep class com.google.mlkit.vision.text.** { *; }
-keep class * implements com.google.firebase.components.ComponentRegistrar {
    <init>();
}
-keepclassmembers class * {
    @com.google.android.gms.common.annotation.KeepForSdk *;
}
-keepclassmembers class * {
    @com.google.android.apps.common.proguard.UsedByNative *;
}
-dontwarn com.google.android.datatransport.**
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**
-dontwarn com.google.firebase.**

# -----------------------------------------------------------------------------
# Android App Components & WorkManager (2.10.0)
# -----------------------------------------------------------------------------
-keep public class app.beta.BetaApp
-keep public class app.beta.MainActivity
-keep public class app.beta.PushService
-keep public class app.beta.AlarmReceiver
-keep public class app.beta.Refresh {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.Worker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# -----------------------------------------------------------------------------
# Kotlin Coroutines, DataStore, and Lifecycle
# -----------------------------------------------------------------------------
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.**
