# Media3 / ExoPlayer
-dontwarn androidx.media3.**
-keep class androidx.media3.** { *; }
-keep interface androidx.media3.** { *; }

# Room
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class ir.esmail.espresso.data.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class ir.esmail.espresso.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# sherpa-onnx / piper-phonemize: JNI looks classes and fields up by name.
-keep class com.k2fsa.sherpa.onnx.** { *; }
-keep class com.github.csukuangfj.piper.phonemize.** { *; }
-dontwarn com.k2fsa.sherpa.onnx.**
-dontwarn com.github.csukuangfj.**

# WorkManager instantiates workers by class name.
-keep class * extends androidx.work.ListenableWorker { <init>(...); }

# ML Kit uses reflective lookups for its optional modules.
-dontwarn com.google.mlkit.**
-keep class com.google.mlkit.** { *; }
