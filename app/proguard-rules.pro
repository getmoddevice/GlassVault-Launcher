-optimizationpasses 5
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile

-allowaccessmodification
-repackageclasses ''

-keep enum com.getmoddevice.glassvaultlauncher.domain.model.** { *; }
-keep class com.getmoddevice.glassvaultlauncher.domain.model.**$$serializer { *; }

-keep class com.getmoddevice.glassvaultlauncher.MainActivity { <init>(); }
-keep class com.getmoddevice.glassvaultlauncher.widget.GlassVaultWidgetProvider { <init>(); }
-keep class com.getmoddevice.glassvaultlauncher.service.LauncherDeviceAdminReceiver { <init>(); }
-keep class com.getmoddevice.glassvaultlauncher.service.GlassNotificationListener { <init>(); }
-keepclassmembers class * extends android.app.admin.DeviceAdminReceiver {
    public *;
}
-keepclassmembers class * extends android.content.BroadcastReceiver {
    public *;
}
-keepclassmembers class * extends android.service.notification.NotificationListenerService {
    public *;
}

# kotlinx.serialization rules
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-if @kotlinx.serialization.Serializable class ** {
    static **$Companion Companion;
}
-keepclasseswithmembers class <1>$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class ** {
    public static ** INSTANCE;
}
-keepclassmembers class <1> {
    public static <1> INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}

# AndroidX Biometric
-keep class androidx.biometric.** { *; }

-assumenosideeffects class android.util.Log {
    public static *** v(...);
    public static *** d(...);
}

-dontwarn kotlinx.coroutines.**
-dontwarn kotlinx.serialization.**
-dontwarn androidx.datastore.**
-dontwarn javax.annotation.**
