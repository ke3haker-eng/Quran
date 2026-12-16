# Disable R8 bytecode optimization/outlining to prevent Dalvik VerifyError on large Compose lambdas
-dontoptimize
-keepattributes SourceFile,LineNumberTable

# Keep Sherpa-ONNX JNI & Kotlin classes
-keep class com.k2fsa.sherpa.onnx.** { *; }
-dontwarn com.k2fsa.sherpa.onnx.**

# Keep Media3 ExoPlayer
-dontwarn androidx.media3.**

# Keep Kotlinx Serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.qurani.app.data.model.**$$serializer { *; }
-keepclassmembers class com.qurani.app.data.model.** { *** Companion; }
