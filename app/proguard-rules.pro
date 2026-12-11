-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes *Annotation*

# Preserve Firestore @Keep models & no-arg constructors
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class com.example.data.model.** { *; }
-keepclassmembers class com.example.admin.data.model.** { *; }

# Moshi / Retrofit
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}

# Remove debug logging in release APK
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int i(...);
    public static int w(...);
    public static int d(...);
}
