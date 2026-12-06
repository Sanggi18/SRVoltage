-repackageclasses ""
-allowaccessmodification
-optimizationpasses 5
-mergeinterfacesaggressively
-renamesourcefileattribute SR
-keepattributes Signature,InnerClasses

-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
}

-assumenosideeffects class androidx.compose.runtime.ComposerKt {
    public static boolean isTraceInProgress() return false;
    public static void traceEventStart(...);
    public static void traceEventEnd();
    public static void sourceInformation(...);
    public static void sourceInformationMarkerStart(...);
    public static void sourceInformationMarkerEnd(...);
}

-assumenosideeffects class kotlinx.coroutines.DebugKt {
    public static boolean getASSERTIONS_ENABLED() return false;
    public static boolean getDEBUG() return false;
    public static boolean getRECOVER_STACK_TRACES() return false;
}

-assumenosideeffects class kotlin.jvm.internal.Intrinsics {
    public static void checkNotNullParameter(...);
    public static void checkParameterIsNotNull(...);
    public static void checkNotNull(...);
    public static void checkNotNullExpressionValue(...);
    public static void checkExpressionValueIsNotNull(...);
    public static void checkReturnedValueIsNotNull(...);
    public static void checkFieldIsNotNull(...);
}

-keep public class com.srvoltage.MainActivity {
    public <init>();
}
-keep public class com.srvoltage.ChargerVoltageInfoApp {
    public <init>();
}
-keep public class com.srvoltage.notification.PowerNotificationService {
    public <init>();
}
-keep class com.srvoltage.ui.HomeViewModel {
    public <init>(android.app.Application);
}

-keepclassmembers enum com.srvoltage.settings.ThemeMode {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-dontwarn android.os.SystemProperties
-dontwarn com.android.internal.os.PowerProfile
-keep class com.android.internal.os.PowerProfile { *; }
