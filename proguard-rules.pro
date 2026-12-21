# AviumCalculator ProGuard / R8 Rules
-keep class org.avium.calculator.MainActivity { *; }

# Keep Kotlin coroutines ServiceLoader & Compose runtime classes used reflectively
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keep class * implements kotlinx.coroutines.internal.MainDispatcherFactory { *; }
-keep class kotlinx.coroutines.android.AndroidDispatcherFactory { *; }
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keep class * implements kotlinx.coroutines.CoroutineExceptionHandler { *; }

# Keep ViewModel constructors
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>();
}
