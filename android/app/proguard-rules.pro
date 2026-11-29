# ==============================================================================
# VyaparFlow Anti-Reverse Engineering & R8 / ProGuard Obfuscation Rules
# ==============================================================================

# Obfuscation & Symbol Stripping (Prevents AI/JEB/JADX decompilation & structure recovery)
-repackageclasses 'com.vyaparflow.obf'
-allowaccessmodification
-overloadaggressively
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Strip all Android Log.* statements in release to prevent sensitive data leak in logcat
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Preserve Firebase & Google Play Services models & reflection points
-keepattributes *Annotation*
-keepclassmembers class * {
    @com.google.firebase.database.IgnoreExtraProperties *;
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
    @com.google.firebase.firestore.Exclude <fields>;
    @com.google.firebase.firestore.Exclude <methods>;
}

# Keep Kotlinx Serialization & Coroutines reflection metadata intact
-keepclassmembers class * {
    *** Companion;
}
-keepclasseswithmembers class * {
    public static *** valueOf(java.lang.String);
    public static ***[] values();
}

# Keep Cactus Needle JNI & Shruti Native Methods intact
-keepclasseswithmembernames class * {
    native <methods>;
}

# Keep Android Jetpack Compose runtime internals
-dontwarn androidx.compose.**
