# --- Native code -------------------------------------------------------------
# whisper_jni.cpp finds these methods by their exact Kotlin names.
-keep class com.example.ember.audio.transcription.WhisperContext { native <methods>; }
-keep class com.example.ember.audio.transcription.WhisperContext$Companion { native <methods>; }

# LiteRT-LM's C++ core calls back into its Kotlin classes by name.
-keep class com.google.ai.edge.litertlm.** { *; }
-dontwarn com.google.ai.edge.litertlm.**

# --- Privacy -----------------------------------------------------------------
# A journal app must not print journal text to logcat in release builds.
# R8 deletes these calls (and the strings built for them) from the release APK.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Keep line numbers so Play Console crash reports point at real lines.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
