# Reti R8 / ProGuard rules

-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations

# Keep Reti enums & model valueOf methods
-keepclassmembers enum com.reti.app.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep ONNX Runtime JNI callbacks & classes
-keep class ai.onnxruntime.** { *; }
-dontwarn ai.onnxruntime.**

# Strip verbose debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
