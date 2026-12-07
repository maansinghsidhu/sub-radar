# R8 / ProGuard surgical keep rules for SubRadar (io.appfactory.subradar)
# Keep only attributes required by runtime reflection/serialization (avoid wildcard *Annotation*).
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,AnnotationDefault

-dontwarn kotlin.annotations.jvm.**
-dontwarn kotlinx.coroutines.debug.**
-dontwarn kotlinx.serialization.**

# Room Database: keep subclass names + no-arg constructor for Room.getGeneratedImplementation Class.forName(*_Impl)
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}

# WorkManager workers instantiated via reflection
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Glance AppWidget & BroadcastReceivers (keep <init> only)
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver {
    <init>();
}
-keep class io.appfactory.subradar.platform.RenewalActionReceiver {
    <init>();
}

# Firebase / Play Billing / Guava R8 guards
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn com.android.billingclient.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn javax.lang.model.**
-dontwarn com.google.auto.value.**
-dontwarn autovalue.shaded.**
