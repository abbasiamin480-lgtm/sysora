# =========================
# Room Database & Entities
# =========================
-keep class * extends androidx.room.RoomDatabase
-keepclassmembers class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep class com.sysora.battery.data.local.** { *; }
-dontwarn androidx.room.**

# =========================
# Kotlin & Coroutines
# =========================
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontwarn java.lang.instrument.**
-dontwarn sun.misc.Unsafe

# =========================
# Jetpack Compose & ViewModels
# =========================
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keepclassmembers enum com.sysora.battery.data.model.** { *; }
-keepclassmembers enum com.sysora.battery.analytics.** { *; }
-keepclassmembers enum com.sysora.battery.optimizer.** { *; }
-keepclassmembers enum com.sysora.battery.ui.navigation.** { *; }
-keepclassmembers enum com.sysora.battery.ui.history.** { *; }
-keep class com.sysora.battery.ui.navigation.SysoraRoutes { *; }

# =========================
# WorkManager & DataStore
# =========================
-keep class com.sysora.battery.monitor.BatteryMonitorWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.sysora.battery.monitor.PowerConnectionReceiver { <init>(); }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class androidx.datastore.** { *; }

# =========================
# BatteryManager & PowerProfile Reflection
# =========================
-keep class com.android.internal.os.PowerProfile { *; }
-dontwarn com.android.internal.os.PowerProfile
-keepclassmembers class com.sysora.battery.data.source.DesignCapacityDetector { *; }
-keepclassmembers class android.os.BatteryManager { *; }
