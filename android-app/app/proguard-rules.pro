# Stack traces stay readable in crash reports.
-keepattributes SourceFile, LineNumberTable, *Annotation*, InnerClasses, Signature, EnclosingMethod
-renamesourcefileattribute SourceFile

# kotlinx.serialization (1.8) ships consumer rules for the library; these keep the generated serializers of the
# app's own @Serializable models (server answers, the offline queue) reachable through their Companion.
-keepclassmembers class app.spent.** {
    *** Companion;
}
-keepclasseswithmembers class app.spent.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class app.spent.**$$serializer { *; }
-dontnote kotlinx.serialization.**

# WorkManager creates workers by class name.
-keepclassmembers class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# OkHttp and Okio carry their own consumer rules; silence the optional-platform warnings.
-dontwarn okhttp3.internal.platform.**
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
