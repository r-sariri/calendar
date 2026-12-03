# R8 / ProGuard optimization & keep rules for Mahnegar

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve manifest-registered components instantiated by Android system
-keep public class com.example.MainActivity
-keep public class com.example.widget.MahnegarWidgetProvider
-keep public class com.example.notifications.PrayerAlarmReceiver
-keep public class com.example.notifications.StatusWidgetUpdateReceiver

# Preserve Kotlin metadata and ViewModel constructor reflection
-keep class kotlin.Metadata { *; }
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    <init>(...);
}

# Preserve Compose Desktop/Android annotations if needed by R8 full mode
-dontwarn java.lang.invoke.StringConcatFactory
