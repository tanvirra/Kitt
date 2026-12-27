# Production R8 / ProGuard rules for KITT Voicebox
# Keep line numbers for crash triage while hiding source filenames.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve annotations and generic signatures used by Firebase / Credential Manager / Coroutines
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Firestore document mapping models (add @Keep or explicit rules as models grow)
-keep class com.example.data.PilotProfile { *; }
-keep class com.example.data.TranscriptEntry { *; }

# Keep enum values intact for Firestore string deserialization & SharedPreferences persistence
-keepclassmembers enum com.example.data.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# OkHttp / Okio optional platform warnings
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Google Play Services / Credential Manager / Recaptcha
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class androidx.credentials.** { *; }
-dontwarn com.google.android.gms.**

# Strip verbose/debug logs in optimized release builds (isMinifyEnabled = true)
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
