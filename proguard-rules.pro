# AviumCalculator ProGuard / R8 Rules
-keep class org.avium.calculator.MainActivity { *; }
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
