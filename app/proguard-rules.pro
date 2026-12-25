-optimizationpasses 5
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile

-allowaccessmodification
-repackageclasses ''

-keep enum com.getmoddevice.glassvaultlauncher.domain.model.** { *; }
-keep class com.getmoddevice.glassvaultlauncher.domain.model.** { *; }

-keep class com.getmoddevice.glassvaultlauncher.MainActivity { *; }
-keep class com.getmoddevice.glassvaultlauncher.service.LauncherDeviceAdminReceiver { *; }
-keepclassmembers class * extends android.app.admin.DeviceAdminReceiver {
    public *;
}
-keepclassmembers class * extends android.content.BroadcastReceiver {
    public *;
}

-assumenosideeffects class android.util.Log {
    public static *** v(...);
    public static *** d(...);
}

-dontwarn kotlinx.coroutines.**
-dontwarn androidx.datastore.**
-dontwarn javax.annotation.**
