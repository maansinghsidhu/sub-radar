# R8 / ProGuard keep rules for SubRadar (io.appfactory.subradar)
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-dontwarn kotlin.annotations.jvm.**

# kotlinx.serialization
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-dontwarn kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class io.appfactory.subradar.**.**$$serializer { *; }
-keepclassmembers class io.appfactory.subradar.**.** {
    *** Companion;
}
-keepclasseswithmembers class io.appfactory.subradar.**.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-keep class io.appfactory.subradar.domain.model.** { *; }

# Room database, entities, DAOs, and type converters
-keep class * extends androidx.room.RoomDatabase
-keep class * extends androidx.room.RoomOpenHelper
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep class io.appfactory.subradar.data.local.SubRadarTypeConverters { *; }
-keep class io.appfactory.subradar.data.local.**_Impl { *; }

# WorkManager workers instantiated via reflection
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Glance Widgets & BroadcastReceivers
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
-keep class io.appfactory.subradar.platform.RenewalActionReceiver { *; }

# Coroutines
-dontwarn kotlinx.coroutines.debug.**
