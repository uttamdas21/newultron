# Keep Kotlin Serialization metadata and models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.ultron.assistant.model.**$$serializer { *; }
-keepclassmembers class com.ultron.assistant.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.ultron.assistant.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# OkHttp & Kotlin Coroutines
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn org.bouncycastle.**
