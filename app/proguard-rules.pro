# Keep rules minimal and documented per docs/06-PERFORMANCE.md

# Rive Android runtime uses JNI and reflection for state machines/artboards
-keep class app.rive.runtime.kotlin.** { *; }
-keepclasseswithmembernames class app.rive.runtime.kotlin.** {
    native <methods>;
}
-dontwarn app.rive.runtime.kotlin.**

# Jetpack App Startup initializer used by Rive
-keep class * implements androidx.startup.Initializer {
    <fields>;
    <methods>;
}
