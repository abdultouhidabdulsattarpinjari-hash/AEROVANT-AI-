# ==============================================================================
# AEROVANT AI TOOLS - PROGUARD / R8 RELEASE OPTIMIZATION & SHRINKING RULES
# ==============================================================================

# ------------------------------------------------------------------------------
# 1. GENERAL CODE SHRINKING, OBFUSCATION & STACKTRACE PRESERVATION
# ------------------------------------------------------------------------------
# Preserve line numbers and source file names for readable stack traces in crash reporting
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes InnerClasses,EnclosingMethod,Exceptions

# Allow multiple optimization passes and aggressive class member access modification
-optimizationpasses 5
-allowaccessmodification

# ------------------------------------------------------------------------------
# 2. LOG STRIPPING FOR RELEASE BUILDS
# ------------------------------------------------------------------------------
# Strip verbose and debug logging calls in release builds for performance and security
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# ------------------------------------------------------------------------------
# 3. ANNOTATION PRESERVATION & POJO DATA MODELS
# ------------------------------------------------------------------------------
# Keep all classes and members annotated with @androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Keep Firestore POJOs and Document Models (UserWallet, CreditTransaction, WorkspaceItem)
-keep class com.example.model.** { *; }
-keepclassmembers class com.example.model.** {
    public <init>();
    public <init>(...);
    <fields>;
    <methods>;
}

# Preserve Firestore annotation attributes on fields
-keep @com.google.firebase.firestore.IgnoreExtraProperties class * { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.ServerTimestamp *;
    @com.google.firebase.firestore.DocumentId *;
    @com.google.firebase.firestore.PropertyName *;
}

# Keep Tool Registry and data structures
-keep class com.example.data.ToolRegistry { *; }
-keep class com.example.data.** { *; }

# Keep ViewModel constructors for reflection instantiation
-keep class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
    public <init>();
}
-keep class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(...);
    public <init>(android.app.Application);
}

# ------------------------------------------------------------------------------
# 4. JETPACK COMPOSE
# ------------------------------------------------------------------------------
-keep class androidx.compose.runtime.** { *; }
-keepclassmembers class androidx.compose.runtime.** { *; }
-dontwarn androidx.compose.**

# ------------------------------------------------------------------------------
# 5. KOTLIN COROUTINES & FLOW
# ------------------------------------------------------------------------------
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembernames class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.**

# ------------------------------------------------------------------------------
# 6. FIREBASE SUITE (FIRESTORE, AUTH, AI LOGIC, APP CHECK)
# ------------------------------------------------------------------------------
# Firebase Common & Core
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

# Firebase Firestore
-keep class com.google.firebase.firestore.** { *; }
-dontwarn com.google.firebase.firestore.**

# Firebase Auth & Google Identity Credential Manager
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn androidx.credentials.**
-dontwarn com.google.android.libraries.identity.googleid.**

# Firebase AI Logic (Gemini API runtime)
-keep class com.google.firebase.ai.** { *; }
-dontwarn com.google.firebase.ai.**

# Google Play Services & Firebase App Check
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.android.gms.**

# ------------------------------------------------------------------------------
# 7. COIL & NETWORK LIBRARIES
# ------------------------------------------------------------------------------
-keep class coil.** { *; }
-dontwarn coil.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
